package com.example.assignment.locationtracker.ui

import android.Manifest
import android.app.AlertDialog // Correct import for Material3 compatibility
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.assignment.locationtracker.domain.LocationStatistics
import com.example.assignment.locationtracker.domain.TrackingState
import com.example.assignment.locationtracker.service.LocationTrackingService
import com.example.assignment.ui.theme.AssignmentTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        startLocationTracking()
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Update tracking state if service is running
        if (LocationTrackingService.isRunning()) {
            viewModel.startTracking()
        }

        setContent {
            AssignmentTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.trackingState.collectAsStateWithLifecycle()

                    // Collect UI events
                    LaunchedEffect(Unit) {
                        viewModel.uiEvent.collectLatest { event ->
                            when (event) {
                                is UiEvent.ShowMessage -> {
                                    Toast.makeText(
                                        this@MainActivity,
                                        event.message,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                is UiEvent.ShowStatistics -> {
                                    showStatisticsDialog(event.stats)
                                }
                            }
                        }
                    }

                    LocationTrackerScreen(
                        state = uiState,
                        onStartTracking = { handleStartTracking() },
                        onStopTracking = { stopLocationTracking() },
                        onForceSync = { viewModel.forceSyncNow() },
                        onViewStats = { viewModel.getStatistics() }
                    )
                }
            }
        }
    }

    private fun handleStartTracking() {
        if (hasLocationPermissions()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBackgroundLocationPermission()) {
                showBackgroundLocationDialog()
            } else {
                requestNotificationPermission()
            }
        }
    }

    private fun hasLocationPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun hasBackgroundLocationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun showBackgroundLocationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Background Location")
            .setMessage("For continuous tracking, allow location access all the time.")
            .setPositiveButton("Settings") { _, _ ->
                openAppSettings()
            }
            .setNegativeButton("Skip") { _, _ ->
                requestNotificationPermission()
            }
            .show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startLocationTracking()
    }

    private fun startLocationTracking() {
        val intent = Intent(this, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_START_TRACKING
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        viewModel.startTracking()
        Toast.makeText(this, "Tracking started", Toast.LENGTH_SHORT).show()
    }

    private fun stopLocationTracking() {
        val intent = Intent(this, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_STOP_TRACKING
        }
        startService(intent)

        viewModel.stopTracking()
        Toast.makeText(this, "Tracking stopped", Toast.LENGTH_SHORT).show()
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun showStatisticsDialog(stats: LocationStatistics) {
        AlertDialog.Builder(this)
            .setTitle("Location Statistics")
            .setMessage("""
                Total Locations: ${stats.total}
                Pending: ${stats.pending}
                Synced: ${stats.synced}
                Failed: ${stats.failed}
            """.trimIndent())
            .setPositiveButton("OK", null)
            .show()
    }
}

// COMPOSE UI COMPONENTS

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LocationTrackerScreen(
    state: TrackingState,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onForceSync: () -> Unit,
    onViewStats: () -> Unit
) {
    // Permission handling
    val locationPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // App Title
        Text(
            text = "Location Tracker",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Offline-Supported Location Tracking",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Status Card
        StatusCard(state = state)

        Spacer(modifier = Modifier.height(24.dp))

        // Control Buttons
        ControlButtons(
            state = state,
            locationPermissionsGranted = locationPermissionsState.allPermissionsGranted,
            onStartTracking = {
                if (locationPermissionsState.allPermissionsGranted) {
                    onStartTracking()
                } else {
                    locationPermissionsState.launchMultiplePermissionRequest()
                }
            },
            onStopTracking = onStopTracking,
            onForceSync = onForceSync,
            onViewStats = onViewStats
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Info Text
        Text(
            text = "Location updates are collected every 10 seconds and automatically synced when online. All data is stored securely with zero data loss guarantee.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun StatusCard(state: TrackingState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Tracking Status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isTracking)
                        "Status: Tracking Active ✓"
                    else
                        "Status: Tracking Stopped",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.isTracking)
                        Color(0xFF4CAF50)
                    else
                        MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )

            // Network Status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (state.isOnline)
                        Icons.Default.CheckCircle
                    else
                        Icons.Default.Cancel,
                    contentDescription = "Network",
                    tint = if (state.isOnline) Color(0xFF4CAF50) else Color(0xFFF44336),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (state.isOnline)
                        "Network: Online ✓"
                    else
                        "Network: Offline ⚠",
                    fontSize = 16.sp,
                    color = if (state.isOnline) Color(0xFF4CAF50) else Color(0xFFF44336)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pending Count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Pending",
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pending Logs: ${state.pendingCount}",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Last Location
            state.lastLocation?.let { location ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Last: (%.4f, %.4f) ±%.1fm".format(
                        location.latitude,
                        location.longitude,
                        location.accuracy
                    ),
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "At: ${formatTimestamp(location.timestamp)}, speed: ${location.speed}",
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun ControlButtons(
    state: TrackingState,
    locationPermissionsGranted: Boolean,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onForceSync: () -> Unit,
    onViewStats: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Start Button
        Button(
            onClick = onStartTracking,
            enabled = !state.isTracking,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "Start Tracking", fontSize = 16.sp)
        }

        // Stop Button
        OutlinedButton(
            onClick = onStopTracking,
            enabled = state.isTracking,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "Stop Tracking", fontSize = 16.sp)
        }

        // Force Sync Button
        FilledTonalButton(
            onClick = onForceSync,
            enabled = state.isOnline && state.pendingCount > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Sync,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "Force Sync Now", fontSize = 16.sp)
        }

        // Stats Button
        TextButton(
            onClick = onViewStats,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "View Statistics", fontSize = 16.sp)
        }
    }
}


fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}