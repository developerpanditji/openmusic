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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openbeat.app.R
import com.openbeat.app.data.Song

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    currentSongId: String?,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (List<Song>, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf(viewModel.query) }
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()

    fun submit() {
        focus.clearFocus()
        listState.requestScrollToItem(0)
        viewModel.submit()
    }

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                viewModel.query = it
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search songs or artists") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            trailingIcon = { IconAction(R.drawable.ic_search, "Search", onClick = { submit() }) },
        )

        if (!state.searched) {
            CenteredMessage("Search for a song or artist to start listening.")
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
            itemsIndexed(state.songs, key = { _, song -> song.id }) { index, song ->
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
            item {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val error = state.error
                    when {
                        state.loading -> CircularProgressIndicator()
                        error != null -> {
                            Text(
                                error,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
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
