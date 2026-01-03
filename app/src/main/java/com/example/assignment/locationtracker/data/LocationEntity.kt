package com.example.assignment.locationtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.assignment.locationtracker.domain.LocationModel
import com.example.assignment.locationtracker.network.LocationUploadRequest

@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val employeeId: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long,
    val speed: Float?,
    val syncStatus: String // Stores SyncStatus.name
) {
    // Helper to convert to Domain Model
    fun toDomainModel(): LocationModel {
        return LocationModel(
            id = id,
            employeeId = employeeId,
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy,
            timestamp = timestamp,
            speed = speed
        )
    }

    // Helper to convert to API Request
    fun toUploadRequest(): LocationUploadRequest {
        return LocationUploadRequest(
            employeeId = employeeId,
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy,
            timestamp = timestamp,
            speed = speed
        )
    }
}