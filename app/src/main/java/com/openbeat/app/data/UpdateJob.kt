package com.openbeat.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val JOB = 42
private const val CHANNEL = "updates"
private const val NOTIFICATION = 3
private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

/** About once a day, even with the app closed, looks for a new version and says so. */
class UpdateJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as OpenBeatApp
        scope.launch {
            val store = app.updateStore
            val reached = store.check(force = true)
            val update = store.available.value
            if (app.settingsStore.updateAlerts.value && update != null && store.notified != update.version) {
                if (tell(update)) store.notified = update.version
            }
            jobFinished(params, !reached)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Returns false if notifications are turned off, so it is tried again later. */
    private fun tell(update: Update): Boolean {
        val manager = getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "New versions", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val download = PendingIntent.getActivity(
            this,
            0,
            Intent(Intent.ACTION_VIEW, Uri.parse(update.url)),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        runCatching {
            manager.notify(
            NOTIFICATION,
            NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_download)
                .setContentTitle("OpenMusic ${update.version} is ready")
                .setContentText("Tap to download the update")
                .setContentIntent(download)
                .setAutoCancel(true)
                .build(),
            )
        }
        return true
    }

    companion object {
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB) != null) return
            scheduler.schedule(
                JobInfo.Builder(JOB, ComponentName(context, UpdateJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(DAY_MILLIS)
                    .setPersisted(true) // still runs after the phone restarts
                    .build(),
            )
        }
    }
}
