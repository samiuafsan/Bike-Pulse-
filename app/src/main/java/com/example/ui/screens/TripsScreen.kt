package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppSettings
import com.example.data.local.TrackPointEntity
import com.example.data.local.TripEntity
import com.example.tracking.TrackingUiState
import com.example.ui.TripSummaryStats
import com.example.ui.components.CockpitCard
import com.example.ui.components.EmptyCockpitState
import com.example.ui.components.OsmRouteMap
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TealBorderSubtle
import com.example.ui.theme.TealSurfaceElevated
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import org.osmdroid.util.GeoPoint

@Composable
fun TripsScreen(
    trips: List<TripEntity>,
    tripStats: TripSummaryStats,
    trackingState: TrackingUiState,
    settings: AppSettings,
    onStartRide: () -> Unit,
    onStopRide: () -> Unit,
    onOpenTripDetail: (Long) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var tripPendingDelete by remember { mutableStateOf<TripEntity?>(null) }

    val filteredTrips = remember(trips, searchQuery) {
        val completed = trips.filter { it.isCompleted }
        if (searchQuery.isBlank()) completed
        else completed.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AbyssalBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                Column {
                    Text(
                        text = "TRIP LOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = "Trip History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Button(
                    onClick = { if (trackingState.isTracking) onStopRide() else onStartRide() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (trackingState.isTracking) SignalCoral else ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("trips_start_stop_button"),
                ) {
                    Icon(
                        imageVector = if (trackingState.isTracking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (trackingState.isTracking) "Stop" else "Track")
                }
            }
        }

        // Active ride banner
        if (trackingState.isTracking) {
            item {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    containerColor = SignalGreen.copy(alpha = 0.10f),
                    borderColor = SignalGreen.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(label = "Recording Live", dotColor = SignalGreen)
                        Text(
                            text = Formatters.duration(trackingState.durationSeconds),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = SignalGreen,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${Formatters.distanceKm(trackingState.distanceMeters)} km  •  ${Formatters.speedInt(trackingState.currentSpeedKmh)} km/h  •  Peak ${Formatters.speed(trackingState.maxSpeedKmh)} km/h",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Totals Summary Card
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompactSummaryStat("RIDES", "${tripStats.totalTrips}")
                    CompactSummaryStat("DISTANCE", "${Formatters.distanceKm(tripStats.totalDistanceMeters)} km")
                    CompactSummaryStat("TIME", Formatters.durationCompact(tripStats.totalDurationSeconds))
                    CompactSummaryStat("PEAK", "${Formatters.speed(tripStats.peakSpeedKmh)}")
                }
            }
        }

        if (trips.any { it.isCompleted }) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("trips_search_input"),
                    placeholder = { Text("Search trips by title or notes") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
        }

        if (filteredTrips.isEmpty()) {
            item {
                EmptyCockpitState(
                    modifier = Modifier.widthIn(max = 640.dp),
                    icon = Icons.Rounded.TwoWheeler,
                    title = if (searchQuery.isNotBlank()) "No matching trips" else "No rides recorded yet",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Try a different search keyword."
                    } else {
                        "Tap Start Live Ride to record your speed, duration, distance, and OpenStreetMap route offline."
                    },
                    action = if (searchQuery.isBlank() && !trackingState.isTracking) {
                        {
                            Button(
                                onClick = onStartRide,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = AbyssalBg,
                                ),
                                modifier = Modifier.testTag("trips_empty_start_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start First Ride")
                            }
                        }
                    } else null,
                )
            }
        } else {
            items(filteredTrips, key = { it.id }) { trip ->
                TripHistoryCard(
                    trip = trip,
                    onClick = { onOpenTripDetail(trip.id) },
                    onDelete = { tripPendingDelete = trip },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    tripPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { tripPendingDelete = null },
            title = { Text("Delete trip?") },
            text = { Text("Remove \"${target.title}\" and its saved GPS track points from this device?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrip(target.id)
                        tripPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_trip_button"),
                ) {
                    Text("Delete", color = SignalCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { tripPendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CompactSummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = ElectricCyan,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TripHistoryCard(
    trip: TripEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CockpitCard(
        onClick = onClick,
        modifier = modifier.testTag("trip_item_card_${trip.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trip.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Formatters.dateTime(trip.startTimeMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_trip_button_${trip.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete trip",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = TealSurfaceElevated,
            border = BorderStroke(1.dp, TealBorderSubtle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TripMiniStat("DIST", "${Formatters.distanceKm(trip.distanceMeters)} km")
                TripMiniStat("TIME", Formatters.duration(trip.durationSeconds))
                TripMiniStat("AVG", "${Formatters.speed(trip.avgSpeedKmh)} km/h")
                TripMiniStat("MAX", "${Formatters.speed(trip.maxSpeedKmh)} km/h")
            }
        }
    }
}

@Composable
private fun TripMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun TripDetailScreen(
    tripFlow: Flow<TripEntity?>,
    pointsFlow: Flow<List<TrackPointEntity>>,
    settings: AppSettings,
    onToggleDarkMap: () -> Unit,
    onUpdateTrip: (TripEntity, String, String) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val trip by tripFlow.collectAsStateWithLifecycle(initialValue = null)
    val points by pointsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val geoPoints = remember(points) { points.map { GeoPoint(it.latitude, it.longitude) } }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val currentTrip = trip

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AbyssalBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("trip_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to trips",
                            tint = ElectricCyan,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrip?.title ?: "Trip Details",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        currentTrip?.let {
                            Text(
                                text = Formatters.dateTime(it.startTimeMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (currentTrip != null) {
                    Row {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("trip_detail_edit_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit trip", tint = ElectricCyan)
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("trip_detail_delete_button"),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete trip", tint = SignalCoral)
                        }
                    }
                }
            }
        }

        if (currentTrip != null) {
            item {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                ) {
                    Text(
                        text = "Route Replay • ${points.size} GPS points",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (geoPoints.size >= 2) {
                        OsmRouteMap(
                            routePoints = geoPoints,
                            currentLocation = geoPoints.lastOrNull(),
                            darkTiles = settings.useDarkMapTiles,
                            onToggleDarkTiles = onToggleDarkMap,
                            autoCenter = false,
                            fitRouteBounds = true,
                            allowScrollParentIntercept = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .testTag("trip_detail_osm_map"),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TealSurfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Not enough GPS points recorded to plot a route.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TelemetryMetricTile(
                            label = "Distance",
                            value = Formatters.distanceKm(currentTrip.distanceMeters),
                            unit = "km",
                            icon = Icons.Rounded.Route,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryMetricTile(
                            label = "Duration",
                            value = Formatters.duration(currentTrip.durationSeconds),
                            unit = "",
                            icon = Icons.Rounded.Timer,
                            accentColor = DeepTeal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TelemetryMetricTile(
                            label = "Avg Speed",
                            value = Formatters.speed(currentTrip.avgSpeedKmh),
                            unit = "km/h",
                            icon = Icons.Rounded.Speed,
                            accentColor = DeepTeal,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryMetricTile(
                            label = "Max Speed",
                            value = Formatters.speed(currentTrip.maxSpeedKmh),
                            unit = "km/h",
                            icon = Icons.Rounded.Bolt,
                            accentColor = SignalAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (currentTrip.notes.isNotBlank()) {
                item {
                    CockpitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                    ) {
                        Text(
                            text = "RIDE NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentTrip.notes,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog && currentTrip != null) {
        var title by remember(currentTrip.id) { mutableStateOf(currentTrip.title) }
        var notes by remember(currentTrip.id) { mutableStateOf(currentTrip.notes) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Trip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Trip title") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTrip(currentTrip, title, notes)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteDialog && currentTrip != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete trip?") },
            text = { Text("This permanently removes the trip and its GPS coordinates from offline storage.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTrip(currentTrip.id)
                    showDeleteDialog = false
                }) {
                    Text("Delete", color = SignalCoral)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}
