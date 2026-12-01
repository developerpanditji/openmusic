package com.openbeat.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openbeat.app.R
import com.openbeat.app.data.Song
import com.openbeat.app.ui.theme.LocalPalette

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    currentSongId: String?,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (List<Song>, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recentSearches.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()

    // Jump to the top for a new search, but not just for coming back to this tab.
    var shownSearch by rememberSaveable { mutableIntStateOf(state.number) }
    LaunchedEffect(state.number) {
        if (state.number != shownSearch) {
            shownSearch = state.number
            listState.scrollToItem(0)
        }
    }

    fun submit() {
        focus.clearFocus()
        viewModel.submit()
    }

    Column(modifier.fillMaxSize()) {
        TextField(
            value = viewModel.query,
            onValueChange = { viewModel.query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text("Search songs or artists") },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            trailingIcon = { IconAction(R.drawable.ic_search, "Search", onClick = { submit() }) },
        )

        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
            if (recent.isNotEmpty()) {
                item(key = "recent") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Text(
                            "Recent searches",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        ChipRow(recent) {
                            focus.clearFocus()
                            viewModel.search(it)
                        }
                    }
                }
            }
            if (!state.searched) {
                item(key = "hint") {
                    Text(
                        "Search for a song or artist to start listening.",
                        textAlign = TextAlign.Center,
                        color = palette.muted,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                }
                return@LazyColumn
            }
            itemsIndexed(state.songs, key = { _, song -> "song-${song.id}" }) { index, song ->
                SongRow(
                    song,
                    isCurrent = song.id == currentSongId,
                    onMore = {
                        focus.clearFocus()
                        onMore(state.songs, index)
                    },
                ) {
                    focus.clearFocus()
                    onPlay(state.songs, index)
                }
            }
            item(key = "footer") {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val error = state.error
                    when {
                        state.loading -> CircularProgressIndicator()
                        error != null -> {
                            Text(error, color = palette.error, textAlign = TextAlign.Center)
                            Button(onClick = viewModel::loadMore) { Text("Retry") }
                        }
                        state.hasMore -> Button(onClick = viewModel::loadMore) { Text("Load more") }
                        state.songs.isEmpty() -> Text("No songs found.")
                    }
                }
            }
        }
    }
}
