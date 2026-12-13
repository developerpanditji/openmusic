package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerTest {
    private val gains = listOf(10, 0, -4, 0, 6)

    @Test
    fun aSliderFrequencyGetsThatSlidersGain() {
        EQ_FREQUENCIES.forEachIndexed { i, hz -> assertEquals(gains[i].toFloat(), eqGainAt(hz, gains), 0.01f) }
    }

    @Test
    fun beyondTheEndsTheEndSliderCounts() {
        assertEquals(10f, eqGainAt(20, gains), 0.01f)
        assertEquals(6f, eqGainAt(20_000, gains), 0.01f)
    }

    @Test
    fun betweenTwoSlidersTheGainIsBetweenThem() {
        val middle = eqGainAt(120, gains)
        assertTrue(middle > 0f && middle < 10f)
    }

    @Test
    fun millibelsStayInThePhonesRange() {
        assertEquals(700, millibels(7f, -1500, 1500))
        assertEquals(1200, millibels(14f, -1200, 1200))
    }

    @Test
    fun savedValuesAreReadBackAndBrokenOnesAreFlat() {
        assertEquals(gains, parseEq("10,0,-4,0,6"))
        assertEquals(EQ_FLAT, parseEq("1,2"))
        assertEquals(EQ_FLAT, parseEq(null))
    }

    @Test
    fun slidersThatMatchNoPresetAreCustom() {
        assertEquals("Off", eqLabel(EQ_FLAT))
        assertEquals("Custom", eqLabel(gains))
    }
}
