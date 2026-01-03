package com.example.assignment.locationtracker.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.assignment.locationtracker.data.LocationDatabase
import com.example.assignment.locationtracker.data.LocationRepository
import com.example.assignment.locationtracker.domain.LocationStatistics
import com.example.assignment.locationtracker.domain.TrackingState
import com.example.assignment.locationtracker.network.NetworkMonitor
import com.example.assignment.locationtracker.service.LocationSyncWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LocationRepository
    private val networkMonitor: NetworkMonitor

    private val _trackingState = MutableStateFlow(TrackingState())
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    companion object {
        private const val TAG = "MainViewModel"
    }

    init {
        val database = LocationDatabase.getDatabase(application)
        repository = LocationRepository(database.locationDao())
        networkMonitor = NetworkMonitor(application)

        observeNetworkState()
        observePendingCount()
        observeLatestLocation()
    }

    private fun observeNetworkState() {
        viewModelScope.launch {
            networkMonitor.observeNetworkState().collect { isOnline ->
                _trackingState.update { it.copy(isOnline = isOnline) }

                // Trigger sync when coming back online
                if (isOnline && _trackingState.value.pendingCount > 0) {
                    Log.d(TAG, "Network restored, triggering sync")
                    LocationSyncWorker.scheduleImmediateSync(getApplication())
                }
            }
        }
    }

    private fun observePendingCount() {
        viewModelScope.launch {
            repository.getPendingCount().collect { count ->
                _trackingState.update { it.copy(pendingCount = count) }
            }
        }
    }

    private fun observeLatestLocation() {
        viewModelScope.launch {
            repository.getLatestLocation().collect { location ->
                _trackingState.update { it.copy(lastLocation = location) }
            }
        }
    }

    fun startTracking() {
        _trackingState.update { it.copy(isTracking = true) }

        // Schedule periodic sync
        LocationSyncWorker.schedulePeriodicSync(getApplication())

        Log.d(TAG, "Tracking started")
    }

    fun stopTracking() {
        _trackingState.update { it.copy(isTracking = false) }

        Log.d(TAG, "Tracking stopped")
    }

    fun forceSyncNow() {
        if (_trackingState.value.isOnline) {
            LocationSyncWorker.scheduleImmediateSync(getApplication())

            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowMessage("Sync started..."))
            }

            Log.d(TAG, "Force sync triggered")
        } else {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowMessage("No internet connection"))
            }
        }
    }

    fun getStatistics() {
        viewModelScope.launch {
            try {
                val stats = repository.getStatistics()
                _uiEvent.emit(UiEvent.ShowStatistics(stats))
            } catch (e: Exception) {
                Log.e(TAG, "Error getting statistics", e)
            }
        }
    }
}

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
    data class ShowStatistics(val stats: LocationStatistics) : UiEvent()
}