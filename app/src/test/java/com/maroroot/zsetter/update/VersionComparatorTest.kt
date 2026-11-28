package com.maroroot.zsetter.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
    @Test
    fun detectsNewerVersions() {
        assertTrue(VersionComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("1.1", "1.0.9"))
        assertTrue(VersionComparator.isNewer("2.0.0", "1.9.9"))
    }

    @Test
    fun rejectsSameOlderAndMalformedVersions() {
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"))
        assertFalse(VersionComparator.isNewer("not-a-version", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.1.0", "broken"))
    }

    @Test
    fun handlesBuildAndPrereleaseSuffixes() {
        assertTrue(VersionComparator.isNewer("v1.1.0+7", "1.0.9"))
        assertFalse(VersionComparator.isNewer("1.1.0-beta.1", "1.1.0"))
        assertTrue(VersionComparator.isNewer("  v1.2.0-full  ", "1.1.9"))
    }

    @Test
    fun rejectsSignedEmptyAndOverflowingComponents() {
        assertFalse(VersionComparator.isNewer("+2.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("-2.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1..0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("2147483648.0", "1.0.0"))
    }
}
