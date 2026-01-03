package com.example.assignment.test

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.assignment.locationtracker.network.NetworkMonitor
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.junit.Assert.*

class NetworkMonitorTest {

    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var connectivityManager: ConnectivityManager

    @Mock
    private lateinit var network: Network

    @Mock
    private lateinit var networkCapabilities: NetworkCapabilities

    private lateinit var networkMonitor: NetworkMonitor

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        `when`(context.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(connectivityManager)
        networkMonitor = NetworkMonitor(context)
    }

    @Test
    fun `isOnline should return true when internet is available`() {
        // Given
        `when`(connectivityManager.activeNetwork).thenReturn(network)
        `when`(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        `when`(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true)
        `when`(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)).thenReturn(true)

        // When
        val result = networkMonitor.isOnline()

        // Then
        assertTrue(result)
    }

    @Test
    fun `isOnline should return false when no network`() {
        // Given
        `when`(connectivityManager.activeNetwork).thenReturn(null)

        // When
        val result = networkMonitor.isOnline()

        // Then
        assertFalse(result)
    }
}