package com.example.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LiveGeoPoint(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val timestampMillis: Long,
)

enum class GpsSignalStatus {
    PERMISSION_REQUIRED,
    GPS_DISABLED,
    SEARCHING,
    LOCKED,
}

data class TrackingUiState(
    val isTracking: Boolean = false,
    val activeTripId: Long? = null,
    val activeTripTitle: String = "",
    val startTimeMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val currentSpeedKmh: Float = 0f,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float? = null,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val bearingDeg: Float = 0f,
    val gpsStatus: GpsSignalStatus = GpsSignalStatus.SEARCHING,
    val liveRoute: List<LiveGeoPoint> = emptyList(),
    val lastFixTimeMillis: Long = 0L,
)

object TrackingStateHolder {
    private val _state = MutableStateFlow(TrackingUiState())
    val state: StateFlow<TrackingUiState> = _state.asStateFlow()

    fun update(transform: (TrackingUiState) -> TrackingUiState) {
        _state.update(transform)
    }

    fun setGpsStatus(status: GpsSignalStatus) {
        _state.update { it.copy(gpsStatus = status) }
    }

    fun updatePassiveFix(
        lat: Double,
        lng: Double,
        speedKmh: Float,
        accuracy: Float,
        altitude: Double,
        bearing: Float,
    ) {
        _state.update { curr ->
            if (curr.isTracking) return@update curr
            curr.copy(
                currentLat = lat,
                currentLng = lng,
                currentSpeedKmh = speedKmh,
                accuracyMeters = accuracy,
                altitudeMeters = altitude,
                bearingDeg = bearing,
                gpsStatus = GpsSignalStatus.LOCKED,
                lastFixTimeMillis = System.currentTimeMillis(),
            )
        }
    }

    fun startSession(tripId: Long, title: String, startTimeMillis: Long) {
        _state.update { curr ->
            val initialPoints = if (curr.currentLat != null && curr.currentLng != null) {
                listOf(LiveGeoPoint(curr.currentLat, curr.currentLng, curr.currentSpeedKmh, startTimeMillis))
            } else {
                emptyList()
            }
            curr.copy(
                isTracking = true,
                activeTripId = tripId,
                activeTripTitle = title,
                startTimeMillis = startTimeMillis,
                durationSeconds = 0L,
                distanceMeters = 0.0,
                avgSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                liveRoute = initialPoints,
            )
        }
    }

    fun stopSession() {
        _state.update { curr ->
            curr.copy(
                isTracking = false,
                activeTripId = null,
                activeTripTitle = "",
                startTimeMillis = 0L,
                durationSeconds = 0L,
                currentSpeedKmh = 0f,
                avgSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                distanceMeters = 0.0,
                liveRoute = emptyList(),
            )
        }
    }
}
