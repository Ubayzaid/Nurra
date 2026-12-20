package com.nurra.islamic.util

data class SurahPageSegment(
    val surahId: Int,
    val startAyah: Int,
    val endAyah: Int
)

data class VerseRef(
    val surahId: Int,
    val verseNumber: Int
) : Comparable<VerseRef> {
    override fun compareTo(other: VerseRef): Int {
        if (this.surahId != other.surahId) {
            return this.surahId.compareTo(other.surahId)
        }
        return this.verseNumber.compareTo(other.verseNumber)
    }
}

object QuranPageMapper {
    const val TOTAL_PAGES = 604
    const val TOTAL_JUZ = 30

    // Complete Page Starting Positions (surahId, verseNumber) for all 604 Madinah Mushaf pages
    private val PAGE_STARTS = arrayOf(
        // Pages 1-50
        VerseRef(1, 1), VerseRef(2, 1), VerseRef(2, 6), VerseRef(2, 17), VerseRef(2, 25),
        VerseRef(2, 38), VerseRef(2, 49), VerseRef(2, 58), VerseRef(2, 62), VerseRef(2, 66),
        VerseRef(2, 70), VerseRef(2, 77), VerseRef(2, 84), VerseRef(2, 89), VerseRef(2, 94),
        VerseRef(2, 102), VerseRef(2, 106), VerseRef(2, 113), VerseRef(2, 120), VerseRef(2, 127),
        VerseRef(2, 135), VerseRef(2, 142), VerseRef(2, 146), VerseRef(2, 154), VerseRef(2, 164),
        VerseRef(2, 170), VerseRef(2, 177), VerseRef(2, 182), VerseRef(2, 187), VerseRef(2, 191),
        VerseRef(2, 197), VerseRef(2, 203), VerseRef(2, 211), VerseRef(2, 216), VerseRef(2, 220),
        VerseRef(2, 225), VerseRef(2, 231), VerseRef(2, 234), VerseRef(2, 238), VerseRef(2, 246),
        VerseRef(2, 249), VerseRef(2, 253), VerseRef(2, 257), VerseRef(2, 260), VerseRef(2, 265),
        VerseRef(2, 270), VerseRef(2, 275), VerseRef(2, 282), VerseRef(2, 283), VerseRef(3, 1),

        // Pages 51-100
        VerseRef(3, 10), VerseRef(3, 16), VerseRef(3, 23), VerseRef(3, 30), VerseRef(3, 38),
        VerseRef(3, 46), VerseRef(3, 53), VerseRef(3, 62), VerseRef(3, 71), VerseRef(3, 78),
        VerseRef(3, 84), VerseRef(3, 92), VerseRef(3, 101), VerseRef(3, 109), VerseRef(3, 116),
        VerseRef(3, 122), VerseRef(3, 133), VerseRef(3, 141), VerseRef(3, 149), VerseRef(3, 154),
        VerseRef(3, 166), VerseRef(3, 174), VerseRef(3, 181), VerseRef(3, 187), VerseRef(3, 195),
        VerseRef(4, 1), VerseRef(4, 7), VerseRef(4, 12), VerseRef(4, 15), VerseRef(4, 20),
        VerseRef(4, 24), VerseRef(4, 27), VerseRef(4, 34), VerseRef(4, 38), VerseRef(4, 45),
        VerseRef(4, 52), VerseRef(4, 60), VerseRef(4, 66), VerseRef(4, 75), VerseRef(4, 80),
        VerseRef(4, 87), VerseRef(4, 92), VerseRef(4, 95), VerseRef(4, 102), VerseRef(4, 106),
        VerseRef(4, 114), VerseRef(4, 122), VerseRef(4, 128), VerseRef(4, 135), VerseRef(4, 141),

        // Pages 101-150
        VerseRef(4, 148), VerseRef(4, 155), VerseRef(4, 163), VerseRef(4, 171), VerseRef(5, 1),
        VerseRef(5, 3), VerseRef(5, 6), VerseRef(5, 10), VerseRef(5, 14), VerseRef(5, 18),
        VerseRef(5, 24), VerseRef(5, 32), VerseRef(5, 37), VerseRef(5, 42), VerseRef(5, 46),
        VerseRef(5, 51), VerseRef(5, 58), VerseRef(5, 65), VerseRef(5, 71), VerseRef(5, 77),
        VerseRef(5, 83), VerseRef(5, 90), VerseRef(5, 96), VerseRef(5, 104), VerseRef(5, 109),
        VerseRef(6, 1), VerseRef(6, 9), VerseRef(6, 19), VerseRef(6, 28), VerseRef(6, 36),
        VerseRef(6, 45), VerseRef(6, 53), VerseRef(6, 60), VerseRef(6, 69), VerseRef(6, 74),
        VerseRef(6, 82), VerseRef(6, 91), VerseRef(6, 95), VerseRef(6, 102), VerseRef(6, 111),
        VerseRef(6, 119), VerseRef(6, 125), VerseRef(6, 132), VerseRef(6, 138), VerseRef(6, 143),
        VerseRef(6, 147), VerseRef(6, 152), VerseRef(6, 158), VerseRef(7, 1), VerseRef(7, 12),

        // Pages 151-200
        VerseRef(7, 23), VerseRef(7, 31), VerseRef(7, 38), VerseRef(7, 44), VerseRef(7, 52),
        VerseRef(7, 58), VerseRef(7, 68), VerseRef(7, 74), VerseRef(7, 82), VerseRef(7, 88),
        VerseRef(7, 96), VerseRef(7, 105), VerseRef(7, 121), VerseRef(7, 131), VerseRef(7, 138),
        VerseRef(7, 144), VerseRef(7, 150), VerseRef(7, 156), VerseRef(7, 160), VerseRef(7, 164),
        VerseRef(7, 171), VerseRef(7, 179), VerseRef(7, 188), VerseRef(7, 196), VerseRef(8, 1),
        VerseRef(8, 9), VerseRef(8, 17), VerseRef(8, 26), VerseRef(8, 34), VerseRef(8, 41),
        VerseRef(8, 46), VerseRef(8, 53), VerseRef(8, 62), VerseRef(8, 70), VerseRef(9, 1),
        VerseRef(9, 7), VerseRef(9, 14), VerseRef(9, 21), VerseRef(9, 27), VerseRef(9, 32),
        VerseRef(9, 37), VerseRef(9, 43), VerseRef(9, 50), VerseRef(9, 55), VerseRef(9, 62),
        VerseRef(9, 69), VerseRef(9, 73), VerseRef(9, 80), VerseRef(9, 87), VerseRef(9, 94),

        // Pages 201-250
        VerseRef(9, 100), VerseRef(9, 107), VerseRef(9, 112), VerseRef(9, 118), VerseRef(9, 123),
        VerseRef(10, 1), VerseRef(10, 7), VerseRef(10, 15), VerseRef(10, 21), VerseRef(10, 26),
        VerseRef(10, 34), VerseRef(10, 43), VerseRef(10, 54), VerseRef(10, 62), VerseRef(10, 71),
        VerseRef(10, 79), VerseRef(10, 89), VerseRef(10, 98), VerseRef(10, 107), VerseRef(11, 6),
        VerseRef(11, 13), VerseRef(11, 20), VerseRef(11, 29), VerseRef(11, 38), VerseRef(11, 46),
        VerseRef(11, 54), VerseRef(11, 63), VerseRef(11, 72), VerseRef(11, 82), VerseRef(11, 89),
        VerseRef(11, 98), VerseRef(11, 109), VerseRef(11, 118), VerseRef(12, 5), VerseRef(12, 15),
        VerseRef(12, 23), VerseRef(12, 31), VerseRef(12, 38), VerseRef(12, 44), VerseRef(12, 53),
        VerseRef(12, 64), VerseRef(12, 70), VerseRef(12, 79), VerseRef(12, 87), VerseRef(12, 96),
        VerseRef(12, 104), VerseRef(13, 6), VerseRef(13, 14), VerseRef(13, 19), VerseRef(13, 29),

        // Pages 251-300
        VerseRef(13, 35), VerseRef(14, 1), VerseRef(14, 6), VerseRef(14, 11), VerseRef(14, 19),
        VerseRef(14, 25), VerseRef(14, 34), VerseRef(14, 43), VerseRef(15, 1), VerseRef(15, 16),
        VerseRef(15, 32), VerseRef(15, 52), VerseRef(15, 71), VerseRef(15, 91), VerseRef(16, 7),
        VerseRef(16, 15), VerseRef(16, 27), VerseRef(16, 35), VerseRef(16, 43), VerseRef(16, 55),
        VerseRef(16, 65), VerseRef(16, 73), VerseRef(16, 80), VerseRef(16, 88), VerseRef(16, 94),
        VerseRef(16, 103), VerseRef(16, 111), VerseRef(16, 119), VerseRef(17, 1), VerseRef(17, 8),
        VerseRef(17, 18), VerseRef(17, 28), VerseRef(17, 39), VerseRef(17, 50), VerseRef(17, 59),
        VerseRef(17, 67), VerseRef(17, 76), VerseRef(17, 87), VerseRef(17, 97), VerseRef(17, 105),
        VerseRef(18, 5), VerseRef(18, 16), VerseRef(18, 21), VerseRef(18, 28), VerseRef(18, 35),
        VerseRef(18, 46), VerseRef(18, 54), VerseRef(18, 62), VerseRef(18, 75), VerseRef(18, 84),

        // Pages 301-350
        VerseRef(18, 98), VerseRef(19, 1), VerseRef(19, 12), VerseRef(19, 26), VerseRef(19, 39),
        VerseRef(19, 52), VerseRef(19, 65), VerseRef(19, 77), VerseRef(19, 96), VerseRef(20, 13),
        VerseRef(20, 38), VerseRef(20, 52), VerseRef(20, 65), VerseRef(20, 77), VerseRef(20, 90),
        VerseRef(20, 105), VerseRef(20, 114), VerseRef(20, 126), VerseRef(21, 1), VerseRef(21, 11),
        VerseRef(21, 25), VerseRef(21, 36), VerseRef(21, 45), VerseRef(21, 57), VerseRef(21, 73),
        VerseRef(21, 82), VerseRef(21, 91), VerseRef(21, 102), VerseRef(22, 1), VerseRef(22, 6),
        VerseRef(22, 16), VerseRef(22, 24), VerseRef(22, 31), VerseRef(22, 39), VerseRef(22, 47),
        VerseRef(22, 56), VerseRef(22, 65), VerseRef(22, 73), VerseRef(23, 1), VerseRef(23, 18),
        VerseRef(23, 28), VerseRef(23, 43), VerseRef(23, 60), VerseRef(23, 75), VerseRef(23, 90),
        VerseRef(23, 105), VerseRef(24, 1), VerseRef(24, 11), VerseRef(24, 21), VerseRef(24, 28),

        // Pages 351-400
        VerseRef(24, 32), VerseRef(24, 37), VerseRef(24, 44), VerseRef(24, 54), VerseRef(24, 59),
        VerseRef(25, 3), VerseRef(25, 12), VerseRef(25, 21), VerseRef(25, 33), VerseRef(25, 44),
        VerseRef(25, 56), VerseRef(25, 68), VerseRef(26, 1), VerseRef(26, 20), VerseRef(26, 40),
        VerseRef(26, 61), VerseRef(26, 84), VerseRef(26, 112), VerseRef(26, 137), VerseRef(26, 160),
        VerseRef(26, 184), VerseRef(26, 207), VerseRef(27, 1), VerseRef(27, 14), VerseRef(27, 23),
        VerseRef(27, 36), VerseRef(27, 45), VerseRef(27, 56), VerseRef(27, 64), VerseRef(27, 77),
        VerseRef(27, 89), VerseRef(28, 6), VerseRef(28, 14), VerseRef(28, 22), VerseRef(28, 29),
        VerseRef(28, 36), VerseRef(28, 44), VerseRef(28, 51), VerseRef(28, 60), VerseRef(28, 71),
        VerseRef(28, 78), VerseRef(28, 85), VerseRef(29, 7), VerseRef(29, 15), VerseRef(29, 24),
        VerseRef(29, 31), VerseRef(29, 39), VerseRef(29, 46), VerseRef(29, 53), VerseRef(29, 64),

        // Pages 401-450
        VerseRef(30, 6), VerseRef(30, 16), VerseRef(30, 25), VerseRef(30, 33), VerseRef(30, 42),
        VerseRef(30, 51), VerseRef(31, 1), VerseRef(31, 12), VerseRef(31, 20), VerseRef(31, 29),
        VerseRef(32, 1), VerseRef(32, 12), VerseRef(32, 21), VerseRef(33, 1), VerseRef(33, 7),
        VerseRef(33, 14), VerseRef(33, 23), VerseRef(33, 31), VerseRef(33, 36), VerseRef(33, 44),
        VerseRef(33, 51), VerseRef(33, 55), VerseRef(33, 63), VerseRef(34, 1), VerseRef(34, 8),
        VerseRef(34, 15), VerseRef(34, 23), VerseRef(34, 32), VerseRef(34, 40), VerseRef(34, 49),
        VerseRef(35, 4), VerseRef(35, 12), VerseRef(35, 19), VerseRef(35, 31), VerseRef(35, 39),
        VerseRef(36, 1), VerseRef(36, 13), VerseRef(36, 28), VerseRef(36, 41), VerseRef(36, 55),
        VerseRef(36, 71), VerseRef(37, 25), VerseRef(37, 52), VerseRef(37, 77), VerseRef(37, 103),
        VerseRef(37, 127), VerseRef(37, 154), VerseRef(38, 1), VerseRef(38, 17), VerseRef(38, 27),

        // Pages 451-500
        VerseRef(38, 43), VerseRef(38, 62), VerseRef(38, 84), VerseRef(39, 6), VerseRef(39, 11),
        VerseRef(39, 22), VerseRef(39, 32), VerseRef(39, 41), VerseRef(39, 48), VerseRef(39, 57),
        VerseRef(39, 68), VerseRef(40, 1), VerseRef(40, 8), VerseRef(40, 17), VerseRef(40, 26),
        VerseRef(40, 34), VerseRef(40, 41), VerseRef(40, 50), VerseRef(40, 59), VerseRef(40, 67),
        VerseRef(40, 78), VerseRef(41, 1), VerseRef(41, 12), VerseRef(41, 21), VerseRef(41, 30),
        VerseRef(41, 39), VerseRef(41, 47), VerseRef(42, 1), VerseRef(42, 11), VerseRef(42, 16),
        VerseRef(42, 23), VerseRef(42, 32), VerseRef(42, 45), VerseRef(42, 52), VerseRef(43, 11),
        VerseRef(43, 23), VerseRef(43, 34), VerseRef(43, 48), VerseRef(43, 61), VerseRef(43, 74),
        VerseRef(44, 1), VerseRef(44, 19), VerseRef(44, 40), VerseRef(45, 1), VerseRef(45, 14),
        VerseRef(45, 23), VerseRef(45, 33), VerseRef(46, 6), VerseRef(46, 15), VerseRef(46, 21),

        // Pages 501-550
        VerseRef(46, 29), VerseRef(47, 1), VerseRef(47, 12), VerseRef(47, 20), VerseRef(47, 30),
        VerseRef(48, 1), VerseRef(48, 10), VerseRef(48, 16), VerseRef(48, 24), VerseRef(49, 1),
        VerseRef(49, 5), VerseRef(49, 12), VerseRef(50, 1), VerseRef(50, 16), VerseRef(50, 36),
        VerseRef(51, 7), VerseRef(51, 31), VerseRef(52, 1), VerseRef(52, 15), VerseRef(52, 32),
        VerseRef(53, 1), VerseRef(53, 27), VerseRef(53, 52), VerseRef(54, 8), VerseRef(54, 28),
        VerseRef(54, 49), VerseRef(55, 17), VerseRef(55, 41), VerseRef(55, 68), VerseRef(56, 17),
        VerseRef(56, 51), VerseRef(56, 77), VerseRef(57, 1), VerseRef(57, 12), VerseRef(57, 19),
        VerseRef(57, 25), VerseRef(58, 1), VerseRef(58, 7), VerseRef(58, 12), VerseRef(58, 18),
        VerseRef(59, 1), VerseRef(59, 10), VerseRef(59, 17), VerseRef(60, 1), VerseRef(60, 6),
        VerseRef(60, 12), VerseRef(61, 1), VerseRef(61, 10), VerseRef(62, 1), VerseRef(62, 9),

        // Pages 551-604
        VerseRef(63, 5), VerseRef(64, 1), VerseRef(64, 10), VerseRef(65, 1), VerseRef(65, 6),
        VerseRef(66, 1), VerseRef(66, 8), VerseRef(67, 1), VerseRef(67, 13), VerseRef(67, 27),
        VerseRef(68, 1), VerseRef(68, 17), VerseRef(68, 43), VerseRef(69, 1), VerseRef(69, 35),
        VerseRef(70, 11), VerseRef(70, 40), VerseRef(71, 11), VerseRef(72, 1), VerseRef(72, 14),
        VerseRef(73, 1), VerseRef(73, 20), VerseRef(74, 18), VerseRef(74, 48), VerseRef(75, 20),
        VerseRef(76, 6), VerseRef(76, 26), VerseRef(77, 20), VerseRef(78, 1), VerseRef(78, 31),
        VerseRef(79, 16), VerseRef(80, 1), VerseRef(81, 1), VerseRef(82, 1), VerseRef(83, 7),
        VerseRef(83, 35), VerseRef(84, 1), VerseRef(85, 1), VerseRef(86, 1), VerseRef(87, 1),
        VerseRef(88, 1), VerseRef(89, 1), VerseRef(89, 24), VerseRef(90, 1), VerseRef(91, 1),
        VerseRef(92, 1), VerseRef(93, 1), VerseRef(95, 1), VerseRef(97, 1), VerseRef(100, 1),
        VerseRef(103, 1), VerseRef(106, 1), VerseRef(109, 1), VerseRef(112, 1)
    )

    fun getStartPageForSurah(surahId: Int): Int {
        val ref = VerseRef(surahId.coerceIn(1, 114), 1)
        var page = 1
        for (i in PAGE_STARTS.indices) {
            if (PAGE_STARTS[i] <= ref) {
                page = i + 1
            } else {
                break
            }
        }
        return page
    }

    fun getEndPageForSurah(surahId: Int): Int {
        return if (surahId < 114) {
            getStartPageForSurah(surahId + 1)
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

    fun getPageForVerse(surahId: Int, verseNumber: Int): Int {
        val ref = VerseRef(surahId.coerceIn(1, 114), verseNumber.coerceAtLeast(1))
        var page = 1
        for (i in PAGE_STARTS.indices) {
            if (PAGE_STARTS[i] <= ref) {
                page = i + 1
            } else {
                break
            }
        }
        return page
    }

    fun getSegmentsForPage(pageNumber: Int): List<SurahPageSegment> {
        val p = pageNumber.coerceIn(1, TOTAL_PAGES)
        val startIndex = p - 1
        val startRef = PAGE_STARTS.getOrNull(startIndex) ?: return emptyList()

        val nextRef = if (p < TOTAL_PAGES && p < PAGE_STARTS.size) {
            PAGE_STARTS[p]
        } else {
            VerseRef(114, 7) // After last verse of An-Nas
        }

        val segments = mutableListOf<SurahPageSegment>()

        var currentSurah = startRef.surahId
        var currentStartAyah = startRef.verseNumber

        while (currentSurah <= nextRef.surahId) {
            if (currentSurah < nextRef.surahId) {
                // Segment spans to end of currentSurah
                val maxVerse = getSurahVerseCount(currentSurah)
                segments.add(SurahPageSegment(currentSurah, currentStartAyah, maxVerse))
                currentSurah++
                currentStartAyah = 1
            } else {
                // Last surah on this page
                val endAyah = nextRef.verseNumber - 1
                if (endAyah >= currentStartAyah) {
                    segments.add(SurahPageSegment(currentSurah, currentStartAyah, endAyah))
                }
                break
            }
        }

        return segments
    }

    fun getSurahVerseCount(surahId: Int): Int {
        return when (surahId) {
            1 -> 7; 2 -> 286; 3 -> 200; 4 -> 176; 5 -> 120; 6 -> 165; 7 -> 206; 8 -> 75; 9 -> 129; 10 -> 109
            11 -> 123; 12 -> 111; 13 -> 43; 14 -> 52; 15 -> 99; 16 -> 128; 17 -> 111; 18 -> 110; 19 -> 98; 20 -> 135
            21 -> 112; 22 -> 78; 23 -> 118; 24 -> 64; 25 -> 77; 26 -> 227; 27 -> 93; 28 -> 88; 29 -> 69; 30 -> 60
            31 -> 34; 32 -> 30; 33 -> 73; 34 -> 54; 35 -> 45; 36 -> 83; 37 -> 182; 38 -> 88; 39 -> 75; 40 -> 85
            41 -> 54; 42 -> 53; 43 -> 89; 44 -> 59; 45 -> 37; 46 -> 35; 47 -> 38; 48 -> 29; 49 -> 18; 50 -> 45
            51 -> 60; 52 -> 49; 53 -> 62; 54 -> 55; 55 -> 78; 56 -> 96; 57 -> 29; 58 -> 22; 59 -> 24; 60 -> 13
            61 -> 14; 62 -> 11; 63 -> 11; 64 -> 18; 65 -> 12; 66 -> 12; 67 -> 30; 68 -> 52; 69 -> 52; 70 -> 44
            71 -> 28; 72 -> 28; 73 -> 20; 74 -> 56; 75 -> 40; 76 -> 31; 77 -> 50; 78 -> 40; 79 -> 46; 80 -> 42
            81 -> 29; 82 -> 19; 83 -> 36; 84 -> 25; 85 -> 22; 86 -> 17; 87 -> 19; 88 -> 26; 89 -> 30; 90 -> 20
            91 -> 15; 92 -> 21; 93 -> 11; 94 -> 8; 95 -> 8; 96 -> 19; 97 -> 5; 98 -> 8; 99 -> 8; 100 -> 11
            101 -> 11; 102 -> 8; 103 -> 3; 104 -> 9; 105 -> 5; 106 -> 4; 107 -> 7; 108 -> 3; 109 -> 6; 110 -> 3
            111 -> 5; 112 -> 4; 113 -> 5; 114 -> 6
            else -> 7
        }
    }
}
