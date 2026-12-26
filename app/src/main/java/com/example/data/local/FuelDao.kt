package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_entries ORDER BY odometerKm DESC, timestampMillis DESC")
    fun observeAllEntries(): Flow<List<FuelEntryEntity>>

    @Query("SELECT * FROM fuel_entries ORDER BY odometerKm ASC, timestampMillis ASC")
    suspend fun getAllEntriesChronological(): List<FuelEntryEntity>

    @Query("SELECT * FROM fuel_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: Long): FuelEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FuelEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<FuelEntryEntity>)

    @Update
    suspend fun updateEntry(entry: FuelEntryEntity)

    @Update
    suspend fun updateEntries(entries: List<FuelEntryEntity>)

    @Query("DELETE FROM fuel_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM fuel_entries")
    suspend fun deleteAllEntries()
}
