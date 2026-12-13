package com.openbeat.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistsTest {
    private fun song(id: String) = Song(id, "Song $id", "Artist", null, 100)

    @Test
    fun aNewPlaylistIsEmptyAndHasTheTrimmedName() {
        val list = emptyList<Playlist>().withNew("a", "  Bhajans  ")
        assertEquals(listOf(Playlist("a", "Bhajans", emptyList())), list)
    }

    @Test
    fun aBlankNameGetsADefault() {
        assertEquals("New playlist", emptyList<Playlist>().withNew("a", "   ").single().name)
    }

    @Test
    fun songsAreAddedAtTheEndAndNeverTwice() {
        val list = emptyList<Playlist>().withNew("a", "Mix")
            .withSong("a", song("1")).withSong("a", song("2")).withSong("a", song("1"))
        assertEquals(listOf("1", "2"), list.single().songs.map { it.id })
    }

    @Test
    fun addingToAnotherPlaylistLeavesTheFirstAlone() {
        val list = emptyList<Playlist>().withNew("a", "A").withNew("b", "B").withSong("b", song("1"))
        assertEquals(0, list[0].songs.size)
        assertEquals(1, list[1].songs.size)
    }

    @Test
    fun removingASongKeepsTheRest() {
        val list = emptyList<Playlist>().withNew("a", "A")
            .withSong("a", song("1")).withSong("a", song("2")).withoutSong("a", "1")
        assertEquals(listOf("2"), list.single().songs.map { it.id })
    }

    @Test
    fun renamingWithABlankNameKeepsTheOldName() {
        val list = emptyList<Playlist>().withNew("a", "Old").renamed("a", "  ")
        assertEquals("Old", list.single().name)
        assertEquals("New", list.renamed("a", "New").single().name)
    }

    @Test
    fun anImportedPlaylistDropsRepeatedSongs() {
        val list = emptyList<Playlist>().withImported("a", " ", listOf(song("1"), song("2"), song("1")))
        assertEquals("Imported playlist", list.single().name)
        assertEquals(listOf("1", "2"), list.single().songs.map { it.id })
    }

    @Test
    fun theIdIsFoundInSharedPlaylistLinks() {
        assertEquals("PLab_c-1", playlistIdFrom("https://music.youtube.com/playlist?list=PLab_c-1&si=xyz"))
        assertEquals("PL9", playlistIdFrom("Listen: https://www.youtube.com/watch?v=abc&list=PL9"))
        assertEquals(null, playlistIdFrom("https://music.youtube.com/watch?v=abc"))
    }

    @Test
    fun deletingRemovesOnlyThatPlaylist() {
        val list = emptyList<Playlist>().withNew("a", "A").withNew("b", "B").without("a")
        assertEquals(listOf("b"), list.map { it.id })
    }
}
