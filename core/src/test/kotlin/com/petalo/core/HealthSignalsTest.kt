package com.petalo.core

import com.petalo.core.health.HeadacheInsights
import com.petalo.core.health.HealthSignals
import com.petalo.core.health.Pregnancy
import com.petalo.core.health.SignalLevel
import com.petalo.core.model.AppData
import com.petalo.core.model.Checkup
import com.petalo.core.model.DayLog
import com.petalo.core.model.HealthModules
import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import com.petalo.core.report.DoctorReportBuilder
import com.petalo.core.sync.DataCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HealthSignalsTest {
    private val today = LocalDate.parse("2026-12-16")
    private fun d(s: String) = LocalDate.parse(s)
    private fun logs(vararg l: DayLog) = l.associateBy { it.date }
    private fun ids(data: AppData) = HealthSignals().evaluate(data, today).map { it.id }

    private val regular = listOf(Period("2026-09-01", "2026-09-05"), Period("2026-09-29", "2026-10-03"), Period("2026-10-27", "2026-10-31"), Period("2026-11-24", "2026-11-28"))

    @Test fun nothingToSayForRegularCycles() {
        val data = AppData(periods = regular, settings = Settings(onboarded = true))
        assertTrue(ids(data).isEmpty())
    }

    @Test fun longPeriodIsFlagged() {
        val data = AppData(periods = regular + Period("2026-12-01", "2026-12-10"))
        assertTrue("regla_larga" in ids(data))
    }

    @Test fun heavyBleedingNeedsTwoDays() {
        val one = AppData(periods = regular, logs = logs(DayLog("2026-11-25", flow = 4, bleeding = listOf("coagulos"))))
        assertFalse("sangrado_abundante" in ids(one))
        val two = one.copy(logs = one.logs + logs(DayLog("2026-11-26", flow = 4, bleeding = listOf("cada_hora"))))
        assertTrue("sangrado_abundante" in ids(two))
    }

    @Test fun noPeriodDependsOnContraception() {
        val base = AppData(periods = listOf(Period("2026-08-01", "2026-08-05")))
        assertTrue("sin_regla" in ids(base))
        val implant = base.copy(settings = Settings(contraception = "implante"))
        val found = ids(implant)
        assertTrue("sin_regla_metodo" in found)
        assertFalse("sin_regla" in found)
    }

    @Test fun auraWithCombinedPill() {
        val data = AppData(
            periods = regular,
            logs = logs(DayLog("2026-12-10", headache = 3, headacheAura = true)),
            settings = Settings(contraception = "pastilla_combinada"),
        )
        val signal = HealthSignals().evaluate(data, today).first { it.id == "aura_estrogeno" }
        assertEquals(SignalLevel.CONSULT, signal.level)
    }

    @Test fun menstrualMigraineFoundNearPeriodStart() {
        val data = AppData(
            periods = regular,
            logs = logs(DayLog("2026-10-26", headache = 2), DayLog("2026-11-25", headache = 3), DayLog("2026-11-10", headache = 1)),
        )
        val s = HeadacheInsights.summary(data, d("2026-09-01"), today)
        assertEquals(3, s.days)
        assertEquals(2, s.nearPeriodDays)
        assertTrue("migrana_menstrual" in ids(data))
    }

    @Test fun urgentBleedingWithDizziness() {
        val log = DayLog("2026-12-16", flow = 4, bleeding = listOf("cada_hora"), symptoms = listOf("mareo"))
        assertEquals(SignalLevel.URGENT, HealthSignals().urgentFor(log).single().level)
    }

    @Test fun checkupDue() {
        val data = AppData(settings = Settings(checkups = listOf(Checkup("citologia", "Citología", last = "2023-11-01", everyMonths = 36))))
        assertTrue("chequeos" in ids(data))
    }

    @Test fun pregnancyWeeksAndBleeding() {
        val info = Pregnancy.info(d("2026-10-01"), today)
        assertEquals(10, info.weeks)
        assertEquals(d("2027-07-08"), info.dueDate)
        val data = AppData(
            periods = listOf(Period("2026-10-01", "2026-10-05")),
            logs = logs(DayLog("2026-12-15", flow = 1)),
            settings = Settings(modules = listOf(HealthModules.PREGNANCY), pregnancyStart = "2026-10-01"),
        )
        val found = ids(data)
        assertTrue("embarazo_sangrado" in found)
        assertFalse("sin_regla" in found)
    }

    @Test fun reportHasNewSectionsWithoutNotes() {
        val data = AppData(
            periods = regular,
            logs = logs(DayLog("2026-11-25", headache = 2, headacheTriggers = listOf("sueno"), painPlaces = listOf("vientre"), meds = listOf("Ibuprofeno"), note = "secreto")),
            settings = Settings(contraception = "anillo", doctorQuestions = "¿Es normal?"),
        )
        val text = DoctorReportBuilder(data, today).build()
        assertTrue(text.contains("Dolor de cabeza"))
        assertTrue(text.contains("Dormí mal"))
        assertTrue(text.contains("Vientre bajo"))
        assertTrue(text.contains("Ibuprofeno: 1 días") || text.contains("Ibuprofeno: 1"))
        assertTrue(text.contains("Anillo"))
        assertTrue(text.contains("¿Es normal?"))
        assertFalse(text.contains("secreto"))
    }

    @Test fun oldDataMigratesToV3() {
        val old = """{"version":2,"periods":[],"logs":{},"settings":{"onboarded":true}}"""
        val data = DataCodec.decode(old)
        assertEquals(3, data.version)
        assertTrue(data.settings.tracks(HealthModules.HEADACHE))
    }
}
