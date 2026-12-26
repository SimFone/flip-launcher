package com.flipos.launcher.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.flipos.launcher.data.LauncherPrefs

/**
 * One-time default apps for Home's D-pad and outer buttons, for whichever
 * are still unassigned (assignments the user made are kept, and clearing one
 * later stays cleared): Up = Calculator, Left = Calendar, Right = Quick
 * Settings, Down = Notepad, SOS = Weather, PTT = Flashlight, outer END =
 * Timer, outer Speaker = Alarm clock. Each picks the first of its listed
 * packages that's installed; an app this phone lacks leaves the key unset.
 * A model may have D-pad defaults of its own ([DeviceProfile.homeKeys]).
 */
object DefaultKeys {

    fun seedOnce(context: Context) {
        val prefs = LauncherPrefs(context)
        // First, so the standard defaults below find the D-pad already filled.
        if (DeviceProfile.current.homeKeys == DeviceProfile.HomeKeys.SONIM && !prefs.isModelKeysSeeded()) {
            seedSonimKeys(context, prefs)
            prefs.setModelKeysSeeded()
        }
        if (prefs.isDefaultKeysSeeded()) return
        fun firstPackage(vararg packages: String): String? = packages.firstNotNullOfOrNull { mainKey(context, it) }

        if (prefs.getDpadUpApp() == null) {
            calculatorKey(context)?.let { prefs.setDpadUpApp(it) }
        }
        if (prefs.getDpadLeftApp() == null) {
            calendarKey(context)?.let { prefs.setDpadLeftApp(it) }
        }
        if (prefs.getDpadRightApp() == null && KyoceraShortcuts.isSupported(context)) {
            prefs.setDpadRightApp(quickSettingsKey(context))
        }
        if (prefs.getDpadDownApp() == null) {
            firstPackage("jp.kyocera.memo")?.let { prefs.setDpadDownApp(it) }
        }
        fun extra(keyCode: Int, vararg packages: String) {
            if (prefs.getExtraKeyApp(keyCode) == null) firstPackage(*packages)?.let { prefs.setExtraKeyApp(keyCode, it) }
        }
        extra(LauncherPrefs.KEYCODE_EXTRA_1, "com.flipweather.app") // SOS
        extra(LauncherPrefs.KEYCODE_EXTRA_4, "com.kyocera.flashlight") // PTT
        extra(LauncherPrefs.KEYCODE_EXTRA_2, "com.kyocera.timer") // outer END
        extra(LauncherPrefs.KEYCODE_EXTRA_3, "com.kyocera.alarm", "com.android.deskclock") // outer Speaker
        prefs.setDefaultKeysSeeded()
    }

    /**
     * [DeviceProfile.HomeKeys.SONIM], also on phones that already got the
     * standard defaults: those are replaced, the user's own choices kept.
     */
    private fun seedSonimKeys(context: Context, prefs: LauncherPrefs) {
        val seeded = prefs.isDefaultKeysSeeded()
        fun replace(current: String?, oldDefault: String?, new: String?, set: (String) -> Unit) {
            if (new != null && mayReplace(current, oldDefault, seeded)) set(new)
        }
        replace(prefs.getDpadUpApp(), calculatorKey(context), CategoryApps.contactsKey(context) ?: mainKey(context, "com.android.contacts")) { prefs.setDpadUpApp(it) }
        replace(prefs.getDpadDownApp(), null, mainKey(context, "com.borqs.camera") ?: CategoryApps.cameraKey(context)) { prefs.setDpadDownApp(it) }
        replace(prefs.getDpadLeftApp(), calendarKey(context), quickSettingsKey(context)) { prefs.setDpadLeftApp(it) }
        replace(prefs.getDpadRightApp(), null, CategoryApps.smsKey(context) ?: mainKey(context, "com.android.mms")) { prefs.setDpadRightApp(it) }
    }

    /**
     * Whether a key set to [current] is still as the launcher left it: unset
     * before any defaults were given, or on the [oldDefault] it was given
     * (null if it got none). One the user set, or cleared, isn't.
     */
    internal fun mayReplace(current: String?, oldDefault: String?, seeded: Boolean): Boolean =
        if (seeded) current == oldDefault else current == null

    private fun quickSettingsKey(context: Context): String =
        ComponentName(context.packageName, KyoceraShortcuts.QUICK_SETTINGS_ALIAS).flattenToString()

    private fun calculatorKey(context: Context): String? =
        mainKey(context, "com.kyocera.calculator2") ?: mainKey(context, "com.android.calculator2")
            ?: categoryKey(context, Intent.CATEGORY_APP_CALCULATOR)

    private fun calendarKey(context: Context): String? =
        CategoryApps.calendarPackage(context)?.let { mainKey(context, it) } ?: mainKey(context, "com.android.calendar")

    private fun mainKey(context: Context, packageName: String): String? = try {
        context.packageManager.getLaunchIntentForPackage(packageName)?.component?.flattenToString()
    } catch (e: Exception) {
        null
    }

    private fun categoryKey(context: Context, category: String): String? = try {
        context.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            ?.activityInfo?.takeIf { it.packageName != CategoryApps.CHOOSER_PACKAGE }
            ?.let { mainKey(context, it.packageName) }
    } catch (e: Exception) {
        null
    }
}
