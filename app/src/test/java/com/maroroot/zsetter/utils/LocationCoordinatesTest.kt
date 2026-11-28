package com.maroroot.zsetter.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.Random

class LocationCoordinatesTest {
    @Test
    fun acceptsWorldBounds() {
        assertTrue(LocationCoordinates.isValid(-90.0, -180.0))
        assertTrue(LocationCoordinates.isValid(90.0, 180.0))
    }

    @Test
    fun rejectsInvalidCoordinates() {
        assertFalse(LocationCoordinates.isValid(90.1, 0.0))
        assertFalse(LocationCoordinates.isValid(0.0, -180.1))
        assertFalse(LocationCoordinates.isValid(Double.NaN, 0.0))
        assertFalse(LocationCoordinates.isValid(0.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun parsesCoordinatePairAndWhitespace() {
        assertEquals(40.7128 to -74.006, LocationCoordinates.parse(" 40.7128 , -74.0060 "))
        assertEquals(0.0 to 0.0, LocationCoordinates.parse("0,0"))
    }

    @Test
    fun rejectsMalformedOrNonFiniteCoordinatePairs() {
        assertNull(LocationCoordinates.parse("91.0, 20.0"))
        assertNull(LocationCoordinates.parse("New York"))
        assertNull(LocationCoordinates.parse("1,2,3"))
        assertNull(LocationCoordinates.parse("NaN, 20"))
        assertNull(LocationCoordinates.parse("10, Infinity"))
    }

    @Test
    fun formatsWithStableLocaleAndPrecision() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("40.712800, -74.006000", LocationCoordinates.format(40.7128, -74.006))
            assertEquals("0.000000, 0.000000", LocationCoordinates.format(0.0, 0.0))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun randomNearbyStaysWithinFiftyMeterBounds() {
        val random = Random(7)
        repeat(250) {
            val result = LocationCoordinates.randomNearby(40.7128, -74.006, random)
            assertTrue(LocationCoordinates.isValid(result.first, result.second))
            assertTrue(Math.abs(result.first - 40.7128) <= 0.00045)
            assertTrue(Math.abs(result.second + 74.006) <= 0.00060)
        }
    }

    @Test
    fun randomNearbyUsesSafeFallbackAtPoles() {
        assertEquals(90.0 to 120.0, LocationCoordinates.randomNearby(90.0, 120.0, Random(1)))
        assertEquals(-90.0 to -120.0, LocationCoordinates.randomNearby(-90.0, -120.0, Random(1)))
        assertEquals(89.5 to 120.0, LocationCoordinates.randomNearby(89.5, 120.0, Random(1)))
    }

    @Test
    fun randomNearbyRejectsInvalidRadiusWithoutMoving() {
        assertEquals(10.0 to 20.0, LocationCoordinates.randomNearby(10.0, 20.0, Random(1), 0.0))
        assertEquals(10.0 to 20.0, LocationCoordinates.randomNearby(10.0, 20.0, Random(1), Double.NaN))
    }
}
