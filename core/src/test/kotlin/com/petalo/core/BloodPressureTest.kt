package com.petalo.core

import com.petalo.core.health.BloodPressure
import com.petalo.core.health.BpCategory
import com.petalo.core.health.HealthSignals
import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.model.HealthModules
import com.petalo.core.model.Settings
import com.petalo.core.report.DoctorReportBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BloodPressureTest {
    private val today = LocalDate.parse("2026-12-18")
    private fun bp(back: Long, sys: Int, dia: Int, symptoms: List<String> = emptyList()): Pair<String, DayLog> {
        val d = today.minusDays(back).toString()
        return d to DayLog(d, bpSystolic = sys, bpDiastolic = dia, symptoms = symptoms)
    }
    private fun ids(data: AppData) = HealthSignals().evaluate(data, today).map { it.id }

    @Test fun categoriesFollowTheGuides() {
        assertEquals(BpCategory.NORMAL, BloodPressure.category(115, 75))
        assertEquals(BpCategory.ELEVATED, BloodPressure.category(125, 78))
        assertEquals(BpCategory.HIGH_1, BloodPressure.category(118, 84))
        assertEquals(BpCategory.HIGH_2, BloodPressure.category(142, 85))
        assertEquals(BpCategory.SEVERE, BloodPressure.category(185, 100))
        assertEquals(BpCategory.LOW, BloodPressure.category(88, 58))
    }

    @Test fun validationNeedsBothNumbersInOrder() {
        assertTrue(BloodPressure.isValid(120, 80))
        assertFalse(BloodPressure.isValid(80, 120))
        assertFalse(BloodPressure.isValid(120, null))
        assertFalse(BloodPressure.isValid(20, 10))
    }

    @Test fun chartWorksFromTheFirstReading() {
        val data = AppData(logs = mapOf(bp(0, 112, 72)))
        assertEquals(1, BloodPressure.points(data, today.minusMonths(6), today).size)
        assertNotNull(BloodPressure.summary(data, today.minusMonths(6), today))
    }

    @Test fun severeReadingIsUrgent() {
        val log = DayLog(today.toString(), bpSystolic = 190, bpDiastolic = 110)
        assertTrue(HealthSignals().urgentFor(log).any { it.id == "urgente_presion" })
    }

    @Test fun repeatedHighReadingsSuggestADoctor() {
        val two = AppData(logs = mapOf(bp(0, 135, 82), bp(3, 132, 79)))
        assertFalse("presion_alta" in ids(two))
        val three = two.copy(logs = two.logs + bp(6, 128, 85))
        assertTrue("presion_alta" in ids(three))
    }

    @Test fun highPressureInPregnancyIsUrgent() {
        val settings = Settings(modules = HealthModules.DEFAULTS + HealthModules.PREGNANCY, pregnancyStart = today.minusWeeks(25).toString())
        val data = AppData(logs = mapOf(bp(1, 142, 92)), settings = settings)
        assertTrue("presion_embarazo" in ids(data))
        assertFalse("presion_embarazo" in ids(data.copy(settings = Settings())))
    }

    @Test fun lowPressureWithDizzinessRepeats() {
        val data = AppData(logs = mapOf(bp(0, 85, 55, listOf("mareo")), bp(4, 88, 58, listOf("mareo"))))
        assertTrue("presion_baja" in ids(data))
    }

    @Test fun doctorReportIncludesPressure() {
        val data = AppData(logs = mapOf(bp(0, 118, 76), bp(1, 122, 78)))
        val report = DoctorReportBuilder(data, today).build()
        assertTrue(report.contains("Presión arterial anotada"))
        assertTrue(report.contains("Promedio: 120/77 mmHg"))
    }
}
