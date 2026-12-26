package com.flipos.launcher.activities

import com.flipos.launcher.R

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.core.view.doOnNextLayout
import com.flipos.launcher.data.AppInfo
import com.flipos.launcher.data.AppRepository
import com.flipos.launcher.data.BuiltInIcons
import com.flipos.launcher.data.IconShapeRenderer
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.ui.ListRowAdapter
import com.flipos.launcher.ui.Row
import com.flipos.launcher.util.BackgroundLoader
import com.flipos.launcher.util.KyoceraShortcuts
import com.flipos.launcher.util.PhoneMenus
import com.flipos.launcher.util.launchAppByKey

/**
 * The launcher's own Tools, Media Center or Quick Settings menu
 * ([EXTRA_MENU] = the drawer shortcut's alias), for phones where Kyocera's
 * can't open - see [PhoneMenus].
 */
class PhoneMenuActivity : BaseListActivity() {

    private lateinit var adapter: ListRowAdapter
    private val loader = BackgroundLoader()
    private var apps: List<AppInfo> = emptyList()
    private var settings: List<Pair<PhoneMenus.Setting, Intent>> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = ListRowAdapter(onClick = { open(it) })
        softKeys.setLabels(null, getString(R.string.softkey_select), null)
        softKeys.setOnCenterClick { open(focusedPosition()) }
        when (intent.getStringExtra(EXTRA_MENU)) {
            KyoceraShortcuts.TOOLS_ALIAS -> showApps(R.string.shortcut_tools, PhoneMenus.TOOLS)
            KyoceraShortcuts.MEDIA_CENTER_ALIAS -> showApps(R.string.shortcut_media_center, PhoneMenus.MEDIA_CENTER)
            else -> {
                titleView.text = getString(R.string.shortcut_quick_settings)
                settings = PhoneMenus.Setting.entries.mapNotNull { s -> PhoneMenus.intentFor(this, s)?.let { s to it } }
                showSettings()
                if (settings.isEmpty()) unavailable() else showList()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isRecreatingForAccent) return
        // Back from one of the phone's screens: its switch may have changed.
        if (settings.isNotEmpty()) showSettings()
    }

    override fun onDestroy() {
        loader.cancel()
        super.onDestroy()
    }

    private fun showApps(title: Int, slots: List<PhoneMenus.Slot>) {
        titleView.text = getString(title)
        loader.load(
            // Every app, hidden ones too: hiding an app from the list shouldn't empty this menu.
            produce = { PhoneMenus.pick(slots, AppRepository.getAllApps(this), { it.packageName }, { it.activityName }) },
            consume = { found ->
                if (isDestroyed) return@load
                apps = found
                adapter.submit(found.map { Row(id = it.key, title = it.label, icon = it.icon) })
                if (found.isEmpty()) unavailable() else showList()
            },
        )
    }

    private fun showSettings() {
        adapter.submit(
            settings.map { (setting, _) ->
                Row(
                    id = setting.name,
                    title = getString(setting.labelRes),
                    icon = BuiltInIcons.loadIcon(this, setting.icon)?.let {
                        IconShapeRenderer.render(this, it, LauncherPrefs.IconShape.SQUIRCLE, wrapEnabled = true, legacyBackgroundEnabled = true)
                    },
                    trailing = PhoneMenus.isOn(this, setting)?.let { on ->
                        getString(if (on) R.string.quick_on else R.string.quick_off)
                    },
                )
            },
        )
    }

    /** Attaches the filled adapter, then starts on the first row once the rows are laid out. */
    private fun showList() {
        listView.adapter = adapter
        listView.doOnNextLayout {
            listView.post { listView.layoutManager?.findViewByPosition(0)?.requestFocus() }
        }
    }

    private fun open(position: Int) {
        apps.getOrNull(position)?.let {
            launchAppByKey(it.key)
            return
        }
        val target = settings.getOrNull(position)?.second ?: return
        try {
            startActivity(target)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.toast_not_available, Toast.LENGTH_SHORT).show()
        }
    }

    private fun unavailable() {
        Toast.makeText(this, R.string.toast_not_available, Toast.LENGTH_SHORT).show()
        finish()
    }

    companion object {
        const val EXTRA_MENU = "menu"
    }
}
