package com.openbeat.app.data

import kotlin.math.ln
import kotlin.math.roundToInt

/** The five sliders, in Hz. Phones have different bands, so these get mapped onto theirs. */
val EQ_FREQUENCIES = listOf(60, 230, 910, 3600, 14000)

/** How far a slider can go each way, in dB. */
const val EQ_MAX = 10

val EQ_FLAT = List(EQ_FREQUENCIES.size) { 0 }

enum class EqPreset(val label: String, val gains: List<Int>) {
    OFF("Off", EQ_FLAT),
    BASS("Bass boost", listOf(7, 4, 0, 0, 0)),
    TREBLE("Treble boost", listOf(0, 0, 0, 4, 7)),
    BOTH("Bass + treble", listOf(6, 3, -1, 3, 6)),
    VOCAL("Vocals", listOf(-2, 0, 4, 3, 0)),
}

/** The preset these slider positions match, or "Custom". */
fun eqLabel(gains: List<Int>): String = EqPreset.entries.firstOrNull { it.gains == gains }?.label ?: "Custom"

/** The wanted gain in dB at [hz]: a straight line between the two nearest sliders. */
fun eqGainAt(hz: Int, gains: List<Int>): Float {
    if (hz <= EQ_FREQUENCIES.first()) return gains.first().toFloat()
    if (hz >= EQ_FREQUENCIES.last()) return gains.last().toFloat()
    val upper = EQ_FREQUENCIES.indexOfFirst { it >= hz }
    val low = ln(EQ_FREQUENCIES[upper - 1].toDouble())
    val part = (ln(hz.toDouble()) - low) / (ln(EQ_FREQUENCIES[upper].toDouble()) - low)
    return (gains[upper - 1] + (gains[upper] - gains[upper - 1]) * part).toFloat()
}

/** [gainDb] as the phone wants it: in hundredths of a dB, within what it allows. */
fun millibels(gainDb: Float, min: Int, max: Int): Int = (gainDb * 100).roundToInt().coerceIn(min, max)

/** Reads saved slider positions. Anything broken means flat. */
fun parseEq(text: String?): List<Int> {
    val values = text?.split(",")?.mapNotNull { it.toIntOrNull() } ?: return EQ_FLAT
    return if (values.size == EQ_FREQUENCIES.size) values.map { it.coerceIn(-EQ_MAX, EQ_MAX) } else EQ_FLAT
}
