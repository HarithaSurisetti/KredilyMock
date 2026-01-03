package com.example.assignment.locationtracker.util

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager

class LocationTrackerApplication : Application(), Configuration.Provider {

    companion object {
        private const val TAG = "LocationTrackerApp"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Application created")

        WorkManager.initialize(this, workManagerConfiguration)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}