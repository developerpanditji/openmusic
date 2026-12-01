package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioQualityTest {
    private val rates = listOf(128, 0, 50, 160)

    @Test
    fun bestIsTheBiggest() {
        assertEquals(160, pickByBitrate(rates, AudioQuality.BEST) { it })
    }

    @Test
    fun dataSaverIsTheSmallestKnownOne() {
        assertEquals(50, pickByBitrate(rates, AudioQuality.DATA_SAVER) { it })
    }

    @Test
    fun dataSaverStillPlaysWhenNoBitrateIsKnown() {
        assertEquals(0, pickByBitrate(listOf(0, 0), AudioQuality.DATA_SAVER) { it })
    }

    @Test
    fun nothingToPickFromGivesNull() {
        assertNull(pickByBitrate(emptyList<Int>(), AudioQuality.BEST) { it })
    }
}
