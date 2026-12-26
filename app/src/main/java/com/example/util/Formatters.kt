package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    fun duration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val minutes = (s % 3600L) / 60L
        val seconds = s % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun durationCompact(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val minutes = (s % 3600L) / 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            else -> "${s}s"
        }
    }

    fun distanceKm(meters: Double): String {
        val km = meters / 1000.0
        return String.format(Locale.US, if (km >= 100.0) "%.1f" else "%.2f", km)
    }

    fun speed(kmh: Double): String = String.format(Locale.US, "%.1f", kmh.coerceAtLeast(0.0))

    fun speedInt(kmh: Float): String = String.format(Locale.US, "%.0f", kmh.coerceAtLeast(0f))

    fun mileage(kmPerL: Double?): String =
        if (kmPerL != null && kmPerL.isFinite() && kmPerL > 0.0) {
            String.format(Locale.US, "%.1f", kmPerL)
        } else {
            "—"
        }

    fun currency(amount: Double, symbol: String): String =
        String.format(Locale.US, "%s%.2f", symbol, amount)

    fun dateShort(millis: Long): String =
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))

    fun dateTime(millis: Long): String =
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(millis))
}
