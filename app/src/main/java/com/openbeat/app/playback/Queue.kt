package com.openbeat.app.playback

/**
 * One unique key per queue entry. The same song can be queued twice, and a list on screen
 * crashes if two rows share a key.
 */
fun queueKeys(queueIds: List<String?>): List<String> {
    val used = HashSet<String>()
    return queueIds.mapIndexed { index, id ->
        var key = id ?: "item-$index"
        while (!used.add(key)) key = "$key-$index"
        key
    }
}

/** Where a "play next" song goes. */
fun nextInsertIndex(currentIndex: Int, count: Int): Int =
    if (count == 0) 0 else (currentIndex + 1).coerceAtMost(count)
