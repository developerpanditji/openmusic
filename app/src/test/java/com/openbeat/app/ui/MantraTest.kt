package com.openbeat.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MantraTest {
    @Test
    fun mantrasAreTheOnesTheOwnerGaveInTheirOrder() {
        assertEquals(
            listOf(
                "ॐ श्री गणेशाय नमः॥",
                "ॐ ऐं ह्रीं क्लीं चामुण्डायै विच्चे॥",
                "ॐ नमो भगवते वासुदेवाय॥",
                "ॐ नमः शिवाय॥",
                "ॐ श्री हनुमते नमः॥",
            ),
            Mantras.ALL,
        )
    }

    @Test
    fun theFlowingLineHasEveryMantraOnceInOrder() {
        val line = Mantras.line()
        var from = 0
        Mantras.ALL.forEach { mantra ->
            val at = line.indexOf(mantra, from)
            assert(at >= from) { "$mantra is missing or out of order" }
            from = at + mantra.length
        }
        assertEquals(Mantras.ALL.size, line.split(Mantras.SEPARATOR).size)
    }

    @Test
    fun englishGreetingThenHindiThenMantras() {
        assertEquals(10_000L, Mantras.ENGLISH_MILLIS)
        assertEquals(10_000L, Mantras.HINDI_MILLIS)
        assertEquals(listOf(TopLine.ENGLISH, TopLine.HINDI, TopLine.MANTRAS), TopLine.values().toList())
    }
}
