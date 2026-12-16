package com.petalo.core

import com.petalo.core.content.Mascot
import com.petalo.core.content.MascotMood
import com.petalo.core.model.DayLog
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class MascotTest {
    private fun log(mood: String? = null, pain: Int = 0, headache: Int = 0, sleep: Float? = null) =
        DayLog("2026-12-16", mood = mood, pain = pain, headache = headache, sleepHours = sleep)

    @Test
    fun curiousWhenNothingLogged() {
        assertEquals(MascotMood.CURIOUS, Mascot.moodFor(null, inPeriod = false, hour = 10))
    }

    @Test
    fun painComesBeforeMood() {
        assertEquals(MascotMood.PAIN, Mascot.moodFor(log("feliz", pain = 2), false, 10))
        assertEquals(MascotMood.PAIN, Mascot.moodFor(log("triste", headache = 3), true, 10))
    }

    @Test
    fun lowMoodAndPeriod() {
        assertEquals(MascotMood.LOW, Mascot.moodFor(log("triste"), inPeriod = true, hour = 10))
        assertEquals(MascotMood.PERIOD, Mascot.moodFor(log("feliz"), inPeriod = true, hour = 10))
        assertEquals(MascotMood.HAPPY, Mascot.moodFor(log("feliz"), inPeriod = false, hour = 10))
        assertEquals(MascotMood.SLEEPY, Mascot.moodFor(log("feliz", sleep = 5f), false, 10))
    }

    @Test
    fun sleepsAtNight() {
        assertEquals(MascotMood.NIGHT, Mascot.moodFor(log("feliz"), false, 23))
        assertEquals(MascotMood.NIGHT, Mascot.moodFor(null, false, 3))
    }

    @Test
    fun everyMoodHasKindLines() {
        MascotMood.entries.forEach { mood ->
            val lines = Mascot.linesOf(mood)
            assertTrue(lines.isNotEmpty())
            lines.forEach { assertFalse(it.contains("princesa", ignoreCase = true)) }
        }
    }
}
