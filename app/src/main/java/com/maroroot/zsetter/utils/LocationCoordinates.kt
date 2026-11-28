package com.maroroot.zsetter.utils

import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos

object LocationCoordinates {
    private const val EARTH_RADIUS_METERS = 6_378_137.0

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

    /**
     * Applies independent, uniformly distributed east/north offsets. Randomization is
     * disabled in the polar region where longitude degrees collapse to a point.
     */
    fun randomNearby(
        latitude: Double,
        longitude: Double,
        random: Random = Random(),
        maxDistanceMeters: Double = 50.0,
    ): Pair<Double, Double> {
        if (!isValid(latitude, longitude) || !maxDistanceMeters.isFinite() || maxDistanceMeters <= 0.0) {
            return latitude to longitude
        }
        val latitudeRadians = Math.toRadians(latitude)
        val longitudeScale = abs(cos(latitudeRadians))
        if (longitudeScale < 0.01) return latitude to longitude

        val northMeters = (random.nextDouble() * 2.0 - 1.0) * maxDistanceMeters
        val eastMeters = (random.nextDouble() * 2.0 - 1.0) * maxDistanceMeters
        val candidateLat = latitude + Math.toDegrees(northMeters / EARTH_RADIUS_METERS)
        val candidateLng = longitude + Math.toDegrees(eastMeters / (EARTH_RADIUS_METERS * longitudeScale))
        return if (isValid(candidateLat, candidateLng)) candidateLat to candidateLng else latitude to longitude
    }
}
