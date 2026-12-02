package com.rusevluka.nightlog.data

import com.rusevluka.nightlog.domain.SleepTag
import kotlinx.coroutines.flow.Flow

class SleepRepository(
    private val sleepDao: SleepDao,
    private val preferences: SleepPreferences
) {
    fun observeSessions(): Flow<List<SleepSessionEntity>> = sleepDao.observeAllSessions()

    fun observeActiveSleepStart(): Flow<Long?> = preferences.activeSleepStartMillis

    fun observeSleepGoalMinutes(): Flow<Int> = preferences.sleepGoalMinutes

    suspend fun startSleep(epochMillis: Long = System.currentTimeMillis()) {
        preferences.startActiveSleep(epochMillis)
    }

    suspend fun cancelActiveSleep() {
        preferences.clearActiveSleep()
    }

    suspend fun saveSession(
        id: Long = 0L,
        sleepStartEpochMillis: Long,
        wakeEndEpochMillis: Long,
        quality: Int,
        tags: Collection<SleepTag>,
        notes: String,
        clearActiveTimer: Boolean = false
    ) {
        val entity = SleepSessionEntity(
            id = id,
            sleepStartEpochMillis = sleepStartEpochMillis,
            wakeEndEpochMillis = wakeEndEpochMillis,
            quality = quality.coerceIn(1, 5),
            tagsCsv = SleepTag.toCsv(tags),
            notes = notes.trim()
        )
        sleepDao.upsert(entity)
        if (clearActiveTimer) {
            preferences.clearActiveSleep()
        }
    }

    suspend fun deleteSession(id: Long) {
        sleepDao.deleteById(id)
    }

    suspend fun updateSleepGoal(minutes: Int) {
        preferences.setSleepGoalMinutes(minutes)
    }
}
