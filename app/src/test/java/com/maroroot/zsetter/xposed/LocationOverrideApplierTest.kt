package com.maroroot.zsetter.xposed

import android.location.Location
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [27])
class LocationOverrideApplierTest {
    @Test
    fun updatesDestinationWithoutMutatingSourceLocation() {
        val source = Location("gps").apply {
            latitude = 1.0
            longitude = 2.0
            accuracy = 3f
        }
        val destination = Location("gps")

        LocationOverrideApplier.apply(destination, source, 30.0, 31.0, 5f)

        assertEquals(30.0, destination.latitude, 0.0)
        assertEquals(31.0, destination.longitude, 0.0)
        assertEquals(5f, destination.accuracy, 0f)
        assertEquals(1.0, source.latitude, 0.0)
        assertEquals(2.0, source.longitude, 0.0)
        assertEquals(3f, source.accuracy, 0f)
    }
}
