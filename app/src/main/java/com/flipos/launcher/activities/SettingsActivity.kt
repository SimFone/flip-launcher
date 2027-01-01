package com.flipos.launcher.activities

import com.flipos.launcher.R

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.flipos.launcher.data.UpdateChecker
import com.flipos.launcher.ui.ListRowAdapter
import com.flipos.launcher.ui.Row
import com.flipos.launcher.util.BackgroundLoader
import com.flipos.launcher.util.showUpdatePrompt

/**
 * The launcher's settings hub ("Home Screen Settings"), reached from Home
 * (long-press Back unless reassigned), the app list's Options menu and the
 * Settings chooser. A short flat list, TurboText-style: each row opens its
 * own category screen, except Check for Updates, which checks right away.
 */
class SettingsActivity : BaseListActivity() {

    private lateinit var adapter: ListRowAdapter
    private val actions = HashMap<String, () -> Unit>()
    private val updateLoader = BackgroundLoader()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        titleView.text = getString(R.string.title_settings)

        adapter = ListRowAdapter(onClick = { dispatch(it) })
        listView.adapter = adapter
        actions[ID_UPDATES] = { checkForUpdate() }
        adapter.submit(
            listOf(
                category(R.string.cat_app_list, R.string.cat_app_list_sub, AppListSettingsActivity::class.java),
                category(R.string.cat_appearance, R.string.cat_appearance_sub, AppearanceSettingsActivity::class.java),
                category(R.string.cat_home_keys, R.string.cat_home_keys_sub, HomeKeysSettingsActivity::class.java),
                category(R.string.cat_notifications, R.string.cat_notifications_sub, NotificationSettingsActivity::class.java),
                category(R.string.cat_phone, R.string.cat_phone_sub, PhoneSettingsActivity::class.java),
                category(R.string.cat_advanced, R.string.cat_advanced_sub, AdvancedSettingsActivity::class.java),
                Row(
                    id = ID_UPDATES,
                    title = getString(R.string.opt_check_updates),
                    subtitle = getString(R.string.opt_check_updates_sub, UpdateChecker.installedVersion(this)),
                ),
            ),
        )

        softKeys.setLabels(null, getString(R.string.softkey_select), null)
        softKeys.setOnCenterClick { focusedPosition().takeIf { it >= 0 }?.let { dispatch(it) } }
        focusFirst()
    }

    /** A row that opens [screen], registering its action. */
    private fun category(title: Int, subtitle: Int, screen: Class<*>): Row {
        actions[screen.name] = { startActivity(Intent(this, screen)) }
        return Row(id = screen.name, title = getString(title), subtitle = getString(subtitle), chevron = true)
    }

    private fun dispatch(position: Int) {
        adapter.rowAt(position)?.id?.let { actions[it]?.invoke() }
    }

    /** Manual counterpart to Home's weekly automatic check ([com.flipos.launcher.util.WeeklyUpdateCheck]). */
    private fun checkForUpdate() {
        Toast.makeText(this, R.string.update_checking, Toast.LENGTH_SHORT).show()
        updateLoader.load(
            produce = {
                try {
                    Result.success(UpdateChecker.fetchLatest(this))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            },
            consume = { result ->
                val release = result.getOrNull()
                when {
                    result.isFailure ->
                        Toast.makeText(this, R.string.update_check_failed, Toast.LENGTH_LONG).show()
                    !UpdateChecker.canSelfUpdate(this) ->
                        Toast.makeText(this, R.string.update_by_hand, Toast.LENGTH_LONG).show()
                    release == null ->
                        Toast.makeText(this, R.string.update_up_to_date, Toast.LENGTH_SHORT).show()
                    else -> showUpdatePrompt(release, updateLoader)
                }
            },
        )
    }

    override fun onDestroy() {
        updateLoader.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ID_UPDATES = "updates"
    }
}
