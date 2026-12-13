package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A playlist you made. Songs keep the order you added them in. */
data class Playlist(val id: String, val name: String, val songs: List<Song>)

// All the changes below return a new list and leave the old one alone, so they are easy to test.

/** Trims the name and gives a blank one a default. */
fun cleanPlaylistName(name: String, fallback: String = "New playlist"): String =
    name.trim().ifEmpty { fallback }

fun List<Playlist>.withNew(id: String, name: String): List<Playlist> =
    this + Playlist(id, cleanPlaylistName(name), emptyList())

/** A playlist that arrives with its songs. Repeats are left out. */
fun List<Playlist>.withImported(id: String, name: String, songs: List<Song>): List<Playlist> =
    this + Playlist(id, cleanPlaylistName(name, "Imported playlist"), songs.distinctBy { it.id })

/** The playlist id inside a YouTube or YouTube Music link, or null if there is none. */
fun playlistIdFrom(text: String): String? =
    Regex("[?&]list=([A-Za-z0-9_-]+)").find(text)?.groupValues?.get(1)

fun List<Playlist>.renamed(id: String, name: String): List<Playlist> =
    map { if (it.id == id) it.copy(name = cleanPlaylistName(name, it.name)) else it }

fun List<Playlist>.without(id: String): List<Playlist> = filterNot { it.id == id }

/** Adds [song] at the end. A song already in the playlist is not added twice. */
fun List<Playlist>.withSong(id: String, song: Song): List<Playlist> = map {
    if (it.id == id && it.songs.none { s -> s.id == song.id }) it.copy(songs = it.songs + song) else it
}

fun List<Playlist>.withoutSong(id: String, songId: String): List<Playlist> = map {
    if (it.id == id) it.copy(songs = it.songs.filterNot { s -> s.id == songId }) else it
}

fun Playlist.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("songs", JSONArray().also { array -> songs.forEach { array.put(it.toJson()) } })

fun playlistFromJson(json: JSONObject) = Playlist(
    id = json.getString("id"),
    name = json.getString("name"),
    songs = readList(json.optJSONArray("songs")?.toString(), ::songFromJson),
)

/** Your playlists, saved on the phone. */
class PlaylistStore(context: Context) {
    private val prefs = context.getSharedPreferences("playlists", Context.MODE_PRIVATE)
    private val _playlists = MutableStateFlow(readList(prefs.getString(KEY, null), ::playlistFromJson))
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    /** Makes a playlist and returns its id, so a song can be added to it straight away. */
    fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        update { it.withNew(id, name) }
        return id
    }

    fun import(name: String, songs: List<Song>) =
        update { it.withImported(UUID.randomUUID().toString(), name, songs) }

    fun rename(id: String, name: String) = update { it.renamed(id, name) }
    fun delete(id: String) = update { it.without(id) }
    fun add(id: String, song: Song) = update { it.withSong(id, song) }
    fun remove(id: String, songId: String) = update { it.withoutSong(id, songId) }

    private fun update(change: (List<Playlist>) -> List<Playlist>) {
        val updated = change(_playlists.value)
        _playlists.value = updated
        val array = JSONArray()
        updated.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "playlists"
    }
}
