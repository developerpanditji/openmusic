package com.openbeat.app

import android.app.Application
import com.openbeat.app.data.CrashReport
import com.openbeat.app.data.UpdateStore
import com.openbeat.app.data.UpdateJob
import com.openbeat.app.data.DownloadStore
import com.openbeat.app.data.HistoryStore
import com.openbeat.app.data.LikedStore
import com.openbeat.app.data.PlaylistStore
import com.openbeat.app.data.RecommendationStore
import com.openbeat.app.data.SkipStore
import com.openbeat.app.data.SearchHistoryStore
import com.openbeat.app.data.SettingsStore
import com.openbeat.app.extractor.OkHttpDownloader
import com.openbeat.app.playback.SleepTimer
import kotlinx.coroutines.flow.MutableStateFlow
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.Locale

class OpenBeatApp : Application() {
    val likedStore by lazy { LikedStore(this) }
    val historyStore by lazy { HistoryStore(this) }
    val searchHistoryStore by lazy { SearchHistoryStore(this) }
    val settingsStore by lazy { SettingsStore(this) }
    val playlistStore by lazy { PlaylistStore(this) }
    val downloadStore by lazy { DownloadStore(this) }
    val updateStore by lazy { UpdateStore(this) }
    val skipStore by lazy { SkipStore(this) }
    val recommendationStore by lazy { RecommendationStore(this, skipStore) }

    /** Set while the playback service is running. */
    val sleepTimer = MutableStateFlow<SleepTimer?>(null)

    override fun onCreate() {
        super.onCreate()
        CrashReport.install(this)
        // The daily update check is a nice-to-have; a phone that refuses it still plays music.
        runCatching { UpdateJob.schedule(this) }
        val locale = Locale.getDefault()
        NewPipe.init(
            OkHttpDownloader(),
            Localization.fromLocale(locale),
            ContentCountry(locale.country.ifEmpty { "US" }),
        )
    }
}
