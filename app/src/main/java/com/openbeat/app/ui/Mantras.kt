package com.openbeat.app.ui

/** What the top of Home shows, in order: English greeting, Hindi greeting, then the mantras. */
enum class TopLine { ENGLISH, HINDI, MANTRAS }

/** The mantras shown at the top of Home, after the greetings. */
object Mantras {
    /** How long the English greeting stays, then the Hindi one, before the mantras flow. */
    const val ENGLISH_MILLIS = 10_000L
    const val HINDI_MILLIS = 10_000L

    val ALL = listOf(
        "ॐ श्री गणेशाय नमः॥",
        "ॐ ऐं ह्रीं क्लीं चामुण्डायै विच्चे॥",
        "ॐ नमो भगवते वासुदेवाय॥",
        "ॐ नमः शिवाय॥",
        "ॐ श्री हनुमते नमः॥",
    )

    const val SEPARATOR = "   •   "

    /** Every mantra, in order, on one line that flows past and starts again. */
    fun line(): String = ALL.joinToString(SEPARATOR)
}
