package com.example

import android.app.Application
import com.example.data.RoutineRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.RoutineDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.notifications.ReminderScheduler

class RoutinePulseApp : Application() {
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var repository: RoutineRepository
        private set
    lateinit var cloudSyncRepository: CloudSyncRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        val db = RoutineDatabase.getInstance(this)
        repository = RoutineRepository(db.routineDao(), preferencesRepository)
        cloudSyncRepository = CloudSyncRepository(this)
        ReminderScheduler.ensureChannel(this)
    }
}
