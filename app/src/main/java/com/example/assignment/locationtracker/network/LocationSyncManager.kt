package com.example.assignment.locationtracker.network

import android.util.Log
import com.example.assignment.locationtracker.data.LocationRepository
import com.example.assignment.locationtracker.util.Constants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocationSyncManager(
    private val repository: LocationRepository,
    private val apiService: ApiService,
    private val networkMonitor: NetworkMonitor
) {

    companion object {
        private const val TAG = "LocationSyncManager"
    }

    /**
     * Sync all pending locations to server
     * Returns number of successfully synced locations
     */
    suspend fun syncPendingLocations(): SyncResult = withContext(Dispatchers.IO) {
        try {
            // Check network connectivity
            if (!networkMonitor.isOnline()) {
                Log.w(TAG, "No internet connection, skipping sync")
                return@withContext SyncResult.NoNetwork
            }

            // Get pending locations
            val pendingLocations = repository.getPendingLocations()

            if (pendingLocations.isEmpty()) {
                Log.d(TAG, "No pending locations to sync")
                return@withContext SyncResult.Success(0, 0)
            }

            Log.d(TAG, "Starting sync for ${pendingLocations.size} locations")

            // Split into batches
            val batches = pendingLocations.chunked(Constants.SYNC_BATCH_SIZE)
            var successCount = 0
            var failCount = 0

            // Process each batch
            for ((index, batch) in batches.withIndex()) {
                try {
                    Log.d(TAG, "Syncing batch ${index + 1}/${batches.size} (${batch.size} locations)")

                    // Mark as syncing
                    val batchIds = batch.map { it.id }
                    repository.markAsSyncing(batchIds)

                    // Convert to upload requests
                    val uploadRequests = batch.map { it.toUploadRequest() }

                    // Upload batch
                    val response = apiService.uploadLocationBatch(uploadRequests)

                    if (response.isSuccessful) {
                        // Mark as synced
                        repository.markAsSyncedBatch(batchIds)
                        successCount += batch.size
                        Log.d(TAG, "Batch ${index + 1} synced successfully")
                    } else {
                        // Mark as failed
                        repository.markAsFailedBatch(batchIds)
                        failCount += batch.size
                        Log.e(TAG, "Batch ${index + 1} failed: ${response.code()} - ${response.message()}")
                    }

                } catch (e: Exception) {
                    // Mark batch as failed
                    val batchIds = batch.map { it.id }
                    repository.markAsFailedBatch(batchIds)
                    failCount += batch.size
                    Log.e(TAG, "Error syncing batch ${index + 1}", e)
                }
            }

            // Cleanup old synced data
            repository.cleanupOldData()

            Log.d(TAG, "Sync completed: $successCount success, $failCount failed")

            return@withContext SyncResult.Success(successCount, failCount)

        } catch (e: Exception) {
            Log.e(TAG, "Sync operation failed", e)
            return@withContext SyncResult.Error(e)
        }
    }
}

sealed class SyncResult {
    data class Success(val synced: Int, val failed: Int) : SyncResult()
    data class Error(val exception: Throwable) : SyncResult()
    object NoNetwork : SyncResult()
}