package com.openbeat.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun morningIsFiveToNoon() {
        assertEquals("Good morning", greeting(5))
        assertEquals("Good morning", greeting(11))
    }

    @Test
    fun afternoonIsNoonToFive() {
        assertEquals("Good afternoon", greeting(12))
        assertEquals("Good afternoon", greeting(16))
    }

    @Test
    fun eveningCoversTheRestIncludingTheNight() {
        listOf(17, 23, 0, 4).forEach { assertEquals("Good evening", greeting(it)) }
    }
}
