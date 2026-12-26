package com.flipos.launcher.util

import android.content.ComponentName
import android.content.Intent
import android.os.Build
import com.flipos.launcher.data.LauncherPrefs

/**
 * What differs between phone models, in one place: which activities open
 * Quick Settings and the file manager, what the keys send, and which of the
 * launcher's own menus and Home key defaults it gets. Everything else reads
 * [current]; nothing else checks Build.MODEL.
 *
 * Add a phone: one entry in [known]. An unknown phone gets a profile chosen
 * by Android version, so other Kyocera models still get Quick Settings.
 */
data class DeviceProfile(
    val name: String,
    /** Build.MODEL values, any case. */
    val models: Set<String> = emptySet(),
    /** Build.MANUFACTURER, any case. */
    val manufacturer: String = KYOCERA,
    /** The phone's own Quick Settings menus, tried in order until one opens; the launcher's own is last. */
    val quickSettings: List<Target>,
    /** The phone's own file manager, as it appears in the app list; null if not known. */
    val fileManager: FileManager? = null,
    /**
     * The outer buttons' raw scan codes -> LauncherPrefs.KEYCODE_EXTRA_*.
     * Per model, since one phone's button is another's keypad: Kyocera's outer
     * Speaker (213) is the XP3800's `#`, and its PTT (231) the Call key.
     */
    val outerKeys: Map<Int, Int> = KYOCERA_OUTER_KEYS,
    /** False where there are no soft keys: what they'd do then moves into Menu or the D-pad. */
    val hasSoftKeys: Boolean = true,
    /** How long Call must stay quiet before it counts, on phones where one press arrives as several. */
    val callBounceMs: Long = 0,
    /** Gets the Quick Settings, Tools and Media Center entries though it isn't a Kyocera. */
    val ownMenus: Boolean = false,
    /** Rows of the launcher's own Quick Settings menu. */
    val settingRows: List<PhoneMenus.Setting> = PhoneMenus.KYOCERA_ROWS,
    /** Apps after the usual ones in the launcher's own Media Center menu. */
    val mediaExtras: List<PhoneMenus.Slot> = emptyList(),
    /** Rows after the apps in the launcher's own Tools menu. */
    val toolRows: List<PhoneMenus.Setting> = emptyList(),
    /** What Home's D-pad opens until the user picks something else ([DefaultKeys]). */
    val homeKeys: HomeKeys = HomeKeys.STANDARD,
) {
    enum class HomeKeys {
        /** Calculator, Calendar, Quick Settings and Notepad. */
        STANDARD,

        /**
         * For phones without soft keys, so Contacts and Messages stay one
         * press away: Up Contacts, Down Camera and Left Quick Settings as on
         * Sonim's own Home, Right Messages.
         */
        SONIM,
    }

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

        /**
         * SOS (763), outer END (764 on the E4810, 172 on the E4610), outer
         * Speaker (765/213) and PTT (766/231).
         */
        private val KYOCERA_OUTER_KEYS = mapOf(
            763 to LauncherPrefs.KEYCODE_EXTRA_1,
            764 to LauncherPrefs.KEYCODE_EXTRA_2,
            765 to LauncherPrefs.KEYCODE_EXTRA_3,
            766 to LauncherPrefs.KEYCODE_EXTRA_4,
            172 to LauncherPrefs.KEYCODE_EXTRA_2,
            213 to LauncherPrefs.KEYCODE_EXTRA_3,
            231 to LauncherPrefs.KEYCODE_EXTRA_4,
        )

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
            // Sonim XP3 (Android 8.1). Speaker and Call's bouncing were
            // captured with getevent; PTT's code is from its key layout file.
            DeviceProfile(
                name = "Sonim XP3800",
                models = setOf("XP3800"),
                manufacturer = "Sonimtech",
                quickSettings = emptyList(),
                fileManager = FileManager("com.android.documentsui"),
                outerKeys = mapOf(
                    186 to LauncherPrefs.KEYCODE_EXTRA_3,
                    528 to LauncherPrefs.KEYCODE_EXTRA_4,
                ),
                hasSoftKeys = false,
                callBounceMs = 100,
                ownMenus = true,
                settingRows = PhoneMenus.SONIM_ROWS,
                mediaExtras = PhoneMenus.SONIM_MEDIA_EXTRAS,
                toolRows = listOf(PhoneMenus.Setting.WORLD_CLOCK, PhoneMenus.Setting.FLASHLIGHT),
                homeKeys = HomeKeys.SONIM,
            ),
        )

        fun find(manufacturer: String, model: String, sdk: Int): DeviceProfile =
            known.firstOrNull { p ->
                manufacturer.trim().equals(p.manufacturer, ignoreCase = true) &&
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
