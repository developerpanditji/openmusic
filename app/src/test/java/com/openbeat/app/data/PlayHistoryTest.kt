package com.openbeat.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayHistoryTest {
    private val a = Song("a", "A", "Alpha", null, 1)
    private val b = Song("b", "B", "Beta", null, 1)
    private val c = Song("c", "C", "", null, 1)

    private fun plays(vararg songs: Song): List<PlayedSong> =
        songs.foldIndexed(emptyList()) { i, history, song -> recordPlay(history, song, i.toLong()) }

    @Test
    fun replayIsOneEntryAndMovesToTheFront() {
        val history = plays(a, b, a)
        assertEquals(listOf("a", "b"), recentSongs(history).map { it.id })
        assertEquals(2, history.first().playCount)
    }

    @Test
    fun historyKeepsOnlyTheNewest() {
        val history = recordPlay(recordPlay(recordPlay(emptyList(), a, 1, 2), b, 2, 2), c, 3, 2)
        assertEquals(listOf("c", "b"), recentSongs(history).map { it.id })
    }

    @Test
    fun topSongsAreByPlayCountThenNewest() {
        assertEquals(listOf("a", "c", "b"), topSongs(plays(a, a, b, c)).map { it.id })
    }

    @Test
    fun topArtistsAddUpTheirSongsAndSkipBlankNames() {
        val a2 = a.copy(id = "a2")
        assertEquals(listOf("Alpha", "Beta"), topArtists(plays(c, c, c, b, a, a2)))
    }

    @Test
    fun emptyHistoryHasNoTiles() {
        assertTrue(topSongs(emptyList()).isEmpty())
        assertTrue(topArtists(emptyList()).isEmpty())
    }

    @Test
    fun playedSongSurvivesSaving() {
        val entry = PlayedSong(a, 3, 42)
        assertEquals(entry, playedSongFromJson(JSONObject(entry.toJson().toString())))
    }

    @Test
    fun searchesAreTrimmedDedupedAndCapped() {
        assertEquals(listOf("Queen", "bhajan"), addSearch(listOf("queen", "bhajan"), " Queen "))
        assertEquals(listOf("x"), addSearch(listOf("x"), "   "))
        assertEquals(listOf("c", "a"), addSearch(listOf("a", "b"), "c", limit = 2))
    }
}
