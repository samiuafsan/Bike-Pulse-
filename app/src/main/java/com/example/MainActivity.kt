package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tracking.BikeLocationService
import com.example.tracking.PassiveLocationMonitor
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FuelEntryBottomSheet
import com.example.ui.screens.FuelScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TripDetailScreen
import com.example.ui.screens.TripsScreen
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.BikeGpsMileageTheme
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TealSurface
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navDestinations = listOf(
    NavDestination(AppTab.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_dashboard"),
    NavDestination(AppTab.TRIPS, R.string.nav_trips, Icons.Rounded.Route, Icons.Outlined.Route, "nav_trips"),
    NavDestination(AppTab.FUEL, R.string.nav_fuel, Icons.Rounded.LocalGasStation, Icons.Outlined.LocalGasStation, "nav_fuel"),
    NavDestination(AppTab.STATS, R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    NavDestination(AppTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BikeGpsMileageTheme {
                BikeGpsAppRoot(
                    onKeepScreenOnChanged = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BikeGpsAppRoot(
    onKeepScreenOnChanged: (Boolean) -> Unit,
    viewModel: MainViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedTripId by viewModel.selectedTripId.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val tripStats by viewModel.tripStats.collectAsStateWithLifecycle()
    val fuelEntries by viewModel.fuelEntries.collectAsStateWithLifecycle()
    val fuelStats by viewModel.fuelStats.collectAsStateWithLifecycle()
    val trackPointCount by viewModel.trackPointCount.collectAsStateWithLifecycle()
    val showFuelSheet by viewModel.showFuelSheet.collectAsStateWithLifecycle()
    val editingFuelEntry by viewModel.editingFuelEntry.collectAsStateWithLifecycle()
    val pendingBackupPreview by viewModel.pendingBackupPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val passiveMonitor = remember(context) { PassiveLocationMonitor(context) }

    var hasLocationPermission by remember {
        mutableStateOf(BikeLocationService.hasLocationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val granted = BikeLocationService.hasLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            passiveMonitor.start()
        }
    }

    val requestLocationAndNotifications = {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    // Zero-permission SAF Backup Export & Import launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupUri(context, uri)
        }
    }

    // Collect toast/snackbar feedback
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Keep screen on during active ride if enabled
    LaunchedEffect(trackingState.isTracking, settings.keepScreenOnDuringRide) {
        onKeepScreenOnChanged(trackingState.isTracking && settings.keepScreenOnDuringRide)
    }

    // Refresh permission state & passive GPS updates across lifecycle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = BikeLocationService.hasLocationPermission(context)
                    hasLocationPermission = granted
                    if (granted) passiveMonitor.start()
                }
                Lifecycle.Event.ON_PAUSE -> passiveMonitor.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            passiveMonitor.stop()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssalBg),
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AbyssalBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail && selectedTripId == null) {
                    NavigationBar(
                        containerColor = TealSurface,
                        tonalElevation = 0.dp,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = CyanMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = TealSurface,
                        contentColor = Color.White,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = CyanMuted,
                                ),
                                modifier = Modifier.testTag("${dest.testTag}_rail"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val activeTripDetailId = selectedTripId
                    if (selectedTab == AppTab.TRIPS && activeTripDetailId != null) {
                        TripDetailScreen(
                            tripFlow = remember(activeTripDetailId) { viewModel.observeTrip(activeTripDetailId) },
                            pointsFlow = remember(activeTripDetailId) { viewModel.observeTrackPoints(activeTripDetailId) },
                            settings = settings,
                            onToggleDarkMap = viewModel::toggleDarkMapTiles,
                            onUpdateTrip = viewModel::renameOrUpdateTrip,
                            onDeleteTrip = viewModel::deleteTrip,
                            onBack = viewModel::closeTripDetail,
                        )
                    } else {
                        when (selectedTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                trackingState = trackingState,
                                settings = settings,
                                fuelStats = fuelStats,
                                hasLocationPermission = hasLocationPermission,
                                onRequestLocationPermission = requestLocationAndNotifications,
                                onOpenAppSettings = openAppSettings,
                                onStartRide = {
                                    if (hasLocationPermission) {
                                        viewModel.startRide(context)
                                    } else {
                                        requestLocationAndNotifications()
                                    }
                                },
                                onStopRide = { viewModel.stopRide(context) },
                                onToggleDarkMap = viewModel::toggleDarkMapTiles,
                                onQuickAddFuel = viewModel::openAddFuelSheet,
                                onOpenTripsTab = { viewModel.selectTab(AppTab.TRIPS) },
                            )
                            AppTab.TRIPS -> TripsScreen(
                                trips = trips,
                                tripStats = tripStats,
                                trackingState = trackingState,
                                settings = settings,
                                onStartRide = {
                                    if (hasLocationPermission) {
                                        viewModel.startRide(context)
                                    } else {
                                        requestLocationAndNotifications()
                                    }
                                },
                                onStopRide = { viewModel.stopRide(context) },
                                onOpenTripDetail = viewModel::openTripDetail,
                                onDeleteTrip = viewModel::deleteTrip,
                            )
                            AppTab.FUEL -> FuelScreen(
                                entries = fuelEntries,
                                fuelStats = fuelStats,
                                settings = settings,
                                onAddClick = viewModel::openAddFuelSheet,
                                onEditEntry = viewModel::openEditFuelSheet,
                                onDeleteEntry = viewModel::deleteFuelEntry,
                            )
                            AppTab.STATS -> StatisticsScreen(
                                trips = trips,
                                tripStats = tripStats,
                                fuelEntries = fuelEntries,
                                fuelStats = fuelStats,
                                settings = settings,
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                tripCount = trips.count { it.isCompleted },
                                trackPointCount = trackPointCount,
                                fuelCount = fuelEntries.size,
                                hasLocationPermission = hasLocationPermission,
                                pendingBackupPreview = pendingBackupPreview,
                                onSaveSettings = viewModel::saveSettings,
                                onToggleDarkMap = viewModel::setDarkMapTiles,
                                onToggleAutoCenter = viewModel::setAutoCenterMap,
                                onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                                onRequestLocationPermission = requestLocationAndNotifications,
                                onOpenAppSettings = openAppSettings,
                                onExportBackupClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportLauncher.launch("bike_gps_backup_$stamp.json")
                                },
                                onImportBackupClick = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onConfirmImport = viewModel::confirmImportBackup,
                                onDismissBackupPreview = viewModel::dismissBackupPreview,
                                onClearAllData = viewModel::clearAllData,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFuelSheet) {
        FuelEntryBottomSheet(
            editingEntry = editingFuelEntry,
            latestOdometerKm = fuelEntries.maxOfOrNull { it.odometerKm },
            settings = settings,
            onDismiss = viewModel::closeFuelSheet,
            onSave = viewModel::saveFuelEntry,
        )
    }
}
