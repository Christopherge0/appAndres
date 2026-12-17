package com.petalo.core

import com.petalo.core.health.AutoimmuneInsights
import com.petalo.core.health.HealthLibrary
import com.petalo.core.health.HealthSignals
import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.model.DayLog
import com.petalo.core.model.HealthModules
import com.petalo.core.report.DoctorReportBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AutoimmuneTest {
    private val today = LocalDate.parse("2026-12-17")

    @Test fun autoimmuneSymptomsShowWithoutTurningOnAnyPart() {
        val shown = Catalog.symptomsFor(HealthModules.DEFAULTS).map { it.id }
        listOf("fatiga_ai", "articulaciones", "rigidez_manana", "erupcion_sol", "raynaud", "dolor_pecho").forEach {
            assertTrue(it, it in shown)
        }
    }

    @Test fun noSymptomIsListedTwice() {
        val ids = Catalog.symptoms.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val shown = Catalog.symptomsFor(HealthModules.all.map { it.id }).map { it.id }
        assertEquals(shown.size, shown.toSet().size)
    }

    @Test fun gridAppearsFromTheFirstLog() {
        val data = AppData(logs = mapOf(today.toString() to DayLog(today.toString(), symptoms = listOf("ojos_secos"))))
        val grid = AutoimmuneInsights.grid(data, today)
        assertEquals(1, grid.size)
        assertEquals("ojos_secos", grid[0].option.id)
        assertEquals(14, grid[0].marks.size)
        assertTrue(grid[0].marks.last())
    }

    @Test fun periodSymptomsAreNotCountedAsAutoimmune() {
        val data = AppData(logs = mapOf(today.toString() to DayLog(today.toString(), symptoms = listOf("colicos"))))
        assertTrue(AutoimmuneInsights.grid(data, today).isEmpty())
    }

    @Test fun repeatedKeySymptomsSuggestADoctor() {
        val five = (0L until 5).associate { back ->
            val d = today.minusDays(back).toString()
            d to DayLog(d, symptoms = listOf("rigidez_manana"))
        }
        assertFalse("autoinmune" in HealthSignals().evaluate(AppData(logs = five), today).map { it.id })
        val sixth = today.minusDays(5).toString()
        val six = five + (sixth to DayLog(sixth, symptoms = listOf("fatiga_ai")))
        assertTrue("autoinmune" in HealthSignals().evaluate(AppData(logs = six), today).map { it.id })
    }

    @Test fun chestPainIsUrgent() {
        val log = DayLog(today.toString(), symptoms = listOf("dolor_pecho"))
        assertTrue(HealthSignals().urgentFor(log).any { it.id == "urgente_pecho" })
    }

    @Test fun doctorReportListsAutoimmuneSymptoms() {
        val data = AppData(logs = mapOf(today.toString() to DayLog(today.toString(), symptoms = listOf("raynaud"))))
        val report = DoctorReportBuilder(data, today).build()
        assertTrue(report.contains("Síntomas autoinmunes que anotó"))
        assertTrue(report.contains("Dedos blancos o morados con el frío: 1 día"))
    }

    @Test fun articleHasSources() {
        val article = HealthLibrary.articles.first { it.id == "autoinmune" }
        assertTrue(article.refs.size >= 3)
    }
}
