package com.example.tracking

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/**
 * Provides foreground-only live GPS preview when the app is visible and no ride is being recorded.
 * When a ride starts, BikeLocationService takes over with a persistent foreground service.
 */
class PassiveLocationMonitor(context: Context) : LocationListener {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var isListening = false

    @SuppressLint("MissingPermission")
    fun start() {
        if (isListening) return
        if (!BikeLocationService.hasLocationPermission(appContext)) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.PERMISSION_REQUIRED)
            return
        }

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

        if (!TrackingStateHolder.state.value.isTracking) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.SEARCHING)
        }

        try {
            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1500L,
                    1f,
                    this,
                    Looper.getMainLooper(),
                )
            }
            if (networkEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    4000L,
                    10f,
                    this,
                    Looper.getMainLooper(),
                )
            }
            isListening = true

            val last = (if (gpsEnabled) locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null)
                ?: (if (networkEnabled) locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null)
            if (last != null) {
                pushLocation(last)
            }
        } catch (_: SecurityException) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.PERMISSION_REQUIRED)
        }
    }

    fun stop() {
        if (!isListening) return
        try {
            locationManager.removeUpdates(this)
        } catch (_: SecurityException) {
        }
        isListening = false
    }

    override fun onLocationChanged(location: Location) {
        pushLocation(location)
    }

    private fun pushLocation(location: Location) {
        if (location.hasAccuracy() && location.accuracy > 80f) return
        val speedKmh = if (location.hasSpeed()) {
            (location.speed * 3.6f).let { if (it < 1.2f) 0f else it }
        } else 0f
        TrackingStateHolder.updatePassiveFix(
            lat = location.latitude,
            lng = location.longitude,
            speedKmh = speedKmh,
            accuracy = if (location.hasAccuracy()) location.accuracy else 0f,
            altitude = if (location.hasAltitude()) location.altitude else 0.0,
            bearing = if (location.hasBearing()) location.bearing else 0f,
        )
    }

    override fun onProviderEnabled(provider: String) {
        if (!TrackingStateHolder.state.value.isTracking) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.SEARCHING)
        }
    }

    override fun onProviderDisabled(provider: String) {
        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
        if (!gpsEnabled && !networkEnabled && !TrackingStateHolder.state.value.isTracking) {
            TrackingStateHolder.setGpsStatus(GpsSignalStatus.GPS_DISABLED)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
}
