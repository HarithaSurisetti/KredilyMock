package com.example.assignment.locationtracker.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @POST("api/locations/batch")
    suspend fun uploadLocationBatch(@Body locations: List<LocationUploadRequest>): Response<ApiResponse>
}

data class ApiResponse(
    val success: Boolean = true,
    val message: String = "",
    val count: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)