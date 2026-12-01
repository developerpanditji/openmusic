package com.openbeat.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Every colour the app uses. There is one set for light mode and one for dark mode. */
data class Palette(
    val background: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    /** The mini player and the highlighted song. */
    val bar: Color,
    val barMuted: Color,
    val barTrack: Color,
    /** The full player screen. */
    val player: Color,
    val playerButton: Color,
    val playerMuted: Color,
    val playerTrack: Color,
    /** Menus and the queue. */
    val sheet: Color,
    val handle: Color,
    val error: Color,
)

val Lilac = Palette(
    background = Color(0xFFF5F4FB),
    surface = Color(0xFFFFFFFF),
    text = Color(0xFF1B1530),
    muted = Color(0xFF554E70),
    accent = Color(0xFF4B2FD1),
    onAccent = Color(0xFFFFFFFF),
    bar = Color(0xFFE2DBFF),
    barMuted = Color(0xFF43386B),
    barTrack = Color(0xFFBFB2F5),
    player = Color(0xFFE9E3FF),
    playerButton = Color(0xFFFFFFFF),
    playerMuted = Color(0xFF43386B),
    playerTrack = Color(0xFFC3B6F7),
    sheet = Color(0xFFFFFFFF),
    handle = Color(0xFFC9C3DD),
    error = Color(0xFFB3261E),
)

val Ember = Palette(
    background = Color(0xFF1A100E),
    surface = Color(0xFF2F1E19),
    text = Color(0xFFFFF6F2),
    muted = Color(0xFFD5B8AE),
    accent = Color(0xFFFFB347),
    onAccent = Color(0xFF2A1400),
    bar = Color(0xFF5C2B1C),
    barMuted = Color(0xFFF5D6CB),
    barTrack = Color(0xFF8A4B39),
    player = Color(0xFF4A1F16),
    playerButton = Color(0xFF6A3123),
    playerMuted = Color(0xFFF0D0C4),
    playerTrack = Color(0xFF7C4233),
    sheet = Color(0xFF250F0A),
    handle = Color(0xFF7C5548),
    error = Color(0xFFFFB4AB),
)
