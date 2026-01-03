package com.example.assignment.locationtracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: LocationEntity): Long

    // Count pending for Flow observation
    @Query("SELECT COUNT(*) FROM locations WHERE syncStatus = 'PENDING'")
    fun getPendingCount(): Flow<Int>

    // Get list of pending locations to sync
    @Query("SELECT * FROM locations WHERE syncStatus = 'PENDING'")
    suspend fun getPendingLocations(): List<LocationEntity>

    // Get the most recent location
    @Query("SELECT * FROM locations ORDER BY timestamp DESC LIMIT 1")
    fun getLatestLocation(): Flow<LocationEntity?>

    // Update status for single item
    @Query("UPDATE locations SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, status: String)

    // Update status for batch
    @Query("UPDATE locations SET syncStatus = :status WHERE id IN (:ids)")
    suspend fun updateSyncStatusBatch(ids: List<Long>, status: String)

    // Delete old data
    @Query("DELETE FROM locations WHERE timestamp < :threshold AND syncStatus = 'SYNCED'")
    suspend fun deleteOldSyncedLocations(threshold: Long)

    // Statistics Queries
    @Query("SELECT COUNT(*) FROM locations")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM locations WHERE syncStatus = 'PENDING'")
    suspend fun getPendingCountSync(): Int

    @Query("SELECT COUNT(*) FROM locations WHERE syncStatus = 'SYNCED'")
    suspend fun getSyncedCount(): Int

    @Query("SELECT COUNT(*) FROM locations WHERE syncStatus = 'FAILED'")
    suspend fun getFailedCount(): Int
}