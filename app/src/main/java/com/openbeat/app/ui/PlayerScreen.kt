package com.openbeat.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Song
import com.openbeat.app.data.formatTime

@Composable
fun PlayerScreen(
    song: Song,
    state: PlayerState,
    isLiked: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onToggleLike: () -> Unit,
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) {
                IconAction(R.drawable.ic_collapse, "Close player", onClick = onClose)
            }

            // The artwork takes whatever height is left, so small screens still fit.
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Artwork(song.thumbnailUrl, Modifier.aspectRatio(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconAction(
                    if (isLiked) R.drawable.ic_heart else R.drawable.ic_heart_outline,
                    if (isLiked) "Remove from liked songs" else "Add to liked songs",
                    onClick = onToggleLike,
                    iconSize = 28.dp,
                )
            }

            val error = state.error
            if (error != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
            }

            SeekBar(song.id, state.positionMs, state.durationMs, onSeek)

            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconAction(R.drawable.ic_previous, "Previous song", onPrevious, iconSize = 36.dp)
                Box(contentAlignment = Alignment.Center) {
                    FilledIconButton(onClick = onPlayPause, modifier = Modifier.size(72.dp)) {
                        Icon(
                            painterResource(
                                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                            ),
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    if (state.isLoading) CircularProgressIndicator(Modifier.size(84.dp))
                }
                IconAction(R.drawable.ic_next, "Next song", onNext, iconSize = 36.dp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SeekBar(songId: String, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    // While the finger is on the slider, show its position instead of the song's.
    var dragged by remember(songId) { mutableStateOf<Float?>(null) }
    val max = durationMs.coerceAtLeast(1).toFloat()
    val value = (dragged ?: positionMs.toFloat()).coerceIn(0f, max)

    Column {
        Slider(
            value = value,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { onSeek(it.toLong()) }
                dragged = null
            },
            valueRange = 0f..max,
            enabled = durationMs > 0,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(value.toLong() / 1000), style = MaterialTheme.typography.bodySmall)
            Text(formatTime(durationMs / 1000), style = MaterialTheme.typography.bodySmall)
        }
    }
}
