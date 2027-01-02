package io.github.samolego.canta.util

import java.text.Collator
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val COMBINING_MARKS_REGEX = Regex("\\p{M}+")
private const val MAX_JVM_SORT_KEY_CACHE_SIZE = 4096
private val jvmSortKeyCache = ConcurrentHashMap<String, AppSortKey>()

/**
 * Thread-safe JVM/Android API 28 fallback that maps Han characters to Pinyin
 * initials using [Collator] with [Locale.CHINA] and GB2312 boundary characters.
 */
private object JvmChinaCollatorPinyin {
    private val lock = Any()
    private val collator: Collator = Collator.getInstance(Locale.CHINA).apply {
        strength = Collator.PRIMARY
    }

    private val initialBoundaries: List<Pair<Char, String>> = listOf(
        'a' to "阿",
        'b' to "芭",
        'c' to "擦",
        'd' to "搭",
        'e' to "蛾",
        'f' to "发",
        'g' to "噶",
        'h' to "哈",
        'j' to "击",
        'k' to "喀",
        'l' to "拉",
        'm' to "妈",
        'n' to "拿",
        'o' to "哦",
        'p' to "啪",
        'q' to "期",
        'r' to "然",
        's' to "撒",
        't' to "塌",
        'w' to "挖",
        'x' to "昔",
        'y' to "压",
        'z' to "匝",
    )

    fun mapHanInitial(ch: String): Char {
        synchronized(lock) {
            var low = 0
            var high = initialBoundaries.lastIndex
            var matchIndex = 0
            while (low <= high) {
                val mid = (low + high) ushr 1
                val cmp = collator.compare(ch, initialBoundaries[mid].second)
                if (cmp >= 0) {
                    matchIndex = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
            return initialBoundaries[matchIndex].first
        }
    }
}

internal fun buildJvmCollatorPinyinSortKey(text: String): AppSortKey {
    jvmSortKeyCache[text]?.let { return it }
    val trimmed = text.trim()
    val computed = if (trimmed.isEmpty()) {
        sortKeyFromTransliterated(text, "")
    } else {
        val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFKD)
            .replace(COMBINING_MARKS_REGEX, "")
        val sb = StringBuilder(normalized.length)
        var index = 0
        while (index < normalized.length) {
            val cp = normalized.codePointAt(index)
            val charCount = Character.charCount(cp)
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) {
                val ch = String(Character.toChars(cp))
                sb.append(JvmChinaCollatorPinyin.mapHanInitial(ch))
            } else {
                sb.appendCodePoint(cp)
            }
            index += charCount
        }
        sortKeyFromTransliterated(text, sb.toString())
    }
    if (jvmSortKeyCache.size > MAX_JVM_SORT_KEY_CACHE_SIZE) {
        jvmSortKeyCache.clear()
    }
    jvmSortKeyCache[text] = computed
    return computed
}

/** Clears the JVM/API-28 fallback Pinyin sort-key cache under memory pressure. */
internal fun clearJvmPinyinSortCache() {
    jvmSortKeyCache.clear()
}
