package com.example.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BikeGpsApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.TrackPointEntity
import com.example.data.local.TripEntity
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BikeLocationService : Service(), LocationListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var locationManager: LocationManager
    private lateinit var notificationManager: NotificationManager
    private var wakeLock: PowerManager.WakeLock? = null
    private var timerJob: Job? = null

    private var activeTripId: Long = -1L
    private var activeTripTitle: String = ""
    private var tripStartMillis: Long = 0L
    private var totalDistanceMeters: Double = 0.0
    private var maxSpeedKmh: Double = 0.0
    private var lastAcceptedLocation: Location? = null
    private var lastDbPersistMillis: Long = 0L
    private var isStopping: Boolean = false

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingAndFinalize()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                if (activeTripId == -1L) {
                    val customTitle = intent.getStringExtra(EXTRA_TRIP_TITLE)
                    startTrackingSession(customTitle)
                }
            }
            else -> {
                if (activeTripId == -1L && hasLocationPermission(this)) {
                    serviceScope.launch {
                        val repo = (application as BikeGpsApplication).repository
                        val unfinished = repo.getActiveTrip()
                        if (unfinished != null) {
                            activeTripId = unfinished.id
                            activeTripTitle = unfinished.title
                            tripStartMillis = unfinished.startTimeMillis
                            totalDistanceMeters = unfinished.distanceMeters
                            maxSpeedKmh = unfinished.maxSpeedKmh
                            TrackingStateHolder.startSession(activeTripId, activeTripTitle, tripStartMillis)
                            launchForeground()
                            beginLocationUpdates()
                            startTimerLoop()
                        } else {
                            stopSelf()
                        }
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun startTrackingSession(customTitle: String?) {
        if (!hasLocationPermission(this)) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.PERMISSION_REQUIRED)
            stopSelf()
            return
        }

        isStopping = false
        tripStartMillis = System.currentTimeMillis()
        totalDistanceMeters = 0.0
        maxSpeedKmh = 0.0
        lastAcceptedLocation = null
        lastDbPersistMillis = 0L

        val timeLabel = SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(tripStartMillis))
        activeTripTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: "Ride • $timeLabel"

        launchForeground()
        acquireWakeLock()

        val repo = (application as BikeGpsApplication).repository
        serviceScope.launch {
            val id = repo.createTrip(activeTripTitle, tripStartMillis)
            activeTripId = id
            TrackingStateHolder.startSession(id, activeTripTitle, tripStartMillis)
        }

        beginLocationUpdates()
        startTimerLoop()
    }

    private fun launchForeground() {
        val notification = buildNotification(speedKmh = 0f, distanceMeters = 0.0, durationSeconds = 0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun beginLocationUpdates() {
        if (!hasLocationPermission(this)) return

        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)

        if (!gpsEnabled && !networkEnabled) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.GPS_DISABLED)
            return
        }

        TrackingStateHolder.setGpsStatus(GpsSignalStatus.SEARCHING)

        try {
            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    this,
                    Looper.getMainLooper(),
                )
            }
            if (networkEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    3000L,
                    5f,
                    this,
                    Looper.getMainLooper(),
                )
            }
            val lastGps = if (gpsEnabled) locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null
            val lastNet = if (networkEnabled) locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
            val best = lastGps ?: lastNet
            if (best != null && (System.currentTimeMillis() - best.time) < 120_000L) {
                onLocationChanged(best)
            }
        } catch (_: SecurityException) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.PERMISSION_REQUIRED)
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && !isStopping) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val elapsedSec = ((now - tripStartMillis) / 1000L).coerceAtLeast(0L)
                val avgKmh = if (elapsedSec > 0L) {
                    (totalDistanceMeters / 1000.0) / (elapsedSec / 3600.0)
                } else 0.0

                val staleFix = (now - TrackingStateHolder.state.value.lastFixTimeMillis) > 8_000L
                TrackingStateHolder.update { curr ->
                    curr.copy(
                        durationSeconds = elapsedSec,
                        avgSpeedKmh = avgKmh.coerceAtMost(260.0),
                        currentSpeedKmh = if (staleFix) 0f else curr.currentSpeedKmh,
                    )
                }

                if (elapsedSec % 2L == 0L) {
                    val s = TrackingStateHolder.state.value
                    notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(s.currentSpeedKmh, totalDistanceMeters, elapsedSec),
                    )
                }

                if (elapsedSec % 10L == 0L && activeTripId != -1L) {
                    persistTripSnapshot(completed = false, elapsedSec = elapsedSec, avgKmh = avgKmh)
                }
            }
        }
    }

    override fun onLocationChanged(location: Location) {
        if (isStopping) return

        // Reject severely inaccurate fixes so route stays clean
        if (location.hasAccuracy() && location.accuracy > 45f) {
            return
        }

        val now = System.currentTimeMillis()
        val prev = lastAcceptedLocation

        var speedKmh = if (location.hasSpeed()) {
            (location.speed * 3.6f).coerceAtLeast(0f)
        } else {
            0f
        }

        var acceptedForDistance = false
        if (prev != null) {
            val deltaMeters = prev.distanceTo(location).toDouble()
            val deltaSeconds = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.5)
            val derivedKmh = (deltaMeters / deltaSeconds) * 3.6

            // Reject impossible GPS teleport spikes (> 280 km/h)
            if (derivedKmh > 280.0) return

            if (!location.hasSpeed() && deltaMeters >= 2.0) {
                speedKmh = derivedKmh.toFloat().coerceIn(0f, 260f)
            }

            // Filter stationary GPS jitter (< 2.5m when basically stopped)
            val minMove = if (location.hasAccuracy()) {
                (location.accuracy * 0.25f).coerceIn(2.5f, 8f)
            } else 2.5f

            if (deltaMeters >= minMove) {
                totalDistanceMeters += deltaMeters
                acceptedForDistance = true
            }
        } else {
            acceptedForDistance = true
        }

        // Clamp very tiny stationary drift speed to 0
        if (speedKmh < 1.2f) speedKmh = 0f
        if (speedKmh > maxSpeedKmh) maxSpeedKmh = speedKmh.toDouble()

        val elapsedSec = ((now - tripStartMillis) / 1000L).coerceAtLeast(1L)
        val avgKmh = ((totalDistanceMeters / 1000.0) / (elapsedSec / 3600.0)).coerceAtMost(260.0)

        if (acceptedForDistance) {
            lastAcceptedLocation = location
        }

        TrackingStateHolder.update { curr ->
            val updatedRoute = if (acceptedForDistance) {
                val pt = LiveGeoPoint(location.latitude, location.longitude, speedKmh, now)
                if (curr.liveRoute.size > 5000) curr.liveRoute.drop(1) + pt else curr.liveRoute + pt
            } else {
                curr.liveRoute
            }
            curr.copy(
                currentLat = location.latitude,
                currentLng = location.longitude,
                currentSpeedKmh = speedKmh,
                avgSpeedKmh = avgKmh,
                maxSpeedKmh = maxSpeedKmh,
                distanceMeters = totalDistanceMeters,
                altitudeMeters = if (location.hasAltitude()) location.altitude else curr.altitudeMeters,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else curr.accuracyMeters,
                bearingDeg = if (location.hasBearing()) location.bearing else curr.bearingDeg,
                gpsStatus = GpsSignalStatus.LOCKED,
                liveRoute = updatedRoute,
                lastFixTimeMillis = now,
            )
        }

        if (acceptedForDistance && activeTripId != -1L && (now - lastDbPersistMillis) >= 1500L) {
            lastDbPersistMillis = now
            val repo = (application as BikeGpsApplication).repository
            val tripId = activeTripId
            val point = TrackPointEntity(
                tripId = tripId,
                latitude = location.latitude,
                longitude = location.longitude,
                speedKmh = speedKmh,
                altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
                timestampMillis = now,
            )
            serviceScope.launch {
                repo.insertTrackPoint(point)
            }
        }
    }

    override fun onProviderEnabled(provider: String) {
        TrackingStateHolder.setGpsStatus(GpsSignalStatus.SEARCHING)
    }

    override fun onProviderDisabled(provider: String) {
        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
        if (!gpsEnabled && !networkEnabled) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.GPS_DISABLED)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    private fun stopTrackingAndFinalize() {
        if (isStopping) return
        isStopping = true
        timerJob?.cancel()

        try {
            locationManager.removeUpdates(this)
        } catch (_: SecurityException) {
        }

        val now = System.currentTimeMillis()
        val elapsedSec = if (tripStartMillis > 0L) ((now - tripStartMillis) / 1000L).coerceAtLeast(1L) else 0L
        val avgKmh = if (elapsedSec > 0L) {
            ((totalDistanceMeters / 1000.0) / (elapsedSec / 3600.0)).coerceAtMost(260.0)
        } else 0.0

        val finalTripId = activeTripId
        val finalDist = totalDistanceMeters
        val finalMax = maxSpeedKmh
        val finalTitle = activeTripTitle
        val finalStart = tripStartMillis
        val repo = (application as BikeGpsApplication).repository

        activeTripId = -1L
        TrackingStateHolder.stopSession()
        releaseWakeLock()

        serviceScope.launch {
            if (finalTripId != -1L) {
                repo.updateTrip(
                    TripEntity(
                        id = finalTripId,
                        title = finalTitle,
                        startTimeMillis = finalStart,
                        endTimeMillis = now,
                        durationSeconds = elapsedSec,
                        distanceMeters = finalDist,
                        avgSpeedKmh = avgKmh,
                        maxSpeedKmh = finalMax,
                        isCompleted = true,
                    )
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun persistTripSnapshot(completed: Boolean, elapsedSec: Long, avgKmh: Double) {
        val id = activeTripId
        if (id == -1L) return
        val repo = (application as BikeGpsApplication).repository
        repo.updateTrip(
            TripEntity(
                id = id,
                title = activeTripTitle,
                startTimeMillis = tripStartMillis,
                endTimeMillis = if (completed) System.currentTimeMillis() else null,
                durationSeconds = elapsedSec,
                distanceMeters = totalDistanceMeters,
                avgSpeedKmh = avgKmh.coerceAtMost(260.0),
                maxSpeedKmh = maxSpeedKmh,
                isCompleted = completed,
            )
        )
    }

    private fun buildNotification(
        speedKmh: Float,
        distanceMeters: Double,
        durationSeconds: Long,
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, BikeLocationService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val text = String.format(
            Locale.getDefault(),
            "%.0f km/h  •  %.2f km  •  %s",
            speedKmh,
            distanceMeters / 1000.0,
            Formatters.duration(durationSeconds),
        )

        return NotificationCompat.Builder(this, BikeGpsApplication.CHANNEL_TRACKING_ID)
            .setSmallIcon(R.drawable.ic_stat_bike)
            .setContentTitle("Recording ride • ${activeTripTitle.ifEmpty { "Live GPS" }}")
            .setContentText(text)
            .setContentIntent(openPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.notification_stop_action),
                stopPending,
            )
            .build()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BikeGpsMileage::TrackingLock").apply {
            acquire(6 * 60 * 60 * 1000L) // safety timeout 6h
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        timerJob?.cancel()
        try {
            locationManager.removeUpdates(this)
        } catch (_: SecurityException) {
        }
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.tracking.ACTION_START"
        const val ACTION_STOP = "com.example.tracking.ACTION_STOP"
        const val EXTRA_TRIP_TITLE = "extra_trip_title"
        private const val NOTIFICATION_ID = 4201

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        fun start(context: Context, title: String? = null) {
            val intent = Intent(context, BikeLocationService::class.java).apply {
                action = ACTION_START
                if (!title.isNullOrBlank()) putExtra(EXTRA_TRIP_TITLE, title)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BikeLocationService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
