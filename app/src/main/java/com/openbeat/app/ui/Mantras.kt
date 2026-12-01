package com.openbeat.app.ui

/** The mantras shown at the top of Home, after the greeting. */
object Mantras {
    /** How long the greeting stays before the mantras start to flow. */
    const val GREETING_MILLIS = 30_000L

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
