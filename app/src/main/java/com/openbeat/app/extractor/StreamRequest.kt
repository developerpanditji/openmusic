package com.openbeat.app.extractor

import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import java.net.URI
import java.util.concurrent.atomic.AtomicLong

/** How to download a stream URL so that YouTube accepts it. */
class StreamRequest(
    val url: String,
    val headers: Map<String, String>,
    /** When not null, send a POST with this body. */
    val postBody: ByteArray?,
)

private val requestNumber = AtomicLong()

/**
 * Same tweaks as NewPipe's YoutubeHttpDataSource. Without them YouTube answers 403.
 * If playback suddenly breaks, compare this with NewPipe's latest version.
 */
fun streamRequest(url: String): StreamRequest {
    if (URI(url).path?.startsWith("/videoplayback") != true) {
        return StreamRequest(url, emptyMap(), null)
    }
    val headers = mutableMapOf<String, String>()
    headers["User-Agent"] = if (YoutubeParsingHelper.isVisionOsStreamingUrl(url)) {
        YoutubeParsingHelper.getVisionOsUserAgent(null)
    } else {
        USER_AGENT
    }
    if (YoutubeParsingHelper.isWebStreamingUrl(url)) {
        headers["Origin"] = "https://www.youtube.com"
        headers["Referer"] = "https://www.youtube.com"
    }
    return StreamRequest(
        url = "$url&rn=${requestNumber.incrementAndGet()}",
        headers = headers,
        postBody = byteArrayOf(0x78, 0x00),
    )
}
