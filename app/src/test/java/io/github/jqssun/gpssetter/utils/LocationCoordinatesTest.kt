package io.github.jqssun.gpssetter.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun parsesCoordinatePair() {
        assertEquals(40.7128 to -74.006, LocationCoordinates.parse("40.7128, -74.0060"))
        assertNull(LocationCoordinates.parse("91.0, 20.0"))
        assertNull(LocationCoordinates.parse("New York"))
    }
}
