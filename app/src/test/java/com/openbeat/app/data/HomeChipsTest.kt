package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeChipsTest {
    private fun song(artist: String, title: String = "Song") = Song(artist + title, title, artist, null, 200)

    @Test
    fun aNewUserGetsTheStarters() {
        assertEquals(listOf("Bhajan", "Punjabi", "Lo-fi", "Workout"), homeChips(emptyList(), emptyList()))
    }

    @Test
    fun searchesAndListeningTakeTurnsNewestFirst() {
        val chips = homeChips(listOf("arijit", "ram"), listOf(song("Alka Yagnik"), song("Jagjit Singh")))
        assertEquals(listOf("arijit", "Alka Yagnik", "ram", "Jagjit Singh"), chips)
    }

    @Test
    fun repeatsAreShownOnce() {
        val chips = homeChips(listOf("arijit singh"), listOf(song("Arijit Singh"), song("Arijit Singh", "Other")))
        assertEquals(1, chips.count { it.equals("arijit singh", ignoreCase = true) })
    }

    @Test
    fun aRecordLabelIsReplacedByTheSongName() {
        assertEquals("Ram Aayenge", chipFor(song("T-Series Bhakti Sagar", "Ram Aayenge (Lyrical) | Jubin")))
    }

    @Test
    fun theRowIsNeverTooLong() {
        val searches = (1..20).map { "search $it" }
        assertEquals(8, homeChips(searches, emptyList()).size)
    }
}
