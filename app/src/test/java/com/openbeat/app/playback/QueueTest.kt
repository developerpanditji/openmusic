package com.openbeat.app.playback

import com.openbeat.app.data.Song
import com.openbeat.app.ui.shareText
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueTest {
    @Test
    fun keysStayUniqueForRepeatsAndMissingIds() {
        val keys = queueKeys(listOf("q", "q", null, null, "r"))
        assertEquals(5, keys.toSet().size)
        assertEquals("q", keys.first())
    }

    @Test
    fun aSongKeepsItsKeyWhenOthersMoveAroundIt() {
        assertEquals(listOf("b", "a"), queueKeys(listOf("b", "a")))
    }

    @Test
    fun insertsAfterTheCurrentSong() {
        assertEquals(3, nextInsertIndex(currentIndex = 2, count = 5))
    }

    @Test
    fun insertsAtTheStartOfAnEmptyQueue() {
        assertEquals(0, nextInsertIndex(currentIndex = 0, count = 0))
    }

    @Test
    fun shareTextLinksToYouTubeMusic() {
        assertEquals(
            "Get Lucky – Daft Punk\nhttps://music.youtube.com/watch?v=abc",
            shareText(Song("abc", "Get Lucky", "Daft Punk", null, 1)),
        )
    }

    @Test
    fun shareTextLeavesOutAMissingArtist() {
        assertEquals(
            "Solo\nhttps://music.youtube.com/watch?v=x",
            shareText(Song("x", "Solo", "", null, 1)),
        )
    }
}
