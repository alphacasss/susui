package id.zoldy.susui.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {
    @Test fun parsesTags() {
        assertEquals(10100, Version.parseVersionCode("v1.1.0"))
        assertEquals(10000, Version.parseVersionCode("1.0.0"))
        assertEquals(20010, Version.parseVersionCode("v2.0.10"))
        assertEquals(10301, Version.parseVersionCode("v1.3.1"))
        assertEquals(-1, Version.parseVersionCode("v1.2"))
        assertEquals(-1, Version.parseVersionCode("abc"))
        assertEquals(-1, Version.parseVersionCode(null))
        assertEquals(-1, Version.parseVersionCode(""))
        assertEquals(-1, Version.parseVersionCode("v1.100.0"))
        assertEquals(-1, Version.parseVersionCode("v0.1.0"))
    }

    @Test fun isNewerComparesCodes() {
        assertTrue(Version.isNewer(10100, 10000))
        assertFalse(Version.isNewer(10000, 10000))
        assertFalse(Version.isNewer(10000, 10100))
        assertFalse(Version.isNewer(-1, 10000))
        assertFalse(Version.isNewer(10100, -1))
    }
}
