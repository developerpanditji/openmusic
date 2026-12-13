package com.openbeat.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.R
import com.openbeat.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val CHANNEL = "downloads"
private const val NOTIFICATION = 2
private const val CANCEL = "com.openbeat.app.CANCEL_DOWNLOADS"
private const val AWAKE_MILLIS = 30 * 60 * 1000L

/** Shows a notification while songs download, which also stops Android closing the app. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null
    private var watching = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW),
        )
        // Keeps the phone working on the download after the screen goes off.
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OpenMusic:downloads")
            .apply { setReferenceCounted(false) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        // Some phones refuse a notification service, for example when the app is in the
        // background. The songs still download while the app is open; only the notification is lost.
        try {
            ServiceCompat.startForeground(this, NOTIFICATION, notification(null, 1), type)
        } catch (e: Exception) {
            Log.w("OpenBeat", "Download notification refused", e)
            stopSelf()
            return START_NOT_STICKY
        }
        val store = (application as OpenBeatApp).downloadStore
        if (intent?.action == CANCEL) store.cancelAll()
        if (!watching) {
            watching = true
            scope.launch {
                combine(store.current, store.waiting) { title, waiting -> title to waiting.size }
                    .collect { (title, left) ->
                        if (left == 0) {
                            ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        } else {
                            wakeLock?.acquire(AWAKE_MILLIS)
                            getSystemService(NotificationManager::class.java)
                                .notify(NOTIFICATION, notification(title, left))
                        }
                    }
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(title: String?, left: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(if (left == 1) "Downloading 1 song" else "Downloading $left songs")
            .setContentText(title)
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            )
            .addAction(
                0,
                "Cancel",
                PendingIntent.getService(
                    this,
                    0,
                    Intent(this, DownloadService::class.java).setAction(CANCEL),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()

    // Newer Android limits how long this kind of service may run in a day.
    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            // Android refuses this if the app is in the background; the download still runs.
            runCatching { ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java)) }
                .onFailure { Log.w("OpenBeat", "No download notification", it) }
        }
    }
}
