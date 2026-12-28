package com.nurra.islamic.repository

import com.google.gson.JsonParser
import com.nurra.islamic.api.HadithDto
import com.nurra.islamic.api.HadithTextDto
import com.nurra.islamic.model.Hadith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HadithRepositoryTest {

    @Test
    fun testCleanHadithTextRemovesGuillemetsAndInvisibleControlChars() {
        val rawInput = "عن عَبْدِ اللهِ بْنِ عُمَرَ رضي الله عنهما قَالَ: سَمِعْتُ رَسُولَ اللهِ صلى الله عليه وسلم يَقُولُ: «‌مَنْ ‌جَا\nءَ ‌مِنْكُمُ ‌الْجُمُعَةَ فَلْيَغْتَسِلْ»."
        val cleaned = cleanHadithText(rawInput)

        assertFalse("Should not contain «", cleaned.contains("«"))
        assertFalse("Should not contain »", cleaned.contains("»"))
        assertFalse("Should not contain <<", cleaned.contains("<<"))
        assertFalse("Should not contain >>", cleaned.contains(">>"))
        assertFalse("Should not contain zero-width non-joiner \u200C", cleaned.contains("\u200C"))

        assertTrue("Should preserve fathah/kasrah/dammah/sukun", cleaned.contains("عَبْدِ"))
        assertTrue("Should preserve text content", cleaned.contains("فَلْيَغْتَسِلْ"))
    }

    @Test
    fun testCleanHadithTextHandlesHtmlEntitiesAndDoubleEncoding() {
        val rawInput = "&amp;lt;&amp;lt;Hadis Sahih&amp;gt;&amp;gt; &quot;Teks&quot; &amp;nbsp; <br/> Teks Baru"
        val cleaned = cleanHadithText(rawInput)

        assertFalse("Should not contain <<", cleaned.contains("<<"))
        assertFalse("Should not contain >>", cleaned.contains(">>"))
        assertFalse("Should not contain &amp;", cleaned.contains("&amp;"))
        assertFalse("Should not contain &quot;", cleaned.contains("&quot;"))
        assertTrue("Should contain quotes", cleaned.contains("\"Teks\""))
        assertTrue("Should contain clean text", cleaned.contains("Hadis Sahih"))
    }

    @Test
    fun testHadithSanitizedFlow() {
        val hadith = Hadith(
            id = "1",
            title = "«Judul Hadis»",
            arabicText = "«‌مَنْ ‌جَاءَ»",
            indonesianTranslation = "«Siapa yang datang»",
            source = "HR. Bukhari",
            bookName = "Shahih Bukhari",
            hadithNumber = 1,
            prevId = "0",
            nextId = "2"
        )

        val sanitized = hadith.sanitized()

        assertEquals("Judul Hadis", sanitized.title)
        assertEquals("مَنْ جَاءَ", sanitized.arabicText)
        assertEquals("Siapa yang datang", sanitized.indonesianTranslation)
        assertEquals("0", sanitized.prevId)
        assertEquals("2", sanitized.nextId)
    }

    @Test
    fun testHadithDtoToHadithFieldVariationsAndPrevNextMapping() {
        val dto1 = HadithDto(
            id = "101",
            text = HadithTextDto(ar = "نَصِيحَةٌ", idn = "Nasihat"),
            judul = "Hadis Nasihat",
            sumber = "Bukhari",
            kitab = "Shahih Bukhari",
            nomor = "101",
            prev = "100",
            next = "102"
        )

        val hadith1 = dto1.toHadith()
        assertNotNull(hadith1)
        assertEquals("101", hadith1?.id)
        assertEquals("نَصِيحَةٌ", hadith1?.arabicText)
        assertEquals("Nasihat", hadith1?.indonesianTranslation)
        assertEquals("100", hadith1?.prevId)
        assertEquals("102", hadith1?.nextId)

        val dto2 = HadithDto(
            idHadis = 202,
            arabic = "مَنِ اسْتَطَاعَ",
            terjemah = "Barangsiapa Mampu",
            nama = "Hadis Kemampuan",
            perawi = "Muslim",
            book = "Shahih Muslim",
            number = 202,
            prev = 201,
            next = 203
        )

        val hadith2 = dto2.toHadith()
        assertNotNull(hadith2)
        assertEquals("202", hadith2?.id)
        assertEquals("مَنِ اسْتَطَاعَ", hadith2?.arabicText)
        assertEquals("Barangsiapa Mampu", hadith2?.indonesianTranslation)
        assertEquals("201", hadith2?.prevId)
        assertEquals("203", hadith2?.nextId)
    }

    @Test
    fun testParseHadithDtoFromJsonStructures() {
        val jsonObjectWrapper = JsonParser.parseString(
            """
            {
                "status": true,
                "data": {
                    "hadis": {
                        "id": "50",
                        "arab": "عَنْ أَبِي هُرَيْرَةَ",
                        "terjemah": "Dari Abu Hurairah",
                        "prev": "49",
                        "next": "51"
                    }
                }
            }
            """.trimIndent()
        )
        val dto1 = parseHadithDtoFromJson(jsonObjectWrapper)
        assertNotNull(dto1)
        val h1 = dto1?.toHadith()
        assertEquals("50", h1?.id)
        assertEquals("49", h1?.prevId)
        assertEquals("51", h1?.nextId)

        val jsonArrayWrapper = JsonParser.parseString(
            """
            {
                "status": true,
                "data": {
                    "hadis": [
                        {
                            "id": "99",
                            "arabic": "الْمُسْلِمُ مَنْ سَلِمَ",
                            "idn": "Muslim adalah yang membuat selamat",
                            "prev": "98",
                            "next": "100"
                        }
                    ]
                }
            }
            """.trimIndent()
        )
        val dto2 = parseHadithDtoFromJson(jsonArrayWrapper)
        assertNotNull(dto2)
        val h2 = dto2?.toHadith()
        assertEquals("99", h2?.id)
        assertEquals("98", h2?.prevId)
        assertEquals("100", h2?.nextId)
    }
}
