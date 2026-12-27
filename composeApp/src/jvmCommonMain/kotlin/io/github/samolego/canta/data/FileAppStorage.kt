package io.github.samolego.canta.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * [AppBlobStorage] backed by a single file, on JVM targets (Android, desktop).
 * Writes go to a temporary file that is then atomically moved over the
 * target, so a crash mid-write never leaves a truncated file behind.
 *
 * When [compress] is true, writes are GZIP-compressed transparently while
 * reads auto-detect the GZIP header so legacy uncompressed files still load.
 */
class FileAppStorage(
    private val file: File,
    private val compress: Boolean = false,
) : AppBlobStorage {

    override fun read(): ByteArray? {
        if (!file.exists()) return null
        BufferedInputStream(file.inputStream()).use { buffered ->
            buffered.mark(2)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()
            return if (b0 == GZIP_MAGIC_0_INT && b1 == GZIP_MAGIC_1_INT) {
                GZIPInputStream(buffered).use { it.readBytes() }
            } else {
                buffered.readBytes()
            }
        }
    }

    @Volatile
    private var sweptOrphans = false

    override suspend fun write(content: ByteArray) {
        withContext(Dispatchers.IO) {
            // The temp file must be on the same filesystem for the atomic move.
            val directory = checkNotNull(file.absoluteFile.parentFile) { "$file has no parent directory" }
                .apply { mkdirs() }
            if (!sweptOrphans) {
                sweptOrphans = true
                val cutoffMs = System.currentTimeMillis() - ORPHAN_TMP_AGE_MS
                val prefix = file.name
                directory.listFiles { child ->
                    child.isFile && child.name.startsWith(prefix) && child.name.endsWith(".tmp") &&
                        child.lastModified() < cutoffMs
                }?.forEach { stale -> runCatching { stale.delete() } }
            }
            // A fresh temp file per write, so concurrent writers never share one.
            val tmp = File.createTempFile(file.name, ".tmp", directory)
            try {
                BufferedOutputStream(tmp.outputStream()).use { buffered ->
                    if (compress) {
                        GZIPOutputStream(buffered).use { it.write(content) }
                    } else {
                        buffered.write(content)
                    }
                }
                try {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                if (tmp.exists()) {
                    tmp.delete()
                }
            }
        }
    }

    private companion object {
        const val GZIP_MAGIC_0_INT = 0x1F
        const val GZIP_MAGIC_1_INT = 0x8B
        const val ORPHAN_TMP_AGE_MS = 60_000L
    }
}
