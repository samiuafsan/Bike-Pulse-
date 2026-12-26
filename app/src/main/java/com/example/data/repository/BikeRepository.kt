package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPayload
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.FuelEntryEntity
import com.example.data.local.MileageCalculator
import com.example.data.local.SettingsDataStore
import com.example.data.local.TrackPointEntity
import com.example.data.local.TripEntity
import kotlinx.coroutines.flow.Flow

class BikeRepository(
    private val database: AppDatabase,
    private val settingsDataStore: SettingsDataStore,
) {
    private val tripDao = database.tripDao()
    private val fuelDao = database.fuelDao()

    val tripsFlow: Flow<List<TripEntity>> = tripDao.observeAllTrips()
    val fuelEntriesFlow: Flow<List<FuelEntryEntity>> = fuelDao.observeAllEntries()
    val trackPointCountFlow: Flow<Int> = tripDao.observeTrackPointCount()
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    fun observeTrip(tripId: Long): Flow<TripEntity?> = tripDao.observeTripById(tripId)
    fun observeTrackPoints(tripId: Long): Flow<List<TrackPointEntity>> = tripDao.observeTrackPoints(tripId)

    suspend fun getActiveTrip(): TripEntity? = tripDao.getActiveTrip()

    suspend fun createTrip(title: String, startTimeMillis: Long): Long {
        return tripDao.insertTrip(
            TripEntity(
                title = title,
                startTimeMillis = startTimeMillis,
                isCompleted = false,
            )
        )
    }

    suspend fun updateTrip(trip: TripEntity) = tripDao.updateTrip(trip)

    suspend fun deleteTrip(tripId: Long) = tripDao.deleteTripById(tripId)

    suspend fun insertTrackPoint(point: TrackPointEntity): Long = tripDao.insertTrackPoint(point)

    suspend fun addOrUpdateFuelEntry(entry: FuelEntryEntity) {
        database.withTransaction {
            if (entry.id == 0L) {
                fuelDao.insertEntry(entry)
            } else {
                fuelDao.updateEntry(entry)
            }
            recalculateAllFuelMileageInternal()
        }
        if (entry.pricePerLiter > 0.0) {
            settingsDataStore.setDefaultFuelPrice(entry.pricePerLiter)
        }
    }

    suspend fun deleteFuelEntry(id: Long) {
        database.withTransaction {
            fuelDao.deleteEntryById(id)
            recalculateAllFuelMileageInternal()
        }
    }

    private suspend fun recalculateAllFuelMileageInternal() {
        val raw = fuelDao.getAllEntriesChronological()
        val updated = MileageCalculator.recalculateEntries(raw)
        if (updated.isNotEmpty()) {
            fuelDao.updateEntries(updated)
        }
    }

    suspend fun updateSettings(settings: AppSettings) = settingsDataStore.updateSettings(settings)
    suspend fun setDarkMapTiles(enabled: Boolean) = settingsDataStore.setDarkMapTiles(enabled)
    suspend fun setAutoCenterMap(enabled: Boolean) = settingsDataStore.setAutoCenterMap(enabled)
    suspend fun setKeepScreenOn(enabled: Boolean) = settingsDataStore.setKeepScreenOn(enabled)

    suspend fun exportBackupJson(): String {
        val settings = settingsDataStore.getSnapshot()
        val trips = tripDao.getAllTripsSnapshot()
        val points = tripDao.getAllTrackPointsSnapshot()
        val fuel = fuelDao.getAllEntriesChronological()
        return BackupManager.serialize(settings, trips, points, fuel)
    }

    suspend fun importBackup(payload: BackupPayload, replaceExisting: Boolean) {
        database.withTransaction {
            if (replaceExisting) {
                tripDao.deleteAllTrips()
                fuelDao.deleteAllEntries()
            }

            val oldToNewTripIds = mutableMapOf<Long, Long>()
            for (trip in payload.trips) {
                val oldId = trip.id
                val newId = tripDao.insertTrip(trip.copy(id = 0L, isCompleted = true))
                if (oldId != 0L) {
                    oldToNewTripIds[oldId] = newId
                }
            }

            val remappedPoints = payload.trackPoints.mapNotNull { pt ->
                val targetTripId = oldToNewTripIds[pt.tripId] ?: return@mapNotNull null
                pt.copy(id = 0L, tripId = targetTripId)
            }
            if (remappedPoints.isNotEmpty()) {
                tripDao.insertTrackPoints(remappedPoints)
            }

            if (payload.fuelEntries.isNotEmpty()) {
                val existingFuelKeys = if (replaceExisting) {
                    emptySet()
                } else {
                    fuelDao.getAllEntriesChronological()
                        .map { "${it.timestampMillis}_${it.odometerKm}_${it.liters}" }
                        .toSet()
                }
                val newEntries = payload.fuelEntries
                    .filterNot { "${it.timestampMillis}_${it.odometerKm}_${it.liters}" in existingFuelKeys }
                    .map { it.copy(id = 0L) }
                if (newEntries.isNotEmpty()) {
                    fuelDao.insertEntries(newEntries)
                }
                recalculateAllFuelMileageInternal()
            }
        }
        payload.settings?.let { settingsDataStore.updateSettings(it) }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            tripDao.deleteAllTrips()
            fuelDao.deleteAllEntries()
        }
    }
}
