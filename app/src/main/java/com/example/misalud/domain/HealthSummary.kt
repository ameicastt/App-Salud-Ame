package com.example.misalud.domain

import com.example.misalud.data.HealthRecord
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class HealthSummary(
    val count: Int = 0,
    val avgSystolic: Double? = null,
    val avgDiastolic: Double? = null,
    val avgGlucose: Double? = null,
    val avgOxygen: Double? = null
)

data class DailyGlucosePoint(val date: LocalDate, val average: Double, val count: Int)

data class DailyHealthPoint(
    val date: LocalDate,
    val avgGlucose: Double,
    val avgSystolic: Double,
    val avgDiastolic: Double,
    val avgOxygen: Double,
    val count: Int
)

fun HealthRecord.localDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(recordedAt).atZone(zone).toLocalDate()

fun summarize(records: List<HealthRecord>): HealthSummary {
    if (records.isEmpty()) return HealthSummary()
    // La presión tiene dos componentes: nunca se promedian juntos.
    return HealthSummary(
        count = records.size,
        avgSystolic = records.map { it.systolic }.average(),
        avgDiastolic = records.map { it.diastolic }.average(),
        avgGlucose = records.map { it.glucose }.average(),
        avgOxygen = records.map { it.oxygen }.average()
    )
}

fun recordsForDay(
    records: List<HealthRecord>,
    date: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): List<HealthRecord> = records.filter { it.localDate(zone) == date }

fun recordsForMonth(
    records: List<HealthRecord>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault()
): List<HealthRecord> = records.filter { YearMonth.from(it.localDate(zone)) == month }

fun dailyGlucosePoints(
    records: List<HealthRecord>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault()
): List<DailyGlucosePoint> = recordsForMonth(records, month, zone)
    .groupBy { it.localDate(zone) }
    .toSortedMap()
    .map { (date, readings) -> DailyGlucosePoint(date, readings.map { it.glucose }.average(), readings.size) }

fun dailyHealthPoints(
    records: List<HealthRecord>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault()
): List<DailyHealthPoint> = recordsForMonth(records, month, zone)
    .groupBy { it.localDate(zone) }
    .toSortedMap()
    .map { (date, readings) ->
        DailyHealthPoint(
            date = date,
            avgGlucose = readings.map { it.glucose }.average(),
            avgSystolic = readings.map { it.systolic }.average(),
            avgDiastolic = readings.map { it.diastolic }.average(),
            avgOxygen = readings.map { it.oxygen }.average(),
            count = readings.size
        )
    }
