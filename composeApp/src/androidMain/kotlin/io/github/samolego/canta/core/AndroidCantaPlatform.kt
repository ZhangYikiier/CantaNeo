package io.github.samolego.canta.core

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import io.github.samolego.canta.core.dhizuku.DhizukuPermission
import io.github.samolego.canta.core.shizuku.ShizukuPermission
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import java.io.File

class AndroidCantaPlatform(
    private val context: Context,
) : CantaPlatform {

    companion object {
        private const val TAG = "AndroidCantaPlatform"
        private const val POWER_SAVE_REFRESH_THROTTLE_MS = 500L
    }

    @Volatile
    private var lastPowerSaveRefreshMs: Long = 0L

    @Volatile
    private var biometricActivity: FragmentActivity? = null

    private val _memoryTrimEvents = MutableSharedFlow<Int>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override val memoryTrimEvents: Flow<Int> = _memoryTrimEvents

    private val _appListRefreshEvents = Channel<Unit>(Channel.CONFLATED)

    override val appListRefreshEvents: Flow<Unit> = _appListRefreshEvents.receiveAsFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    private val powerManager: PowerManager? =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    private val _isPowerSaveMode = MutableStateFlow(readPowerSaveMode())
    override val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                refreshPowerSaveMode(force = true)
            }
        }
    }

    init {
        runCatching {
            ContextCompat.registerReceiver(
                context.applicationContext,
                powerSaveReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
    }

    private fun readPowerSaveMode(): Boolean {
        if (powerManager?.isPowerSaveMode == true) return true
        return runCatching {
            Settings.Global.getInt(context.contentResolver, "low_power", 0) == 1
        }.getOrDefault(false)
    }

    /** Re-reads the system Battery Saver flag to keep UI rendering in sync on focus regain. */
    fun refreshPowerSaveMode(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && lastPowerSaveRefreshMs > 0L && now - lastPowerSaveRefreshMs < POWER_SAVE_REFRESH_THROTTLE_MS) {
            return
        }
        lastPowerSaveRefreshMs = now
        _isPowerSaveMode.value = readPowerSaveMode()
    }

    override val deviceBrand: String = Build.BRAND.orEmpty()

    override val deviceManufacturer: String = Build.MANUFACTURER.orEmpty()

    /** Signals the UI layer to trim cached bitmaps under memory pressure or backgrounding. */
    fun notifyMemoryTrim(keepMax: Int = 0) {
        _memoryTrimEvents.tryEmit(keepMax)
    }

    /** Signals the UI layer to reload apps after app-list permission is granted. */
    fun notifyAppListRefresh() {
        _appListRefreshEvents.trySend(Unit)
    }

    /** Attach the activity (from `onCreate`); used for biometric prompts. */
    fun attachActivity(activity: FragmentActivity) {
        biometricActivity = activity
    }

    /** Detach the activity when it is destroyed. */
    fun detachActivity(activity: FragmentActivity) {
        if (biometricActivity === activity) {
            biometricActivity = null
        }
    }

    override fun showMessage(message: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        } else {
            mainHandler.post { Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
        }
    }

    override fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure { e ->
            LogUtils.w(TAG, "无法打开链接：$url（${e.message ?: e::class.simpleName}）")
            runCatching { copyToClipboard(url) }
            showMessage("未检测到可用浏览器，已复制链接")
        }
    }

    override fun openShizukuApp(): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(ShizukuPermission.SHIZUKU_PACKAGE_NAME)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun openDhizukuApp(): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(DhizukuPermission.DHIZUKU_PACKAGE_NAME)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun requireBiometric(title: String, subtitle: String, onSuccess: () -> Unit) {
        val activity = biometricActivity
        if (activity == null) {
            // Fail closed: skipping authentication would bypass the setting.
            LogUtils.e(TAG, "未绑定 Activity，无法发起身份认证")
            return
        }
        val executor = ContextCompat.getMainExecutor(context)

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    LogUtils.e(
                        TAG,
                        "身份认证出错（错误码：$errorCode）：$errString"
                    )
                }

                override fun onAuthenticationFailed() {
                    LogUtils.w(TAG, "身份认证失败")
                }
            })

        biometricPrompt.authenticate(promptInfo)
    }

    override fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Canta", text))
    }

    override fun readClipboard(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).text?.toString()
    }

    override suspend fun saveImageToGallery(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CantaNeo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                } ?: throw IllegalStateException("Cannot open MediaStore output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                LogUtils.e(TAG, "保存图片到相册失败: $fileName", e)
                false
            }
        } else {
            try {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: return@withContext false
                val targetDir = File(baseDir, "CantaNeo").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                targetFile.writeBytes(bytes)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    arrayOf(mimeType),
                    null,
                )
                true
            } catch (e: Exception) {
                LogUtils.e(TAG, "保存图片到相册失败: $fileName", e)
                false
            }
        }
    }
}