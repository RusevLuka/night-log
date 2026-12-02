package com.rusevluka.nightlog.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rusevluka.nightlog.domain.SleepTag

@Entity(tableName = "sleep_sessions")
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sleepStartEpochMillis: Long,
    val wakeEndEpochMillis: Long,
    val quality: Int,
    val tagsCsv: String = "",
    val notes: String = ""
) {
    fun durationMinutes(): Long {
        return ((wakeEndEpochMillis - sleepStartEpochMillis) / 60_000L).coerceAtLeast(0L)
    }

    fun tags(): List<SleepTag> = SleepTag.parseCsv(tagsCsv)
}
