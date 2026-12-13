package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    @Test
    fun versionsAreComparedNumberByNumber() {
        assertTrue(isNewer("v1.10", "1.9"))
        assertTrue(isNewer("2.0", "1.10"))
        assertTrue(isNewer("1.9.1", "1.9"))
        assertFalse(isNewer("v1.9", "1.9"))
        assertFalse(isNewer("1.2", "1.10"))
    }

    private fun release(url: String) =
        """{"tag_name":"v1.10","assets":[{"browser_download_url":"$url"}]}"""

    @Test
    fun ourOwnApkIsRead() {
        val url = "https://github.com/developerpanditji/openmusic/releases/download/v1.10/OpenMusic.apk"
        assertEquals(Update("1.10", url), parseRelease(release(url)))
    }

    @Test
    fun anApkFromSomewhereElseIsRefused() {
        assertNull(parseRelease(release("https://example.com/OpenMusic.apk")))
        assertNull(parseRelease("not json"))
    }
}
