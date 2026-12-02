package com.rusevluka.nightlog.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nightLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nightlog_preferences"
)

class SleepPreferences(private val context: Context) {

    val activeSleepStartMillis: Flow<Long?> = context.nightLogDataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_SLEEP_START]
    }

    val sleepGoalMinutes: Flow<Int> = context.nightLogDataStore.data.map { prefs ->
        prefs[KEY_SLEEP_GOAL_MINUTES] ?: DEFAULT_SLEEP_GOAL_MINUTES
    }

    suspend fun startActiveSleep(epochMillis: Long) {
        context.nightLogDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_SLEEP_START] = epochMillis
        }
    }

    suspend fun clearActiveSleep() {
        context.nightLogDataStore.edit { prefs ->
            prefs.remove(KEY_ACTIVE_SLEEP_START)
        }
    }

    suspend fun setSleepGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(MIN_SLEEP_GOAL_MINUTES, MAX_SLEEP_GOAL_MINUTES)
        context.nightLogDataStore.edit { prefs ->
            prefs[KEY_SLEEP_GOAL_MINUTES] = clamped
        }
    }

    companion object {
        private val KEY_ACTIVE_SLEEP_START = longPreferencesKey("active_sleep_start_millis")
        private val KEY_SLEEP_GOAL_MINUTES = intPreferencesKey("sleep_goal_minutes")

        const val DEFAULT_SLEEP_GOAL_MINUTES = 480 // 8 hours
        const val MIN_SLEEP_GOAL_MINUTES = 300     // 5 hours
        const val MAX_SLEEP_GOAL_MINUTES = 660     // 11 hours
    }
}
