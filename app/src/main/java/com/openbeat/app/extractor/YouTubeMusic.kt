package com.openbeat.app.extractor

import com.openbeat.app.data.Song
import org.schabi.newpipe.extractor.ListExtractor.InfoItemsPage
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import com.openbeat.app.data.AudioQuality
import com.openbeat.app.data.pickByBitrate
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Everything that talks to NewPipe Extractor to find songs and audio streams.
 * All functions here do network requests and block, so never call them on the main thread.
 */
object YouTubeMusic {

    /** One search. Call [nextPage] repeatedly to get more results. */
    class Search(query: String) {
        private val extractor = ServiceList.YouTube.getSearchExtractor(
            query,
            listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS),
            "",
        )
        private var started = false
        private var next: Page? = null

        var hasMore = true
            private set

        fun nextPage(): List<Song> {
            val page: InfoItemsPage<*> = if (!started) {
                extractor.fetchPage()
                extractor.initialPage
            } else {
                extractor.getPage(next ?: return emptyList())
            }
            started = true
            next = page.nextPage
            hasMore = page.hasNextPage()
            return page.items.filterIsInstance<StreamInfoItem>().mapNotNull { it.toSong() }
        }
    }

    class OnlinePlaylist(val name: String, val songs: List<Song>)

    /** A public or unlisted playlist, up to [limit] songs. */
    fun playlist(id: String, limit: Int = 500): OnlinePlaylist {
        val url = "https://www.youtube.com/playlist?list=$id"
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, url)
        val songs = info.relatedItems.mapNotNull { it.toSong() }.toMutableList()
        var page = info.nextPage
        while (page != null && songs.size < limit) {
            val more = PlaylistInfo.getMoreItems(ServiceList.YouTube, url, page)
            songs += more.items.mapNotNull { it.toSong() }
            page = more.nextPage
        }
        return OnlinePlaylist(info.name, songs.take(limit))
    }

    /** Songs like this one: YouTube's own "mix" for it. The song itself is left out. */
    fun similar(videoId: String): List<Song> {
        val info = PlaylistInfo.getInfo(
            ServiceList.YouTube,
            "https://www.youtube.com/watch?v=$videoId&list=RD$videoId",
        )
        return info.relatedItems.mapNotNull { it.toSong() }.filter { it.id != videoId }
    }

    private fun StreamInfoItem.toSong(): Song? {
        val id = runCatching { ServiceList.YouTube.streamLHFactory.getId(url) }.getOrNull()
            ?: return null
        return Song(
            id = id,
            title = name,
            artist = uploaderName.orEmpty().removeSuffix(" - Topic"),
            thumbnailUrl = thumbnails.maxByOrNull { it.height }?.url,
            durationSeconds = duration,
        )
    }

    private class CachedUrl(val url: String, val fetchedAt: Long)

    // Stream URLs stop working after a few hours, so only reuse them for one hour.
    private const val CACHE_MILLIS = 60 * 60 * 1000L
    private val audioUrls = ConcurrentHashMap<String, CachedUrl>()

    /** The direct audio URL for a video, at the chosen quality. */
    fun audioUrl(videoId: String, quality: AudioQuality = AudioQuality.BEST): String {
        val now = System.currentTimeMillis()
        val key = "$videoId/${quality.name}"
        audioUrls[key]?.let { if (now - it.fetchedAt < CACHE_MILLIS) return it.url }

        val info = StreamInfo.getInfo(
            ServiceList.YouTube,
            "https://www.youtube.com/watch?v=$videoId",
        )
        val stream = pickByBitrate(
            info.audioStreams.filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl },
            quality,
        ) { it.averageBitrate }
            ?: throw IOException("No playable audio found for this song")

        audioUrls[key] = CachedUrl(stream.content, now)
        return stream.content
    }

    /** Drop a cached URL, so the next attempt asks YouTube for a fresh one. */
    fun forget(videoId: String) {
        AudioQuality.entries.forEach { audioUrls.remove("$videoId/${it.name}") }
    }
}
