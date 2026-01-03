package com.example.assignment.locationtracker.service

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.example.assignment.locationtracker.data.LocationDatabase
import com.example.assignment.locationtracker.data.LocationRepository
import com.example.assignment.locationtracker.domain.LocationModel
import com.example.assignment.locationtracker.ui.MainActivity
import com.example.assignment.locationtracker.util.Constants
import com.example.assignment.locationtracker.util.PreferenceManager
import com.google.android.gms.location.*
import kotlinx.coroutines.*

class LocationTrackingService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var repository: LocationRepository
    private lateinit var preferenceManager: PreferenceManager

    // CHANGE 1: Use Dispatchers.IO for Database operations
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var wakeLock: PowerManager.WakeLock? = null
    private var locationCount = 0

    companion object {
        private const val TAG = "LocationTrackingService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "location_tracking_channel"
        private const val CHANNEL_NAME = "Location Tracking"
        const val ACTION_START_TRACKING = "ACTION_START_TRACKING"
        const val ACTION_STOP_TRACKING = "ACTION_STOP_TRACKING"

        @Volatile // Ensure thread safety
        private var isServiceRunning = false

        fun isRunning() = isServiceRunning
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        val database = LocationDatabase.getDatabase(applicationContext)
        repository = LocationRepository(database.locationDao())
        preferenceManager = PreferenceManager(applicationContext)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        createNotificationChannel()
        setupLocationCallback()
        // WakeLock is optional with Foreground Service, but good for stability in some OEMs
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: ${intent?.action}")

        when (intent?.action) {
            ACTION_START_TRACKING -> {
                if (!isServiceRunning) {
                    startTracking()
                }
            }
            ACTION_STOP_TRACKING -> {
                stopTracking()
            }
        }

        return START_STICKY
    }

    private fun startTracking() {
        Log.d(TAG, "Starting location tracking")

        try {
            startForeground(NOTIFICATION_ID, createNotification())
            requestLocationUpdates()
            isServiceRunning = true
            preferenceManager.setTrackingEnabled(true)

            updateNotification("Tracking active - $locationCount locations captured")

        } catch (e: Exception) {
            Log.e(TAG, "Error starting tracking", e)
            stopTracking()
        }
    }

    private fun stopTracking() {
        Log.d(TAG, "Stopping location tracking")

        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            isServiceRunning = false
            preferenceManager.setTrackingEnabled(false)

            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping tracking", e)
        }
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    locationCount++

                    val locationModel = LocationModel(
                        employeeId = Constants.EMPLOYEE_ID,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracy = location.accuracy,
                        timestamp = location.time,
                        speed = if (location.hasSpeed()) location.speed else null
                    )

                    // This now runs on IO thread safely
                    serviceScope.launch {
                        try {
                            repository.insertLocation(locationModel)
                            Log.d(TAG, "Location saved: #$locationCount - (${location.latitude}, ${location.longitude})")

                            // Notification updates must happen, but notify is thread-safe
                            updateNotification("Tracking active - $locationCount locations captured")

                        } catch (e: Exception) {
                            Log.e(TAG, "Error saving location", e)
                        }
                    }
                }
            }
        }
    }

    private fun requestLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "Location permission not granted")
            stopTracking()
            return
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            Constants.LOCATION_UPDATE_INTERVAL
        ).apply {
            setMinUpdateIntervalMillis(Constants.LOCATION_FASTEST_INTERVAL)
            setWaitForAccurateLocation(false)
        }.build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tracking your location in the background"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(text: String = "Tracking your location..."): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, LocationTrackingService::class.java).apply {
            action = ACTION_STOP_TRACKING
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // CHANGE 2: Using standard Android icons to prevent build errors
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Location Tracking Active")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPendingIntent)
            .build()
    }

    private fun updateNotification(text: String) {
        if (!isServiceRunning) return
        val notification = createNotification(text)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "LocationTracker::WakeLock"
            ).apply {
                // CHANGE 3: Removed timeout. If service is running, hold the lock.
                // We release it manually in onDestroy / stopTracking
                acquire()
            }
            Log.d(TAG, "WakeLock acquired")
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring WakeLock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    Log.d(TAG, "WakeLock released")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing WakeLock", e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
        releaseWakeLock()
        serviceScope.cancel()
        isServiceRunning = false
    }
}