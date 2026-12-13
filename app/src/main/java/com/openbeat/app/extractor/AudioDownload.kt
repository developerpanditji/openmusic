package com.openbeat.app.extractor

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** YouTube slows down big single requests, so a song is fetched in pieces this size. */
private const val PIECE = 1024 * 1024L

private val client = OkHttpClient.Builder().readTimeout(30, TimeUnit.SECONDS).build()

/** The full size from a header like "bytes 0-1023/5000", or null if it isn't there. */
fun totalSize(contentRange: String?): Long? = contentRange?.substringAfterLast('/', "")?.toLongOrNull()

/** Saves the audio at [url] into [file]. Blocks, so never call it on the main thread. */
fun downloadAudio(url: String, file: File) {
    file.outputStream().use { out ->
        var from = 0L
        var total = Long.MAX_VALUE
        while (from < total) {
            val request = streamRequest(url)
            val builder = Request.Builder().url(request.url)
                .header("Range", "bytes=$from-${from + PIECE - 1}")
            request.headers.forEach { (name, value) -> builder.header(name, value) }
            request.postBody?.let { builder.post(it.toRequestBody()) }
            client.newCall(builder.build()).execute().use { response ->
                if (response.code != 206 && response.code != 200) throw IOException("HTTP ${response.code} at byte $from")
                val copied = response.body.byteStream().copyTo(out)
                if (copied == 0L) throw IOException("YouTube sent an empty piece")
                from += copied
                // A 200 means the whole file came at once.
                total = if (response.code == 200) from else totalSize(response.header("Content-Range"))
                    ?: throw IOException("YouTube did not say how big the song is")
            }
        }
    }
}
