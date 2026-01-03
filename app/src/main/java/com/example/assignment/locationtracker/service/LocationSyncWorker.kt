package com.example.assignment.locationtracker.service

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.assignment.locationtracker.data.LocationDatabase
import com.example.assignment.locationtracker.data.LocationRepository
import com.example.assignment.locationtracker.network.LocationSyncManager
import com.example.assignment.locationtracker.network.NetworkMonitor
import com.example.assignment.locationtracker.network.RetrofitClient
import com.example.assignment.locationtracker.network.SyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class LocationSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "LocationSyncWorker"
        private const val WORK_NAME = "location_sync_work"
        const val MAX_RETRY_ATTEMPTS = 3

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(false)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<LocationSyncWorker>(
                15, TimeUnit.MINUTES,
                5, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag("location_sync")
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    syncRequest
                )

            Log.d(TAG, "Periodic sync scheduled")
        }

        fun scheduleImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<LocationSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag("location_sync_immediate")
                .build()

            WorkManager.getInstance(context).enqueue(syncRequest)

            Log.d(TAG, "Immediate sync scheduled")
        }

    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting sync work (attempt ${runAttemptCount + 1})")

            val database = LocationDatabase.getDatabase(applicationContext)
            val repository = LocationRepository(database.locationDao())
            val networkMonitor = NetworkMonitor(applicationContext)
            val apiService = RetrofitClient.apiService

            val syncManager = LocationSyncManager(repository, apiService, networkMonitor)

            when (val result = syncManager.syncPendingLocations()) {
                is SyncResult.Success -> {
                    Log.d(TAG, "Sync completed: ${result.synced} synced, ${result.failed} failed")

                    if (result.failed > 0 && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                        Log.w(TAG, "Some locations failed, will retry")
                        Result.retry()
                    } else {
                        Result.success()
                    }
                }

                is SyncResult.NoNetwork -> {
                    Log.w(TAG, "No network available, will retry")
                    Result.retry()
                }

                is SyncResult.Error -> {
                    Log.e(TAG, "Sync error", result.exception)

                    if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Worker exception", e)

            if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        } as Result
    }
}