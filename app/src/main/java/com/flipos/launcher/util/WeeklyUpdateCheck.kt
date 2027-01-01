package com.flipos.launcher.util

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.flipos.launcher.data.LauncherPrefs
import com.flipos.launcher.data.UpdateChecker

/**
 * Checks GitHub for a newer release about once a week and, if there is one,
 * asks the user whether to install it. Run from a screen's onResume: Home, or
 * the app list while another app is Home - whichever the user actually sees -
 * so no background scheduler is needed. Settings has a manual check too.
 *
 * [loader] should be dedicated to updates (see [showUpdatePrompt]), and
 * [isBusy] says whether another prompt is up, so this one waits its turn.
 */
class WeeklyUpdateCheck(
    private val activity: AppCompatActivity,
    private val loader: BackgroundLoader,
    private val isBusy: () -> Boolean = { false },
) {

    fun maybeRun(prefs: LauncherPrefs) {
        val now = System.currentTimeMillis()
        if (!isDue(now, prefs.getLastUpdateCheckAt())) return
        // Let the other prompts finish first; the next resume checks instead.
        if (isBusy()) return
        // Recorded up front so resumes while the check is in flight don't start another.
        prefs.setLastUpdateCheckAt(now)
        loader.load(
            produce = {
                try {
                    Result.success(UpdateChecker.fetchLatest(activity))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            },
            consume = { result ->
                result.onFailure {
                    // Offline or rate-limited: try again in a day rather than a week.
                    prefs.setLastUpdateCheckAt(
                        now - UpdateChecker.CHECK_INTERVAL_MS + UpdateChecker.RETRY_AFTER_FAILURE_MS,
                    )
                }
                val release = result.getOrNull() ?: return@load
                if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !isBusy()) {
                    activity.showUpdatePrompt(release, loader)
                } else {
                    // The screen was left (or another prompt came up) mid-check; ask on the next resume instead.
                    prefs.setLastUpdateCheckAt(0L)
                }
            },
        )
    }

    companion object {
        /** A last-check time in the future means the clock was turned back; check anyway. */
        fun isDue(now: Long, last: Long): Boolean = now - last !in 0 until UpdateChecker.CHECK_INTERVAL_MS
    }
}
