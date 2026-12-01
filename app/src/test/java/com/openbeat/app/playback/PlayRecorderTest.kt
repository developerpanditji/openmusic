package com.openbeat.app.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayRecorderTest {
    private val recorder = PlayRecorder()

    @Test
    fun countsASongWhenItStartsSounding() {
        assertTrue(recorder.isNewPlay(isPlaying = true, entry = "1"))
    }

    @Test
    fun aSongThatNeverPlaysIsNotCounted() {
        assertFalse(recorder.isNewPlay(isPlaying = false, entry = "1"))
    }

    @Test
    fun pausingAndResumingDoesNotCountTwice() {
        recorder.isNewPlay(true, "1")
        assertFalse(recorder.isNewPlay(false, "1"))
        assertFalse(recorder.isNewPlay(true, "1"))
    }

    @Test
    fun theNextQueueEntryCountsEvenIfItIsTheSameSong() {
        recorder.isNewPlay(true, "1")
        assertTrue(recorder.isNewPlay(true, "2"))
    }

    @Test
    fun nothingPlayingIsNotCounted() {
        assertFalse(recorder.isNewPlay(true, null))
    }
}
