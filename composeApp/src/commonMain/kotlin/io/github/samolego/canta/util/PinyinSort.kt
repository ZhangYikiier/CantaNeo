package io.github.samolego.canta.util

import androidx.compose.runtime.Immutable

/** Ordered section labels shown on the right-edge alphabet fast-scroll rail. */
val ALPHABET_INDEX_SECTIONS: List<Char> = listOf('0') + ('A'..'Z').toList() + listOf('#')

/** Precomputed compact pinyin and initials strings for fast zero-allocation search matching. */
@Immutable
data class PinyinSearchIndex(
    val compact: String,
    val initials: String,
) {
    /** Returns true when [queryLower] (whitespace-insensitive) matches full pinyin or initials. */
    fun matches(queryLower: String): Boolean {
        if (queryLower.isEmpty()) return true
        val stripped = if (queryLower.any { it.isWhitespace() }) {
            buildString(queryLower.length) {
                for (ch in queryLower) {
                    if (!ch.isWhitespace()) append(ch)
                }
            }
        } else {
            queryLower
        }
        if (stripped.isEmpty()) return true
        return compact.contains(stripped) || initials.contains(stripped)
    }
}

/**
 * Comparable sort key grouping digits under `'0'`, Latin letters and Chinese
 * Pinyin interleaved under `'A'..'Z'`, and all other scripts/symbols under `'#'`.
 */
data class AppSortKey(
    val section: Char,
    val sectionRank: Int,
    val sortKey: String,
) : Comparable<AppSortKey> {
    override fun compareTo(other: AppSortKey): Int {
        val rankCmp = sectionRank.compareTo(other.sectionRank)
        if (rankCmp != 0) return rankCmp
        return sortKey.compareTo(other.sortKey)
    }
}

/** Derives compact pinyin and token initials from this [AppSortKey]. */
fun AppSortKey.toSearchIndex(): PinyinSearchIndex {
    val compactBuilder = StringBuilder(sortKey.length)
    val initialsBuilder = StringBuilder()
    var inToken = false
    for (ch in sortKey) {
        if (ch.isLetterOrDigit()) {
            compactBuilder.append(ch)
            if (!inToken) {
                initialsBuilder.append(ch)
                inToken = true
            }
        } else {
            inToken = false
        }
    }
    return PinyinSearchIndex(
        compact = compactBuilder.toString(),
        initials = initialsBuilder.toString(),
    )
}

private val WHITESPACE_REGEX = Regex("\\s+")

/** Builds a normalized [AppSortKey] from a raw label and its Latin/Pinyin transliteration. */
internal fun sortKeyFromTransliterated(raw: String, transliterated: String): AppSortKey {
    val base = transliterated.trim().ifEmpty { raw.trim() }
    val cleaned = base.replace(WHITESPACE_REGEX, " ").lowercase()
    val first = cleaned.firstOrNull()
    return when {
        first == null -> AppSortKey(section = '#', sectionRank = 27, sortKey = "")
        first in '0'..'9' -> AppSortKey(section = '0', sectionRank = 0, sortKey = cleaned)
        first in 'a'..'z' -> AppSortKey(
            section = first.uppercaseChar(),
            sectionRank = 1 + (first - 'a'),
            sortKey = cleaned,
        )
        else -> AppSortKey(section = '#', sectionRank = 27, sortKey = cleaned)
    }
}

/** Converts [text] into a Pinyin + English alphabetical [AppSortKey]. */
expect fun buildPinyinSortKey(text: String): AppSortKey

/** Builds a [PinyinSearchIndex] for full pinyin and initials matching. */
fun buildPinyinSearchIndex(text: String): PinyinSearchIndex = buildPinyinSortKey(text).toSearchIndex()
