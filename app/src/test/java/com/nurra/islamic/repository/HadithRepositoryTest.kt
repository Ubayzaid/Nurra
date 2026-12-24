package com.nurra.islamic.repository

import com.nurra.islamic.model.Hadith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HadithRepositoryTest {

    @Test
    fun testCleanHadithTextRemovesGuillemetsAndInvisibleControlChars() {
        val rawInput = "عن عَبْدِ اللهِ بْنِ عُمَرَ رضي الله عنهما قَالَ: سَمِعْتُ رَسُولَ اللهِ صلى الله عليه وسلم يَقُولُ: «‌مَنْ ‌جَا\nءَ ‌مِنْكُمُ ‌الْجُمُعَةَ فَلْيَغْتَسِلْ»."
        val cleaned = cleanHadithText(rawInput)

        // Ensure guillemets (« and ») and zero-width non-joiners (\u200C) are removed
        assertFalse("Should not contain «", cleaned.contains("«"))
        assertFalse("Should not contain »", cleaned.contains("»"))
        assertFalse("Should not contain <<", cleaned.contains("<<"))
        assertFalse("Should not contain >>", cleaned.contains(">>"))
        assertFalse("Should not contain zero-width non-joiner \u200C", cleaned.contains("\u200C"))

        // Ensure harakat are fully preserved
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
            hadithNumber = 1
        )

        val sanitized = hadith.sanitized()

        assertEquals("Judul Hadis", sanitized.title)
        assertEquals("مَنْ جَاءَ", sanitized.arabicText)
        assertEquals("Siapa yang datang", sanitized.indonesianTranslation)
    }
}
