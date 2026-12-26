package com.flipos.launcher.activities

import com.flipos.launcher.R

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.flipos.launcher.data.BuiltInIcons
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.ui.ListRowAdapter
import com.flipos.launcher.ui.Row

/**
 * App List: everything about how the app list looks and what's in it. Also
 * opened from the app list's own Options menu, which otherwise only holds
 * what applies to the highlighted app.
 */
class AppListSettingsActivity : BaseListActivity() {

    private lateinit var prefs: LauncherPrefs
    private lateinit var adapter: ListRowAdapter
    private val actions = HashMap<String, () -> Unit>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LauncherPrefs(this)
        titleView.text = getString(R.string.cat_app_list)

        actions[ID_LAYOUT] = { chooseLayout() }
        actions[ID_DRAWER_BACKGROUND] = { chooseDrawerBackground() }
        actions[ID_REPLACE_ICONS] = { chooseAppIcons() }
        actions[ID_SIZE] = { chooseIconSize() }
        actions[ID_HIDE_APPS] = { startActivity(Intent(this, HideAppsActivity::class.java)) }

        adapter = ListRowAdapter(onClick = { dispatch(it) })
        listView.adapter = adapter
        softKeys.setLabels(null, getString(R.string.softkey_select), null)
        softKeys.setOnCenterClick { focusedPosition().takeIf { it >= 0 }?.let { dispatch(it) } }
        refreshRows()
        focusFirst()
    }

    override fun onResume() {
        super.onResume()
        if (isRecreatingForAccent) return
        refreshRows()
    }

    private fun refreshRows() {
        val iconPercent = prefs.getIconSizePercent()
        val iconSizeLabel = when {
            iconPercent <= 80 -> getString(R.string.settings_icon_small)
            iconPercent >= 120 -> getString(R.string.settings_icon_large)
            else -> getString(R.string.settings_icon_medium)
        }

        adapter.submit(
            listOf(
                Row(
                    id = ID_LAYOUT,
                    title = getString(R.string.settings_layout),
                    trailing = getString(if (prefs.isDrawerListViewEnabled()) R.string.layout_list else R.string.layout_grid),
                    chevron = true,
                ),
                Row(
                    id = ID_DRAWER_BACKGROUND,
                    title = getString(R.string.settings_drawer_background),
                    subtitle = getString(prefs.getDrawerBackground().labelRes),
                    chevron = true,
                ),
                Row(
                    id = ID_SIZE,
                    title = getString(R.string.settings_icon_size),
                    subtitle = getString(R.string.settings_icon_current, iconSizeLabel, iconPercent),
                    chevron = true,
                ),
                Row(
                    id = ID_REPLACE_ICONS,
                    title = getString(R.string.settings_replace_icons),
                    subtitle = getString(R.string.settings_replace_icons_sub),
                    chevron = true,
                ),
                Row(id = ID_HIDE_APPS, title = getString(R.string.opt_hide_apps), chevron = true),
            ),
        )
    }

    private fun dispatch(position: Int) {
        adapter.rowAt(position)?.id?.let { actions[it]?.invoke() }
    }

    private fun chooseLayout() {
        val labels = arrayOf(getString(R.string.layout_grid), getString(R.string.layout_list))
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_layout)
            .setSingleChoiceItems(labels, if (prefs.isDrawerListViewEnabled()) 1 else 0) { dialog, which ->
                prefs.setDrawerListViewEnabled(which == 1)
                refreshRows()
                dialog.dismiss()
            }
            .show()
    }

    private fun chooseDrawerBackground() {
        val options = LauncherPrefs.DrawerBackground.entries
        val labels = options.map { getString(it.labelRes) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_drawer_background)
            .setSingleChoiceItems(labels, options.indexOf(prefs.getDrawerBackground())) { dialog, which ->
                prefs.setDrawerBackground(options[which])
                refreshRows()
                dialog.dismiss()
            }
            .show()
    }

    /** App Icons: a one-time switch to the launcher's icons, or back to every app's own. */
    private fun chooseAppIcons() {
        val items = arrayOf(getString(R.string.app_icons_use_flip), getString(R.string.app_icons_restore))
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_replace_icons)
            .setItems(items) { _, which -> if (which == 0) replaceAppIcons() else restoreSystemIcons() }
            .show()
    }

    /** Clears every custom icon - the replaced ones and any picked by hand - and stops giving new apps ours. */
    private fun restoreSystemIcons() {
        val count = prefs.iconOverrideCount()
        if (count == 0) {
            prefs.setAutoIconsEnabled(false)
            Toast.makeText(this, R.string.restore_icons_none, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.restore_icons_confirm_title)
            .setMessage(getString(R.string.restore_icons_confirm_message, count))
            .setPositiveButton(R.string.restore_icons_confirm) { _, _ ->
                prefs.setAutoIconsEnabled(false)
                prefs.clearAllIconOverrides()
                Toast.makeText(this, R.string.restore_icons_done, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /**
     * One-time action: puts the launcher's own icon on every app one matches
     * (see [BuiltInIcons.autoAssignments]), as ordinary per-app choices that
     * Change Icon can undo; apps with an icon the user picked are left alone.
     */
    private fun replaceAppIcons() {
        val assignments = BuiltInIcons.autoAssignments(this, prefs)
        if (assignments.isEmpty()) {
            prefs.setAutoIconsEnabled(true)
            Toast.makeText(this, R.string.replace_icons_none, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.replace_icons_confirm_title)
            .setMessage(getString(R.string.replace_icons_confirm_message, assignments.size))
            .setPositiveButton(R.string.replace_icons_confirm) { _, _ ->
                prefs.setAutoIconsEnabled(true)
                BuiltInIcons.applyAssignments(prefs, assignments)
                Toast.makeText(this, getString(R.string.replace_icons_done, assignments.size), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun chooseIconSize() {
        val current = prefs.getIconSizePercent()
        val labels = arrayOf(
            getString(R.string.settings_icon_small),
            getString(R.string.settings_icon_medium),
            getString(R.string.settings_icon_large),
        )
        val values = listOf(80, 100, 120)
        val checked = values.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_icon_size)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.setIconSizePercent(values[which])
                Toast.makeText(this, getString(R.string.settings_icon_size_set, labels[which]), Toast.LENGTH_SHORT).show()
                refreshRows()
                dialog.dismiss()
            }
            .show()
    }

    companion object {
        private const val ID_LAYOUT = "layout"
        private const val ID_DRAWER_BACKGROUND = "drawer_background"
        private const val ID_REPLACE_ICONS = "replace_icons"
        private const val ID_SIZE = "size"
        private const val ID_HIDE_APPS = "hide_apps"
    }
}
