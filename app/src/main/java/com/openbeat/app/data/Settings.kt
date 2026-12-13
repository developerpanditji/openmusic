package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice(val label: String) {
    SYSTEM("Same as phone"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Which audio stream to play: the biggest one, or the smallest to save mobile data. */
enum class AudioQuality(val label: String) {
    BEST("Best quality"),
    DATA_SAVER("Data saver"),
}

/**
 * Picks one item by bitrate. Items with an unknown bitrate (0 or less) count as the smallest,
 * so "best" never lands on one when a known one exists.
 */
fun <T> pickByBitrate(items: List<T>, quality: AudioQuality, bitrate: (T) -> Int): T? = when (quality) {
    AudioQuality.BEST -> items.maxByOrNull(bitrate)
    AudioQuality.DATA_SAVER -> items.filter { bitrate(it) > 0 }.minByOrNull(bitrate) ?: items.firstOrNull()
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _theme = MutableStateFlow(
        ThemeChoice.entries.firstOrNull { it.name == prefs.getString(THEME, null) }
            ?: ThemeChoice.SYSTEM,
    )
    val theme: StateFlow<ThemeChoice> = _theme.asStateFlow()

    private val _quality = MutableStateFlow(
        AudioQuality.entries.firstOrNull { it.name == prefs.getString(QUALITY, null) }
            ?: AudioQuality.BEST,
    )
    val audioQuality: StateFlow<AudioQuality> = _quality.asStateFlow()

    private val _skipSilence = MutableStateFlow(prefs.getBoolean(SKIP_SILENCE, false))
    val skipSilence: StateFlow<Boolean> = _skipSilence.asStateFlow()

    private val _equalizer = MutableStateFlow(parseEq(prefs.getString(EQUALIZER, null)))
    /** Slider positions in dB, one for each of [EQ_FREQUENCIES]. */
    val equalizer: StateFlow<List<Int>> = _equalizer.asStateFlow()

    fun setEqualizer(gains: List<Int>) {
        _equalizer.value = gains
        prefs.edit().putString(EQUALIZER, gains.joinToString(",")).apply()
    }

    private val _autoplay = MutableStateFlow(prefs.getBoolean(AUTOPLAY, true))
    /** Add similar songs when the queue is about to run out. */
    val autoplay: StateFlow<Boolean> = _autoplay.asStateFlow()

    fun setAutoplay(on: Boolean) {
        _autoplay.value = on
        prefs.edit().putBoolean(AUTOPLAY, on).apply()
    }

    private val _updateAlerts = MutableStateFlow(prefs.getBoolean(UPDATE_ALERTS, true))
    /** Say when a new version of the app is out. */
    val updateAlerts: StateFlow<Boolean> = _updateAlerts.asStateFlow()

    fun setUpdateAlerts(on: Boolean) {
        _updateAlerts.value = on
        prefs.edit().putBoolean(UPDATE_ALERTS, on).apply()
    }

    /** True the first time it is called, so the notification question is asked only once. */
    fun firstTimeAskingToNotify(): Boolean {
        if (prefs.getBoolean(ASKED, false)) return false
        prefs.edit().putBoolean(ASKED, true).apply()
        return true
    }

    fun setTheme(choice: ThemeChoice) {
        _theme.value = choice
        prefs.edit().putString(THEME, choice.name).apply()
    }

    fun setAudioQuality(choice: AudioQuality) {
        _quality.value = choice
        prefs.edit().putString(QUALITY, choice.name).apply()
    }

    fun setSkipSilence(on: Boolean) {
        _skipSilence.value = on
        prefs.edit().putBoolean(SKIP_SILENCE, on).apply()
    }

    private companion object {
        const val THEME = "theme"
        const val QUALITY = "audio_quality"
        const val SKIP_SILENCE = "skip_silence"
        const val EQUALIZER = "equalizer"
        const val AUTOPLAY = "autoplay"
        const val UPDATE_ALERTS = "update_alerts"
        const val ASKED = "asked_to_notify"
    }
}
