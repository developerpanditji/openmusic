package com.openbeat.app.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.openbeat.app.data.Song
import com.openbeat.app.data.largeArtworkUrl
import java.util.UUID

/** Placeholder scheme. The real stream URL is looked up only when the song is about to play. */
const val SONG_SCHEME = "ytm"

private const val EXTRA_QUEUE_ID = "queueId"
private const val EXTRA_SOURCE = "source"

fun songUri(videoId: String) = "$SONG_SCHEME://$videoId".toUri()

/** [source] says where the song was picked from, to show on the player. */
fun Song.toMediaItem(source: String? = null): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(songUri(id))
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setArtworkUri(largeArtworkUrl(thumbnailUrl)?.toUri())
            .setDurationMs(durationSeconds * 1000)
            .setExtras(
                Bundle().apply {
                    putString(EXTRA_QUEUE_ID, UUID.randomUUID().toString())
                    putString(EXTRA_SOURCE, source)
                },
            )
            .build(),
    )
    .build()

fun MediaItem.toSong() = Song(
    id = mediaId,
    title = mediaMetadata.title?.toString().orEmpty(),
    artist = mediaMetadata.artist?.toString().orEmpty(),
    thumbnailUrl = mediaMetadata.artworkUri?.toString(),
    durationSeconds = (mediaMetadata.durationMs ?: 0L) / 1000,
)

val MediaItem.queueId: String? get() = mediaMetadata.extras?.getString(EXTRA_QUEUE_ID)

val MediaItem.source: String? get() = mediaMetadata.extras?.getString(EXTRA_SOURCE)
