package com.openbeat.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
)

class SearchViewModel : ViewModel() {
    var query = ""

    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var text = ""
    private var search: YouTubeMusic.Search? = null
    private var job: Job? = null

    fun submit() {
        if (query.isBlank()) return
        job?.cancel()
        text = query.trim()
        search = null
        _state.value = SearchState(searched = true)
        loadMore()
    }

    /** Loads the next page. Also used by the "Retry" button. */
    fun loadMore() {
        if (_state.value.loading) return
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
