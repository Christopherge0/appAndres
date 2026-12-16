package com.petalo.core

import com.petalo.core.health.Wellness
import com.petalo.core.health.WellnessKind
import com.petalo.core.model.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import kotlin.random.Random

class WellnessTest {
    private val settings = Settings()

    @Test fun spontaneousRunsStayInsideHerHours() {
        val random = Random(7)
        var now = LocalDateTime.parse("2026-12-16T06:00")
        repeat(200) {
            val next = Wellness.nextRun(settings, now, random)!!
            assertTrue(next.isAfter(now))
            assertTrue(next.hour in settings.wellnessStart..settings.wellnessEnd)
            now = next
        }
    }

    @Test fun fixedModeUsesItsSlots() {
        val fixed = settings.copy(wellnessRandom = false, wellnessStart = 9, wellnessEnd = 17, wellnessEveryHours = 4)
        assertEquals(listOf(9, 13, 17), Wellness.slots(fixed))
        assertEquals(LocalDateTime.parse("2026-12-16T13:00"), Wellness.nextRun(fixed, LocalDateTime.parse("2026-12-16T10:00")))
        assertEquals(LocalDateTime.parse("2026-12-17T09:00"), Wellness.nextRun(fixed, LocalDateTime.parse("2026-12-16T18:00")))
    }

    @Test fun nothingWhenAllOff() {
        val off = settings.copy(wellness = emptyList())
        assertNull(Wellness.nextRun(off, LocalDateTime.parse("2026-12-16T10:00")))
        assertNull(Wellness.tipFor(off, 10))
    }

    @Test fun tipsVaryAndCiteSources() {
        val random = Random(3)
        var last: WellnessKind? = null
        var lastText: String? = null
        repeat(50) {
            val tip = Wellness.tipFor(settings, 10, random, last, lastText)!!
            assertNotEquals(last, tip.kind)
            assertNotEquals(lastText, tip.text)
            assertTrue(tip.refs.isNotEmpty())
            last = tip.kind
            lastText = tip.text
        }
        assertEquals(WellnessKind.FOOD, Wellness.tipFor(settings, 12, random)!!.kind)
    }
}
