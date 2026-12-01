package com.openbeat.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openbeat.app.data.Song

/** The Library tab: your liked songs. */
@Composable
fun LibraryScreen(
    songs: List<Song>,
    currentSongId: String?,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (List<Song>, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Text(
            "Liked songs",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
        if (songs.isEmpty()) {
            CenteredMessage(
                "Songs you like will appear here. Tap the heart in the player.",
                Modifier.padding(contentPadding),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song,
                        isCurrent = song.id == currentSongId,
                        onMore = { onMore(songs, index) },
                    ) { onPlay(songs, index) }
                }
            }
        }
    }
}
