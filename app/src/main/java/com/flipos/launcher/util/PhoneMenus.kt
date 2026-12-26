package com.flipos.launcher.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.StringRes
import com.flipos.launcher.R

/**
 * The launcher's own Tools, Media Center and Quick Settings menus, shown by
 * [com.flipos.launcher.activities.PhoneMenuActivity] where Kyocera's can't
 * open: its Home app, which holds them, may be disabled or removed. Contents
 * follow Kyocera's menus (read from the E4610's Home app), plus Gallery and
 * Flashlight; anything this phone lacks is left out.
 */
object PhoneMenus {

    /**
     * One app in a menu: the first of [packages] with an entry in the app
     * list. [activity] picks among a package's entries where it has several.
     */
    data class Slot(val packages: List<String>, val activity: String? = null) {
        constructor(vararg packages: String) : this(packages.toList())
    }

    private const val FILE_MANAGER_ACTIVITY = "com.cyanogenmod.filemanager.activities.FileManagerTopActivity"
    private const val DATA_FOLDER = "jp.kyocera.datafolder"

    val TOOLS = listOf(
        Slot("com.kyocera.calculator2", "com.android.calculator2"),
        Slot("com.kyocera.tipcalculator"),
        Slot("com.kyocera.unitconverter"),
        Slot("com.android.calendar"),
        Slot("com.kyocera.alarm", "com.android.deskclock"),
        Slot("com.kyocera.timer"),
        Slot("com.kyocera.stopwatch"),
        Slot("com.kyocera.worldclock"),
        Slot("jp.kyocera.memo"),
        Slot("com.kyocera.flashlight"),
    )

    val MEDIA_CENTER = listOf(
        Slot("jp.kyocera.cameraAFP", "jp.kyocera.camera", "com.borqs.camera", "com.android.camera2", "com.android.camera"),
        Slot("jp.kyocera.gallery.launcher", "jp.kyocera.gallery", "com.android.gallery3d"),
        Slot(listOf(DATA_FOLDER), "jp.kyocera.gallery.GalleryActivity"),
        Slot("com.kyocera.musicplayer", "com.android.music"),
        Slot("com.android.fmradio", "com.caf.fmradio"),
        Slot("jp.kyocera.filemanager.launcher"),
        Slot(listOf(DATA_FOLDER), FILE_MANAGER_ACTIVITY),
        Slot("jp.kyocera.kc_soundrecorder", "com.android.soundrecorder"),
    )

    /** Added to [MEDIA_CENTER] on the Sonim XP3800: Files and Downloads. */
    val SONIM_MEDIA_EXTRAS = listOf(Slot("com.android.documentsui"), Slot("com.android.providers.downloads.ui"))

    /** The entries of [apps] that fill [slots], in menu order. */
    fun <T> pick(slots: List<Slot>, apps: List<T>, packageOf: (T) -> String, activityOf: (T) -> String): List<T> =
        slots.mapNotNull { slot ->
            slot.packages.firstNotNullOfOrNull { pkg ->
                apps.firstOrNull { packageOf(it) == pkg && (slot.activity == null || activityOf(it) == slot.activity) }
            }
        }.distinct()

    /**
     * A Quick Settings row: the first of [components] (`package/class`) this
     * phone has, else whatever handles one of [actions].
     */
    enum class Setting(
        @StringRes val labelRes: Int,
        val icon: String,
        val components: List<String> = emptyList(),
        val actions: List<String> = emptyList(),
        /** The Settings.Global switch to show as On/Off, or null where the row has none. */
        val stateKey: String? = null,
    ) {
        WIFI(R.string.quick_wifi, "ic_wifi", actions = listOf(Settings.ACTION_WIFI_SETTINGS), stateKey = Settings.Global.WIFI_ON),
        AIRPLANE(
            R.string.quick_airplane, "ic_airplane_mode",
            actions = listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS), stateKey = Settings.Global.AIRPLANE_MODE_ON,
        ),
        MOBILE_DATA(
            R.string.quick_mobile_data, "ic_sim",
            actions = listOf(Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS),
        ),
        BLUETOOTH(
            R.string.quick_bluetooth, "ic_bluetooth",
            actions = listOf(Settings.ACTION_BLUETOOTH_SETTINGS), stateKey = Settings.Global.BLUETOOTH_ON,
        ),
        HOTSPOT(
            R.string.quick_hotspot, "ic_hotspot",
            components = listOf(
                "com.android.settings/.Settings\$WifiApSettingsActivity",
                "com.android.settings/.Settings\$TetherSettingsActivity",
            ),
        ),
        // Both of the E4610's display screens handle the action; its keypad one comes first.
        DISPLAY(
            R.string.quick_display, "ic_display",
            components = listOf("com.android.settings/.afp.DisplaySettings"),
            actions = listOf(Settings.ACTION_DISPLAY_SETTINGS),
        ),

        // Rows for phones other than Kyocera's, from the Sonim XP3800.
        WIFI_CALLING(
            R.string.quick_wifi_calling, "ic_phone",
            actions = listOf("android.settings.WIFI_CALLING_SETTINGS"),
        ),
        HOTSPOT_QUALCOMM(
            R.string.quick_hotspot, "ic_hotspot",
            components = listOf("com.qualcomm.qti.extsettings/.WifiApSettingsActivity", "com.android.settings/.TetherSettings"),
        ),

        /** Switched right here ([Torch]): no app or screen to open. */
        FLASHLIGHT(R.string.quick_flashlight, "ic_flashlight"),
        SOUND_PROFILES(
            R.string.quick_sound_profiles, "ic_notices",
            actions = listOf("borqs.intent.action.MULTI_PROFILE"),
        ),
        SOUND(
            R.string.quick_sound, "ic_sound",
            actions = listOf(Settings.ACTION_SOUND_SETTINGS),
        ),
        DO_NOT_DISTURB(
            R.string.quick_dnd, "ic_security",
            actions = listOf("android.settings.ZEN_MODE_SETTINGS"),
        ),
        BATTERY(
            R.string.quick_battery, "ic_battery",
            actions = listOf(Intent.ACTION_POWER_USAGE_SUMMARY),
        ),
        LOCATION(
            R.string.quick_location, "ic_navigation",
            actions = listOf(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        ),
        NOTIFICATIONS(
            R.string.quick_notifications, "ic_notices",
            components = listOf("com.android.systemui/.NotificationManagerActivity"),
        ),

        /** Opens a second menu, [CALLS_AND_PHONE]. */
        CALLS_AND_PHONE_MENU(R.string.quick_calls_phone, "ic_phone"),
        CALL_LOG(
            R.string.quick_call_log, "ic_call_log",
            actions = listOf("com.android.phone.action.RECENT_CALLS"),
        ),
        SPEED_DIAL(
            R.string.quick_speed_dial, "ic_dialpad",
            components = listOf("com.android.dialer/.SpeedDialSettingsActivity"),
        ),
        CALL_SETTINGS(
            R.string.quick_call_settings, "ic_phone",
            actions = listOf("android.telecom.action.SHOW_CALL_SETTINGS"),
        ),
        VOICEMAIL(
            R.string.quick_voicemail, "ic_voicemail",
            actions = listOf("android.telephony.action.CONFIGURE_VOICEMAIL"),
        ),
        FLIP(
            R.string.quick_flip, "ic_phone",
            components = listOf("com.android.dialer/.settings.FlipFlopSettings"),
        ),
        PROGRAMMABLE_KEY(
            R.string.quick_programmable_key, "ic_wrench",
            components = listOf("com.android.settings/.Settings\$ProgrammableKeyActivity"),
        ),
        SIM_CARDS(
            R.string.quick_sim_cards, "ic_sim",
            actions = listOf("com.qualcomm.qti.simsettings.SIM_SETTINGS"),
        ),
        EMERGENCY_INFO(
            R.string.quick_emergency_info, "ic_emergency",
            actions = listOf("android.telephony.action.EMERGENCY_ASSISTANCE"),
        ),
        WORLD_CLOCK(
            R.string.quick_world_clock, "ic_world_clock",
            components = listOf("com.android.deskclock/.worldclock.CitySelectionActivity"),
        ),
    }

    /** Quick Settings as Kyocera has it. */
    val KYOCERA_ROWS = listOf(
        Setting.WIFI, Setting.AIRPLANE, Setting.MOBILE_DATA, Setting.BLUETOOTH, Setting.HOTSPOT, Setting.DISPLAY,
    )

    /** Quick Settings as on Sonim's own Home, then the screens reached from its options menu and Settings. */
    val SONIM_ROWS = listOf(
        Setting.WIFI, Setting.WIFI_CALLING, Setting.MOBILE_DATA, Setting.BLUETOOTH, Setting.FLASHLIGHT,
        Setting.AIRPLANE, Setting.SOUND_PROFILES, Setting.HOTSPOT_QUALCOMM, Setting.SOUND, Setting.DO_NOT_DISTURB,
        Setting.DISPLAY, Setting.BATTERY, Setting.LOCATION, Setting.NOTIFICATIONS, Setting.CALLS_AND_PHONE_MENU,
    )

    /** What [Setting.CALLS_AND_PHONE_MENU] opens. */
    val CALLS_AND_PHONE = listOf(
        Setting.CALL_LOG, Setting.SPEED_DIAL, Setting.CALL_SETTINGS, Setting.VOICEMAIL, Setting.FLIP,
        Setting.PROGRAMMABLE_KEY, Setting.SIM_CARDS, Setting.EMERGENCY_INFO,
    )

    /** Whether this phone can do [setting] at all; if not, its row is left out. */
    fun isAvailable(context: Context, setting: Setting): Boolean = when (setting) {
        Setting.FLASHLIGHT -> Torch.isAvailable(context)
        Setting.CALLS_AND_PHONE_MENU -> CALLS_AND_PHONE.any { isAvailable(context, it) }
        else -> intentFor(context, setting) != null
    }

    /** The screen [setting] opens on this phone, or null. Always one exact screen, so Android never asks which. */
    fun intentFor(context: Context, setting: Setting): Intent? {
        setting.components.mapNotNull { ComponentName.unflattenFromString(it) }
            .firstOrNull { canOpen(context, it) }
            ?.let { return Intent(Intent.ACTION_MAIN).setComponent(it) }
        for (action in setting.actions) {
            @Suppress("DEPRECATION") // int-flags overload kept for minSdk 21 compatibility
            context.packageManager.queryIntentActivities(Intent(action), 0)
                .mapNotNull { it.activityInfo }
                .map { ComponentName(it.packageName, it.name) }
                .firstOrNull { canOpen(context, it) }
                ?.let { return Intent(action).setComponent(it) }
        }
        return null
    }

    /** Whether [setting] is switched on, or null if it has no switch we can read. */
    fun isOn(context: Context, setting: Setting): Boolean? = try {
        if (setting == Setting.FLASHLIGHT) Torch.isOn else setting.stateKey?.let { Settings.Global.getInt(context.contentResolver, it) != 0 }
    } catch (e: Exception) {
        null
    }

    /**
     * Whether another app's screen can be opened right now. The lookup skips
     * a disabled or removed app's screens, unlike
     * `getPackageInfo`, which still finds a disabled app.
     */
    fun canOpen(context: Context, component: ComponentName): Boolean = try {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getActivityInfo(component, 0)
        info.exported && info.applicationInfo.enabled
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
