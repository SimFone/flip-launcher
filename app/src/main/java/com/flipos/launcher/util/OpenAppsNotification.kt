package com.flipos.launcher.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.flipos.launcher.R
import com.flipos.launcher.activities.AppDrawerActivity
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.service.OpenAppsReceiver
import java.util.concurrent.Executors

/**
 * A silent notification that stays in the phone's notification list and opens
 * the app list. Some phones (the Kyocera E4610, some Sonims) give no other way
 * to open added apps while the phone's own Home is in use. It's on unless
 * turned off in Advanced settings, and takes itself down while this launcher
 * is the Home app.
 */
object OpenAppsNotification {

    /** Sent by the notification itself when it's swiped away. */
    const val ACTION_DISMISSED = "com.flipos.launcher.action.OPEN_APPS_DISMISSED"

    private const val TAG = "FlipOpenApps"
    private const val CHANNEL_ID = "open_apps"
    private const val NOTIFICATION_ID = 4611

    private val executor = Executors.newSingleThreadExecutor()

    fun shouldShow(enabled: Boolean, isHome: Boolean): Boolean = enabled && !isHome

    /** [sync] off the main thread, for callers that run often or while a screen opens. */
    fun syncInBackground(context: Context) {
        val appContext = context.applicationContext
        executor.execute { sync(appContext) }
    }

    /**
     * Shows or removes the notification to match the setting and the current
     * Home app. One that's already up is left alone, unless [repost] is set.
     */
    @Synchronized
    fun sync(context: Context, repost: Boolean = false) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            val show = shouldShow(LauncherPrefs(context).isOpenAppsNotificationEnabled(), context.isDefaultLauncher())
            if (!show) {
                manager.cancel(NOTIFICATION_ID)
                return
            }
            if (!repost && isShowing(manager)) return
            createChannel(context, manager)
            manager.notify(NOTIFICATION_ID, build(context))
            Log.d(TAG, "posted")
        } catch (e: Exception) {
            // Never worth taking Home down for; the next sync tries again.
            Log.w(TAG, "sync failed", e)
        }
    }

    private fun isShowing(manager: NotificationManager): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            manager.activeNotifications.any { it.id == NOTIFICATION_ID }

    private fun createChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.open_apps_title),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    private fun build(context: Context): Notification {
        val immutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val open = PendingIntent.getActivity(
            context,
            0,
            // Back to the app list itself, not a settings screen left open above it.
            Intent(context, AppDrawerActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or immutable,
        )
        val dismissed = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, OpenAppsReceiver::class.java).setAction(ACTION_DISMISSED),
            PendingIntent.FLAG_UPDATE_CURRENT or immutable,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_open_apps)
            .setContentTitle(context.getString(R.string.open_apps_title))
            .setContentText(context.getString(R.string.open_apps_text))
            .setContentIntent(open)
            .setDeleteIntent(dismissed)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setLocalOnly(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
            .apply { flags = flags or Notification.FLAG_NO_CLEAR }
    }
}
