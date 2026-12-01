package com.openbeat.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SongJsonTest {
    @Test
    fun readsSongSavedByVersion1() {
        val saved = """{"id":"rtvL-4bx2eM","title":"Kishori","artist":"G","thumbnail":"https://x/y","duration":3061}"""
        assertEquals(
            Song("rtvL-4bx2eM", "Kishori", "G", "https://x/y", 3061),
            songFromJson(JSONObject(saved)),
        )
    }

    @Test
    fun roundTripsSongWithoutThumbnail() {
        val song = Song("a", "भजन", "", null, 0)
        assertEquals(song, songFromJson(JSONObject(song.toJson().toString())))
    }

    @Test
    fun skipsBrokenEntriesInsteadOfFailing() {
        val saved = """[{"title":"no id"},{"id":"a","title":"A"}, 5]"""
        assertEquals(listOf("a"), readList(saved, ::songFromJson).map { it.id })
        assertEquals(emptyList<Song>(), readList("not json", ::songFromJson))
    }
}
