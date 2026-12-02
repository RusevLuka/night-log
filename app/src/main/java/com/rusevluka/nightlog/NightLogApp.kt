package com.rusevluka.nightlog

import android.app.Application
import com.rusevluka.nightlog.data.SleepDatabase
import com.rusevluka.nightlog.data.SleepPreferences
import com.rusevluka.nightlog.data.SleepRepository

class NightLogApp : Application() {
    val repository: SleepRepository by lazy {
        val database = SleepDatabase.getInstance(this)
        val preferences = SleepPreferences(this)
        SleepRepository(database.sleepDao(), preferences)
    }
}
