package com.openbeat.app.ui

import android.app.Application
import android.content.ComponentName
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.data.Song
import com.openbeat.app.data.AudioQuality
import com.openbeat.app.data.rankRecommendations
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.openbeat.app.extractor.YouTubeMusic
import com.openbeat.app.data.playlistIdFrom
import com.openbeat.app.data.ThemeChoice
import com.openbeat.app.playback.PlaybackService
import com.openbeat.app.playback.SleepOption
import com.openbeat.app.playback.nextInsertIndex
import com.openbeat.app.playback.queueId
import com.openbeat.app.playback.queueKeys
import com.openbeat.app.playback.source
import com.openbeat.app.playback.toMediaItem
import com.openbeat.app.playback.toSong
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

/** One entry in the queue. [key] stays with the entry when the queue is reordered. */
data class QueueItem(val key: String, val index: Int, val song: Song)

data class PlayerState(
    val song: Song? = null,
    /** True when the main button should show "pause". */
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val error: String? = null,
    val queue: List<QueueItem> = emptyList(),
    val currentIndex: Int = 0,
    /** Where the current song was picked from, such as "From search: bhajan". */
    val source: String? = null,
    val sleep: SleepOption = SleepOption.OFF,
)

/** The screens' connection to [PlaybackService]. */
@OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as OpenBeatApp
    private val likedStore = app.likedStore
    val likedSongs = likedStore.songs
    val history = app.historyStore.history
    val theme = app.settingsStore.theme
    val audioQuality = app.settingsStore.audioQuality
    val skipSilence = app.settingsStore.skipSilence
    val searches = app.searchHistoryStore.searches
    val playlists = app.playlistStore.playlists

    fun setTheme(choice: ThemeChoice) = app.settingsStore.setTheme(choice)
    fun setAudioQuality(choice: AudioQuality) = app.settingsStore.setAudioQuality(choice)
    fun setSkipSilence(on: Boolean) = app.settingsStore.setSkipSilence(on)
    val equalizer = app.settingsStore.equalizer
    fun setEqualizer(gains: List<Int>) = app.settingsStore.setEqualizer(gains)

    val downloads = app.downloadStore.songs
    val downloading = app.downloadStore.waiting
    val downloadMessages = app.downloadStore.messages
    val unavailable = app.downloadStore.unavailable
    fun download(songs: List<Song>, again: Boolean = false) =
        app.downloadStore.download(songs, app.settingsStore.audioQuality.value, again)
    fun deleteDownload(id: String) = app.downloadStore.delete(id)

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    /** Copies a YouTube playlist into one of yours. [done] gets a message to show. */
    fun importPlaylist(link: String, done: (String) -> Unit) {
        val id = playlistIdFrom(link) ?: return done("That isn't a playlist link")
        if (_importing.value) return
        _importing.value = true
        viewModelScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { YouTubeMusic.playlist(id) } }
            _importing.value = false
            val found = result.getOrNull()
            if (found == null || found.songs.isEmpty()) {
                done("Couldn't read that playlist. Is it public or unlisted?")
            } else {
                app.playlistStore.import(found.name, found.songs)
                done("Imported ${found.name}")
            }
        }
    }
    val update = app.updateStore.available
    val updateAlerts = app.settingsStore.updateAlerts
    fun setUpdateAlerts(on: Boolean) = app.settingsStore.setUpdateAlerts(on)
    fun firstTimeAskingToNotify() = app.settingsStore.firstTimeAskingToNotify()

    /** [done] gets a message to show, only when the check was asked for by hand. */
    fun checkForUpdate(force: Boolean, done: (String) -> Unit = {}) {
        viewModelScope.launch {
            val reached = withContext(Dispatchers.IO) { app.updateStore.check(force) }
            val found = app.updateStore.available.value
            done(
                when {
                    !reached -> "Couldn't check. Are you online?"
                    found != null -> "Version ${found.version} is available"
                    else -> "You have the latest version"
                },
            )
        }
    }

    val autoplay = app.settingsStore.autoplay
    fun setAutoplay(on: Boolean) = app.settingsStore.setAutoplay(on)

    val recommended = app.recommendationStore.songs
    val recommending = app.recommendationStore.loading
    val shelves = app.recommendationStore.shelves
    fun refreshRecommendations(force: Boolean) =
        app.recommendationStore.refresh(app.historyStore.history.value, app.likedStore.songs.value, force)

    /** Plays [song] and then songs like it. */
    fun startRadio(song: Song, failed: () -> Unit) {
        viewModelScope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { YouTubeMusic.similar(song.id) } }.getOrNull()
            if (found.isNullOrEmpty()) return@launch failed()
            val more = rankRecommendations(listOf(found), listOf(song), limit = 24, skips = app.skipStore.skips)
            play(listOf(song) + more, 0, "Radio: ${song.title}")
        }
    }

    fun clearSearches() = app.searchHistoryStore.clear()
    fun clearPlays() {
        app.historyStore.clear()
        app.skipStore.clear()
        app.recommendationStore.clear()
    }

    /** Makes a playlist and puts [song] in it, if there is one. Returns the playlist's id. */
    fun createPlaylist(name: String, song: Song? = null): String {
        val id = app.playlistStore.create(name)
        if (song != null) app.playlistStore.add(id, song)
        return id
    }
    fun renamePlaylist(id: String, name: String) = app.playlistStore.rename(id, name)
    fun deletePlaylist(id: String) = app.playlistStore.delete(id)
    fun addToPlaylist(id: String, song: Song) = app.playlistStore.add(id, song)
    fun removeFromPlaylist(id: String, songId: String) = app.playlistStore.remove(id, songId)

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Rebuilt only when the queue changes, not on every position update. */
    private var queue = emptyList<QueueItem>()

    private val controllerFuture = MediaController.Builder(
        application,
        SessionToken(application, ComponentName(application, PlaybackService::class.java)),
    ).buildAsync()

    init {
        viewModelScope.launch {
            val controller = controllerFuture.await()
            queue = readQueue(controller)
            controller.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.contains(Player.EVENT_TIMELINE_CHANGED)) queue = readQueue(player)
                    publish(player)
                }
            })
            // The position has no change events, so check it twice a second.
            while (true) {
                publish(controller)
                delay(500)
            }
        }
    }

    /** Play [songs] as the queue, starting with the one at [index]. */
    fun play(songs: List<Song>, index: Int, source: String? = null) = withController {
        it.setMediaItems(songs.map { song -> song.toMediaItem(source) }, index, 0)
        it.prepare()
        it.play()
    }

    fun playNext(song: Song) = withController {
        if (it.mediaItemCount == 0) {
            play(listOf(song), 0)
        } else {
            val position = nextInsertIndex(it.currentMediaItemIndex, it.mediaItemCount)
            it.addMediaItem(position, song.toMediaItem())
        }
    }

    fun addToQueue(song: Song) = withController {
        if (it.mediaItemCount == 0) play(listOf(song), 0) else it.addMediaItem(song.toMediaItem())
    }

    fun jumpTo(index: Int) = withController {
        if (index !in 0 until it.mediaItemCount) return@withController
        it.seekTo(index, 0)
        it.prepare()
        it.play()
    }

    fun moveInQueue(from: Int, to: Int) = withController {
        val range = 0 until it.mediaItemCount
        if (from in range && to in range) it.moveMediaItem(from, to)
    }

    fun removeFromQueue(index: Int) = withController {
        if (index in 0 until it.mediaItemCount) it.removeMediaItem(index)
    }

    fun togglePlayPause() = withController { Util.handlePlayPauseButtonAction(it) }

    fun next() = withController { skip(it) { seekToNext() } }

    fun previous() = withController { skip(it) { seekToPrevious() } }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    fun retry() = withController {
        it.prepare()
        it.play()
    }

    fun toggleLike(song: Song) = likedStore.toggle(song)

    fun setSleep(option: SleepOption) = withController {
        app.sleepTimer.value?.set(option)
        publish(it)
    }

    private fun skip(player: Player, seek: Player.() -> Unit) {
        val failed = player.playerError != null
        player.seek()
        // After an error the player stops, so it has to be restarted.
        if (failed) {
            player.prepare()
            player.play()
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        viewModelScope.launch { action(controllerFuture.await()) }
    }

    private fun readQueue(player: Player): List<QueueItem> {
        val items = List(player.mediaItemCount) { player.getMediaItemAt(it) }
        val keys = queueKeys(items.map { it.queueId })
        return items.mapIndexed { index, item -> QueueItem(keys[index], index, item.toSong()) }
    }

    private fun publish(player: Player) {
        val item = player.currentMediaItem
        val song = item?.toSong()
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
            ?: ((song?.durationSeconds ?: 0) * 1000)
        _state.value = PlayerState(
            song = song,
            isPlaying = !Util.shouldShowPlayButton(player),
            isLoading = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = duration,
            error = player.playerError?.let { errorMessage(it) },
            queue = queue,
            currentIndex = player.currentMediaItemIndex,
            source = item?.source,
            sleep = app.sleepTimer.value?.option?.value ?: SleepOption.OFF,
        )
    }

    private fun errorMessage(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        -> "Network problem. Check your connection."

        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            "YouTube refused to send this song."

        // Includes failing to look up the stream, which is often just being offline.
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
            "Couldn't load. Check your connection."

        else -> "Couldn't play this song."
    }

    override fun onCleared() {
        MediaController.releaseFuture(controllerFuture)
    }
}
