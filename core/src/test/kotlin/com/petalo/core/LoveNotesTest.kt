package com.petalo.core

import com.petalo.core.content.LoveNotes
import com.petalo.core.content.NoteMoment
import com.petalo.core.health.HealthLibrary
import com.petalo.core.health.References
import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.model.Period
import com.petalo.core.report.RecentDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LoveNotesTest {
    private val today = LocalDate.parse("2026-12-16")

    private val sample = """
        # comentario
        de: Christopher

        [regla]
        Mensaje de regla
        [dolor]
        Dolor uno
        Dolor dos
        [desconocido]
        No debe aparecer
        [cualquier_dia]
        Cualquiera
    """.trimIndent()

    @Test fun parsesSectionsSignatureAndComments() {
        val book = LoveNotes.parse(sample)
        assertEquals("Christopher", book.from)
        assertEquals(listOf("Mensaje de regla"), book.notes[NoteMoment.PERIOD])
        assertEquals(2, book.notes[NoteMoment.PAIN]?.size)
        assertTrue(book.notes.values.flatten().none { it.contains("comentario") || it.contains("No debe") })
    }

    @Test fun fallsBackToAnyDay() {
        val book = LoveNotes.parse(sample)
        assertEquals("Cualquiera", book.pick(NoteMoment.GOOD, 7))
        assertNotNull(book.pick(NoteMoment.PAIN, -3))
        assertNull(LoveNotes.parse("").pick(NoteMoment.ANY, 1))
    }

    @Test fun momentFollowsTodaysLog() {
        fun moment(log: DayLog, periods: List<Period> = emptyList()) =
            LoveNotes.momentFor(AppData(periods = periods, logs = mapOf(log.date to log)), today)
        assertEquals(NoteMoment.PAIN, moment(DayLog(today.toString(), mood = "triste", pain = 3)))
        assertEquals(NoteMoment.LOW, moment(DayLog(today.toString(), mood = "triste", pain = 2)))
        assertEquals(NoteMoment.PAIN, moment(DayLog(today.toString(), headache = 2)))
        assertEquals(NoteMoment.PERIOD, moment(DayLog(today.toString()), listOf(Period("2026-12-15"))))
        assertEquals(NoteMoment.GOOD, moment(DayLog(today.toString(), mood = "feliz")))
        assertEquals(NoteMoment.ANY, moment(DayLog(today.toString())))
    }

    @Test fun medicalTextsCiteTheirSources() {
        HealthLibrary.articles.filter { it.id != "consulta" }.forEach { assertTrue(it.id, it.refs.isNotEmpty()) }
        assertTrue(HealthLibrary.urgentRefs.isNotEmpty())
        References.all.forEach { assertTrue(it.short.isNotBlank() && it.full.contains(it.year.toString())) }
        assertEquals(References.all.size, References.all.map { it.id }.toSet().size)
    }

    @Test fun watchCanLogHeadache() {
        val action = com.petalo.core.sync.WearProtocol.WatchAction(com.petalo.core.sync.WearProtocol.ActionType.HEADACHE, "2026-12-16", "2")
        val data = action.toCommand().applyTo(AppData())
        assertEquals(2, data.logFor(today).headache)
    }

    @Test fun historyListsEarlierNotesWithoutRepeatsOrToday() {
        val book = LoveNotes.parse(sample)
        val data = AppData()
        val since = today.minusDays(10)
        val history = LoveNotes.history(book, data, today, since)
        val todayNote = LoveNotes.noteFor(book, data, today)
        assertTrue(history.none { it.text == todayNote })
        assertEquals(history.size, history.map { it.text }.distinct().size)
        assertTrue(history.all { !it.date.isBefore(since) && it.date.isBefore(today) })
        assertTrue(LoveNotes.history(book, data, today, today).isEmpty())
    }

    @Test fun recentDaysChartWorksFromTheFirstDay() {
        val data = AppData(logs = mapOf(today.toString() to DayLog(today.toString(), flow = 2, pain = 1, headache = 2)))
        val days = RecentDays.last(data, today)
        assertEquals(14, days.size)
        assertEquals(today, days.last().date)
        assertTrue(days.last().logged)
        assertEquals(2, days.last().headache)
        assertEquals(1, days.count { it.logged })
        assertEquals(1, RecentDays.daysTracked(data, today))
        assertEquals(0, RecentDays.daysTracked(AppData(), today))
    }
}
