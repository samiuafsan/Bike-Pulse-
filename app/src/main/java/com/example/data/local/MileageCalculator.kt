package com.example.data.local

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonthlyFuelStat(
    val monthKey: String,
    val label: String,
    val liters: Double,
    val totalCost: Double,
    val fillCount: Int,
)

data class FuelSummaryStats(
    val latestMileageKmPerL: Double?,
    val averageMileageKmPerL: Double?,
    val bestMileageKmPerL: Double?,
    val totalLiters: Double,
    val totalSpend: Double,
    val totalTrackedKm: Double,
    val avgCostPerKm: Double?,
    val estimatedRangeKm: Double?,
    val avgPricePerLiter: Double?,
    val monthlyStats: List<MonthlyFuelStat>,
)

object MileageCalculator {
    /**
     * Computes km/L using the full-tank-to-full-tank method:
     * sums liters from any partial fills between two consecutive full tanks,
     * and divides Δodometer by total liters added to top off the tank.
     */
    fun recalculateEntries(rawEntries: List<FuelEntryEntity>): List<FuelEntryEntity> {
        val sorted = rawEntries.sortedWith(
            compareBy<FuelEntryEntity> { it.odometerKm }.thenBy { it.timestampMillis }
        )
        var lastFullOdometer: Double? = null
        var accumulatedLiters = 0.0

        return sorted.map { entry ->
            if (!entry.isFullTank) {
                if (lastFullOdometer != null) {
                    accumulatedLiters += entry.liters
                }
                entry.copy(calculatedMileageKmPerL = null)
            } else {
                val mileage = if (lastFullOdometer != null) {
                    val deltaKm = entry.odometerKm - lastFullOdometer!!
                    val totalFuelUsed = accumulatedLiters + entry.liters
                    if (deltaKm > 0.5 && totalFuelUsed > 0.05) {
                        (deltaKm / totalFuelUsed).takeIf { it in 2.0..200.0 }
                    } else {
                        null
                    }
                } else {
                    null
                }
                lastFullOdometer = entry.odometerKm
                accumulatedLiters = 0.0
                entry.copy(calculatedMileageKmPerL = mileage)
            }
        }
    }

    fun computeSummary(
        entries: List<FuelEntryEntity>,
        tankCapacityLiters: Double,
    ): FuelSummaryStats {
        if (entries.isEmpty()) {
            return FuelSummaryStats(
                latestMileageKmPerL = null,
                averageMileageKmPerL = null,
                bestMileageKmPerL = null,
                totalLiters = 0.0,
                totalSpend = 0.0,
                totalTrackedKm = 0.0,
                avgCostPerKm = null,
                estimatedRangeKm = null,
                avgPricePerLiter = null,
                monthlyStats = emptyList(),
            )
        }

        val sortedAsc = entries.sortedWith(
            compareBy<FuelEntryEntity> { it.odometerKm }.thenBy { it.timestampMillis }
        )
        val mileageValues = sortedAsc.mapNotNull { it.calculatedMileageKmPerL }
        val totalLiters = sortedAsc.sumOf { it.liters }
        val totalSpend = sortedAsc.sumOf { it.totalCost }
        val minOdo = sortedAsc.first().odometerKm
        val maxOdo = sortedAsc.last().odometerKm
        val trackedKm = (maxOdo - minOdo).coerceAtLeast(0.0)

        val avgMileage = if (mileageValues.isNotEmpty()) {
            mileageValues.average()
        } else null

        val avgPrice = if (totalLiters > 0.0) totalSpend / totalLiters else null
        val avgCostPerKm = if (avgMileage != null && avgMileage > 0.0 && avgPrice != null) {
            avgPrice / avgMileage
        } else if (trackedKm > 1.0 && totalSpend > 0.0) {
            totalSpend / trackedKm
        } else null

        val estimatedRange = avgMileage?.let { it * tankCapacityLiters }

        val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val labelFmt = SimpleDateFormat("MMM", Locale.getDefault())
        val monthly = entries
            .groupBy { keyFmt.format(Date(it.timestampMillis)) }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (key, list) ->
                val sampleDate = Date(list.first().timestampMillis)
                MonthlyFuelStat(
                    monthKey = key,
                    label = labelFmt.format(sampleDate),
                    liters = list.sumOf { it.liters },
                    totalCost = list.sumOf { it.totalCost },
                    fillCount = list.size,
                )
            }

        return FuelSummaryStats(
            latestMileageKmPerL = mileageValues.lastOrNull(),
            averageMileageKmPerL = avgMileage,
            bestMileageKmPerL = mileageValues.maxOrNull(),
            totalLiters = totalLiters,
            totalSpend = totalSpend,
            totalTrackedKm = trackedKm,
            avgCostPerKm = avgCostPerKm,
            estimatedRangeKm = estimatedRange,
            avgPricePerLiter = avgPrice,
            monthlyStats = monthly,
        )
    }
}
