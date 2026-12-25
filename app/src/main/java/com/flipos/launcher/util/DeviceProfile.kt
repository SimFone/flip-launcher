package com.flipos.launcher.util

import android.content.ComponentName
import android.content.Intent
import android.os.Build

/**
 * What differs between phone models, in one place: which activities open
 * Quick Settings and the file manager. Everything else reads [current];
 * nothing else checks Build.MODEL.
 *
 * Add a phone: one entry in [known]. An unknown phone gets a profile chosen
 * by Android version, so other Kyocera models still get Quick Settings.
 */
data class DeviceProfile(
    val name: String,
    /** Build.MODEL values, any case. */
    val models: Set<String> = emptySet(),
    /** Quick Settings menus, tried in order until one opens. */
    val quickSettings: List<Target>,
    /** The phone's own file manager, as it appears in the app list; null if not known. */
    val fileManager: FileManager? = null,
) {
    /** An activity (`package/class`, class may start with a dot) and the action it's sent. */
    data class Target(val component: String, val action: String = Intent.ACTION_MAIN) {
        fun intent(): Intent = Intent(action).setComponent(ComponentName.unflattenFromString(component))
    }

    /** [activity] is needed only where the package has other launcher entries too. */
    data class FileManager(val packageName: String, val activity: String? = null) {
        fun matches(packageName: String, activityName: String): Boolean =
            packageName == this.packageName && (activity == null || activityName == activity)
    }

    companion object {
        /** Kyocera Home's menu. On Android 9+ some rows fail unless Kyocera Home is the default launcher. */
        private val HOME_QUICK_SETTINGS = Target("jp.kyocera.kyocerahome/.QuickSettingsActivity")

        /**
         * Kyocera Settings' copy, sent exactly as the phone's own
         * programmable-key shortcut sends it (captured from logcat on Android
         * 9+). Works under any launcher; doesn't exist on the E4610.
         */
        private val SETTINGS_QUICK_SETTINGS = Target(
            "jp.kyocera.settings.nfp/.core.Settings\$QuickSettingsActivity",
            "jp.kyocera.settings.programmablekey.action.SHORTCUTS",
        )

        private const val KYOCERA = "KYOCERA"

        /** The E4610's and Cadence's. The same package also holds the Gallery entry. */
        private val DATA_FOLDER = FileManager(
            "jp.kyocera.datafolder",
            "com.cyanogenmod.filemanager.activities.FileManagerTopActivity",
        )

        private val known = listOf(
            DeviceProfile(
                name = "Kyocera E4610",
                models = setOf("E4610"),
                quickSettings = listOf(HOME_QUICK_SETTINGS),
                fileManager = DATA_FOLDER,
            ),
            DeviceProfile(
                name = "Kyocera Cadence",
                models = setOf("S2720"),
                quickSettings = listOf(HOME_QUICK_SETTINGS),
                fileManager = DATA_FOLDER,
            ),
            DeviceProfile(
                name = "Kyocera E4810/E4811",
                models = setOf("E4810", "E4811"),
                quickSettings = listOf(SETTINGS_QUICK_SETTINGS, HOME_QUICK_SETTINGS),
                fileManager = FileManager("jp.kyocera.filemanager.launcher"),
            ),
        )

        fun find(manufacturer: String, model: String, sdk: Int): DeviceProfile =
            known.firstOrNull { p ->
                manufacturer.trim().equals(KYOCERA, ignoreCase = true) &&
                    p.models.any { it.equals(model.trim(), ignoreCase = true) }
            } ?: DeviceProfile(
                name = "Generic",
                quickSettings = if (sdk >= Build.VERSION_CODES.P) {
                    listOf(SETTINGS_QUICK_SETTINGS, HOME_QUICK_SETTINGS)
                } else {
                    listOf(HOME_QUICK_SETTINGS)
                },
            )

        val current: DeviceProfile by lazy { find(Build.MANUFACTURER, Build.MODEL, Build.VERSION.SDK_INT) }
    }
}
