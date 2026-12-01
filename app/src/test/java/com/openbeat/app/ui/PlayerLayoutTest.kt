package com.openbeat.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The player has to fit tall phones, small phones and phones held sideways. */
class PlayerLayoutTest {
    @Test
    fun tallScreensPreviewTwoComingSongs() = assertEquals(2, previewRows(900))

    @Test
    fun smallScreensPreviewOne() = assertEquals(1, previewRows(640))

    @Test
    fun aPhoneHeldSidewaysPutsTheArtworkBesideTheControls() {
        assertTrue(isSideways(widthDp = 915, heightDp = 411))
        assertTrue(isSideways(widthDp = 640, heightDp = 360))
    }

    @Test
    fun uprightPhonesAndTabletsKeepTheTallLayout() {
        assertFalse(isSideways(widthDp = 411, heightDp = 915))
        assertFalse(isSideways(widthDp = 360, heightDp = 640))
        assertFalse(isSideways(widthDp = 1280, heightDp = 800))
    }
}
