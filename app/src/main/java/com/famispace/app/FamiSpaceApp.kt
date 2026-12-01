package com.famispace.app

import android.app.Application
import com.famispace.app.data.local.ParentalPreferences
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.util.CrashReporter

class FamiSpaceApp : Application() {

    lateinit var preferences: ParentalPreferences
        private set

    lateinit var repository: FamiSpaceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = ParentalPreferences(this)
        CrashReporter.init(this, preferences)
        repository = FamiSpaceRepository(preferences)
        CrashReporter.dispatchPendingCrashReports(this, repository)
    }
}
