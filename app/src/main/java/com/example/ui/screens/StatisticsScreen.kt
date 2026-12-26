package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.FuelEntryEntity
import com.example.data.local.FuelSummaryStats
import com.example.data.local.TripEntity
import com.example.ui.TripSummaryStats
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.CockpitCard
import com.example.ui.components.EmptyCockpitState
import com.example.ui.components.MileageTrendChart
import com.example.ui.components.TelemetryBarChart
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(
    trips: List<TripEntity>,
    tripStats: TripSummaryStats,
    fuelEntries: List<FuelEntryEntity>,
    fuelStats: FuelSummaryStats,
    settings: AppSettings,
    modifier: Modifier = Modifier,
) {
    val mileageTrendPoints = remember(fuelEntries) {
        val labelFmt = SimpleDateFormat("M/d", Locale.getDefault())
        fuelEntries
            .sortedWith(compareBy<FuelEntryEntity> { it.odometerKm }.thenBy { it.timestampMillis })
            .mapNotNull { entry ->
                val m = entry.calculatedMileageKmPerL ?: return@mapNotNull null
                ChartDataPoint(label = labelFmt.format(Date(entry.timestampMillis)), value = m)
            }
            .takeLast(12)
    }

    val monthlySpendBars = remember(fuelStats.monthlyStats) {
        fuelStats.monthlyStats.map { ChartDataPoint(it.label, it.totalCost) }
    }

    val recentTripBars = remember(trips) {
        val fmt = SimpleDateFormat("M/d", Locale.getDefault())
        trips
            .filter { it.isCompleted && it.distanceMeters > 0.0 }
            .take(6)
            .reversed()
            .map { ChartDataPoint(fmt.format(Date(it.startTimeMillis)), it.distanceMeters / 1000.0) }
    }

    val hasAnyStats = trips.any { it.isCompleted } || fuelEntries.isNotEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AbyssalBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Text(
                    text = "ANALYTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan.copy(alpha = 0.85f),
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = "Statistics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // KPI Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TelemetryMetricTile(
                        label = "Avg Mileage",
                        value = Formatters.mileage(fuelStats.averageMileageKmPerL),
                        unit = "km/L",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetricTile(
                        label = "Best Mileage",
                        value = Formatters.mileage(fuelStats.bestMileageKmPerL),
                        unit = "km/L",
                        icon = Icons.Rounded.Bolt,
                        accentColor = SignalGreen,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TelemetryMetricTile(
                        label = "Total Fuel",
                        value = String.format(Locale.US, "%.1f", fuelStats.totalLiters),
                        unit = "L",
                        icon = Icons.Rounded.LocalGasStation,
                        accentColor = DeepTeal,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetricTile(
                        label = "Total Spend",
                        value = Formatters.currency(fuelStats.totalSpend, settings.currencySymbol),
                        unit = "",
                        icon = Icons.Rounded.Payments,
                        accentColor = SignalAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TelemetryMetricTile(
                        label = "Trip Distance",
                        value = Formatters.distanceKm(tripStats.totalDistanceMeters),
                        unit = "km",
                        icon = Icons.Rounded.Route,
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetricTile(
                        label = "Peak Speed",
                        value = Formatters.speed(tripStats.peakSpeedKmh),
                        unit = "km/h",
                        icon = Icons.Rounded.Speed,
                        accentColor = SignalAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (!hasAnyStats) {
            item {
                EmptyCockpitState(
                    modifier = Modifier.widthIn(max = 640.dp),
                    icon = Icons.Rounded.BarChart,
                    title = "No analytics data yet",
                    subtitle = "Record rides and log fuel fill-ups to visualize your mileage efficiency trend, monthly fuel spend, and trip distances.",
                )
            }
        }

        if (mileageTrendPoints.isNotEmpty()) {
            item {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                ) {
                    Text(
                        text = "Mileage Trend (km/L)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Full-tank-to-full-tank efficiency across fill-ups",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    MileageTrendChart(
                        points = mileageTrendPoints,
                        averageLineValue = fuelStats.averageMileageKmPerL,
                    )
                }
            }
        }

        if (monthlySpendBars.isNotEmpty()) {
            item {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                ) {
                    Text(
                        text = "Monthly Fuel Spend (${settings.currencySymbol})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Total fuel cost grouped by month",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryBarChart(
                        bars = monthlySpendBars,
                        accentColor = DeepTeal,
                        highlightColor = SignalAmber,
                    )
                }
            }
        }

        if (recentTripBars.isNotEmpty()) {
            item {
                CockpitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                ) {
                    Text(
                        text = "Recent Trip Distances (km)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Last ${recentTripBars.size} completed GPS rides",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryBarChart(
                        bars = recentTripBars,
                        accentColor = DeepTeal,
                        highlightColor = ElectricCyan,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
