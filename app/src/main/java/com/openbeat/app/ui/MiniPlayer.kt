package com.openbeat.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Song
import com.openbeat.app.ui.theme.LocalPalette

@Composable
fun MiniPlayer(
    song: Song,
    state: PlayerState,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalPalette.current
    Surface(
        modifier = Modifier.padding(horizontal = 12.dp),
        shape = RoundedCornerShape(34.dp),
        color = palette.bar,
        contentColor = palette.text,
        shadowElevation = 8.dp,
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Open player", onClick = onOpen)
                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.thumbnailUrl, Modifier.size(46.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        state.error ?: song.artist,
                        maxLines = if (state.error != null) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.error != null) palette.error else palette.barMuted,
                    )
                }
                if (state.error != null) {
                    TextButton(onClick = onRetry) { Text("Retry", color = palette.text) }
                } else {
                    IconAction(
                        if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                        if (state.isPlaying) "Pause" else "Play",
                        onClick = onPlayPause,
                    )
                }
                IconAction(R.drawable.ic_next, "Next song", onClick = onNext)
            }

            // A thin line showing how far into the song we are.
            val line = Modifier.fillMaxWidth().padding(horizontal = 34.dp).height(3.dp)
            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = line,
                    color = palette.accent,
                    trackColor = palette.barTrack,
                )
            } else {
                LinearProgressIndicator(
                    progress = { progressOf(state.positionMs, state.durationMs) },
                    modifier = line,
                    color = palette.accent,
                    trackColor = palette.barTrack,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
            Spacer(Modifier.height(3.dp))
        }
    }
}

private fun progressOf(positionMs: Long, durationMs: Long): Float =
    if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
