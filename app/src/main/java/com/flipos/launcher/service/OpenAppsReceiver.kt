package com.flipos.launcher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flipos.launcher.util.OpenAppsNotification

/**
 * Puts the open-apps notification back after a restart, after an update, and
 * when it's swiped away (Android 14+ allows that even for an ongoing one).
 */
class OpenAppsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            OpenAppsNotification.ACTION_DISMISSED,
            -> OpenAppsNotification.sync(context)
            // The one on screen still points at the old version's icon.
            Intent.ACTION_MY_PACKAGE_REPLACED -> OpenAppsNotification.sync(context, repost = true)
        }
    }
}
