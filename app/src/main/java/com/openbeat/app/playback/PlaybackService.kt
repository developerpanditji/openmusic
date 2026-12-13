package com.openbeat.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.R
import com.openbeat.app.data.isSkip
import kotlinx.coroutines.withContext
import com.openbeat.app.data.rankRecommendations
import com.openbeat.app.data.EQ_FLAT
import com.openbeat.app.data.eqGainAt
import com.openbeat.app.data.millibels
import com.openbeat.app.extractor.YouTubeMusic
import com.openbeat.app.extractor.streamRequest
import com.openbeat.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.io.IOException

private const val TAG = "OpenBeat"

/** Plays music in the background and provides the notification and lock screen controls. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var equalizer: Equalizer? = null
    private var addingFor: String? = null

    override fun onCreate() {
        super.onCreate()

        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setKeepPostFor302Redirects(true)
        // DefaultDataSource reads downloaded files as well as web addresses.
        val dataSource = ResolvingDataSource.Factory(DefaultDataSource.Factory(this, http)) { resolve(it) }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(dataSource))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val app = application as OpenBeatApp
        val timer = SleepTimer(
            scope = scope,
            pause = player::pause,
            pauseAtSongEnd = { player.pauseAtEndOfMediaItems = it },
        )
        app.sleepTimer.value = timer
        scope.launch { app.settingsStore.skipSilence.collect { player.skipSilenceEnabled = it } }

        fun applyEqualizer() {
            val gains = app.settingsStore.equalizer.value
            val eq = equalizer ?: return
            // Some phones refuse effects; music should keep playing without them.
            runCatching {
                val (min, max) = eq.bandLevelRange.map { it.toInt() }
                for (band in 0 until eq.numberOfBands) {
                    val hz = eq.getCenterFreq(band.toShort()) / 1000
                    eq.setBandLevel(band.toShort(), millibels(eqGainAt(hz, gains), min, max).toShort())
                }
                eq.enabled = gains != EQ_FLAT
            }.onFailure { Log.w(TAG, "Equalizer not applied", it) }
        }
        fun openEqualizer(audioSession: Int) {
            equalizer?.release()
            equalizer = if (audioSession == C.AUDIO_SESSION_ID_UNSET) {
                null
            } else {
                runCatching { Equalizer(0, audioSession) }.getOrNull()
            }
            applyEqualizer()
        }
        openEqualizer(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) = openEqualizer(audioSessionId)
        })
        scope.launch { app.settingsStore.equalizer.collect { applyEqualizer() } }

        // Autoplay: when the queue is about to run out, carry on with similar songs.
        fun extendQueue() {
            val current = player.currentMediaItem ?: return
            val left = player.mediaItemCount - player.currentMediaItemIndex - 1
            val seed = current.mediaId
            if (!app.settingsStore.autoplay.value || player.repeatMode != Player.REPEAT_MODE_OFF) return
            if (left > 1 || addingFor == seed) return
            addingFor = seed
            scope.launch {
                val found = runCatching { withContext(Dispatchers.IO) { YouTubeMusic.similar(seed) } }
                    .onFailure { Log.w(TAG, "Autoplay found nothing: ${it.message}") }
                    .getOrNull()
                // The queue may have changed while we were looking.
                val queued = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toSong() }
                val still = queued.any { it.id == seed }
                if (found == null) addingFor = null
                if (found == null || !still) return@launch
                val more = rankRecommendations(listOf(found), queued, limit = 10, skips = app.skipStore.skips)
                player.addMediaItems(more.map { it.toMediaItem("Autoplay") })
            }
        }
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_TIMELINE_CHANGED)) {
                    extendQueue()
                }
            }
        })

        // Learn what you skip and what you hear to the end.
        player.addListener(object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                val song = oldPosition.mediaItem?.toSong() ?: return
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    app.skipStore.finished(song)
                } else if (reason == Player.DISCONTINUITY_REASON_SEEK &&
                    isSkip(oldPosition.mediaItemIndex, newPosition.mediaItemIndex, oldPosition.positionMs)
                ) {
                    app.skipStore.skipped(song)
                }
            }
        })

        val history = app.historyStore
        val recorder = PlayRecorder()
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    timer.onSongEndReached()
                }
            }

            // The last song in the queue ends this way instead.
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) timer.onSongEndReached()
            }

            // Recorded here, not on a screen, so songs played in the background count too.
            override fun onEvents(player: Player, events: Player.Events) {
                val item = player.currentMediaItem
                if (recorder.isNewPlay(player.isPlaying, item?.queueId ?: item?.mediaId)) {
                    item?.let { history.record(it.toSong()) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback failed: ${error.errorCodeName}", error)
                // The URL may have expired or been refused. Get a new one on retry.
                player.currentMediaItem?.let { YouTubeMusic.forget(it.mediaId) }
            }
        })

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback)
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build()
                .apply { setSmallIcon(R.drawable.ic_music_note) },
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        val app = application as OpenBeatApp
        app.sleepTimer.value?.set(SleepOption.OFF)
        app.sleepTimer.value = null
        scope.cancel()
        equalizer?.release()
        equalizer = null
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    /** Turns ytm://<videoId> into the real stream request. Runs on a loading thread. */
    private fun resolve(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != SONG_SCHEME) return spec
        val videoId = spec.uri.authority ?: throw IOException("Bad song address: ${spec.uri}")
        (application as OpenBeatApp).downloadStore.fileFor(videoId)?.let {
            return spec.buildUpon().setUri(Uri.fromFile(it)).build()
        }
        val request = try {
            streamRequest(YouTubeMusic.audioUrl(videoId, (application as OpenBeatApp).settingsStore.audioQuality.value))
        } catch (e: Exception) {
            Log.e(TAG, "Could not get the stream for $videoId", e)
            throw IOException(e.message ?: "Could not load this song", e)
        }

        val builder = spec.buildUpon()
            .setUri(request.url)
            .setHttpRequestHeaders(spec.httpRequestHeaders + request.headers)
        request.postBody?.let {
            builder.setHttpMethod(DataSpec.HTTP_METHOD_POST).setHttpBody(it)
        }
        return builder.build()
    }

    private object SessionCallback : MediaSession.Callback {
        // Songs sent by the app arrive without their address, so add it back.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> = Futures.immediateFuture(
            mediaItems.map { it.buildUpon().setUri(songUri(it.mediaId)).build() },
        )
    }
}
