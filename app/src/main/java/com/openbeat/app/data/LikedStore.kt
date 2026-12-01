package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Liked songs, saved on the phone as a JSON list. Newest first. */
class LikedStore(context: Context) {
    private val prefs = context.getSharedPreferences("liked_songs", Context.MODE_PRIVATE)
    private val _songs = MutableStateFlow(readList(prefs.getString(KEY, null), ::songFromJson))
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
        songs.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "songs"
    }
}
