package com.openbeat.app

import com.openbeat.app.extractor.OkHttpDownloader
import com.openbeat.app.extractor.YouTubeMusic
import com.openbeat.app.extractor.downloadAudio
import com.openbeat.app.extractor.streamRequest
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Checks against the real YouTube Music, on your computer, without a phone.
 * Skipped unless the environment variable OPENBEAT_LIVE is 1 (see README).
 */
class LiveYouTubeTest {
    @Test
    fun searchAndDownloadAudio() {
        assumeTrue(System.getenv("OPENBEAT_LIVE") == "1")
        NewPipe.init(OkHttpDownloader(), Localization.fromLocale(Locale.US), ContentCountry("US"))

        val search = YouTubeMusic.Search("daft punk get lucky")
        val first = search.nextPage()
        println("Page 1: ${first.size} songs, first = ${first.firstOrNull()}")
        assertTrue("no search results", first.isNotEmpty())
        assertTrue("no second page offered", search.hasMore)
        val second = search.nextPage()
        println("Page 2: ${second.size} songs")
        assertTrue("second page is empty", second.isNotEmpty())

        for (song in first.take(3)) {
            val url = YouTubeMusic.audioUrl(song.id)
            // The start of the file, and a piece from the middle (what seeking does).
            for (range in listOf("bytes=0-65535", "bytes=1000000-1065535")) {
                val request = streamRequest(url)
                val connection = URL(request.url).openConnection() as HttpURLConnection
                request.headers.forEach { (k, v) -> connection.setRequestProperty(k, v) }
                connection.setRequestProperty("Range", range)
                request.postBody?.let { body ->
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body) }
                }
                val code = connection.responseCode
                val bytes = if (code < 400) connection.inputStream.use { it.readBytes().size } else 0
                println("${song.title} [$range]: HTTP $code, $bytes bytes")
                assertTrue("HTTP $code for ${song.title}", code == 200 || code == 206)
                assertTrue("empty response for ${song.title}", bytes > 0)
            }
        }
    }

    @Test
    fun downloadAWholeSongAndImportAPlaylist() {
        assumeTrue(System.getenv("OPENBEAT_LIVE") == "1")
        NewPipe.init(OkHttpDownloader(), Localization.fromLocale(Locale.US), ContentCountry("US"))

        val song = YouTubeMusic.Search("daft punk get lucky").nextPage().first()
        val file = java.io.File.createTempFile("song", ".audio")
        downloadAudio(YouTubeMusic.audioUrl(song.id), file)
        println("Downloaded ${song.title}: ${file.length()} bytes for ${song.durationSeconds}s")
        assertTrue("file too small", file.length() > song.durationSeconds * 4000)
        file.delete()

        // A long-standing public playlist, with more songs than fit on one page.
        val playlist = YouTubeMusic.playlist("PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI", limit = 150)
        println("Playlist ${playlist.name}: ${playlist.songs.size} songs")
        assertTrue("playlist is empty", playlist.songs.isNotEmpty())
    }
}
