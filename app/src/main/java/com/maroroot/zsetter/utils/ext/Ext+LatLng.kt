package com.maroroot.zsetter.utils.ext

import android.content.Context
import android.location.Geocoder
import com.maroroot.zsetter.ui.CustomLatLng
import com.maroroot.zsetter.utils.LocationCoordinates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Locale

@Suppress("DEPRECATION")
suspend fun CustomLatLng.getAddress(context: Context): String = withContext(Dispatchers.IO) {
    val fallback = LocationCoordinates.format(latitude, longitude)
    if (!Geocoder.isPresent()) return@withContext fallback
    try {
        Geocoder(context, Locale.getDefault())
            .getFromLocation(latitude, longitude, 1)
            ?.firstOrNull()
            ?.getAddressLine(0)
            ?: fallback
    } catch (error: Exception) {
        Timber.w(error, "Reverse geocoding failed")
        fallback
    }
}
