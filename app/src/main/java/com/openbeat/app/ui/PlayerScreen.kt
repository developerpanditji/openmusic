package com.openbeat.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Song
import com.openbeat.app.data.formatTime
import com.openbeat.app.playback.SleepOption
import com.openbeat.app.ui.theme.LocalPalette

/** A phone held sideways: too short to stack the artwork above the controls. */
fun isSideways(widthDp: Int, heightDp: Int): Boolean = widthDp > heightDp && heightDp < 480

/** Small screens only have room to show one coming song. */
fun previewRows(screenHeightDp: Int): Int = if (screenHeightDp >= 700) 2 else 1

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
    onMore: () -> Unit,
    onShare: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onSleep: (SleepOption) -> Unit,
) {
    val palette = LocalPalette.current
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val screen = LocalConfiguration.current
    val sideways = isSideways(screen.screenWidthDp, screen.screenHeightDp)

    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_collapse, "Close player", onClick = onClose)
            Text(
                state.source ?: "Now playing",
                style = MaterialTheme.typography.labelMedium,
                color = palette.playerMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconAction(R.drawable.ic_more, "Song options", onClick = onMore)
        }
    }

    val artwork: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Artwork(
                song.thumbnailUrl,
                Modifier.aspectRatio(1f).clip(MaterialTheme.shapes.extraLarge),
            )
        }
    }

    // Title, seek bar and buttons.
    val controls: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.playerMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        onClick = onToggleLike,
                        shape = CircleShape,
                        color = palette.playerButton,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(
                                    if (isLiked) R.drawable.ic_heart
                                    else R.drawable.ic_heart_outline,
                                ),
                                if (isLiked) "Remove from liked songs" else "Add to liked songs",
                                tint = palette.accent,
                            )
                        }
                    }
                }

                val error = state.error
                if (error != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            error,
                            color = palette.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        TextButton(onClick = onRetry) { Text("Retry", color = palette.text) }
                    }
                }

                SeekBar(song.id, state.positionMs, state.durationMs, onSeek)

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconAction(R.drawable.ic_previous, "Previous song", onPrevious, iconSize = 32.dp)
                    Box(contentAlignment = Alignment.Center) {
                        FilledIconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.size(68.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Icon(
                                painterResource(
                                    if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                                ),
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        if (state.isLoading) {
                            CircularProgressIndicator(Modifier.size(76.dp), color = palette.accent)
                        }
                    }
                    IconAction(R.drawable.ic_next, "Next song", onNext, iconSize = 32.dp)
                }

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val sleeping = state.sleep != SleepOption.OFF
                    PlayerButton(
                        R.drawable.ic_moon,
                        if (sleeping) state.sleep.label else "Sleep",
                        { sleepOpen = true },
                        active = sleeping,
                    )
                    PlayerButton(R.drawable.ic_share, "Share", onShare)
                    // Held sideways there is no room for the Up next panel.
                    if (sideways) {
                        PlayerButton(R.drawable.ic_library, "Queue", { queueOpen = true })
                    }
                }
        }
    }

    Surface(Modifier.fillMaxSize(), color = palette.player, contentColor = palette.text) {
        // Keeps clear of a camera cutout or a navigation bar at the side.
        val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        if (sideways) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
                header()
                Row(Modifier.weight(1f)) {
                    artwork(Modifier.weight(0.8f).fillMaxHeight())
                    Spacer(Modifier.width(24.dp))
                    // Scrolls if large text makes the controls taller than the screen.
                    Box(Modifier.weight(1.2f).verticalScroll(rememberScrollState())) {
                        controls()
                    }
                }
            }
        } else {
            Column(Modifier.statusBarsPadding().windowInsetsPadding(sides)) {
                Column(Modifier.weight(1f).padding(horizontal = 24.dp)) {
                    header()
                    // The artwork takes whatever height is left, so small screens still fit.
                    artwork(Modifier.weight(1f).fillMaxWidth())
                    controls()
                }
                UpNextPreview(
                    state.queue.drop(state.currentIndex + 1),
                    previewRows(screen.screenHeightDp),
                ) { queueOpen = true }
            }
        }
    }

    if (queueOpen) {
        QueueSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            onJump = onJump,
            onMove = onMove,
            onRemove = onRemove,
            onDismiss = { queueOpen = false },
        )
    }

    if (sleepOpen) {
        ChoiceDialog(
            title = "Sleep timer",
            choices = SleepOption.entries,
            selected = state.sleep,
            label = { it.label },
            onSelect = {
                onSleep(it)
                sleepOpen = false
            },
            onDismiss = { sleepOpen = false },
        )
    }
}

/** One of the rounded buttons under the playback controls. */
@Composable
private fun RowScope.PlayerButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    val palette = LocalPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) palette.accent else palette.playerButton,
        contentColor = if (active) palette.onAccent else palette.text,
        modifier = Modifier.weight(1f),
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun SeekBar(songId: String, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    val palette = LocalPalette.current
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
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.playerTrack,
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                formatTime(value.toLong() / 1000),
                style = MaterialTheme.typography.bodySmall,
                color = palette.playerMuted,
            )
            Text(
                formatTime(durationMs / 1000),
                style = MaterialTheme.typography.bodySmall,
                color = palette.playerMuted,
            )
        }
    }
}
