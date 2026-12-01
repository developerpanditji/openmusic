package com.openbeat.app.playback

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.openbeat.app.data.Song
import com.openbeat.app.data.largeArtworkUrl

/** Placeholder scheme. The real stream URL is looked up only when the song is about to play. */
const val SONG_SCHEME = "ytm"

fun songUri(videoId: String) = "$SONG_SCHEME://$videoId".toUri()

fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(songUri(id))
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setArtworkUri(largeArtworkUrl(thumbnailUrl)?.toUri())
            .setDurationMs(durationSeconds * 1000)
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
