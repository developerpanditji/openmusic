package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Liked songs, saved on the phone as a JSON list. Newest first. */
class LikedStore(context: Context) {
    private val prefs = context.getSharedPreferences("liked_songs", Context.MODE_PRIVATE)
    private val _songs = MutableStateFlow(load())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    fun toggle(song: Song) {
        val current = _songs.value
        val updated = if (current.any { it.id == song.id }) {
            current.filterNot { it.id == song.id }
        } else {
            listOf(song) + current
        }
        _songs.value = updated
        save(updated)
    }

    private fun save(songs: List<Song>) {
        val array = JSONArray()
        songs.forEach { song ->
            array.put(
                JSONObject()
                    .put("id", song.id)
                    .put("title", song.title)
                    .put("artist", song.artist)
                    .put("thumbnail", song.thumbnailUrl)
                    .put("duration", song.durationSeconds),
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private fun load(): List<Song> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        List(array.length()) { i ->
            val json = array.getJSONObject(i)
            Song(
                id = json.getString("id"),
                title = json.getString("title"),
                artist = json.optString("artist"),
                thumbnailUrl = json.optString("thumbnail").ifEmpty { null },
                durationSeconds = json.optLong("duration"),
            )
        }
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY = "songs"
    }
}
