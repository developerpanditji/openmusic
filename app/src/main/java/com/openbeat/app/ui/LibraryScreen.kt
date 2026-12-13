package com.openbeat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Playlist
import com.openbeat.app.data.Song
import com.openbeat.app.ui.theme.LocalPalette

/** The id the Library uses for the liked songs, which are shown like a playlist. */
const val LIKED_VIEW = "liked"
const val DOWNLOADS_VIEW = "downloads"

/** The Library tab: your liked songs and your playlists. [view] is the one that is open, if any. */
@Composable
fun LibraryScreen(
    liked: List<Song>,
    playlists: List<Playlist>,
    view: String?,
    onView: (String?) -> Unit,
    currentSongId: String?,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (songs: List<Song>, index: Int, playlistId: String?) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    downloads: List<Song>,
    downloading: Set<String>,
    unavailable: Set<String>,
    onDownload: (List<Song>) -> Unit,
    importing: Boolean,
    onImport: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val playlist = playlists.firstOrNull { it.id == view }
    when {
        view == LIKED_VIEW -> SongListView(
            title = "Liked songs",
            songs = liked,
            empty = "Songs you like will appear here. Tap the heart in the player.",
            playlist = null,
            currentSongId = currentSongId,
            onBack = { onView(null) },
            onPlay = onPlay,
            onMore = { songs, index -> onMore(songs, index, null) },
            onRename = {},
            onDelete = {},
            contentPadding = contentPadding,
            modifier = modifier,
            downloads = downloads,
            downloading = downloading,
            unavailable = unavailable,
            onDownload = onDownload,
        )
        view == DOWNLOADS_VIEW -> SongListView(
            title = "Downloaded",
            songs = downloads,
            empty = "Songs you download play without internet. Open a song's menu and choose Download.",
            playlist = null,
            currentSongId = currentSongId,
            onBack = { onView(null) },
            onPlay = onPlay,
            onMore = { songs, index -> onMore(songs, index, null) },
            onRename = {},
            onDelete = {},
            contentPadding = contentPadding,
            modifier = modifier,
            downloads = downloads,
            downloading = downloading,
            unavailable = unavailable,
            onDownload = onDownload,
        )
        playlist != null -> SongListView(
            title = playlist.name,
            songs = playlist.songs,
            empty = "No songs yet. Open a song's menu and choose Add to playlist.",
            playlist = playlist,
            currentSongId = currentSongId,
            onBack = { onView(null) },
            onPlay = onPlay,
            onMore = { songs, index -> onMore(songs, index, playlist.id) },
            onRename = { onRename(playlist.id, it) },
            onDelete = {
                onView(null)
                onDelete(playlist.id)
            },
            contentPadding = contentPadding,
            modifier = modifier,
            downloads = downloads,
            downloading = downloading,
            unavailable = unavailable,
            onDownload = onDownload,
        )
        else -> Overview(
            liked, playlists, downloads.size, downloading.size, importing,
            onView, onCreate, onImport, contentPadding, modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(
    liked: List<Song>,
    playlists: List<Playlist>,
    downloaded: Int,
    waiting: Int,
    importing: Boolean,
    onView: (String?) -> Unit,
    onCreate: (String) -> Unit,
    onImport: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    var naming by remember { mutableStateOf(false) }
    var linking by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        // The buttons drop to their own line when they don't fit beside the title.
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Library",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { linking = true }, enabled = !importing) {
                    Text(if (importing) "Importing…" else "Import")
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalButton(onClick = { naming = true }) {
                    Icon(painterResource(R.drawable.ic_playlist_add), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New playlist")
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
            item(key = LIKED_VIEW) {
                CollectionRow(
                    R.drawable.ic_heart,
                    "Liked songs",
                    songCount(liked.size),
                    filled = true,
                ) { onView(LIKED_VIEW) }
            }
            item(key = DOWNLOADS_VIEW) {
                CollectionRow(
                    R.drawable.ic_download,
                    "Downloaded",
                    songCount(downloaded) + if (waiting > 0) " · $waiting downloading" else "",
                ) { onView(DOWNLOADS_VIEW) }
            }
            items(playlists, key = { it.id }) { playlist ->
                CollectionRow(R.drawable.ic_library, playlist.name, songCount(playlist.songs.size)) {
                    onView(playlist.id)
                }
            }
            if (playlists.isEmpty()) {
                item(key = "hint") {
                    Text(
                        "Make a playlist, then add songs from any song's menu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalPalette.current.muted,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
    if (naming) {
        NameDialog("New playlist", "", "Create", onDismiss = { naming = false }) { onCreate(it) }
    }
    if (linking) {
        LinkDialog(onDismiss = { linking = false }, onDone = onImport)
    }
}

private fun songCount(n: Int) = if (n == 1) "1 song" else "$n songs"

@Composable
private fun CollectionRow(icon: Int, title: String, subtitle: String, filled: Boolean = false, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (filled) palette.accent else palette.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                null,
                Modifier.size(24.dp),
                tint = if (filled) palette.onAccent else palette.accent,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
    }
}

@Composable
private fun SongListView(
    title: String,
    songs: List<Song>,
    empty: String,
    playlist: Playlist?,
    currentSongId: String?,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (List<Song>, Int) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
    downloads: List<Song>,
    downloading: Set<String>,
    unavailable: Set<String>,
    onDownload: (List<Song>) -> Unit,
) {
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_collapse, "Back to Library", onBack, Modifier.rotate(90f))
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        val saved = downloads.mapTo(HashSet()) { it.id }
        val missing = songs.filter { it.id !in saved && it.id !in unavailable }
        val busy = songs.count { it.id in downloading }
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                songCount(songs.size) + if (busy > 0) " · $busy downloading" else "",
                color = LocalPalette.current.muted,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { onPlay(songs, 0) }, enabled = songs.isNotEmpty()) {
                Icon(painterResource(R.drawable.ic_play), null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Play")
            }
            val canDownload = missing.any { it.id !in downloading }
            if (canDownload || playlist != null) {
                Box {
                    var open by remember { mutableStateOf(false) }
                    IconAction(R.drawable.ic_more, "More options", { open = true })
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        if (canDownload) {
                            DropdownMenuItem(text = { Text("Download all") }, onClick = {
                                open = false
                                onDownload(missing)
                            })
                        }
                        if (playlist != null) {
                            DropdownMenuItem(text = { Text("Rename") }, onClick = {
                                open = false
                                renaming = true
                            })
                            DropdownMenuItem(text = { Text("Delete playlist") }, onClick = {
                                open = false
                                deleting = true
                            })
                        }
                    }
                }
            }
        }
        if (songs.isEmpty()) {
            CenteredMessage(empty, Modifier.padding(contentPadding))
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song,
                        isCurrent = song.id == currentSongId,
                        onMore = { onMore(songs, index) },
                        downloaded = song.id in saved,
                        unavailable = song.id in unavailable && song.id !in saved,
                    ) { onPlay(songs, index) }
                }
            }
        }
    }
    if (renaming && playlist != null) {
        NameDialog("Rename playlist", playlist.name, "Save", onDismiss = { renaming = false }) { onRename(it) }
    }
    if (deleting && playlist != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete \"${playlist.name}\"?") },
            text = { Text("The songs stay in your liked songs and history. Only this playlist is removed.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    }
}

/** A small box to type a playlist's name in. */
@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                singleLine = true,
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDone(text)
                onDismiss()
            }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A box to paste a playlist link into. */
@Composable
private fun LinkDialog(onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import a playlist") },
        text = {
            Column {
                Text("Paste the link of a public or unlisted YouTube or YouTube Music playlist.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(500) },
                    singleLine = true,
                    label = { Text("Link") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = {
                onDone(text)
                onDismiss()
            }) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
