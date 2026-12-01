package com.openbeat.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun morningIsFiveToNoon() {
        assertEquals("Good morning", greeting(5))
        assertEquals("Good morning", greeting(11))
        assertEquals("सुप्रभात", greetingHindi(8))
    }

    @Test
    fun afternoonIsNoonToFive() {
        assertEquals("Good afternoon", greeting(12))
        assertEquals("Good afternoon", greeting(16))
        assertEquals("शुभ दोपहर", greetingHindi(14))
    }

    @Test
    fun eveningIsFiveToNine() {
        assertEquals("Good evening", greeting(17))
        assertEquals("Good evening", greeting(20))
        assertEquals("शुभ संध्या", greetingHindi(19))
    }

    @Test
    fun nightIsNineToFive() {
        listOf(21, 23, 0, 2, 4).forEach {
            assertEquals("Good night", greeting(it))
            assertEquals("शुभ रात्रि", greetingHindi(it))
        }
    }
}
