package com.example.assignment.locationtracker.domain

data class LocationStatistics(
    val total: Int = 0,
    val pending: Int = 0,
    val synced: Int = 0,
    val failed: Int = 0
)