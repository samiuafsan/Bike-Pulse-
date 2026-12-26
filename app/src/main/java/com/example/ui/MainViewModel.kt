package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BikeGpsApplication
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreview
import com.example.data.local.AppSettings
import com.example.data.local.FuelEntryEntity
import com.example.data.local.FuelSummaryStats
import com.example.data.local.MileageCalculator
import com.example.data.local.TrackPointEntity
import com.example.data.local.TripEntity
import com.example.tracking.BikeLocationService
import com.example.tracking.TrackingStateHolder
import com.example.tracking.TrackingUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    DASHBOARD,
    TRIPS,
    FUEL,
    STATS,
    SETTINGS,
}

data class TripSummaryStats(
    val totalTrips: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val peakSpeedKmh: Double = 0.0,
    val overallAvgSpeedKmh: Double = 0.0,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as BikeGpsApplication).repository

    val trackingState: StateFlow<TrackingUiState> = TrackingStateHolder.state

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings(),
    )

    val trips: StateFlow<List<TripEntity>> = repository.tripsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val fuelEntries: StateFlow<List<FuelEntryEntity>> = repository.fuelEntriesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val trackPointCount: StateFlow<Int> = repository.trackPointCountFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    val fuelStats: StateFlow<FuelSummaryStats> = combine(fuelEntries, settings) { entries, prefs ->
        MileageCalculator.computeSummary(entries, prefs.tankCapacityLiters)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MileageCalculator.computeSummary(emptyList(), 12.0),
    )

    val tripStats: StateFlow<TripSummaryStats> = trips.combine(trackingState) { list, _ ->
        val completed = list.filter { it.isCompleted }
        val totalDist = completed.sumOf { it.distanceMeters }
        val totalDur = completed.sumOf { it.durationSeconds }
        val peak = completed.maxOfOrNull { it.maxSpeedKmh } ?: 0.0
        val avg = if (totalDur > 0L) (totalDist / 1000.0) / (totalDur / 3600.0) else 0.0
        TripSummaryStats(
            totalTrips = completed.size,
            totalDistanceMeters = totalDist,
            totalDurationSeconds = totalDur,
            peakSpeedKmh = peak,
            overallAvgSpeedKmh = avg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TripSummaryStats(),
    )

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedTripId = MutableStateFlow<Long?>(null)
    val selectedTripId: StateFlow<Long?> = _selectedTripId.asStateFlow()

    private val _showFuelSheet = MutableStateFlow(false)
    val showFuelSheet: StateFlow<Boolean> = _showFuelSheet.asStateFlow()

    private val _editingFuelEntry = MutableStateFlow<FuelEntryEntity?>(null)
    val editingFuelEntry: StateFlow<FuelEntryEntity?> = _editingFuelEntry.asStateFlow()

    private val _pendingBackupPreview = MutableStateFlow<BackupPreview?>(null)
    val pendingBackupPreview: StateFlow<BackupPreview?> = _pendingBackupPreview.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab != AppTab.TRIPS) {
            _selectedTripId.value = null
        }
    }

    fun openTripDetail(tripId: Long) {
        _selectedTripId.value = tripId
    }

    fun closeTripDetail() {
        _selectedTripId.value = null
    }

    fun observeTrip(tripId: Long): Flow<TripEntity?> = repository.observeTrip(tripId)
    fun observeTrackPoints(tripId: Long): Flow<List<TrackPointEntity>> = repository.observeTrackPoints(tripId)

    fun startRide(context: Context, title: String? = null) {
        BikeLocationService.start(context, title)
    }

    fun stopRide(context: Context) {
        BikeLocationService.stop(context)
        _snackbarEvents.tryEmit("Ride saved offline")
    }

    fun renameOrUpdateTrip(trip: TripEntity, newTitle: String, newNotes: String) {
        viewModelScope.launch {
            repository.updateTrip(
                trip.copy(
                    title = newTitle.trim().ifEmpty { trip.title },
                    notes = newNotes.trim(),
                )
            )
            _snackbarEvents.tryEmit("Trip updated")
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            if (_selectedTripId.value == tripId) {
                _selectedTripId.value = null
            }
            _snackbarEvents.tryEmit("Trip deleted")
        }
    }

    fun openAddFuelSheet() {
        _editingFuelEntry.value = null
        _showFuelSheet.value = true
    }

    fun openEditFuelSheet(entry: FuelEntryEntity) {
        _editingFuelEntry.value = entry
        _showFuelSheet.value = true
    }

    fun closeFuelSheet() {
        _showFuelSheet.value = false
        _editingFuelEntry.value = null
    }

    fun saveFuelEntry(entry: FuelEntryEntity) {
        viewModelScope.launch {
            repository.addOrUpdateFuelEntry(entry)
            _showFuelSheet.value = false
            _editingFuelEntry.value = null
            _snackbarEvents.tryEmit(
                if (entry.id == 0L) "Fuel entry saved & mileage updated" else "Fuel entry updated"
            )
        }
    }

    fun deleteFuelEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteFuelEntry(id)
            _snackbarEvents.tryEmit("Fuel entry removed")
        }
    }

    fun saveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
            _snackbarEvents.tryEmit("Settings saved")
        }
    }

    fun toggleDarkMapTiles() {
        viewModelScope.launch {
            repository.setDarkMapTiles(!settings.value.useDarkMapTiles)
        }
    }

    fun setDarkMapTiles(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMapTiles(enabled)
        }
    }

    fun setAutoCenterMap(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoCenterMap(enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            repository.setKeepScreenOn(enabled)
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open destination file.")
                }
            }
            if (result.isSuccess) {
                _snackbarEvents.tryEmit("Backup exported successfully")
            } else {
                _snackbarEvents.tryEmit("Export failed: ${result.exceptionOrNull()?.message ?: "unknown error"}")
            }
        }
    }

    fun inspectBackupUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Unable to read selected file.")
                    BackupManager.parseAndValidate(text).getOrThrow()
                }
            }
            if (parsed.isSuccess) {
                _pendingBackupPreview.value = parsed.getOrNull()
            } else {
                _snackbarEvents.tryEmit("Invalid backup: ${parsed.exceptionOrNull()?.message ?: "parse error"}")
            }
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value = null
    }

    fun confirmImportBackup(replaceExisting: Boolean) {
        val preview = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { repository.importBackup(preview.payload, replaceExisting) }
            }
            if (res.isSuccess) {
                val mode = if (replaceExisting) "Restored" else "Merged"
                _snackbarEvents.tryEmit("$mode ${preview.tripCount} trips & ${preview.fuelEntryCount} fuel logs")
            } else {
                _snackbarEvents.tryEmit("Import failed: ${res.exceptionOrNull()?.message ?: "error"}")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _snackbarEvents.tryEmit("All local trips & fuel records cleared")
        }
    }
}
