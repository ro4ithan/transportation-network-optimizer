package com.example.transportation_optimizer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * LocationService.kt — Background GPS Tracking Foreground Service
 * Package: com.example.transportation_optimizer.service
 *
 * Provides continuous GPS location updates even when the app is in the background.
 * Used for:
 *   • Passive transport mode detection (accelerometer + GPS speed)
 *   • Automatic trip logging (distance, duration, CO2)
 *   • Real-time navigation position updates
 *   • Traffic alerts based on current location
 *
 * Runs as a foreground service with a persistent notification.
 * Location updates are broadcast via a LocalBroadcastManager or
 * can be consumed by the ViewModel through a shared singleton.
 */
class LocationService : Service() {

    companion object {
        const val CHANNEL_ID = "transport_optimizer_location"
        const val CHANNEL_NAME = "Location Tracking"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.transportation_optimizer.action.START_LOCATION"
        const val ACTION_STOP = "com.example.transportation_optimizer.action.STOP_LOCATION"

        // Shared location state — accessible from ViewModel
        @Volatile
        var currentLatitude: Double = 43.6532
            private set

        @Volatile
        var currentLongitude: Double = -79.3832
            private set

        @Volatile
        var currentSpeed: Float = 0f
            private set

        @Volatile
        var currentBearing: Float = 0f
            private set

        @Volatile
        var currentAccuracy: Float = 0f
            private set

        @Volatile
        var isTracking: Boolean = false
            private set

        @Volatile
        var lastUpdateTime: Long = 0L
            private set

        // Listener for location updates (ViewModel can register)
        var onLocationUpdate: ((Double, Double, Float, Float) -> Unit)? = null
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
        setupLocationCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLocationUpdates()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForeground(NOTIFICATION_ID, createNotification())
                startLocationUpdates()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
    }

    // ====
    // Location Updates Setup
    // ====

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    currentLatitude = location.latitude
                    currentLongitude = location.longitude
                    currentSpeed = location.speed
                    currentBearing = location.bearing
                    currentAccuracy = location.accuracy
                    lastUpdateTime = System.currentTimeMillis()

                    // Notify listener (ViewModel)
                    onLocationUpdate?.invoke(
                        location.latitude,
                        location.longitude,
                        location.speed,
                        location.bearing
                    )
                }
            }
        }
    }

    @Suppress("MissingPermission")
    private fun startLocationUpdates() {
        isTracking = true

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000L // Update every 5 seconds
        ).apply {
            setMinUpdateIntervalMillis(3000L) // Fastest: every 3 seconds
            setMinUpdateDistanceMeters(5f) // Minimum 5 meters movement
            setWaitForAccurateLocation(false)
        }.build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            isTracking = false
        }
    }

    private fun stopLocationUpdates() {
        isTracking = false
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) { }
    }

    // ====
    // Notification
    // ====

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tracks your location for navigation and transport mode detection"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        // Intent to open the app when notification is tapped
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Stop action
        val stopIntent = Intent(this, LocationService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TransportOptimizer")
            .setContentText("Tracking your location for navigation & mode detection")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop Tracking",
                stopPendingIntent
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }
}