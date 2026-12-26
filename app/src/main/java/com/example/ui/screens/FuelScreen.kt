package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.FuelEntryEntity
import com.example.data.local.FuelSummaryStats
import com.example.ui.components.CockpitCard
import com.example.ui.components.EmptyCockpitState
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TealBorderSubtle
import com.example.ui.theme.TealSurface
import com.example.ui.theme.TealSurfaceElevated
import com.example.util.Formatters
import java.util.Locale

@Composable
fun FuelScreen(
    entries: List<FuelEntryEntity>,
    fuelStats: FuelSummaryStats,
    settings: AppSettings,
    onAddClick: () -> Unit,
    onEditEntry: (FuelEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var entryPendingDelete by remember { mutableStateOf<FuelEntryEntity?>(null) }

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
                        text = "MILEAGE LOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = "Fuel & Mileage",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = AbyssalBg,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_fuel_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Fuel")
                }
            }
        }

        // Hero Mileage Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(24.dp),
                color = TealSurface,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0A2A32), TealSurface)
                            )
                        )
                        .padding(18.dp),
                ) {
                    Text(
                        text = "AVERAGE MILEAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = Formatters.mileage(fuelStats.averageMileageKmPerL),
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            lineHeight = 46.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "km/L",
                            fontFamily = JetBrainsMono,
                            fontSize = 18.sp,
                            color = ElectricCyan,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FuelHeroMini(
                            "LATEST",
                            "${Formatters.mileage(fuelStats.latestMileageKmPerL)} km/L",
                            SignalGreen,
                        )
                        FuelHeroMini(
                            "COST / KM",
                            fuelStats.avgCostPerKm?.let { Formatters.currency(it, settings.currencySymbol) } ?: "—",
                            SignalAmber,
                        )
                        FuelHeroMini(
                            "EST. RANGE",
                            fuelStats.estimatedRangeKm?.let { "${it.toInt()} km" } ?: "—",
                            ElectricCyan,
                        )
                    }
                }
            }
        }

        // Totals Row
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
                    FuelHeroMini(
                        "TOTAL FUEL",
                        String.format(Locale.US, "%.1f L", fuelStats.totalLiters),
                        MaterialTheme.colorScheme.onSurface,
                    )
                    FuelHeroMini(
                        "TOTAL SPEND",
                        Formatters.currency(fuelStats.totalSpend, settings.currencySymbol),
                        MaterialTheme.colorScheme.onSurface,
                    )
                    FuelHeroMini(
                        "BEST",
                        "${Formatters.mileage(fuelStats.bestMileageKmPerL)} km/L",
                        DeepTeal,
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                EmptyCockpitState(
                    modifier = Modifier.widthIn(max = 640.dp),
                    icon = Icons.Rounded.LocalGasStation,
                    title = "No fuel entries yet",
                    subtitle = "Log two consecutive full-tank fill-ups with odometer readings to automatically calculate your bike's km/L mileage.",
                    action = {
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = AbyssalBg,
                            ),
                            modifier = Modifier.testTag("fuel_empty_add_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log First Fill-Up")
                        }
                    },
                )
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                FuelEntryCard(
                    entry = entry,
                    currencySymbol = settings.currencySymbol,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { entryPendingDelete = entry },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    entryPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            title = { Text("Delete fuel entry?") },
            text = {
                Text(
                    String.format(
                        Locale.US,
                        "Remove %.2f L at %.1f km odometer? Mileage values will automatically recalculate.",
                        target.liters,
                        target.odometerKm,
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(target.id)
                    entryPendingDelete = null
                }) {
                    Text("Delete", color = SignalCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FuelHeroMini(label: String, value: String, valueColor: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = valueColor,
        )
    }
}

@Composable
private fun FuelEntryCard(
    entry: FuelEntryEntity,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CockpitCard(modifier = modifier.testTag("fuel_entry_card_${entry.id}")) {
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
                        .background(
                            (if (entry.isFullTank) DeepTeal else SignalAmber).copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = null,
                        tint = if (entry.isFullTank) DeepTeal else SignalAmber,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = String.format(Locale.US, "%.1f km", entry.odometerKm),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = buildString {
                            append(Formatters.dateShort(entry.timestampMillis))
                            if (entry.stationName.isNotBlank()) append(" • ${entry.stationName}")
                            append(if (entry.isFullTank) " • Full" else " • Partial")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_fuel_button_${entry.id}"),
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit fuel entry",
                        tint = ElectricCyan,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_fuel_button_${entry.id}"),
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete fuel entry",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FuelHeroMini(
                    "VOLUME",
                    String.format(Locale.US, "%.2f L", entry.liters),
                    MaterialTheme.colorScheme.onSurface,
                )
                FuelHeroMini(
                    "TOTAL COST",
                    Formatters.currency(entry.totalCost, currencySymbol),
                    MaterialTheme.colorScheme.onSurface,
                )
                FuelHeroMini(
                    "MILEAGE",
                    entry.calculatedMileageKmPerL?.let {
                        String.format(Locale.US, "%.1f km/L", it)
                    } ?: if (entry.isFullTank) "Baseline" else "Pending",
                    if (entry.calculatedMileageKmPerL != null) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelEntryBottomSheet(
    editingEntry: FuelEntryEntity?,
    latestOdometerKm: Double?,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (FuelEntryEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var odometerText by remember(editingEntry) {
        mutableStateOf(
            editingEntry?.odometerKm?.let { String.format(Locale.US, "%.1f", it) }
                ?: latestOdometerKm?.let { String.format(Locale.US, "%.1f", it) }
                ?: ""
        )
    }
    var litersText by remember(editingEntry) {
        mutableStateOf(editingEntry?.liters?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var pricePerLiterText by remember(editingEntry) {
        mutableStateOf(
            String.format(
                Locale.US,
                "%.2f",
                editingEntry?.pricePerLiter ?: settings.defaultFuelPricePerLiter,
            )
        )
    }
    var isFullTank by remember(editingEntry) { mutableStateOf(editingEntry?.isFullTank ?: true) }
    var stationName by remember(editingEntry) { mutableStateOf(editingEntry?.stationName ?: "") }
    var notes by remember(editingEntry) { mutableStateOf(editingEntry?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val litersVal = litersText.toDoubleOrNull() ?: 0.0
    val priceVal = pricePerLiterText.toDoubleOrNull() ?: 0.0
    val computedTotal = litersVal * priceVal

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TealSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (editingEntry == null) "Log Fuel Fill-Up" else "Edit Fuel Entry",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = odometerText,
                onValueChange = {
                    odometerText = it
                    validationError = null
                },
                label = { Text("Odometer Reading (km)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_odometer_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = litersText,
                    onValueChange = {
                        litersText = it
                        validationError = null
                    },
                    label = { Text("Fuel (Liters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fuel_liters_input"),
                )
                OutlinedTextField(
                    value = pricePerLiterText,
                    onValueChange = { pricePerLiterText = it },
                    label = { Text("Price / L (${settings.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fuel_price_input"),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TealSurfaceElevated,
                border = BorderStroke(1.dp, TealBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Estimated Total Cost",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.currency(computedTotal, settings.currencySymbol),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ElectricCyan,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Full Tank Fill-Up",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Enables exact km/L calculation between full tanks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isFullTank,
                    onCheckedChange = { isFullTank = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AbyssalBg,
                        checkedTrackColor = ElectricCyan,
                    ),
                    modifier = Modifier.testTag("fuel_full_tank_switch"),
                )
            }

            OutlinedTextField(
                value = stationName,
                onValueChange = { stationName = it },
                label = { Text("Fuel Station (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            validationError?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SignalCoral,
                )
            }

            Button(
                onClick = {
                    val odo = odometerText.toDoubleOrNull()
                    val lit = litersText.toDoubleOrNull()
                    val ppl = pricePerLiterText.toDoubleOrNull() ?: 0.0
                    when {
                        odo == null || odo < 0.0 -> validationError = "Enter a valid odometer reading in km."
                        lit == null || lit <= 0.0 -> validationError = "Enter a fuel volume greater than 0 L."
                        ppl < 0.0 -> validationError = "Price per liter cannot be negative."
                        else -> {
                            onSave(
                                FuelEntryEntity(
                                    id = editingEntry?.id ?: 0L,
                                    timestampMillis = editingEntry?.timestampMillis ?: System.currentTimeMillis(),
                                    odometerKm = odo,
                                    liters = lit,
                                    pricePerLiter = ppl,
                                    totalCost = lit * ppl,
                                    isFullTank = isFullTank,
                                    stationName = stationName.trim(),
                                    notes = notes.trim(),
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_fuel_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = AbyssalBg,
                ),
            ) {
                Text(
                    text = if (editingEntry == null) "Save & Calculate Mileage" else "Update Fuel Entry",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
