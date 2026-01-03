package com.example.assignment.locationtracker.network

import com.google.gson.annotations.SerializedName

// DTO for API Upload
data class LocationUploadRequest(
    @SerializedName("employeeId")
    val employeeId: String,

    @SerializedName("lat")
    val latitude: Double,

    @SerializedName("lng")
    val longitude: Double,

    @SerializedName("accuracy")
    val accuracy: Float,

    @SerializedName("timestamp")
    val timestamp: Long,

    @SerializedName("speed")
    val speed: Float?
)