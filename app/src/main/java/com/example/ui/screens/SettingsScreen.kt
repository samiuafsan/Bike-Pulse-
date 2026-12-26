package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.BackupPreview
import com.example.data.local.AppSettings
import com.example.ui.components.CockpitCard
import com.example.ui.components.StatusPill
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
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    tripCount: Int,
    trackPointCount: Int,
    fuelCount: Int,
    hasLocationPermission: Boolean,
    pendingBackupPreview: BackupPreview?,
    onSaveSettings: (AppSettings) -> Unit,
    onToggleDarkMap: (Boolean) -> Unit,
    onToggleAutoCenter: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onConfirmImport: (replaceExisting: Boolean) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var bikeName by remember(settings.bikeName) { mutableStateOf(settings.bikeName) }
    var tankCapText by remember(settings.tankCapacityLiters) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.tankCapacityLiters))
    }
    var fuelPriceText by remember(settings.defaultFuelPricePerLiter) {
        mutableStateOf(String.format(Locale.US, "%.2f", settings.defaultFuelPricePerLiter))
    }
    var speedAlertText by remember(settings.speedAlertKmh) {
        mutableStateOf(if (settings.speedAlertKmh > 0.0) settings.speedAlertKmh.toInt().toString() else "")
    }
    var currencySymbol by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var showClearDialog by remember { mutableStateOf(false) }

    val currencies = listOf("$", "₹", "৳", "€", "£", "¥")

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
                    text = "CONFIGURATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan.copy(alpha = 0.85f),
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Bike Profile & Defaults
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.TwoWheeler, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "Bike Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = bikeName,
                    onValueChange = { bikeName = it },
                    label = { Text("Motorcycle Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_bike_name_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tankCapText,
                        onValueChange = { tankCapText = it },
                        label = { Text("Tank (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fuelPriceText,
                        onValueChange = { fuelPriceText = it },
                        label = { Text("Default Price/L") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = speedAlertText,
                    onValueChange = { speedAlertText = it },
                    label = { Text("Speed Alert (km/h, optional)") },
                    placeholder = { Text("0 = disabled") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "CURRENCY SYMBOL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    currencies.forEach { sym ->
                        FilterChip(
                            selected = currencySymbol == sym,
                            onClick = { currencySymbol = sym },
                            label = { Text(sym, fontFamily = JetBrainsMono) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = AbyssalBg,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                bikeName = bikeName.trim().ifEmpty { "My Motorcycle" },
                                tankCapacityLiters = (tankCapText.toDoubleOrNull() ?: settings.tankCapacityLiters)
                                    .coerceIn(1.0, 60.0),
                                defaultFuelPricePerLiter = (fuelPriceText.toDoubleOrNull() ?: settings.defaultFuelPricePerLiter)
                                    .coerceAtLeast(0.0),
                                speedAlertKmh = (speedAlertText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 250.0),
                                currencySymbol = currencySymbol,
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_save_profile_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                ) {
                    Text("Save Profile", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Map & Ride Cockpit Toggles
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Text(
                    text = "Cockpit & Map",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Dark Teal Map Tiles",
                    subtitle = "Style OpenStreetMap tiles to match night cockpit",
                    checked = settings.useDarkMapTiles,
                    onCheckedChange = onToggleDarkMap,
                    testTag = "toggle_dark_map",
                )
                SettingToggleRow(
                    title = "Auto-Center Map",
                    subtitle = "Keep map locked on your live GPS position",
                    checked = settings.autoCenterMap,
                    onCheckedChange = onToggleAutoCenter,
                    testTag = "toggle_auto_center",
                )
                SettingToggleRow(
                    title = "Keep Screen On",
                    subtitle = "Prevent sleep while recording a live ride",
                    checked = settings.keepScreenOnDuringRide,
                    onCheckedChange = onToggleKeepScreenOn,
                    testTag = "toggle_keep_screen_on",
                )
            }
        }

        // Offline Backup Export / Import
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = DeepTeal)
                    Text(
                        text = "Offline Backup & Restore",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "100% local Room database. No cloud, no Supabase. Export or restore a portable JSON backup anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TealSurfaceElevated,
                    border = BorderStroke(1.dp, TealBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StorageStat("TRIPS", "$tripCount")
                        StorageStat("GPS POINTS", "$trackPointCount")
                        StorageStat("FUEL LOGS", "$fuelCount")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportBackupClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepTeal,
                            contentColor = AbyssalBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = onImportBackupClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
        }

        // Permissions Status
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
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
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = "Location Permission",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StatusPill(
                        label = if (hasLocationPermission) "Granted" else "Needed",
                        dotColor = if (hasLocationPermission) SignalGreen else SignalAmber,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!hasLocationPermission) {
                        Button(
                            onClick = onRequestLocationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = AbyssalBg,
                            ),
                        ) {
                            Text("Allow GPS")
                        }
                    }
                    OutlinedButton(onClick = onOpenAppSettings) {
                        Text("App Settings")
                    }
                }
            }
        }

        // Danger Zone
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                borderColor = SignalCoral.copy(alpha = 0.35f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = SignalCoral)
                    Text(
                        text = "Clear Local Data",
                        style = MaterialTheme.typography.titleMedium,
                        color = SignalCoral,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Deletes all saved trips, GPS tracks, and fuel logs from this phone. Export a backup first if needed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("clear_all_data_button"),
                ) {
                    Text("Clear All Records", color = SignalCoral)
                }
            }
        }

        // About
        item {
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "About Bike GPS & Mileage",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Version 1.0 • Native Kotlin & Jetpack Compose\nMap data © OpenStreetMap contributors (osmdroid)\nOffline SQLite storage via Room + Foreground GPS Service",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    pendingBackupPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Restore Backup") },
            text = {
                Text(
                    buildString {
                        append("Backup date: ${Formatters.dateShort(preview.exportedAtMillis)}\n\n")
                        append("• Trips: ${preview.tripCount}\n")
                        append("• GPS track points: ${preview.trackPointCount}\n")
                        append("• Fuel entries: ${preview.fuelEntryCount}\n\n")
                        append("Merge adds records alongside existing data. Replace wipes current records first.")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmImport(false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                    modifier = Modifier.testTag("backup_merge_button"),
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { onConfirmImport(true) },
                        modifier = Modifier.testTag("backup_replace_button"),
                    ) {
                        Text("Replace All", color = SignalCoral)
                    }
                    TextButton(onClick = onDismissBackupPreview) { Text("Cancel") }
                }
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all local data?") },
            text = { Text("This cannot be undone unless you have an exported JSON backup file.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_all_button"),
                ) {
                    Text("Clear All", color = SignalCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StorageStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = ElectricCyan,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssalBg,
                checkedTrackColor = ElectricCyan,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
