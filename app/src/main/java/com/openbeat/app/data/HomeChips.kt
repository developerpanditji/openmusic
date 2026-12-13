package com.openbeat.app.data

/** Shown until you have searched or played enough to fill the row yourself. */
private val STARTERS = listOf("Bhajan", "Punjabi", "Lo-fi", "Workout")

// Record labels upload other people's songs, so their name says nothing about what you heard.
private val LABEL = Regex("\\b(music|records|series|company|official|films|bhakti|sangeet|vevo)\\b|t-series", RegexOption.IGNORE_CASE)

/** What to search for to hear more like [song]: the artist, or the song if a label uploaded it. */
fun chipFor(song: Song): String =
    if (song.artist.isBlank() || LABEL.containsMatchIn(song.artist)) shortTitle(song.title.substringBefore(',')).take(24).trim() else song.artist

/**
 * The quick-search buttons at the top of Home: your latest searches and latest listening, taking
 * turns, newest first. [searches] and [recent] are both newest first.
 */
fun homeChips(searches: List<String>, recent: List<Song>, max: Int = 8): List<String> {
    val listened = recent.map(::chipFor)
    val mixed = (0 until maxOf(searches.size, listened.size)).flatMap {
        listOfNotNull(searches.getOrNull(it), listened.getOrNull(it))
    }
    val own = mixed.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(max)
    val starters = STARTERS.filter { start -> own.none { it.equals(start, ignoreCase = true) } }
    return own + starters.take((STARTERS.size - own.size).coerceAtLeast(0))
}
