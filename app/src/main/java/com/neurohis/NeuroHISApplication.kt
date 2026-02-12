package com.neurohis

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * NeuroHIS Application Entry Point
 * 
 * Initializes Hilt for dependency injection and configures WorkManager
 * for background sync operations.
 */
@HiltAndroidApp
class NeuroHISApplication : Application(), Configuration.Provider {
    
    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
            
    override fun onCreate() {
        super.onCreate()
        scheduleSync()
    }
    
    private fun scheduleSync() {
        val constraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()
            
        // Existing PhilHealth Sync
        val philHealthRequest = androidx.work.PeriodicWorkRequestBuilder<com.neurohis.philhealth.sync.PhilHealthSyncWorker>(
            15, java.util.concurrent.TimeUnit.MINUTES
        )
        .setConstraints(constraints)
        .build()
        
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "PhilHealthSync",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            philHealthRequest
        )

        // NEW: Unidirectional Clinical Sync
        val uniSyncRequest = androidx.work.PeriodicWorkRequestBuilder<com.neurohis.sync.UnidirectionalSyncWorker>(
            15, java.util.concurrent.TimeUnit.MINUTES
        )
        .setConstraints(constraints)
        .build()

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "UnidirectionalSync",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            uniSyncRequest
        )
    }
}
