package com.openbeat.app.data

import android.content.Context
import org.json.JSONObject

/** Leaving a song this early counts as not wanting it. */
private const val SKIP_WITHIN_MILLIS = 30_000L

/** Moving on to a later song soon after one started. Going back to an earlier one doesn't count. */
fun isSkip(fromIndex: Int, toIndex: Int, playedMillis: Long): Boolean =
    toIndex > fromIndex && playedMillis < SKIP_WITHIN_MILLIS

/** How often songs and artists were skipped. Hearing one to the end forgives a skip. */
data class Skips(
    val songs: Map<String, Int> = emptyMap(),
    val artists: Map<String, Int> = emptyMap(),
) {
    fun skipped(song: Song) = Skips(songs.plus1(song.id, 1), artists.plus1(song.artist.lowercase(), 1))
    fun finished(song: Song) = Skips(songs.plus1(song.id, -1), artists.plus1(song.artist.lowercase(), -1))

    fun ofSong(song: Song) = songs[song.id] ?: 0
    fun ofArtist(song: Song) = artists[song.artist.lowercase()] ?: 0

    private fun Map<String, Int>.plus1(key: String, change: Int): Map<String, Int> {
        val value = (this[key] ?: 0) + change
        return if (value <= 0) this - key else this + (key to value)
    }
}

/** Skips, saved on the phone. */
class SkipStore(context: Context) {
    private val prefs = context.getSharedPreferences("skips", Context.MODE_PRIVATE)

    var skips: Skips = Skips(read(SONGS), read(ARTISTS))
        private set

    fun skipped(song: Song) = save(skips.skipped(song))
    fun finished(song: Song) = save(skips.finished(song))
    fun clear() = save(Skips())

    private fun read(key: String): Map<String, Int> = runCatching {
        val json = JSONObject(prefs.getString(key, "{}")!!)
        json.keys().asSequence().associateWith { json.getInt(it) }
    }.getOrDefault(emptyMap())

    private fun save(updated: Skips) {
        skips = updated
        prefs.edit()
            .putString(SONGS, JSONObject(updated.songs).toString())
            .putString(ARTISTS, JSONObject(updated.artists).toString())
            .apply()
    }

    private companion object {
        const val SONGS = "songs"
        const val ARTISTS = "artists"
    }
}
