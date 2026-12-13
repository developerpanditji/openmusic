package com.openbeat.app.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val REPOSITORY = "developerpanditji/openmusic"
private const val LATEST = "https://api.github.com/repos/$REPOSITORY/releases/latest"
private const val CHECK_EVERY_MILLIS = 6 * 60 * 60 * 1000L

/** A newer version and where its APK is. */
data class Update(val version: String, val url: String)

/** Whether [latest] (like "v1.10") is higher than [installed] (like "1.9"), number by number. */
fun isNewer(latest: String, installed: String): Boolean {
    fun parts(text: String) = text.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
    val new = parts(latest)
    val old = parts(installed)
    for (i in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(i) { 0 } - old.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

/** Reads GitHub's "latest release" answer. Only an APK from our own repository is accepted. */
fun parseRelease(text: String): Update? = runCatching {
    val release = JSONObject(text)
    val assets = release.getJSONArray("assets")
    val url = (0 until assets.length())
        .map { assets.getJSONObject(it).getString("browser_download_url") }
        .first { it.endsWith(".apk") && it.startsWith("https://github.com/$REPOSITORY/") }
    Update(release.getString("tag_name").removePrefix("v"), url)
}.getOrNull()

/** Looks for a newer version of the app on GitHub. */
class UpdateStore(context: Context) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val installed =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    private val client = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()

    private val _available = MutableStateFlow(saved())
    /** A newer version, or null when this one is the latest we know of. */
    val available: StateFlow<Update?> = _available.asStateFlow()

    /** The version we last sent a notification about, so each is announced once. */
    var notified: String?
        get() = prefs.getString(NOTIFIED, null)
        set(value) = prefs.edit().putString(NOTIFIED, value).apply()

    /**
     * Asks GitHub. Skips it if we asked recently, unless [force]. Returns false if GitHub
     * couldn't be reached. Blocks, so never call it on the main thread.
     */
    fun check(force: Boolean): Boolean {
        val recent = System.currentTimeMillis() - prefs.getLong(CHECKED, 0) < CHECK_EVERY_MILLIS
        if (recent && !force) return true
        val latest = runCatching {
            client.newCall(Request.Builder().url(LATEST).build()).execute().use { response ->
                if (response.isSuccessful) parseRelease(response.body.string()) else null
            }
        }.onFailure { Log.w("OpenBeat", "Update check failed: ${it.message}") }.getOrNull() ?: return false
        prefs.edit()
            .putLong(CHECKED, System.currentTimeMillis())
            .putString(VERSION, latest.version)
            .putString(URL, latest.url)
            .apply()
        _available.value = saved()
        return true
    }

    private fun saved(): Update? {
        val version = prefs.getString(VERSION, null) ?: return null
        val url = prefs.getString(URL, null) ?: return null
        return Update(version, url).takeIf { isNewer(version, installed) }
    }

    private companion object {
        const val CHECKED = "checked_at"
        const val VERSION = "version"
        const val URL = "url"
        const val NOTIFIED = "notified"
    }
}
