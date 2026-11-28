package com.maroroot.zsetter.xposed

import android.location.Location
import android.os.Build
import android.os.Bundle

/** Copies location metadata without calling the hooked Location.set(Location) method. */
object LocationOverrideApplier {
    fun apply(
        destination: Location,
        source: Location,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
    ) {
        destination.provider = source.provider
        destination.time = source.time
        destination.elapsedRealtimeNanos = source.elapsedRealtimeNanos
        copyAccuracy(destination, source)
        copyAltitude(destination, source)
        copySpeed(destination, source)
        copyBearing(destination, source)
        copyVerticalAccuracy(destination, source)
        copySpeedAccuracy(destination, source)
        copyBearingAccuracy(destination, source)
        destination.extras = source.extras?.let(::Bundle)

        destination.latitude = latitude
        destination.longitude = longitude
        destination.altitude = 0.0
        destination.speed = 0f
        destination.accuracy = accuracy
        destination.speedAccuracyMetersPerSecond = 0f
    }

    private fun copyAccuracy(destination: Location, source: Location) {
        if (source.hasAccuracy()) destination.accuracy = source.accuracy else destination.removeAccuracy()
    }

    private fun copyAltitude(destination: Location, source: Location) {
        if (source.hasAltitude()) destination.altitude = source.altitude else destination.removeAltitude()
    }

    private fun copySpeed(destination: Location, source: Location) {
        if (source.hasSpeed()) destination.speed = source.speed else destination.removeSpeed()
    }

    private fun copyBearing(destination: Location, source: Location) {
        if (source.hasBearing()) destination.bearing = source.bearing else destination.removeBearing()
    }

    private fun copyVerticalAccuracy(destination: Location, source: Location) {
        if (source.hasVerticalAccuracy()) {
            destination.verticalAccuracyMeters = source.verticalAccuracyMeters
        } else if (Build.VERSION.SDK_INT >= 33) {
            destination.removeVerticalAccuracy()
        }
    }

    private fun copySpeedAccuracy(destination: Location, source: Location) {
        if (source.hasSpeedAccuracy()) {
            destination.speedAccuracyMetersPerSecond = source.speedAccuracyMetersPerSecond
        } else if (Build.VERSION.SDK_INT >= 33) {
            destination.removeSpeedAccuracy()
        }
    }

    private fun copyBearingAccuracy(destination: Location, source: Location) {
        if (source.hasBearingAccuracy()) {
            destination.bearingAccuracyDegrees = source.bearingAccuracyDegrees
        } else if (Build.VERSION.SDK_INT >= 33) {
            destination.removeBearingAccuracy()
        }
    }
}
