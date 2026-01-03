package com.example.assignment.test


import android.annotation.SuppressLint
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.assignment.locationtracker.data.LocationDao
import com.example.assignment.locationtracker.data.LocationEntity
import com.example.assignment.locationtracker.data.LocationRepository
import com.example.assignment.locationtracker.domain.LocationModel
import com.example.assignment.locationtracker.domain.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.junit.Assert.*
import org.mockito.Mockito

import org.junit.Assert.assertEquals
import org.mockito.Mockito.verify

@ExperimentalCoroutinesApi
class LocationRepositoryTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    @Mock
    private lateinit var locationDao: LocationDao

    private lateinit var repository: LocationRepository

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        repository = LocationRepository(locationDao)
    }

    @Test
    fun `insertLocation should save location to database`() = runTest {
        // Given
        val location = LocationModel(
            employeeId = "EMP001",
            latitude = 28.6139,
            longitude = 77.2090,
            accuracy = 10.5f,
            timestamp = System.currentTimeMillis(),
            speed = 1.8f
        )

        // Use doReturn for suspend functions
        Mockito.doReturn(1L).`when`(locationDao).insert(any())

        // When
        val result = repository.insertLocation(location)

        // Then
        assertEquals(1L, result)
        verify(locationDao).insert(any())
    }

    @Test
    fun `getPendingLocations should return pending locations`() = runTest {
        // Given
        val entities = listOf(
            LocationEntity(
                id = 1,
                employeeId = "EMP001",
                latitude = 28.6139,
                longitude = 77.2090,
                accuracy = 10.5f,
                timestamp = System.currentTimeMillis(),
                speed = 1.8f,
                syncStatus = SyncStatus.PENDING.name
            )
        )

        // Use doReturn for suspend functions
        Mockito.doReturn(entities).`when`(locationDao).getPendingLocations()

        // When
        val result = repository.getPendingLocations()

        // Then
        assertEquals(1, result.size)
        assertEquals("EMP001", result[0].employeeId)
    }

    @Test
    fun `markAsSynced should update sync status`() = runTest {
        // When
        repository.markAsSynced(1L)

        // Then
        verify(locationDao).updateSyncStatus(1L, SyncStatus.SYNCED.name)
    }

    // Helper to handle Mockito's null safety with Kotlin
    @SuppressLint("CheckResult")
    private fun <T> any(): T {
        Mockito.any<T>()
        return null as T
    }
}