package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bike_gps_settings"
)

data class AppSettings(
    val bikeName: String = "My Motorcycle",
    val tankCapacityLiters: Double = 12.0,
    val currencySymbol: String = "$",
    val defaultFuelPricePerLiter: Double = 1.50,
    val useDarkMapTiles: Boolean = true,
    val autoCenterMap: Boolean = true,
    val keepScreenOnDuringRide: Boolean = true,
    val speedAlertKmh: Double = 0.0,
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val BIKE_NAME = stringPreferencesKey("bike_name")
        val TANK_CAPACITY = doublePreferencesKey("tank_capacity_liters")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val DEFAULT_FUEL_PRICE = doublePreferencesKey("default_fuel_price")
        val DARK_MAP_TILES = booleanPreferencesKey("dark_map_tiles")
        val AUTO_CENTER_MAP = booleanPreferencesKey("auto_center_map")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SPEED_ALERT_KMH = doublePreferencesKey("speed_alert_kmh")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            bikeName = prefs[Keys.BIKE_NAME] ?: "My Motorcycle",
            tankCapacityLiters = prefs[Keys.TANK_CAPACITY] ?: 12.0,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            defaultFuelPricePerLiter = prefs[Keys.DEFAULT_FUEL_PRICE] ?: 1.50,
            useDarkMapTiles = prefs[Keys.DARK_MAP_TILES] ?: true,
            autoCenterMap = prefs[Keys.AUTO_CENTER_MAP] ?: true,
            keepScreenOnDuringRide = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            speedAlertKmh = prefs[Keys.SPEED_ALERT_KMH] ?: 0.0,
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BIKE_NAME] = settings.bikeName.trim().ifEmpty { "My Motorcycle" }
            prefs[Keys.TANK_CAPACITY] = settings.tankCapacityLiters.coerceIn(1.0, 60.0)
            prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol.trim().ifEmpty { "$" }
            prefs[Keys.DEFAULT_FUEL_PRICE] = settings.defaultFuelPricePerLiter.coerceAtLeast(0.0)
            prefs[Keys.DARK_MAP_TILES] = settings.useDarkMapTiles
            prefs[Keys.AUTO_CENTER_MAP] = settings.autoCenterMap
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOnDuringRide
            prefs[Keys.SPEED_ALERT_KMH] = settings.speedAlertKmh.coerceIn(0.0, 250.0)
        }
    }

    suspend fun setDarkMapTiles(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_MAP_TILES] = enabled }
    }

    suspend fun setAutoCenterMap(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CENTER_MAP] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setDefaultFuelPrice(price: Double) {
        if (price > 0.0) {
            context.settingsDataStore.edit { it[Keys.DEFAULT_FUEL_PRICE] = price }
        }
    }
}
