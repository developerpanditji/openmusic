package com.openbeat.app

import com.openbeat.app.extractor.totalSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioDownloadTest {
    @Test
    fun theFullSizeComesAfterTheSlash() {
        assertEquals(5000L, totalSize("bytes 0-1023/5000"))
    }

    @Test
    fun aMissingOrUnknownSizeIsNull() {
        assertNull(totalSize(null))
        assertNull(totalSize("bytes 0-1023/*"))
        assertNull(totalSize("garbage"))
    }
}
