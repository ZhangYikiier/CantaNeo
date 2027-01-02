package io.github.samolego.canta.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PinyinSortTest {

    @Test
    fun assignsExpectedAlphabetSections() {
        assertEquals('0', buildPinyinSortKey("3 Button Navigation Bar").section)
        assertEquals('A', buildPinyinSortKey("AI 写作").section)
        assertEquals('A', buildPinyinSortKey("爱爱爱").section)
        assertEquals('B', buildPinyinSortKey("帮助与反馈").section)
        assertEquals('C', buildPinyinSortKey("常规检测").section)
        assertEquals('G', buildPinyinSortKey("广告隐私权").section)
        assertEquals('Y', buildPinyinSortKey("应用安装器").section)
        assertEquals('#', buildPinyinSortKey("すずめ").section)
        assertEquals('#', buildPinyinSortKey("Катюша").section)
    }

    @Test
    fun sortsDigitsThenInterleavedPinyinAndEnglishThenOthers() {
        val items = listOf(
            "应用安装器",
            "すずめ",
            "AI 写作",
            "广告隐私权",
            "3 Button Navigation Bar",
            "常规检测",
            "爱爱爱",
            "Катюша",
            "帮助与反馈",
        )
        val sorted = items.sortedWith(compareBy({ buildPinyinSortKey(it) }, { it.lowercase() }))

        assertEquals("3 Button Navigation Bar", sorted.first())
        assertEquals(listOf("すずめ", "Катюша").sortedBy { it.lowercase() }, sorted.takeLast(2).sortedBy { it.lowercase() })

        val aIdx = sorted.indexOf("爱爱爱")
        val aiIdx = sorted.indexOf("AI 写作")
        val bIdx = sorted.indexOf("帮助与反馈")
        val cIdx = sorted.indexOf("常规检测")
        val gIdx = sorted.indexOf("广告隐私权")
        val yIdx = sorted.indexOf("应用安装器")
        assertTrue(aIdx in 1..2 && aiIdx in 1..2, "A items should follow digits: $sorted")
        assertTrue(maxOf(aIdx, aiIdx) < bIdx && bIdx < cIdx && cIdx < gIdx && gIdx < yIdx, "Expected A < B < C < G < Y: $sorted")
    }

    @Test
    fun matchesFullPinyinAndInitials() {
        val spacedIndex = sortKeyFromTransliterated("外观与交互", "wai guan yu jiao hu").toSearchIndex()
        assertEquals("waiguanyujiaohu", spacedIndex.compact)
        assertEquals("wgyjh", spacedIndex.initials)
        assertTrue(spacedIndex.matches("waiguan"))
        assertTrue(spacedIndex.matches("wai guan"))
        assertTrue(spacedIndex.matches("wgyjh"))
        assertTrue(spacedIndex.matches("wg"))
        assertFalse(spacedIndex.matches("zhendong"))

        val compactIndex = buildPinyinSearchIndex("安全支付")
        assertTrue(compactIndex.matches("aqzf"))
        assertTrue(compactIndex.matches("aq"))
        assertFalse(compactIndex.matches("xyz"))
    }
}
