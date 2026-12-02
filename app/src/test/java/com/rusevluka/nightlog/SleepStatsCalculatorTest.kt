package com.rusevluka.nightlog

import com.rusevluka.nightlog.data.SleepSessionEntity
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.domain.SleepStatsCalculator
import com.rusevluka.nightlog.domain.SleepTag
import com.rusevluka.nightlog.domain.StatsRange
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepStatsCalculatorTest {

    private val utc = ZoneOffset.UTC

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(utc)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun circularAverageAcrossMidnightReturnsMidnight() {
        // 11:30 PM (1410) and 12:30 AM (30) should average to 12:00 AM (0)
        val avg = SleepStatsCalculator.calculateCircularAverageMinuteOfDay(listOf(1410, 30))
        assertEquals(0, avg)
    }

    @Test
    fun circularAverageStandardMorningTimes() {
        // 6:30 AM (390) and 7:30 AM (450) should average to 7:00 AM (420)
        val avg = SleepStatsCalculator.calculateCircularAverageMinuteOfDay(listOf(390, 450))
        assertEquals(420, avg)
    }

    @Test
    fun calculateStatsComputesAveragesGoalAndTagInsights() {
        val sessions = listOf(
            SleepSessionEntity(
                id = 1,
                sleepStartEpochMillis = epochMillis(2026, 12, 1, 23, 0),
                wakeEndEpochMillis = epochMillis(2026, 12, 2, 7, 0), // 480 min
                quality = 5,
                tagsCsv = SleepTag.toCsv(listOf(SleepTag.REFRESHED, SleepTag.EXERCISE))
            ),
            SleepSessionEntity(
                id = 2,
                sleepStartEpochMillis = epochMillis(2026, 12, 2, 0, 0),
                wakeEndEpochMillis = epochMillis(2026, 12, 2, 6, 0), // 360 min
                quality = 3,
                tagsCsv = SleepTag.toCsv(listOf(SleepTag.CAFFEINE, SleepTag.EXERCISE))
            )
        )

        val stats = SleepStatsCalculator.calculate(sessions, goalMinutes = 480, zoneId = utc)

        assertEquals(2, stats.sessionCount)
        assertEquals(420.0, stats.averageDurationMinutes, 0.01)
        assertEquals(4.0, stats.averageQuality, 0.01)
        assertEquals(1, stats.goalMetCount)
        assertEquals(50, stats.goalMetPercent)
        assertEquals(480L, stats.longestSleepMinutes)
        assertEquals(360L, stats.shortestSleepMinutes)

        // Bedtimes 23:00 and 00:00 -> circular avg 23:30 (1410)
        assertEquals(1410, stats.averageBedtimeMinuteOfDay)
        // Wake times 07:00 and 06:00 -> avg 06:30 (390)
        assertEquals(390, stats.averageWakeMinuteOfDay)

        val exerciseInsight = stats.tagInsights.firstOrNull { it.tag == SleepTag.EXERCISE }
        assertNotNull(exerciseInsight)
        assertEquals(2, exerciseInsight!!.count)
        assertEquals(4.0, exerciseInsight.averageQuality, 0.01)
    }

    @Test
    fun loggingStreakCountsConsecutiveDaysFromTodayOrYesterday() {
        val sessions = listOf(
            SleepSessionEntity(
                id = 1,
                sleepStartEpochMillis = epochMillis(2026, 11, 29, 23, 0),
                wakeEndEpochMillis = epochMillis(2026, 11, 30, 7, 0),
                quality = 4
            ),
            SleepSessionEntity(
                id = 2,
                sleepStartEpochMillis = epochMillis(2026, 11, 30, 23, 0),
                wakeEndEpochMillis = epochMillis(2026, 12, 1, 7, 0),
                quality = 4
            ),
            SleepSessionEntity(
                id = 3,
                sleepStartEpochMillis = epochMillis(2026, 12, 1, 23, 0),
                wakeEndEpochMillis = epochMillis(2026, 12, 2, 7, 0),
                quality = 5
            )
        )

        val onDec2 = epochMillis(2026, 12, 2, 14, 0)
        assertEquals(3, SleepStatsCalculator.calculateLoggingStreakDays(sessions, onDec2, utc))

        // Still active on Dec 3 before waking up
        val onDec3 = epochMillis(2026, 12, 3, 10, 0)
        assertEquals(3, SleepStatsCalculator.calculateLoggingStreakDays(sessions, onDec3, utc))

        // Broken by Dec 4
        val onDec4 = epochMillis(2026, 12, 4, 10, 0)
        assertEquals(0, SleepStatsCalculator.calculateLoggingStreakDays(sessions, onDec4, utc))
    }

    @Test
    fun filterByRangeExcludesOlderSessions() {
        val recent = SleepSessionEntity(
            id = 1,
            sleepStartEpochMillis = epochMillis(2026, 12, 1, 23, 0),
            wakeEndEpochMillis = epochMillis(2026, 12, 2, 7, 0),
            quality = 4
        )
        val old = SleepSessionEntity(
            id = 2,
            sleepStartEpochMillis = epochMillis(2026, 11, 1, 23, 0),
            wakeEndEpochMillis = epochMillis(2026, 11, 2, 7, 0),
            quality = 3
        )
        val now = epochMillis(2026, 12, 2, 12, 0)

        val week = SleepStatsCalculator.filterByRange(listOf(recent, old), StatsRange.WEEK, now, utc)
        assertEquals(1, week.size)
        assertEquals(1L, week.first().id)

        val all = SleepStatsCalculator.filterByRange(listOf(recent, old), StatsRange.ALL, now, utc)
        assertEquals(2, all.size)
    }

    @Test
    fun exportToCsvEscapesCommasAndQuotes() {
        val session = SleepSessionEntity(
            id = 1,
            sleepStartEpochMillis = epochMillis(2026, 12, 1, 23, 15),
            wakeEndEpochMillis = epochMillis(2026, 12, 2, 7, 0),
            quality = 4,
            tagsCsv = SleepTag.toCsv(listOf(SleepTag.REFRESHED, SleepTag.DEEP_SLEEP)),
            notes = "Woke up early, felt \"pretty good\""
        )

        val csv = SleepStatsCalculator.exportToCsv(listOf(session), utc)
        assertTrue(csv.contains("Date,Went To Sleep,Woke Up"))
        assertTrue(csv.contains("\"Woke up early, felt \"\"pretty good\"\"\""))
        assertTrue(csv.contains("7h 45m"))
    }

    @Test
    fun durationFormattingCoversEdgeCases() {
        assertEquals("0m", SleepFormatters.formatDuration(0))
        assertEquals("45m", SleepFormatters.formatDuration(45))
        assertEquals("8h 00m", SleepFormatters.formatDuration(480))
        assertEquals("7h 05m", SleepFormatters.formatDuration(425))
    }
}
