package com.petalo.core

import com.petalo.core.calendar.CycleCalendar
import com.petalo.core.calendar.DayKind
import com.petalo.core.editing.CycleCommand
import com.petalo.core.model.AppData
import com.petalo.core.model.DayLog
import com.petalo.core.model.Period
import com.petalo.core.model.Settings
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.prediction.Phase
import com.petalo.core.prediction.Regularity
import com.petalo.core.report.DoctorReportBuilder
import com.petalo.core.security.PinHasher
import com.petalo.core.sync.DataCodec
import com.petalo.core.sync.WearProtocol
import com.petalo.core.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CorePredictorTest {
    private val predictor = CyclePredictor()
    private fun d(s: String) = LocalDate.parse(s)

    private fun data(vararg starts: String, ends: Map<String, String> = emptyMap()) = AppData(
        periods = starts.map { Period(it, ends[it]) },
        settings = Settings(onboarded = true),
    )

    @Test fun noPeriodsGivesNull() {
        assertNull(predictor.predict(AppData(), d("2026-12-14")))
    }

    @Test fun singlePeriodUsesDefaults() {
        val p = predictor.predict(data("2026-12-01"), d("2026-12-10"))!!
        assertTrue(p.stats.usingDefaults)
        assertEquals(28, p.avgCycle)
        assertEquals(d("2026-12-29"), p.nextStart)
        assertEquals(10, p.cycleDay)
        assertEquals(19, p.daysUntilNext)
        assertEquals(d("2026-12-26"), p.nextRangeStart)
        assertEquals(d("2027-01-01"), p.nextRangeEnd)
    }

    @Test fun averageOfRegularCycles() {
        val dt = data("2026-08-01", "2026-08-31", "2026-09-30", "2026-10-30", "2026-11-29",
            ends = mapOf("2026-08-01" to "2026-08-05", "2026-08-31" to "2026-09-04", "2026-09-30" to "2026-10-03"))
        val p = predictor.predict(dt, d("2026-12-05"))!!
        assertEquals(30, p.avgCycle)
        assertEquals(Regularity.REGULAR, p.stats.regularity)
        assertEquals(d("2026-12-29"), p.nextStart)
        assertEquals(5, p.avgPeriod) // (5 + 5 + 4) / 3 = 4.67
        assertEquals(1, p.nextRangeEnd.toEpochDay().toInt() - p.nextStart.toEpochDay().toInt())
    }

    @Test fun excludedAndOutliersIgnored() {
        val dt = AppData(periods = listOf(
            Period("2026-06-01"), Period("2026-06-29", excluded = true), Period("2026-08-20"),
            Period("2026-09-17"), Period("2026-10-15"), Period("2026-11-12"),
        ))
        val stats = predictor.stats(dt)
        assertEquals(4, stats.cyclesUsed) // the excluded cycle (52 days) does not count
        assertEquals(28, stats.avgCycle)
    }

    @Test fun irregularCycles() {
        val dt = data("2026-05-01", "2026-05-24", "2026-07-01", "2026-07-25", "2026-09-01")
        val p = predictor.predict(dt, d("2026-09-10"))!!
        assertEquals(Regularity.IRREGULAR, p.stats.regularity)
        assertTrue(p.nextRangeEnd.toEpochDay() - p.nextStart.toEpochDay() >= 5)
    }

    @Test fun phasesAcrossCycle() {
        val dt = data("2026-11-01", "2026-11-29", ends = mapOf("2026-11-01" to "2026-11-05", "2026-11-29" to "2026-12-03"))
        assertEquals(Phase.MENSTRUAL, predictor.predict(dt, d("2026-12-01"))!!.phase)
        assertEquals(Phase.FOLLICULAR, predictor.predict(dt, d("2026-12-05"))!!.phase)
        // next = 2026-12-27, ovulation = 12-13, fertile 12-08..12-14, pms from 12-22
        assertEquals(Phase.FERTILE, predictor.predict(dt, d("2026-12-10"))!!.phase)
        assertEquals(Phase.OVULATION, predictor.predict(dt, d("2026-12-13"))!!.phase)
        assertEquals(Phase.LUTEAL, predictor.predict(dt, d("2026-12-18"))!!.phase)
        assertEquals(Phase.PMS, predictor.predict(dt, d("2026-12-24"))!!.phase)
    }

    @Test fun latePeriod() {
        val p = predictor.predict(data("2026-11-01"), d("2026-12-03"))!!
        assertEquals(4, p.daysLate)
        assertEquals(0, p.daysUntilNext)
        assertEquals(33, p.ringLength)
    }

    @Test fun twelveMonthForecast() {
        val p = predictor.predict(data("2026-12-01"), d("2026-12-02"))!!
        assertTrue(p.upcoming.size >= 12)
    }

    @Test fun startAndEndCommands() {
        var dt = AppData()
        dt = CycleCommand.StartPeriod(d("2026-11-01")).applyTo(dt)
        dt = CycleCommand.StartPeriod(d("2026-11-03")).applyTo(dt) // inside open period: ignored
        assertEquals(1, dt.periods.size)
        dt = CycleCommand.EndPeriod(d("2026-11-05")).applyTo(dt)
        assertEquals("2026-11-05", dt.periods.single().end)
        dt = CycleCommand.StartPeriod(d("2026-11-29")).applyTo(dt)
        assertEquals(2, dt.periods.size)
        dt = CycleCommand.ToggleExcluded("2026-11-01").applyTo(dt)
        assertTrue(dt.periods.first().excluded)
        dt = CycleCommand.RemovePeriod("2026-11-29").applyTo(dt)
        assertEquals(1, dt.periods.size)
    }

    @Test fun startClosesForgottenOpenPeriod() {
        var dt = CycleCommand.StartPeriod(d("2026-10-01")).applyTo(AppData())
        dt = CycleCommand.StartPeriod(d("2026-10-30")).applyTo(dt)
        assertEquals("2026-10-05", dt.sortedPeriods.first().end)
    }

    @Test fun emptyLogIsRemoved() {
        var dt = CycleCommand.SaveLog(DayLog("2026-12-01", pain = 2)).applyTo(AppData())
        assertEquals(1, dt.logs.size)
        dt = CycleCommand.EditLog(d("2026-12-01")) { it.copy(pain = 0) }.applyTo(dt)
        assertEquals(0, dt.logs.size)
    }

    @Test fun calendarKinds() {
        val dt = data("2026-11-01", "2026-11-29", ends = mapOf("2026-11-01" to "2026-11-05", "2026-11-29" to "2026-12-03"))
        val today = d("2026-12-05")
        val p = predictor.predict(dt, today)
        val cal = CycleCalendar(today)
        assertEquals(DayKind.PERIOD, cal.kindOf(d("2026-12-02"), dt, p))
        assertEquals(DayKind.FERTILE, cal.kindOf(d("2026-12-10"), dt, p))
        assertEquals(DayKind.OVULATION, cal.kindOf(d("2026-12-13"), dt, p))
        assertEquals(DayKind.PMS, cal.kindOf(d("2026-12-24"), dt, p))
        assertEquals(DayKind.PERIOD_PREDICTED, cal.kindOf(d("2026-12-28"), dt, p))
        val hidden = dt.copy(settings = dt.settings.copy(showFertility = false))
        assertEquals(DayKind.NONE, cal.kindOf(d("2026-12-13"), hidden, p))
        assertEquals(42, cal.month(YearMonth.of(2026, 12), dt, p).size)
    }

    @Test fun codecRoundTrip() {
        val dt = data("2026-11-01").copy(logs = mapOf("2026-11-02" to DayLog("2026-11-02", symptoms = listOf("colicos"), temperature = 36.6f)))
        assertEquals(dt, DataCodec.decode(DataCodec.encode(dt)))
        assertNull(DataCodec.decodeOrNull("no es json"))
        assertNotNull(DataCodec.decodeOrNull("{\"periods\":[],\"futuro\":1}"))
    }

    @Test fun wearProtocolRoundTrip() {
        val dt = data("2026-11-01")
        val snap = WearProtocol.snapshotOf(dt, d("2026-11-10"))
        assertEquals(snap, WearProtocol.decodeSnapshot(WearProtocol.encodeSnapshot(snap)))
        val action = WearProtocol.WatchAction(WearProtocol.ActionType.PAIN, "2026-11-10", "2")
        val back = WearProtocol.decodeAction(WearProtocol.encodeAction(action))!!
        val applied = back.toCommand().applyTo(dt)
        assertEquals(2, applied.logFor(d("2026-11-10")).pain)
    }

    @Test fun pinHashing() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("1234", salt)
        assertTrue(PinHasher.matches("1234", salt, hash))
        assertFalse(PinHasher.matches("4321", salt, hash))
        assertFalse(PinHasher.isValidPin("12a4"))
    }

    @Test fun reportContainsSummary() {
        val dt = data("2026-10-01", "2026-10-29", ends = mapOf("2026-10-01" to "2026-10-05"))
            .copy(logs = mapOf("2026-10-02" to DayLog("2026-10-02", symptoms = listOf("colicos"), pain = 3, note = "secreto")))
        val text = DoctorReportBuilder(dt, d("2026-12-01")).months(6).build()
        assertTrue(text.contains("Ciclo promedio"))
        assertTrue(text.contains("Cólicos: 1 días"))
        assertFalse(text.contains("secreto"))
    }

    @Test fun spanishRanges() {
        assertEquals("entre el 3 y el 6 de enero", Dates.range(d("2027-01-03"), d("2027-01-06")))
    }
}
