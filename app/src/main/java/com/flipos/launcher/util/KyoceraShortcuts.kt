package com.flipos.launcher.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * App-drawer entries for Kyocera's own Home menus (Media Center, Tools, Quick
 * Settings), which the stock Kyocera launcher opens but which have no
 * launcher icon of their own. Each is an `<activity-alias>` of
 * [com.flipos.launcher.activities.KyoceraShortcutActivity]. Media Center and
 * Tools name the Kyocera component to open in `target` meta-data (see
 * AndroidManifest.xml); Quick Settings differs by model.
 *
 * Component names were captured on the E4610. Where a menu can't open (another
 * model, or Kyocera's Home app disabled or removed, as on phones set up with
 * only this launcher) the trampoline opens the launcher's own ([PhoneMenus]).
 *
 * On Android 9+ (E4810/E4811) Kyocera Home's Quick Settings menu can't open
 * Airplane mode, Bluetooth or Hotspot unless Kyocera Home is the default
 * launcher, so there the Quick Settings alias opens Kyocera Settings' own copy
 * of the menu first - the one the phone's programmable-key shortcut opens,
 * which works under any launcher. The E4610 keeps Kyocera Home's menu, which
 * works there. [DeviceProfile] holds the choice for each model.
 */
object KyoceraShortcuts {

    const val KYOCERA_HOME_PACKAGE = "jp.kyocera.kyocerahome"

    const val MEDIA_CENTER_ALIAS = "com.flipos.launcher.activities.MediaCenterShortcut"
    const val TOOLS_ALIAS = "com.flipos.launcher.activities.ToolsShortcut"
    const val QUICK_SETTINGS_ALIAS = "com.flipos.launcher.activities.QuickSettingsShortcut"

    /** Fully-qualified alias names, as they appear in ActivityInfo.name. */
    val ALIASES = setOf(MEDIA_CENTER_ALIAS, TOOLS_ALIAS, QUICK_SETTINGS_ALIAS)

    /**
     * Whether this phone gets the three menus: any Kyocera, whatever has been
     * done to its Home app, any phone that has that app, or a model listed to
     * use the launcher's own ([DeviceProfile.ownMenus]).
     */
    fun isSupported(context: Context): Boolean =
        DeviceProfile.current.ownMenus || Build.MANUFACTURER.trim().equals("KYOCERA", ignoreCase = true) || try {
            context.packageManager.getPackageInfo(KYOCERA_HOME_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }

    /**
     * Shows the aliases in the drawer only on phones that get the menus
     * ([isSupported]). Cheap and idempotent: only writes a setting when the
     * state actually changes.
     */
    fun syncEnabled(context: Context) {
        val pm = context.packageManager
        val wanted = if (isSupported(context)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        for (alias in ALIASES) {
            val component = ComponentName(context.packageName, alias)
            if (pm.getComponentEnabledSetting(component) != wanted) {
                pm.setComponentEnabledSetting(component, wanted, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
