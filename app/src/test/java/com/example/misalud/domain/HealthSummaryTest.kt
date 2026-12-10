package com.example.misalud.domain

import com.example.misalud.data.HealthRecord
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthSummaryTest {
    private val zone = ZoneId.of("America/Monterrey")
    private fun record(time: String, glucose: Double = 100.0, systolic: Int = 120, diastolic: Int = 80, oxygen: Int = 98) =
        HealthRecord(recordedAt = Instant.parse(time).toEpochMilli(), systolic = systolic, diastolic = diastolic, glucose = glucose, oxygen = oxygen)

    @Test
    fun emptySummaryHasNoInventedAverages() {
        val summary = summarize(emptyList())
        assertEquals(0, summary.count)
        assertNull(summary.avgGlucose)
        assertNull(summary.avgSystolic)
        assertNull(summary.avgDiastolic)
        assertNull(summary.avgOxygen)
    }

    @Test
    fun pressureComponentsAreAveragedSeparately() {
        val summary = summarize(listOf(
            record("2026-12-02T14:00:00Z", 100.0, 120, 80, 98),
            record("2026-12-02T16:00:00Z", 110.0, 130, 90, 96)
        ))
        assertEquals(2, summary.count)
        assertEquals(125.0, summary.avgSystolic!!, 0.001)
        assertEquals(85.0, summary.avgDiastolic!!, 0.001)
        assertEquals(105.0, summary.avgGlucose!!, 0.001)
        assertEquals(97.0, summary.avgOxygen!!, 0.001)
    }

    @Test
    fun dayAndMonthFollowLocalMidnightInsteadOfUtc() {
        val previous = record("2026-12-01T05:59:59Z") // 30 noviembre, 23:59:59 local
        val first = record("2026-12-01T06:00:00Z") // 1 diciembre, 00:00 local
        val last = record("2027-01-01T05:59:59Z") // 31 diciembre, 23:59:59 local
        val next = record("2027-01-01T06:00:00Z") // 1 enero local
        val records = listOf(previous, first, last, next)
        assertEquals(listOf(first), recordsForDay(records, LocalDate.of(2026, 12, 1), zone))
        assertEquals(listOf(first, last), recordsForMonth(records, YearMonth.of(2026, 12), zone))
    }

    @Test
    fun chartCombinesReadingsWithinDayAndOmitsDaysWithoutRecords() {
        val records = listOf(
            record("2026-12-03T13:00:00Z", 90.0),
            record("2026-12-01T13:00:00Z", 100.0),
            record("2026-12-01T18:00:00Z", 120.0),
            record("2027-01-01T12:00:00Z", 300.0)
        )
        val points = dailyGlucosePoints(records, YearMonth.of(2026, 12), zone)
        assertEquals(2, points.size)
        assertEquals(LocalDate.of(2026, 12, 1), points[0].date)
        assertEquals(110.0, points[0].average, 0.001)
        assertEquals(2, points[0].count)
        assertEquals(LocalDate.of(2026, 12, 3), points[1].date)
    }

    @Test
    fun summaryWeightsEachReadingEquallyRatherThanEachDay() {
        val records = listOf(
            record("2026-12-01T13:00:00Z", 90.0),
            record("2026-12-01T18:00:00Z", 110.0),
            record("2026-12-02T13:00:00Z", 160.0)
        )
        assertEquals(120.0, summarize(records).avgGlucose!!, 0.001)
    }

    @Test
    fun dailyHealthPointsCombinesAllMetricsPerDay() {
        val records = listOf(
            record("2026-12-01T13:00:00Z", glucose = 100.0, systolic = 120, diastolic = 80, oxygen = 98),
            record("2026-12-01T18:00:00Z", glucose = 120.0, systolic = 130, diastolic = 86, oxygen = 96)
        )
        val points = dailyHealthPoints(records, YearMonth.of(2026, 12), zone)
        assertEquals(1, points.size)
        assertEquals(110.0, points[0].avgGlucose, 0.001)
        assertEquals(125.0, points[0].avgSystolic, 0.001)
        assertEquals(83.0, points[0].avgDiastolic, 0.001)
        assertEquals(97.0, points[0].avgOxygen, 0.001)
    }
}
