package com.nurra.islamic.util

import org.junit.Assert.*
import org.junit.Test

class QuranPageMapperTest {

    @Test
    fun testAllPagesCanGetSegmentsWithoutCrashing() {
        for (page in 1..QuranPageMapper.TOTAL_PAGES) {
            val segments = QuranPageMapper.getSegmentsForPage(page)
            assertTrue("Page $page should have segments", segments.isNotEmpty())
        }
    }

    @Test
    fun testOutOfBoundsPageNumbersDoNotCrash() {
        val pageZero = QuranPageMapper.getSegmentsForPage(0)
        assertTrue(pageZero.isNotEmpty())

        val pageNegative = QuranPageMapper.getSegmentsForPage(-10)
        assertTrue(pageNegative.isNotEmpty())

        val pageOver = QuranPageMapper.getSegmentsForPage(999)
        assertTrue(pageOver.isNotEmpty())
    }

    @Test
    fun testPage604Segments() {
        val segments = QuranPageMapper.getSegmentsForPage(604)
        assertEquals(3, segments.size)

        // Surah 112: 1..4
        assertEquals(112, segments[0].surahId)
        assertEquals(1, segments[0].startAyah)
        assertEquals(4, segments[0].endAyah)

        // Surah 113: 1..5
        assertEquals(113, segments[1].surahId)
        assertEquals(1, segments[1].startAyah)
        assertEquals(5, segments[1].endAyah)

        // Surah 114: 1..6
        assertEquals(114, segments[2].surahId)
        assertEquals(1, segments[2].startAyah)
        assertEquals(6, segments[2].endAyah)
    }

    @Test
    fun testPage1Segments() {
        val segments = QuranPageMapper.getSegmentsForPage(1)
        assertEquals(1, segments.size)
        assertEquals(1, segments[0].surahId)
        assertEquals(1, segments[0].startAyah)
        assertEquals(7, segments[0].endAyah)
    }

    @Test
    fun testSurahPageMappings() {
        assertEquals(1, QuranPageMapper.getStartPageForSurah(1))
        assertEquals(2, QuranPageMapper.getStartPageForSurah(2))
        assertEquals(604, QuranPageMapper.getStartPageForSurah(112))
        assertEquals(604, QuranPageMapper.getStartPageForSurah(114))
    }
}
