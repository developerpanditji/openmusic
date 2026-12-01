package com.openbeat.app.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SleepOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_60("60 minutes", 60),
    END_OF_SONG("End of song", null),
}

/**
 * Stops the music later. It lives in the playback service, so it keeps working when the
 * app's screens are closed.
 */
class SleepTimer(
    private val scope: CoroutineScope,
    private val pause: () -> Unit,
    private val pauseAtSongEnd: (Boolean) -> Unit,
) {
    private val _option = MutableStateFlow(SleepOption.OFF)
    val option: StateFlow<SleepOption> = _option.asStateFlow()

    private var countdown: Job? = null

    fun set(option: SleepOption) {
        countdown?.cancel()
        _option.value = option
        pauseAtSongEnd(option == SleepOption.END_OF_SONG)
        val minutes = option.minutes ?: return
        countdown = scope.launch {
            delay(minutes * 60_000L)
            pause()
            _option.value = SleepOption.OFF
        }
    }

    /** The player calls this when it reaches the end of a song and stops there. */
    fun onSongEndReached() {
        if (_option.value == SleepOption.END_OF_SONG) set(SleepOption.OFF)
    }
}
