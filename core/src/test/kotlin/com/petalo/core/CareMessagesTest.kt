package com.petalo.core

import com.petalo.core.content.CareMessages
import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.prediction.Phase
import com.petalo.core.sync.DataCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CareMessagesTest {
    private val today = LocalDate.parse("2026-12-15")

    private fun withMoods(vararg moods: Pair<Long, String>) = AppData(
        logs = moods.associate { (ago, mood) ->
            val d = today.minusDays(ago).toString()
            d to DayLog(d, mood = mood)
        },
    )

    @Test fun streakCountsConsecutiveLowDays() {
        val data = withMoods(0L to "triste", 1L to "ansiosa", 2L to "triste", 4L to "triste")
        assertEquals(3, CareMessages.lowMoodStreak(data, today))
        assertTrue(CareMessages.shouldReachOut(3))
    }

    @Test fun streakStartsYesterdayWhenTodayEmpty() {
        val data = withMoods(1L to "triste", 2L to "triste")
        assertEquals(2, CareMessages.lowMoodStreak(data, today))
        assertFalse(CareMessages.shouldReachOut(2))
    }

    @Test fun happyDayBreaksStreak() {
        val data = withMoods(0L to "feliz", 1L to "triste")
        assertEquals(0, CareMessages.lowMoodStreak(data, today))
        assertTrue(CareMessages.recentlyLow(data, today))
    }

    @Test fun messagesNeverEmpty() {
        for (seed in -3..40) {
            assertTrue(CareMessages.cheer(Phase.PMS, seed).isNotBlank())
            assertTrue(CareMessages.cheer(null, seed).isNotBlank())
            assertTrue(CareMessages.support(seed).isNotBlank())
            Phase.entries.forEach { assertTrue(CareMessages.phaseNudge(it, seed, showFertility = false).isNotBlank()) }
        }
    }

    @Test fun oldDataTurnsOnPeriodReminder() {
        val old = DataCodec.encode(AppData(version = 1).let { it.copy(settings = it.settings.copy(remindPeriod = false)) })
        val migrated = DataCodec.decode(old)
        assertEquals(AppData.CURRENT_VERSION, migrated.version)
        assertTrue(migrated.settings.remindPeriod)
        assertTrue(migrated.settings.cheerDaily)
    }
}
