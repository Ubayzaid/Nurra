package com.nurra.islamic.util

data class QuranPageStart(
    val pageNumber: Int,
    val surahId: Int,
    val ayahNumber: Int,
    val juzNumber: Int
)

object QuranPageMapper {
    const val TOTAL_PAGES = 604
    const val TOTAL_JUZ = 30

    // Surah start pages in 604 Madinah Mushaf
    private val SURAH_START_PAGES = intArrayOf(
        0, // 1-based index dummy
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208, // 1-10
        221, 235, 249, 255, 262, 267, 282, 293, 305, 312, // 11-20
        322, 332, 342, 350, 359, 367, 377, 385, 396, 404, // 21-30
        411, 415, 418, 428, 434, 440, 446, 453, 458, 467, // 31-40
        477, 483, 489, 496, 499, 502, 507, 511, 515, 518, // 41-50
        520, 523, 526, 528, 531, 534, 537, 542, 545, 549, // 51-60
        551, 553, 554, 556, 558, 560, 562, 564, 566, 568, // 61-70
        570, 572, 574, 575, 577, 578, 580, 582, 583, 585, // 71-80
        586, 587, 587, 589, 590, 591, 591, 592, 593, 594, // 81-90
        595, 595, 596, 596, 597, 597, 598, 598, 599, 599, // 91-100
        600, 600, 601, 601, 601, 602, 602, 602, 603, 603, // 101-110
        603, 604, 604, 604 // 111-114
    )

    fun getStartPageForSurah(surahId: Int): Int {
        val id = surahId.coerceIn(1, 114)
        return SURAH_START_PAGES[id]
    }

    fun getEndPageForSurah(surahId: Int): Int {
        val id = surahId.coerceIn(1, 114)
        return if (id < 114) {
            SURAH_START_PAGES[id + 1]
        } else {
            TOTAL_PAGES
        }
    }

    fun getJuzForPage(page: Int): Int {
        val p = page.coerceIn(1, TOTAL_PAGES)
        return when {
            p in 1..21 -> 1
            p in 22..41 -> 2
            p in 42..61 -> 3
            p in 62..81 -> 4
            p in 82..101 -> 5
            p in 102..121 -> 6
            p in 122..141 -> 7
            p in 142..161 -> 8
            p in 162..181 -> 9
            p in 182..201 -> 10
            p in 202..221 -> 11
            p in 222..241 -> 12
            p in 242..261 -> 13
            p in 262..281 -> 14
            p in 282..301 -> 15
            p in 302..321 -> 16
            p in 322..341 -> 17
            p in 342..361 -> 18
            p in 362..381 -> 19
            p in 382..401 -> 20
            p in 402..421 -> 21
            p in 422..441 -> 22
            p in 442..461 -> 23
            p in 462..481 -> 24
            p in 482..501 -> 25
            p in 502..521 -> 26
            p in 522..541 -> 27
            p in 542..561 -> 28
            p in 562..581 -> 29
            else -> 30
        }
    }

    fun getPageForVerse(surahId: Int, verseNumber: Int, totalVersesInSurah: Int): Int {
        val startPage = getStartPageForSurah(surahId)
        val endPage = getEndPageForSurah(surahId)
        val totalPagesForSurah = (endPage - startPage + 1).coerceAtLeast(1)

        if (totalVersesInSurah <= 0 || totalPagesForSurah == 1) return startPage

        val ratio = (verseNumber - 1).toFloat() / totalVersesInSurah.toFloat()
        val pageOffset = (ratio * totalPagesForSurah).toInt()
        return (startPage + pageOffset).coerceIn(startPage, endPage)
    }

    fun getVerseRangeForSurahPage(
        surahId: Int,
        pageIndex: Int,
        totalSurahPages: Int,
        totalVerses: Int
    ): IntRange {
        if (totalVerses <= 0) return 1..1
        if (totalSurahPages <= 1) return 1..totalVerses

        val idx = pageIndex.coerceIn(0, totalSurahPages - 1)
        val startVerse = (idx * totalVerses / totalSurahPages) + 1
        val endVerse = if (idx == totalSurahPages - 1) totalVerses else ((idx + 1) * totalVerses / totalSurahPages)
        return startVerse..endVerse.coerceAtLeast(startVerse)
    }
}
