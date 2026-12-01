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
import com.openbeat.app.playback.PlaybackService
import com.openbeat.app.playback.toMediaItem
import com.openbeat.app.playback.toSong
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

data class PlayerState(
    val song: Song? = null,
    /** True when the main button should show "pause". */
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val error: String? = null,
)

/** The screens' connection to [PlaybackService]. */
@OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val likedStore = (application as OpenBeatApp).likedStore
    val likedSongs = likedStore.songs

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val controllerFuture = MediaController.Builder(
        application,
        SessionToken(application, ComponentName(application, PlaybackService::class.java)),
    ).buildAsync()

    init {
        viewModelScope.launch {
            val controller = controllerFuture.await()
            controller.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = publish(player)
            })
            // The position has no change events, so check it twice a second.
            while (true) {
                publish(controller)
                delay(500)
            }
        }
    }

    /** Play [songs] as the queue, starting with the one at [index]. */
    fun play(songs: List<Song>, index: Int) = withController {
        it.setMediaItems(songs.map { song -> song.toMediaItem() }, index, 0)
        it.prepare()
        it.play()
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

    private fun publish(player: Player) {
        val song = player.currentMediaItem?.toSong()
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
            ?: ((song?.durationSeconds ?: 0) * 1000)
        _state.value = PlayerState(
            song = song,
            isPlaying = !Util.shouldShowPlayButton(player),
            isLoading = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = duration,
            error = player.playerError?.let { errorMessage(it) },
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
