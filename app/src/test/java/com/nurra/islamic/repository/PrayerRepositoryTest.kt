package com.nurra.islamic.repository

import com.nurra.islamic.model.PrayerTimeItem
import com.nurra.islamic.model.PrayerType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerRepositoryTest {

    @Test
    fun testNoFakeHardcodedPrayerTimesInUnavailableSchedule() = runBlocking {
        val repo = LocalPrayerRepository()
        val scheduleFlow = repo.getDailySchedule("1301", "Asia/Jakarta", "0")
        val schedule = scheduleFlow.first()

        // Ensure unavailable state is returned instead of fake hardcoded 04:44 / 12:10 times
        assertEquals("Tidak Tersedia", schedule.nextPrayerName)
        assertEquals("--:--", schedule.nextPrayerTime)
        assertTrue(schedule.prayerList.isEmpty())
    }

    @Test
    fun testPrayerTimeItemProperties() {
        val item = PrayerTimeItem(
            type = PrayerType.SUBUH,
            name = "Subuh",
            time = "04:35 WIB",
            isNext = true,
            isCompleted = false,
            notificationEnabled = true
        )

        assertEquals(PrayerType.SUBUH, item.type)
        assertEquals("Subuh", item.name)
        assertEquals("04:35 WIB", item.time)
        assertTrue(item.isNext)
        assertFalse(item.isCompleted)
        assertTrue(item.notificationEnabled)
    }
}
