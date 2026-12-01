package com.openbeat.app.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.data.Song
import com.openbeat.app.extractor.YouTubeMusic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

data class SearchState(
    val songs: List<Song> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    /** True once a search has been started. */
    val searched: Boolean = false,
    /** Goes up with every new search, so the list knows to jump back to the top. */
    val number: Int = 0,
    /** The words these results are for. */
    val text: String = "",
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val searchHistory = (application as OpenBeatApp).searchHistoryStore
    val recentSearches = searchHistory.searches

    /** What is in the search box. */
    var query by mutableStateOf("")

    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var search: YouTubeMusic.Search? = null
    private var job: Job? = null

    /** Puts [text] in the box and searches for it. */
    fun search(text: String) {
        query = text
        submit()
    }

    fun submit() {
        val text = query.trim()
        if (text.isEmpty()) return
        searchHistory.add(text)
        job?.cancel()
        search = null
        _state.value = SearchState(searched = true, number = _state.value.number + 1, text = text)
        loadMore()
    }

    /** Loads the next page. Also used by the "Retry" button. */
    fun loadMore() {
        if (_state.value.loading) return
        val text = _state.value.text
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val (current, songs) = withContext(Dispatchers.IO) {
                    val current = search ?: YouTubeMusic.Search(text)
                    current to current.nextPage()
                }
                // Only keep the search once a page has loaded, so a retry after a
                // failed first page starts cleanly.
                search = current
                _state.update {
                    it.copy(
                        // The same song can appear on two pages; the list needs unique IDs.
                        songs = (it.songs + songs).distinctBy { song -> song.id },
                        loading = false,
                        hasMore = current.hasMore,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OpenBeat", "Search failed", e)
                val message = if (e is IOException) {
                    "Network problem. Check your connection."
                } else {
                    "Search failed: ${e.message ?: e.javaClass.simpleName}"
                }
                _state.update { it.copy(loading = false, error = message) }
            }
        }
    }
}
