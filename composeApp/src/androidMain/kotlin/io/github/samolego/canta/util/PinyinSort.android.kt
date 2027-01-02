package io.github.samolego.canta.util

import android.icu.text.Transliterator
import android.os.Build
import androidx.annotation.RequiresApi
import java.util.concurrent.ConcurrentHashMap

private const val MAX_SORT_KEY_CACHE_SIZE = 4096
private val androidSortKeyCache = ConcurrentHashMap<String, AppSortKey>()

@RequiresApi(Build.VERSION_CODES.Q)
private object AndroidIcuPinyin {
    private val lock = Any()
    private val transliterator: Transliterator by lazy {
        Transliterator.getInstance("Han-Latin; NFKD; [:Nonspacing Mark:] Remove; NFC")
    }

    fun transliterate(text: String): String = synchronized(lock) {
        transliterator.transliterate(text)
    }
}

actual fun buildPinyinSortKey(text: String): AppSortKey {
    androidSortKeyCache[text]?.let { return it }
    val computed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val transliterated = runCatching { AndroidIcuPinyin.transliterate(text) }.getOrNull()
        if (transliterated != null) {
            sortKeyFromTransliterated(text, transliterated)
        } else {
            buildJvmCollatorPinyinSortKey(text)
        }
    } else {
        buildJvmCollatorPinyinSortKey(text)
    }
    if (androidSortKeyCache.size > MAX_SORT_KEY_CACHE_SIZE) {
        androidSortKeyCache.clear()
    }
    androidSortKeyCache[text] = computed
    return computed
}

/** Clears the cached Pinyin sort keys when the OS signals severe memory pressure. */
fun clearAndroidPinyinSortCache() {
    androidSortKeyCache.clear()
    clearJvmPinyinSortCache()
}
