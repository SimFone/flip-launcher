package com.flipos.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.flipos.launcher.util.OpenAppsNotification

/**
 * Keeps the open-apps notification in step with the phone's Home app for as
 * long as the process lives. Nothing else tells us when another launcher
 * becomes the default.
 */
class LauncherApp : Application() {

    private val homeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) =
            OpenAppsNotification.syncInBackground(this@LauncherApp)
    }

    override fun onCreate() {
        super.onCreate()
        // Platform broadcasts, so exported - see AGENTS.md. Not every Android
        // version sends the first one, so the screen coming on re-checks too.
        ContextCompat.registerReceiver(
            this,
            homeChangeReceiver,
            IntentFilter().apply {
                addAction(ACTION_PREFERRED_ACTIVITY_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
        OpenAppsNotification.syncInBackground(this)
    }

    private companion object {
        /** The hidden Intent.ACTION_PREFERRED_ACTIVITY_CHANGED: a default app (Home included) changed. */
        const val ACTION_PREFERRED_ACTIVITY_CHANGED = "android.intent.action.ACTION_PREFERRED_ACTIVITY_CHANGED"
    }
}
