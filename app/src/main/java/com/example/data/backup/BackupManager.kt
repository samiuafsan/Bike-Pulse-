package com.example.data.backup

import com.example.data.local.AppSettings
import com.example.data.local.FuelEntryEntity
import com.example.data.local.TrackPointEntity
import com.example.data.local.TripEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val version: Int,
    val exportedAtMillis: Long,
    val settings: AppSettings?,
    val trips: List<TripEntity>,
    val trackPoints: List<TrackPointEntity>,
    val fuelEntries: List<FuelEntryEntity>,
)

data class BackupPreview(
    val exportedAtMillis: Long,
    val tripCount: Int,
    val trackPointCount: Int,
    val fuelEntryCount: Int,
    val hasSettings: Boolean,
    val payload: BackupPayload,
)

object BackupManager {
    private const val FORMAT_ID = "bike_gps_mileage_backup"
    private const val CURRENT_VERSION = 1

    fun serialize(
        settings: AppSettings,
        trips: List<TripEntity>,
        trackPoints: List<TrackPointEntity>,
        fuelEntries: List<FuelEntryEntity>,
    ): String {
        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", CURRENT_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("bikeName", settings.bikeName)
                put("tankCapacityLiters", settings.tankCapacityLiters)
                put("currencySymbol", settings.currencySymbol)
                put("defaultFuelPricePerLiter", settings.defaultFuelPricePerLiter)
                put("useDarkMapTiles", settings.useDarkMapTiles)
                put("autoCenterMap", settings.autoCenterMap)
                put("keepScreenOnDuringRide", settings.keepScreenOnDuringRide)
                put("speedAlertKmh", settings.speedAlertKmh)
            })

            put("trips", JSONArray().apply {
                trips.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("startTimeMillis", t.startTimeMillis)
                        if (t.endTimeMillis != null) put("endTimeMillis", t.endTimeMillis)
                        put("durationSeconds", t.durationSeconds)
                        put("distanceMeters", t.distanceMeters)
                        put("avgSpeedKmh", t.avgSpeedKmh)
                        put("maxSpeedKmh", t.maxSpeedKmh)
                        put("notes", t.notes)
                        put("isCompleted", t.isCompleted)
                    })
                }
            })

            put("trackPoints", JSONArray().apply {
                trackPoints.forEach { p ->
                    put(JSONObject().apply {
                        put("tripId", p.tripId)
                        put("latitude", p.latitude)
                        put("longitude", p.longitude)
                        put("speedKmh", p.speedKmh.toDouble())
                        put("altitudeMeters", p.altitudeMeters)
                        put("accuracyMeters", p.accuracyMeters.toDouble())
                        put("timestampMillis", p.timestampMillis)
                    })
                }
            })

            put("fuelEntries", JSONArray().apply {
                fuelEntries.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("timestampMillis", f.timestampMillis)
                        put("odometerKm", f.odometerKm)
                        put("liters", f.liters)
                        put("pricePerLiter", f.pricePerLiter)
                        put("totalCost", f.totalCost)
                        put("isFullTank", f.isFullTank)
                        if (f.calculatedMileageKmPerL != null) {
                            put("calculatedMileageKmPerL", f.calculatedMileageKmPerL)
                        }
                        put("stationName", f.stationName)
                        put("notes", f.notes)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseAndValidate(jsonText: String): Result<BackupPreview> = runCatching {
        require(jsonText.isNotBlank()) { "Selected backup file is empty." }
        val root = JSONObject(jsonText)
        val format = root.optString("format", "")
        require(format == FORMAT_ID || root.has("trips") || root.has("fuelEntries")) {
            "Unrecognized backup format. Please select a Bike GPS & Mileage JSON file."
        }

        val version = root.optInt("version", 1)
        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val settings = root.optJSONObject("settings")?.let { s ->
            AppSettings(
                bikeName = s.optString("bikeName", "My Motorcycle"),
                tankCapacityLiters = s.optDouble("tankCapacityLiters", 12.0).coerceIn(1.0, 60.0),
                currencySymbol = s.optString("currencySymbol", "$"),
                defaultFuelPricePerLiter = s.optDouble("defaultFuelPricePerLiter", 1.50).coerceAtLeast(0.0),
                useDarkMapTiles = s.optBoolean("useDarkMapTiles", true),
                autoCenterMap = s.optBoolean("autoCenterMap", true),
                keepScreenOnDuringRide = s.optBoolean("keepScreenOnDuringRide", true),
                speedAlertKmh = s.optDouble("speedAlertKmh", 0.0).coerceIn(0.0, 250.0),
            )
        }

        val trips = mutableListOf<TripEntity>()
        val tripsArr = root.optJSONArray("trips")
        if (tripsArr != null) {
            for (i in 0 until tripsArr.length()) {
                val o = tripsArr.getJSONObject(i)
                trips.add(
                    TripEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", "Ride"),
                        startTimeMillis = o.getLong("startTimeMillis"),
                        endTimeMillis = if (o.has("endTimeMillis") && !o.isNull("endTimeMillis")) {
                            o.getLong("endTimeMillis")
                        } else null,
                        durationSeconds = o.optLong("durationSeconds", 0L),
                        distanceMeters = o.optDouble("distanceMeters", 0.0),
                        avgSpeedKmh = o.optDouble("avgSpeedKmh", 0.0),
                        maxSpeedKmh = o.optDouble("maxSpeedKmh", 0.0),
                        notes = o.optString("notes", ""),
                        isCompleted = o.optBoolean("isCompleted", true),
                    )
                )
            }
        }

        val points = mutableListOf<TrackPointEntity>()
        val pointsArr = root.optJSONArray("trackPoints")
        if (pointsArr != null) {
            for (i in 0 until pointsArr.length()) {
                val o = pointsArr.getJSONObject(i)
                points.add(
                    TrackPointEntity(
                        id = 0,
                        tripId = o.getLong("tripId"),
                        latitude = o.getDouble("latitude"),
                        longitude = o.getDouble("longitude"),
                        speedKmh = o.optDouble("speedKmh", 0.0).toFloat(),
                        altitudeMeters = o.optDouble("altitudeMeters", 0.0),
                        accuracyMeters = o.optDouble("accuracyMeters", 0.0).toFloat(),
                        timestampMillis = o.getLong("timestampMillis"),
                    )
                )
            }
        }

        val fuel = mutableListOf<FuelEntryEntity>()
        val fuelArr = root.optJSONArray("fuelEntries")
        if (fuelArr != null) {
            for (i in 0 until fuelArr.length()) {
                val o = fuelArr.getJSONObject(i)
                fuel.add(
                    FuelEntryEntity(
                        id = 0,
                        timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        odometerKm = o.getDouble("odometerKm"),
                        liters = o.getDouble("liters"),
                        pricePerLiter = o.optDouble("pricePerLiter", 0.0),
                        totalCost = o.optDouble("totalCost", 0.0),
                        isFullTank = o.optBoolean("isFullTank", true),
                        calculatedMileageKmPerL = if (
                            o.has("calculatedMileageKmPerL") && !o.isNull("calculatedMileageKmPerL")
                        ) {
                            o.getDouble("calculatedMileageKmPerL")
                        } else null,
                        stationName = o.optString("stationName", ""),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }

        val payload = BackupPayload(
            version = version,
            exportedAtMillis = exportedAt,
            settings = settings,
            trips = trips,
            trackPoints = points,
            fuelEntries = fuel,
        )
        BackupPreview(
            exportedAtMillis = exportedAt,
            tripCount = trips.size,
            trackPointCount = points.size,
            fuelEntryCount = fuel.size,
            hasSettings = settings != null,
            payload = payload,
        )
    }
}
