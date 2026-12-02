package com.rusevluka.nightlog.domain

import com.rusevluka.nightlog.data.SleepSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class StatsRange(val label: String, val days: Int?) {
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    ALL("All Time", null)
}

data class TagInsight(
    val tag: SleepTag,
    val count: Int,
    val averageQuality: Double,
    val averageDurationMinutes: Double
)

data class SleepStats(
    val sessionCount: Int = 0,
    val averageDurationMinutes: Double = 0.0,
    val averageQuality: Double = 0.0,
    val averageBedtimeMinuteOfDay: Int? = null,
    val averageWakeMinuteOfDay: Int? = null,
    val goalMetCount: Int = 0,
    val goalMetPercent: Int = 0,
    val qualityDistribution: Map<Int, Int> = mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0),
    val tagInsights: List<TagInsight> = emptyList(),
    val longestSleepMinutes: Long = 0L,
    val shortestSleepMinutes: Long = 0L,
    val chartSessions: List<SleepSessionEntity> = emptyList()
)

object SleepStatsCalculator {

    fun filterByRange(
        sessions: List<SleepSessionEntity>,
        range: StatsRange,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SleepSessionEntity> {
        val days = range.days ?: return sessions
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val cutoffStartMillis = today
            .minusDays((days - 1).toLong())
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        return sessions.filter { it.wakeEndEpochMillis >= cutoffStartMillis }
    }

    fun calculate(
        sessions: List<SleepSessionEntity>,
        goalMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SleepStats {
        if (sessions.isEmpty()) {
            return SleepStats()
        }

        val durations = sessions.map { it.durationMinutes() }
        val avgDuration = durations.average()
        val avgQuality = sessions.map { it.quality.coerceIn(1, 5) }.average()

        val bedtimeMinutes = sessions.map { session ->
            val zdt = Instant.ofEpochMilli(session.sleepStartEpochMillis).atZone(zoneId)
            zdt.hour * 60 + zdt.minute
        }
        val wakeMinutes = sessions.map { session ->
            val zdt = Instant.ofEpochMilli(session.wakeEndEpochMillis).atZone(zoneId)
            zdt.hour * 60 + zdt.minute
        }

        val goalMetCount = durations.count { it >= goalMinutes }
        val goalMetPercent = ((goalMetCount.toDouble() / sessions.size) * 100.0).roundToInt()

        val distribution = (1..5).associateWith { rating ->
            sessions.count { it.quality.coerceIn(1, 5) == rating }
        }

        val tagAccumulator = linkedMapOf<SleepTag, MutableList<SleepSessionEntity>>()
        sessions.forEach { session ->
            session.tags().forEach { tag ->
                tagAccumulator.getOrPut(tag) { mutableListOf() }.add(session)
            }
        }
        val tagInsights = tagAccumulator.map { (tag, taggedSessions) ->
            TagInsight(
                tag = tag,
                count = taggedSessions.size,
                averageQuality = taggedSessions.map { it.quality.coerceIn(1, 5) }.average(),
                averageDurationMinutes = taggedSessions.map { it.durationMinutes() }.average()
            )
        }.sortedWith(compareByDescending<TagInsight> { it.count }.thenByDescending { it.averageQuality })

        val chronological = sessions.sortedBy { it.wakeEndEpochMillis }
        val chartSessions = chronological.takeLast(14)

        return SleepStats(
            sessionCount = sessions.size,
            averageDurationMinutes = avgDuration,
            averageQuality = avgQuality,
            averageBedtimeMinuteOfDay = calculateCircularAverageMinuteOfDay(bedtimeMinutes),
            averageWakeMinuteOfDay = calculateCircularAverageMinuteOfDay(wakeMinutes),
            goalMetCount = goalMetCount,
            goalMetPercent = goalMetPercent,
            qualityDistribution = distribution,
            tagInsights = tagInsights,
            longestSleepMinutes = durations.maxOrNull() ?: 0L,
            shortestSleepMinutes = durations.minOrNull() ?: 0L,
            chartSessions = chartSessions
        )
    }

    fun calculateCircularAverageMinuteOfDay(minutesOfDay: List<Int>): Int? {
        if (minutesOfDay.isEmpty()) return null
        var sinSum = 0.0
        var cosSum = 0.0
        for (minute in minutesOfDay) {
            val normalized = ((minute % 1440) + 1440) % 1440
            val angle = 2.0 * PI * (normalized / 1440.0)
            sinSum += sin(angle)
            cosSum += cos(angle)
        }
        if (hypot(sinSum, cosSum) < 1e-6) {
            return null
        }
        var avgAngle = atan2(sinSum, cosSum)
        if (avgAngle < 0.0) {
            avgAngle += 2.0 * PI
        }
        return ((avgAngle / (2.0 * PI)) * 1440.0).roundToInt() % 1440
    }

    fun calculateLoggingStreakDays(
        sessions: List<SleepSessionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (sessions.isEmpty()) return 0
        val loggedDates: Set<LocalDate> = sessions
            .map { Instant.ofEpochMilli(it.wakeEndEpochMillis).atZone(zoneId).toLocalDate() }
            .toSet()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        var cursor = when {
            loggedDates.contains(today) -> today
            loggedDates.contains(today.minusDays(1)) -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        while (loggedDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun exportToCsv(
        sessions: List<SleepSessionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val builder = StringBuilder()
        builder.appendLine("Date,Went To Sleep,Woke Up,Duration (min),Duration,Quality (1-5),Quality Label,Tags,Notes")
        sessions.sortedByDescending { it.wakeEndEpochMillis }.forEach { session ->
            val date = SleepFormatters.formatIsoDate(session.wakeEndEpochMillis, zoneId)
            val start = SleepFormatters.formatIsoDateTime(session.sleepStartEpochMillis, zoneId)
            val end = SleepFormatters.formatIsoDateTime(session.wakeEndEpochMillis, zoneId)
            val mins = session.durationMinutes()
            val formattedDuration = SleepFormatters.formatDuration(mins)
            val quality = session.quality.coerceIn(1, 5)
            val label = SleepFormatters.qualityLabel(quality)
            val tags = session.tags().joinToString("; ") { it.label }
            val notes = session.notes

            val row = listOf(
                date,
                start,
                end,
                mins.toString(),
                formattedDuration,
                quality.toString(),
                label,
                tags,
                notes
            ).joinToString(",") { escapeCsvField(it) }
            builder.appendLine(row)
        }
        return builder.toString()
    }

    private fun escapeCsvField(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
