package com.example.assignment.locationtracker.data

import com.example.assignment.locationtracker.domain.LocationModel
import com.example.assignment.locationtracker.domain.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import com.example.assignment.locationtracker.domain.LocationStatistics

class LocationRepository(private val locationDao: LocationDao) {

    // 1. Flows for UI
    fun getPendingCount(): Flow<Int> = locationDao.getPendingCount()

    fun getLatestLocation(): Flow<LocationModel?> {
        return locationDao.getLatestLocation().map { it?.toDomainModel() }
    }

    // 2. Insert
    suspend fun insertLocation(location: LocationModel): Long {
        val entity = LocationEntity(
            employeeId = location.employeeId,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            timestamp = location.timestamp,
            speed = location.speed,
            syncStatus = SyncStatus.PENDING.name
        )
        return locationDao.insert(entity)
    }

    // 3. Sync Logic Helpers
    suspend fun getPendingLocations(): List<LocationEntity> {
        return locationDao.getPendingLocations()
    }

    suspend fun markAsSyncing(ids: List<Long>) {
        locationDao.updateSyncStatusBatch(ids, SyncStatus.SYNCING.name)
    }

    suspend fun markAsSyncedBatch(ids: List<Long>) {
        locationDao.updateSyncStatusBatch(ids, SyncStatus.SYNCED.name)
    }

    suspend fun markAsFailedBatch(ids: List<Long>) {
        locationDao.updateSyncStatusBatch(ids, SyncStatus.FAILED.name)
    }

    // 4. Single item updates (if needed)
    suspend fun markAsSynced(id: Long) {
        locationDao.updateSyncStatus(id, SyncStatus.SYNCED.name)
    }

    suspend fun markAsFailed(id: Long) {
        locationDao.updateSyncStatus(id, SyncStatus.FAILED.name)
    }

    // 5. Cleanup & Stats
    suspend fun cleanupOldData() {
        val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
        locationDao.deleteOldSyncedLocations(sevenDaysAgo)
    }

    suspend fun getStatistics(): LocationStatistics {
        return LocationStatistics(
            total = locationDao.getTotalCount(),
            pending = locationDao.getPendingCountSync(),
            synced = locationDao.getSyncedCount(),
            failed = locationDao.getFailedCount()
        )
    }
}