package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.FuelSummaryStats
import com.example.tracking.GpsSignalStatus
import com.example.tracking.TrackingUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.OsmRouteMap
import com.example.ui.components.SpeedometerGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TealBorder
import com.example.ui.theme.TealBorderSubtle
import com.example.ui.theme.TealSurface
import com.example.ui.theme.TealSurfaceElevated
import com.example.util.Formatters
import org.osmdroid.util.GeoPoint

@Composable
fun DashboardScreen(
    trackingState: TrackingUiState,
    settings: AppSettings,
    fuelStats: FuelSummaryStats,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onStartRide: () -> Unit,
    onStopRide: () -> Unit,
    onToggleDarkMap: () -> Unit,
    onQuickAddFuel: () -> Unit,
    onOpenTripsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentGeoPoint = remember(trackingState.currentLat, trackingState.currentLng) {
        if (trackingState.currentLat != null && trackingState.currentLng != null) {
            GeoPoint(trackingState.currentLat, trackingState.currentLng)
        } else null
    }

    val routeGeoPoints = remember(trackingState.liveRoute) {
        trackingState.liveRoute.map { GeoPoint(it.latitude, it.longitude) }
    }

    val statusBadge = when {
        !hasLocationPermission -> "NO GPS PERMISSION" to SignalAmber
        trackingState.isTracking -> "RECORDING" to SignalGreen
        trackingState.gpsStatus == GpsSignalStatus.GPS_DISABLED -> "GPS OFF" to SignalCoral
        trackingState.gpsStatus == GpsSignalStatus.LOCKED -> "GPS LOCKED" to ElectricCyan
        else -> "SEARCHING GPS" to SignalAmber
    }

    val pulseTransition = rememberInfiniteTransition(label = "tracking_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF082026), AbyssalBg, AbyssalBg)
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.bikeName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                StatusPill(label = statusBadge.first, dotColor = statusBadge.second)
            }
        }

        // Location permission banner if not granted
        item {
            AnimatedVisibility(visible = !hasLocationPermission) {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    containerColor = SignalAmber.copy(alpha = 0.10f),
                    borderColor = SignalAmber.copy(alpha = 0.45f),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SignalAmber.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOff,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permission_location_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.permission_location_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRequestLocationPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = AbyssalBg,
                                    ),
                                    modifier = Modifier.testTag("grant_location_button"),
                                ) {
                                    Text(stringResource(R.string.permission_grant))
                                }
                                TextButton(
                                    onClick = onOpenAppSettings,
                                    modifier = Modifier.testTag("open_app_settings_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.permission_open_settings))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hero Speedometer Gauge Card
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                containerColor = TealSurface.copy(alpha = 0.92f),
                borderColor = if (trackingState.isTracking) {
                    ElectricCyan.copy(alpha = pulseAlpha * 0.7f)
                } else {
                    TealBorderSubtle
                },
                cornerRadius = 26.dp,
            ) {
                SpeedometerGauge(
                    speedKmh = trackingState.currentSpeedKmh,
                    speedAlertKmh = settings.speedAlertKmh,
                    isTracking = trackingState.isTracking,
                    accuracyMeters = trackingState.accuracyMeters,
                    altitudeMeters = trackingState.altitudeMeters,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live 2x2 Telemetry Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryMetricTile(
                        label = "Distance",
                        value = Formatters.distanceKm(trackingState.distanceMeters),
                        unit = "km",
                        icon = Icons.Rounded.Route,
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetricTile(
                        label = "Duration",
                        value = Formatters.duration(trackingState.durationSeconds),
                        unit = "",
                        icon = Icons.Rounded.Timer,
                        accentColor = DeepTeal,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryMetricTile(
                        label = "Avg Speed",
                        value = Formatters.speed(trackingState.avgSpeedKmh),
                        unit = "km/h",
                        icon = Icons.Rounded.Speed,
                        accentColor = DeepTeal,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetricTile(
                        label = "Max Speed",
                        value = Formatters.speed(trackingState.maxSpeedKmh),
                        unit = "km/h",
                        icon = Icons.Rounded.Bolt,
                        accentColor = SignalAmber,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Start / Stop Ride primary CTA
                val isTracking = trackingState.isTracking
                Button(
                    onClick = {
                        if (!hasLocationPermission && !isTracking) {
                            onRequestLocationPermission()
                        } else if (isTracking) {
                            onStopRide()
                        } else {
                            onStartRide()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag(if (isTracking) "stop_ride_button" else "start_ride_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTracking) SignalCoral else ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                ) {
                    Icon(
                        imageVector = if (isTracking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTracking) "STOP & SAVE RIDE" else "START LIVE RIDE",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }

        // Quick Fuel Mileage Strip + Action
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onQuickAddFuel,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_fuel_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = TealSurfaceElevated,
                    border = BorderStroke(1.dp, TealBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepTeal.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalGasStation,
                                contentDescription = null,
                                tint = DeepTeal,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "LOG FUEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${Formatters.mileage(fuelStats.averageMileageKmPerL)} km/L",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenTripsTab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_trips_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = TealSurfaceElevated,
                    border = BorderStroke(1.dp, TealBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "EST. RANGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val rangeText = fuelStats.estimatedRangeKm?.let { "${it.toInt()} km" } ?: "—"
                            Text(
                                text = rangeText,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Live OpenStreetMap Card
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                borderColor = TealBorderSubtle,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Live OpenStreetMap",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = if (trackingState.liveRoute.isNotEmpty()) {
                            "${trackingState.liveRoute.size} pts"
                        } else if (currentGeoPoint != null) {
                            "GPS READY"
                        } else {
                            "OFFLINE GPS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OsmRouteMap(
                    routePoints = routeGeoPoints,
                    currentLocation = currentGeoPoint,
                    darkTiles = settings.useDarkMapTiles,
                    onToggleDarkTiles = onToggleDarkMap,
                    autoCenter = settings.autoCenterMap,
                    fitRouteBounds = false,
                    allowScrollParentIntercept = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .testTag("dashboard_osm_map"),
                )

                if (currentGeoPoint != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = String.format(
                            java.util.Locale.US,
                            "LAT %.5f  •  LNG %.5f",
                            currentGeoPoint.latitude,
                            currentGeoPoint.longitude,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Move outdoors for a GPS satellite fix. Map tiles load over internet and cache locally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Extra bottom breathing room above nav bar
        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
