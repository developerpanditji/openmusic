package com.openbeat.app.playback

/** Decides when a song counts as played: once per queue entry, when sound actually starts. */
class PlayRecorder {
    private var counted: String? = null

    /** [entry] identifies the queue entry that is current, or null if there is none. */
    fun isNewPlay(isPlaying: Boolean, entry: String?): Boolean {
        if (!isPlaying || entry == null || entry == counted) return false
        counted = entry
        return true
    }
}
