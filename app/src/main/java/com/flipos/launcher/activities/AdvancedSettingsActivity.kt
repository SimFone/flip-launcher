package com.flipos.launcher.activities

import com.flipos.launcher.R

import android.Manifest
import android.os.Build
import android.os.Bundle
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.ui.ListRowAdapter
import com.flipos.launcher.ui.Row
import com.flipos.launcher.util.OpenAppsNotification
import com.flipos.launcher.util.PermissionGate
import com.flipos.launcher.util.openAppPermissionSettings

/** Settings most people never need to touch. */
class AdvancedSettingsActivity : BaseListActivity() {

    private lateinit var prefs: LauncherPrefs
    private lateinit var adapter: ListRowAdapter
    private val actions = HashMap<String, () -> Unit>()

    private val notificationPermission = PermissionGate(this, Manifest.permission.POST_NOTIFICATIONS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LauncherPrefs(this)
        titleView.text = getString(R.string.cat_advanced)
        actions[ID_OPEN_APPS] = { toggleOpenApps() }

        adapter = ListRowAdapter(onClick = { dispatch(it) })
        listView.adapter = adapter
        softKeys.setLabels(null, getString(R.string.softkey_select), null)
        softKeys.setOnCenterClick { focusedPosition().takeIf { it >= 0 }?.let { dispatch(it) } }
        refreshRows()
        focusFirst()
    }

    private fun refreshRows() {
        adapter.submit(
            listOf(
                Row(
                    id = ID_OPEN_APPS,
                    title = getString(R.string.settings_open_apps),
                    subtitle = getString(R.string.settings_open_apps_sub),
                    toggle = prefs.isOpenAppsNotificationEnabled(),
                ),
            ),
        )
    }

    private fun dispatch(position: Int) {
        adapter.rowAt(position)?.id?.let { actions[it]?.invoke() }
    }

    private fun toggleOpenApps() {
        val enabled = !prefs.isOpenAppsNotificationEnabled()
        prefs.setOpenAppsNotificationEnabled(enabled)
        refreshRows()
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.run(
                onDenied = {
                    // False right after a refusal means Android won't ask again.
                    if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                        openAppPermissionSettings()
                    }
                },
            ) { OpenAppsNotification.syncInBackground(this) }
        } else {
            OpenAppsNotification.syncInBackground(this)
        }
    }

    companion object {
        private const val ID_OPEN_APPS = "open_apps"
    }
}
