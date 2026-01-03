package com.example.assignment.locationtracker.domain

data class TrackingState(
    val isTracking: Boolean = false,
    val isOnline: Boolean = false,
    val pendingCount: Int = 0,
    val lastLocation: LocationModel? = null
)