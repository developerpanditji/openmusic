package com.openbeat.app.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val MINUTE = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {
    private var pauses = 0
    private val atSongEnd = mutableListOf<Boolean>()

    private fun TestScope.timer() = SleepTimer(
        scope = backgroundScope,
        pause = { pauses++ },
        pauseAtSongEnd = { atSongEnd.add(it) },
    )

    @Test
    fun pausesOnceWhenTheTimeIsUpAndTurnsOff() = runTest {
        val timer = timer()
        timer.set(SleepOption.MIN_15)
        advanceTimeBy(15 * MINUTE - 1)
        runCurrent()
        assertEquals(0, pauses)
        assertEquals(SleepOption.MIN_15, timer.option.value)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, pauses)
        assertEquals(SleepOption.OFF, timer.option.value)

        advanceTimeBy(60 * MINUTE)
        runCurrent()
        assertEquals(1, pauses)
    }

    @Test
    fun choosingAgainReplacesTheEarlierCountdown() = runTest {
        val timer = timer()
        timer.set(SleepOption.MIN_15)
        advanceTimeBy(10 * MINUTE)
        timer.set(SleepOption.MIN_30)
        advanceTimeBy(10 * MINUTE)
        runCurrent()
        assertEquals(0, pauses)

        advanceTimeBy(20 * MINUTE)
        runCurrent()
        assertEquals(1, pauses)
    }

    @Test
    fun offCancelsTheCountdown() = runTest {
        val timer = timer()
        timer.set(SleepOption.MIN_15)
        timer.set(SleepOption.OFF)
        advanceTimeBy(60 * MINUTE)
        runCurrent()
        assertEquals(0, pauses)
    }

    @Test
    fun endOfSongAsksThePlayerToStopThereThenTurnsOff() = runTest {
        val timer = timer()
        timer.set(SleepOption.END_OF_SONG)
        assertEquals(true, atSongEnd.last())
        assertEquals(SleepOption.END_OF_SONG, timer.option.value)

        timer.onSongEndReached()
        assertEquals(false, atSongEnd.last())
        assertEquals(SleepOption.OFF, timer.option.value)
    }

    @Test
    fun aSongEndingDoesNotCancelAMinutesTimer() = runTest {
        val timer = timer()
        timer.set(SleepOption.MIN_30)
        timer.onSongEndReached()
        assertEquals(SleepOption.MIN_30, timer.option.value)

        advanceTimeBy(30 * MINUTE)
        runCurrent()
        assertEquals(1, pauses)
    }

    @Test
    fun switchingFromEndOfSongToMinutesStopsWatchingForTheEnd() = runTest {
        val timer = timer()
        timer.set(SleepOption.END_OF_SONG)
        timer.set(SleepOption.MIN_15)
        assertEquals(false, atSongEnd.last())
    }
}
