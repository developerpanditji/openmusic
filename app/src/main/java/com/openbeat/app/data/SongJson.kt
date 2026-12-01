package com.openbeat.app.data

import org.json.JSONArray
import org.json.JSONObject

// The key names are the ones version 1.0 saved liked songs with. Don't rename them.
fun Song.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("artist", artist)
    .put("thumbnail", thumbnailUrl)
    .put("duration", durationSeconds)

fun songFromJson(json: JSONObject) = Song(
    id = json.getString("id"),
    title = json.getString("title"),
    artist = json.optString("artist"),
    thumbnailUrl = json.optString("thumbnail").ifEmpty { null },
    durationSeconds = json.optLong("duration"),
)

/** Reads a saved JSON list. Broken entries are left out instead of losing the whole list. */
fun <T> readList(text: String?, fromJson: (JSONObject) -> T): List<T> {
    val array = runCatching { JSONArray(text ?: "[]") }.getOrNull() ?: return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        runCatching { fromJson(array.getJSONObject(i)) }.getOrNull()
    }
}
