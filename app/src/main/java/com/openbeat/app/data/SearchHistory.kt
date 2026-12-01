package com.openbeat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Puts [query] at the front, without repeating an older spelling of it. */
fun addSearch(history: List<String>, query: String, limit: Int = 8): List<String> {
    val text = query.trim()
    if (text.isEmpty()) return history
    return (listOf(text) + history.filterNot { it.equals(text, ignoreCase = true) }).take(limit)
}

/** Recent searches, saved on the phone. */
class SearchHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("searches", Context.MODE_PRIVATE)
    private val _searches = MutableStateFlow(load())
    val searches: StateFlow<List<String>> = _searches.asStateFlow()

    fun add(query: String) {
        val updated = addSearch(_searches.value, query)
        _searches.value = updated
        prefs.edit().putString(KEY, JSONArray(updated).toString()).apply()
    }

    fun clear() {
        _searches.value = emptyList()
        prefs.edit().remove(KEY).apply()
    }

    private fun load(): List<String> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY = "queries"
    }
}
