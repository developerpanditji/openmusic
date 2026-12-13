package com.openbeat.app.data

import android.content.Context
import android.util.Log
import com.openbeat.app.extractor.YouTubeMusic
import com.openbeat.app.extractor.downloadAudio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Songs saved on the phone, so they play without internet. They download one at a time
 * while the app is running; closing the app stops the ones not finished yet.
 */
class DownloadStore(context: Context) {
    private val folder = File(context.filesDir, "downloads").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("downloads", Context.MODE_PRIVATE)

    // A listed song whose file has gone is left out.
    private val _songs = MutableStateFlow(
        readList(prefs.getString(KEY, null), ::songFromJson).filter { file(it.id).exists() },
    )
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _waiting = MutableStateFlow(emptySet<String>())
    /** Ids of songs that are queued or downloading. */
    val waiting: StateFlow<Set<String>> = _waiting.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val queue = Channel<Pair<Song, AudioQuality>>(Channel.UNLIMITED)
    private val cancelled = ConcurrentHashMap.newKeySet<String>()

    init {
        // Leftovers from a download that was cut off.
        folder.listFiles { f -> f.name.endsWith(PART) }?.forEach { it.delete() }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            for ((song, quality) in queue) fetch(song, quality)
        }
    }

    /** The saved audio of a song, or null if it isn't downloaded. */
    fun fileFor(id: String): File? = file(id).takeIf { it.exists() }

    fun download(songs: List<Song>, quality: AudioQuality) {
        songs.distinctBy { it.id }
            .filter { fileFor(it.id) == null && it.id !in _waiting.value }
            .forEach { song ->
                cancelled.remove(song.id)
                _waiting.update { it + song.id }
                queue.trySend(song to quality)
            }
    }

    fun delete(id: String) {
        cancelled.add(id)
        _waiting.update { it - id }
        file(id).delete()
        _songs.update { list -> list.filterNot { it.id == id } }
        save()
    }

    private fun file(id: String) = File(folder, "$id.audio")

    private fun fetch(song: Song, quality: AudioQuality) {
        if (song.id in cancelled) return
        val part = File(folder, "${song.id}$PART")
        try {
            try {
                downloadAudio(YouTubeMusic.audioUrl(song.id, quality), part)
            } catch (e: IOException) {
                // YouTube sometimes refuses an address. A fresh one usually works.
                Log.w("OpenBeat", "Retrying download of ${song.id}: ${e.message}")
                YouTubeMusic.forget(song.id)
                downloadAudio(YouTubeMusic.audioUrl(song.id, quality), part)
            }
            if (song.id !in cancelled && part.renameTo(file(song.id))) {
                _songs.update { list -> listOf(song) + list.filterNot { it.id == song.id } }
                save()
                _messages.tryEmit("Downloaded ${song.title}")
            }
        } catch (e: Exception) {
            Log.e("OpenBeat", "Download failed for ${song.id}", e)
            YouTubeMusic.forget(song.id)
            _messages.tryEmit("Couldn't download ${song.title}")
        } finally {
            part.delete()
            _waiting.update { it - song.id }
        }
    }

    @Synchronized
    private fun save() {
        val array = JSONArray()
        _songs.value.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "songs"
        const val PART = ".part"
    }
}
