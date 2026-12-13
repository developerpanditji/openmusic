package com.openbeat.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Playlist
import com.openbeat.app.data.Song
import com.openbeat.app.ui.theme.LocalPalette

/** What the song menu can do. An action that is null is not shown. */
class SongActions(
    val playNow: (() -> Unit)?,
    val playNext: (() -> Unit)?,
    val addToQueue: () -> Unit,
    val toggleLike: () -> Unit,
    val moreByArtist: (() -> Unit)?,
    val startRadio: () -> Unit,
    val addToPlaylist: () -> Unit,
    val download: (() -> Unit)?,
    val removeDownload: (() -> Unit)?,
    /** Only set when the menu was opened from inside a playlist. */
    val removeFromPlaylist: (() -> Unit)? = null,
)

fun shareText(song: Song): String {
    val name = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" – ")
    return "$name\nhttps://music.youtube.com/watch?v=${song.id}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenuSheet(song: Song, isLiked: Boolean, actions: SongActions, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = palette.sheet,
        contentColor = palette.text,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.thumbnailUrl, Modifier.size(56.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = palette.handle)

            // Every choice does its job and closes the menu.
            @Composable
            fun item(@DrawableRes icon: Int, label: String, action: (() -> Unit)?) {
                if (action == null) return
                MenuItem(icon, label) {
                    action()
                    onDismiss()
                }
            }
            item(R.drawable.ic_play, "Play now", actions.playNow)
            item(R.drawable.ic_next, "Play next", actions.playNext)
            item(R.drawable.ic_library, "Add to queue", actions.addToQueue)
            item(
                if (isLiked) R.drawable.ic_heart else R.drawable.ic_heart_outline,
                if (isLiked) "Remove from liked songs" else "Like",
                actions.toggleLike,
            )
            item(R.drawable.ic_radio, "Start radio", actions.startRadio)
            item(R.drawable.ic_playlist_add, "Add to playlist", actions.addToPlaylist)
            item(R.drawable.ic_download, "Download", actions.download)
            item(R.drawable.ic_close, "Remove download", actions.removeDownload)
            item(R.drawable.ic_close, "Remove from this playlist", actions.removeFromPlaylist)
            item(R.drawable.ic_search, "More by this artist", actions.moreByArtist)
        }
    }
}

@Composable
private fun MenuItem(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Pick a playlist to put [song] in, or make a new one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: List<Playlist>,
    onPick: (Playlist) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = palette.sheet,
        contentColor = palette.text,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Text(
                "Add to playlist",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            MenuItem(R.drawable.ic_playlist_add, "New playlist") {
                onNew()
                onDismiss()
            }
            playlists.forEach { playlist ->
                val has = playlist.songs.any { it.id == song.id }
                MenuItem(R.drawable.ic_library, if (has) "${playlist.name} (already added)" else playlist.name) {
                    onPick(playlist)
                    onDismiss()
                }
            }
        }
    }
}
