package com.openbeat.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalDensity
import com.openbeat.app.data.Shelf
import com.openbeat.app.data.homeChips
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.PlayedSong
import com.openbeat.app.data.Song
import com.openbeat.app.data.recentSongs
import com.openbeat.app.data.topArtists
import com.openbeat.app.data.topSongs
import com.openbeat.app.ui.theme.LocalPalette
import java.time.LocalTime

fun greeting(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

/** The same greeting in Hindi, for the same hours. */
fun greetingHindi(hour: Int): String = when (hour) {
    in 5..11 -> "सुप्रभात"
    in 12..16 -> "शुभ दोपहर"
    in 17..20 -> "शुभ संध्या"
    else -> "शुभ रात्रि"
}

/** One of the shortcuts at the top of Home. */
private class Shortcut(
    val label: String,
    val highlighted: Boolean = false,
    val picture: @Composable () -> Unit,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    history: List<PlayedSong>,
    topLine: TopLine,
    newVersion: String?,
    onUpdate: () -> Unit,
    searches: List<String>,
    recommended: List<Song>,
    recommending: Boolean,
    shelves: List<Shelf>,
    onRefresh: () -> Unit,
    currentSongId: String?,
    onSearch: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onPlay: (List<Song>, Int, String) -> Unit,
    onMore: (List<Song>, Int, String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val recent = recentSongs(history)
    val favourites = topSongs(history)

    val picture = Modifier.size(48.dp)
    val liked = Shortcut(
        label = "Liked songs",
        picture = {
            Box(
                picture.clip(RoundedCornerShape(14.dp)).background(palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_heart), null, tint = palette.onAccent)
            }
        },
        onClick = onOpenLibrary,
    )
    val songs = favourites.mapIndexed { index, song ->
        Shortcut(
            label = song.title,
            highlighted = song.id == currentSongId,
            picture = { Artwork(song.thumbnailUrl, picture) },
            onClick = { onPlay(favourites, index, "Most played") },
        )
    }
    val artists = topArtists(history).map { artist ->
        // The cover of their latest song stands in for a picture of the artist.
        val cover = recent.firstOrNull { it.artist == artist }?.thumbnailUrl
        Shortcut(
            label = artist,
            picture = { Artwork(cover, picture.clip(CircleShape)) },
            onClick = { onSearch(artist) },
        )
    }
    val shortcuts = listOf(liked) + songs + artists
    // With large text, two tiles side by side break words in half.
    val perRow = if (LocalDensity.current.fontScale > 1.2f) 1 else 2

    var showAll by rememberSaveable { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "top") {
            // English greeting, then Hindi, then the mantras flow here until the app is closed.
            Box(
                Modifier
                    .fillMaxWidth()
                    // Tall enough for either, so nothing below jumps when they swap.
                    .heightIn(min = 64.dp)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Crossfade(topLine, animationSpec = tween(1200), label = "greeting") { line ->
                    val hour = LocalTime.now().hour
                    when (line) {
                        TopLine.ENGLISH -> Text(greeting(hour), style = MaterialTheme.typography.headlineMedium)
                        TopLine.HINDI -> Text(greetingHindi(hour), style = MaterialTheme.typography.headlineMedium)
                        TopLine.MANTRAS -> MantraFlow()
                    }
                }
            }
        }
        if (newVersion != null) {
            item(key = "update") {
                Surface(
                    onClick = onUpdate,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.bar,
                    contentColor = palette.text,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_download), null, tint = palette.accent)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "New version $newVersion is ready",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text("Update", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                    }
                }
            }
        }
        item(key = "chips") { ChipRow(homeChips(searches, recent), onSearch) }
        item(key = "shortcuts") {
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shortcuts.chunked(perRow).forEach { pair ->
                    // Both tiles of a row are as tall as the taller one.
                    Row(
                        Modifier.height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { ShortcutTile(it, Modifier.weight(1f).fillMaxHeight()) }
                        // Keeps a lone last tile at half width.
                        if (pair.size < perRow) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (recommended.isNotEmpty() || recommending) {
            item(key = "for you title") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Recommended for you",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRefresh, enabled = !recommending) {
                        Text(if (recommending) "Finding…" else "Refresh")
                    }
                }
            }
            val shown = if (showAll) recommended else recommended.take(5)
            itemsIndexed(shown, key = { _, song -> "for-you-${song.id}" }) { index, song ->
                SongRow(
                    song,
                    isCurrent = song.id == currentSongId,
                    onMore = { onMore(recommended, index, "Recommended for you") },
                ) { onPlay(recommended, index, "Recommended for you") }
            }
            if (recommended.size > 5) {
                item(key = "for you more") {
                    TextButton(onClick = { showAll = !showAll }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(if (showAll) "Show less" else "Show all ${recommended.size}")
                    }
                }
            }
        }
        items(shelves, key = { "shelf-${it.title}" }) { shelf ->
            ShelfRow(shelf, currentSongId, onPlay, onMore)
        }
        item(key = "recent title") {
            Text(
                if (recent.isEmpty()) "Songs you play will appear here." else "Recently played",
                style = if (recent.isEmpty()) {
                    MaterialTheme.typography.bodyMedium
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = if (recent.isEmpty()) palette.muted else palette.text,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
            )
        }
        itemsIndexed(recent, key = { _, song -> "recent-${song.id}" }) { index, song ->
            SongRow(
                song,
                isCurrent = song.id == currentSongId,
                onMore = { onMore(recent, index, "Recently played") },
            ) { onPlay(recent, index, "Recently played") }
        }
    }
}

/** A heading and a row of covers that scrolls sideways. Hold one for its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfRow(
    shelf: Shelf,
    currentSongId: String?,
    onPlay: (List<Song>, Int, String) -> Unit,
    onMore: (List<Song>, Int, String) -> Unit,
) {
    val palette = LocalPalette.current
    Column {
        Text(
            shelf.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(shelf.songs, key = { _, song -> song.id }) { index, song ->
                Column(
                    Modifier
                        .width(132.dp)
                        .combinedClickable(
                            onClick = { onPlay(shelf.songs, index, shelf.title) },
                            onLongClick = { onMore(shelf.songs, index, shelf.title) },
                        ),
                ) {
                    Artwork(song.thumbnailUrl, Modifier.size(132.dp))
                    Text(
                        song.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (song.id == currentSongId) palette.accent else palette.text,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        song.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}

/** All the mantras on one line that slowly flows past and comes round again, for ever. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MantraFlow() {
    Text(
        Mantras.line(),
        color = LocalPalette.current.accent,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .fillMaxWidth()
            .fadedSides(24.dp)
            .basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 0,
                repeatDelayMillis = 0,
                spacing = MarqueeSpacing(48.dp),
                velocity = 36.dp,
            ),
    )
}

/** Fades whatever is drawn into nothing at the left and right edges. */
private fun Modifier.fadedSides(width: Dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val edge = (width.toPx() / size.width).coerceAtMost(0.5f)
        drawRect(
            Brush.horizontalGradient(
                0f to Color.Transparent,
                edge to Color.Black,
                1f - edge to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

@Composable
private fun ShortcutTile(shortcut: Shortcut, modifier: Modifier) {
    val palette = LocalPalette.current
    Surface(
        onClick = shortcut.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (shortcut.highlighted) palette.bar else palette.surface,
        contentColor = palette.text,
    ) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            shortcut.picture()
            Spacer(Modifier.width(10.dp))
            Text(
                shortcut.label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
