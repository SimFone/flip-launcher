package com.flipos.launcher.activities

import com.flipos.launcher.R

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.ui.ListRowAdapter
import com.flipos.launcher.ui.Row

/** Wallpaper & Colors: wallpaper, accent color, and the light/dark theme of the settings screens. */
class AppearanceSettingsActivity : BaseListActivity() {

    private lateinit var prefs: LauncherPrefs
    private lateinit var adapter: ListRowAdapter
    private val actions = HashMap<String, () -> Unit>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LauncherPrefs(this)
        titleView.text = getString(R.string.cat_appearance)

        actions[ID_WALLPAPER] = { startActivity(Intent(this, WallpaperPickerActivity::class.java)) }
        actions[ID_ACCENT] = { chooseAccentColor() }
        actions[ID_THEME] = { chooseTheme() }

        adapter = ListRowAdapter(onClick = { dispatch(it) })
        listView.adapter = adapter

        softKeys.setLabels(
            null,
            getString(R.string.softkey_select),
            null,
        )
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
        adapter.submit(
            listOf(
                Row(
                    id = ID_WALLPAPER,
                    title = getString(R.string.opt_set_wallpaper),
                    subtitle = getString(R.string.settings_wallpaper_sub),
                    chevron = true,
                ),
                Row(
                    id = ID_ACCENT,
                    title = getString(R.string.settings_accent_color),
                    trailing = getString(prefs.getAccentColor().labelRes),
                    chevron = true,
                ),
                Row(
                    id = ID_THEME,
                    title = getString(R.string.settings_theme),
                    trailing = getString(prefs.getThemeMode().labelRes),
                    chevron = true,
                ),
            ),
        )
    }

    private fun dispatch(position: Int) {
        adapter.rowAt(position)?.id?.let { actions[it]?.invoke() }
    }

    private fun chooseAccentColor() {
        val options = LauncherPrefs.AccentColor.entries.toTypedArray()
        val labels = options.map { getString(it.labelRes) }.toTypedArray()
        val checked = options.indexOf(prefs.getAccentColor()).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_accent_color)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.setAccentColor(options[which])
                Toast.makeText(this, getString(R.string.settings_accent_color_set, labels[which]), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                recreate()
            }
            .show()
    }

    private fun chooseTheme() {
        val options = LauncherPrefs.ThemeMode.entries.toTypedArray()
        val labels = options.map { getString(it.labelRes) }.toTypedArray()
        val checked = options.indexOf(prefs.getThemeMode()).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_theme)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.setThemeMode(options[which])
                Toast.makeText(this, getString(R.string.settings_theme_set, labels[which]), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                recreate()
            }
            .show()
    }

    companion object {
        private const val ID_WALLPAPER = "wallpaper"
        private const val ID_ACCENT = "accent"
        private const val ID_THEME = "theme"
    }
}
