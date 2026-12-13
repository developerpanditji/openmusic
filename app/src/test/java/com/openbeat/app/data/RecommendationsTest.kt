package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationsTest {
    private fun song(id: String, title: String = "Song $id", artist: String = "Artist $id", seconds: Long = 200) =
        Song(id, title, artist, null, seconds)

    private fun ids(songs: List<Song>) = songs.map { it.id }

    @Test
    fun aSongSimilarToMoreOfYourSongsComesFirst() {
        val mixes = listOf(listOf(song("a"), song("b")), listOf(song("c"), song("b")))
        assertEquals("b", rankRecommendations(mixes, emptyList()).first().id)
    }

    @Test
    fun otherwiseTheEarlierOneWins() {
        val mixes = listOf(listOf(song("a"), song("b")))
        assertEquals(listOf("a", "b"), ids(rankRecommendations(mixes, emptyList())))
    }

    @Test
    fun songsYouKnowAreLeftOutEvenWhenUploadedAgain() {
        val known = listOf(song("x", title = "Darkhaast (Official Video)"))
        val mixes = listOf(listOf(song("x"), song("y", title = "DARKHAAST | Arijit Singh"), song("z")))
        assertEquals(listOf("z"), ids(rankRecommendations(mixes, known)))
    }

    @Test
    fun clipsAndLongCompilationsAreLeftOut() {
        val mixes = listOf(listOf(song("a", seconds = 30), song("b", seconds = 20_000), song("c")))
        assertEquals(listOf("c"), ids(rankRecommendations(mixes, emptyList())))
    }

    @Test
    fun oneArtistCannotTakeOver() {
        val mix = (1..6).map { song("$it", artist = "Same") }
        assertEquals(3, rankRecommendations(listOf(mix), emptyList()).size)
    }

    @Test
    fun hindiTitlesStayDifferent() {
        val mixes = listOf(listOf(song("a", title = "शिव अमृतवाणी"), song("b", title = "हनुमान चालीसा")))
        assertEquals(2, rankRecommendations(mixes, emptyList()).size)
    }

    @Test
    fun seedsAreNotRepeatedAndAreLimited() {
        val history = (1..10).map { PlayedSong(song("$it"), it, it.toLong()) }
        val seeds = pickSeeds(history, listOf(song("10"), song("99")))
        assertEquals(seeds.size, seeds.distinctBy { it.id }.size)
        assertEquals(true, seeds.size <= 6)
    }

    @Test
    fun leavingEarlyForALaterSongIsASkip() {
        assertEquals(true, isSkip(0, 1, 5_000))
        assertEquals(false, isSkip(0, 1, 90_000))
        assertEquals(false, isSkip(2, 1, 5_000))
    }

    @Test
    fun hearingASongToTheEndForgivesASkip() {
        val skips = Skips().skipped(song("a")).skipped(song("a")).finished(song("a"))
        assertEquals(1, skips.ofSong(song("a")))
        assertEquals(0, skips.finished(song("a")).finished(song("a")).ofSong(song("a")))
    }

    @Test
    fun aSongSkippedOnceRanksLowerAndTwiceIsGone() {
        val mixes = listOf(listOf(song("a"), song("b")))
        val once = Skips().skipped(song("a"))
        assertEquals(listOf("b", "a"), ids(rankRecommendations(mixes, emptyList(), skips = once)))
        assertEquals(listOf("b"), ids(rankRecommendations(mixes, emptyList(), skips = once.skipped(song("a")))))
    }

    @Test
    fun anArtistYouKeepSkippingRanksLower() {
        val skips = (1..3).fold(Skips()) { s, i -> s.skipped(song("old$i", artist = "Loud")) }
        val mixes = listOf(listOf(song("a", artist = "Loud"), song("b")))
        assertEquals(listOf("b", "a"), ids(rankRecommendations(mixes, emptyList(), skips = skips)))
    }

    @Test
    fun devotionalSongsAreSpottedInEnglishAndHindi() {
        assertEquals(true, isDevotional(song("a", title = "Shiv Amritvaani")))
        assertEquals(true, isDevotional(song("b", title = "हनुमान चालीसा")))
        assertEquals(false, isDevotional(song("c", title = "Drama Queen")))
    }

    @Test
    fun shelvesAreABhajanMixThenBecauseYouPlayed() {
        val seed = song("s", title = "Ram Bhajan (Official)")
        val mix = listOf(song("1", title = "Krishna Aarti"), song("2", title = "Shiv Bhajan"), song("3", title = "Ambe Mantra"))
        val shelves = buildShelves(listOf(seed), mapOf("s" to mix), listOf(seed))
        assertEquals(listOf("Your bhajan mix", "Because you played Ram Bhajan"), shelves.map { it.title })
    }

    @Test
    fun aShelfWithHardlyAnythingIsLeftOut() {
        val seed = song("s")
        assertEquals(emptyList<Shelf>(), buildShelves(listOf(seed), mapOf("s" to listOf(song("1"))), listOf(seed)))
    }
}
