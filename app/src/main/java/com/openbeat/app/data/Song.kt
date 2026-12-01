package com.openbeat.app.data

data class Song(
    /** YouTube video ID. */
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
)

private val THUMBNAIL_SIZE = Regex("=w\\d+-h\\d+")

/** YouTube Music thumbnails carry their size in the URL, so we can ask for a bigger one. */
fun largeArtworkUrl(url: String?): String? = url?.replace(THUMBNAIL_SIZE, "=w544-h544")

fun formatTime(seconds: Long): String {
    if (seconds <= 0) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%d:%02d".format(m, s)
    }
}
