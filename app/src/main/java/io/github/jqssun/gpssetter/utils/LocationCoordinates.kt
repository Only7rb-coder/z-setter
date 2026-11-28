package io.github.jqssun.gpssetter.utils

import java.util.Locale

object LocationCoordinates {
    fun isValid(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

    fun parse(value: String): Pair<Double, Double>? {
        val parts = value.split(',')
        if (parts.size != 2) return null
        val latitude = parts[0].trim().toDoubleOrNull() ?: return null
        val longitude = parts[1].trim().toDoubleOrNull() ?: return null
        return if (isValid(latitude, longitude)) latitude to longitude else null
    }

    fun format(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
}
