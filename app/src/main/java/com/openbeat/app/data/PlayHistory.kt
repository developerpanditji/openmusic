package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class PlayedSong(val song: Song, val playCount: Int, val lastPlayedAt: Long)

/** The history with one more play of [song] in it. Newest first. */
fun recordPlay(
    history: List<PlayedSong>,
    song: Song,
    now: Long,
    limit: Int = 100,
): List<PlayedSong> {
    val before = history.firstOrNull { it.song.id == song.id }?.playCount ?: 0
    val others = history.filterNot { it.song.id == song.id }
    return (listOf(PlayedSong(song, before + 1, now)) + others).take(limit)
}

fun recentSongs(history: List<PlayedSong>, limit: Int = 20): List<Song> =
    history.take(limit).map { it.song }

/** Most played first; the newer one wins a tie. */
fun topSongs(history: List<PlayedSong>, limit: Int = 3): List<Song> = history
    .sortedWith(compareByDescending<PlayedSong> { it.playCount }.thenByDescending { it.lastPlayedAt })
    .take(limit)
    .map { it.song }

fun topArtists(history: List<PlayedSong>, limit: Int = 2): List<String> = history
    .filter { it.song.artist.isNotBlank() }
    .groupBy { it.song.artist }
    .entries
    .sortedByDescending { entry -> entry.value.sumOf { it.playCount } }
    .take(limit)
    .map { it.key }

fun PlayedSong.toJson(): JSONObject = song.toJson()
    .put("playCount", playCount)
    .put("lastPlayedAt", lastPlayedAt)

fun playedSongFromJson(json: JSONObject) = PlayedSong(
    song = songFromJson(json),
    playCount = json.optInt("playCount", 1),
    lastPlayedAt = json.optLong("lastPlayedAt"),
)

/** Played songs, saved on the phone. */
class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("history", Context.MODE_PRIVATE)
    private val _history = MutableStateFlow(readList(prefs.getString(KEY, null), ::playedSongFromJson))
    val history: StateFlow<List<PlayedSong>> = _history.asStateFlow()

    fun record(song: Song) {
        val updated = recordPlay(_history.value, song, System.currentTimeMillis())
        _history.value = updated
        val array = JSONArray()
        updated.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun clear() {
        _history.value = emptyList()
        prefs.edit().remove(KEY).apply()
    }

    private companion object {
        const val KEY = "plays"
    }
}
