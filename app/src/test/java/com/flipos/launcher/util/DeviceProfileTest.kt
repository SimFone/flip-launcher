package com.flipos.launcher.util

import com.flipos.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileTest {

    private val homeMenu = "jp.kyocera.kyocerahome/.QuickSettingsActivity"
    private val settingsMenu = "jp.kyocera.settings.nfp/.core.Settings\$QuickSettingsActivity"

    private fun menus(profile: DeviceProfile) = profile.quickSettings.map { it.component }

    @Test
    fun e4610UsesKyoceraHomeMenuAndDataFolder() {
        val profile = DeviceProfile.find("KYOCERA", "E4610", 25)
        assertEquals(listOf(homeMenu), menus(profile))
        val files = profile.fileManager!!
        assertTrue(files.matches("jp.kyocera.datafolder", "com.cyanogenmod.filemanager.activities.FileManagerTopActivity"))
        assertFalse(files.matches("jp.kyocera.datafolder", "jp.kyocera.gallery.GalleryActivity"))
    }

    @Test
    fun cadenceUsesDataFolderToo() {
        val profile = DeviceProfile.find("KYOCERA", "S2720", 25)
        assertEquals("Kyocera Cadence", profile.name)
        assertEquals(listOf(homeMenu), menus(profile))
        assertTrue(profile.fileManager!!.matches("jp.kyocera.datafolder", "com.cyanogenmod.filemanager.activities.FileManagerTopActivity"))
    }

    @Test
    fun e4810AndE4811TryKyoceraSettingsFirst() {
        for (model in listOf("E4810", "e4811 ")) {
            val profile = DeviceProfile.find("Kyocera", model, 28)
            assertEquals(listOf(settingsMenu, homeMenu), menus(profile))
            assertTrue(profile.fileManager!!.matches("jp.kyocera.filemanager.launcher", "any.Activity"))
        }
    }

    @Test
    fun kyoceraKeysAreUnchanged() {
        for (model in listOf("E4610", "S2720", "E4810", "E4811", "E9999")) {
            val profile = DeviceProfile.find("KYOCERA", model, 28)
            assertEquals(LauncherPrefs.KEYCODE_EXTRA_1, profile.outerKeys[763])
            assertEquals(LauncherPrefs.KEYCODE_EXTRA_2, profile.outerKeys[172])
            assertEquals(LauncherPrefs.KEYCODE_EXTRA_3, profile.outerKeys[213])
            assertEquals(LauncherPrefs.KEYCODE_EXTRA_4, profile.outerKeys[231])
            assertTrue(profile.hasSoftKeys)
            assertEquals(0L, profile.callBounceMs)
            assertEquals(PhoneMenus.KYOCERA_ROWS, profile.settingRows)
            assertEquals(DeviceProfile.HomeKeys.STANDARD, profile.homeKeys)
        }
    }

    @Test
    fun xp3800HasItsOwnKeysAndMenus() {
        val profile = DeviceProfile.find("Sonimtech", "XP3800", 27)
        assertEquals("Sonim XP3800", profile.name)
        // Pound and Call are the keypad's own, not outer buttons.
        assertNull(profile.outerKeys[213])
        assertNull(profile.outerKeys[231])
        assertEquals(LauncherPrefs.KEYCODE_EXTRA_3, profile.outerKeys[186])
        assertEquals(LauncherPrefs.KEYCODE_EXTRA_4, profile.outerKeys[528])
        assertFalse(profile.hasSoftKeys)
        assertTrue(profile.ownMenus)
        assertTrue(menus(profile).isEmpty())
        assertTrue(PhoneMenus.Setting.HOTSPOT_QUALCOMM in profile.settingRows)
        // The model alone isn't enough.
        assertEquals("Generic", DeviceProfile.find("KYOCERA", "XP3800", 27).name)
    }

    @Test
    fun modelDefaultsKeepTheUsersOwnKeys() {
        // Fresh install: only unset keys.
        assertTrue(DefaultKeys.mayReplace(null, "calc", seeded = false))
        assertFalse(DefaultKeys.mayReplace("mine", "calc", seeded = false))
        // Already given the standard defaults: those, but not a choice or a cleared key.
        assertTrue(DefaultKeys.mayReplace("calc", "calc", seeded = true))
        assertTrue(DefaultKeys.mayReplace(null, null, seeded = true))
        assertFalse(DefaultKeys.mayReplace("mine", "calc", seeded = true))
        assertFalse(DefaultKeys.mayReplace(null, "calc", seeded = true))
    }

    @Test
    fun unknownPhonesGoByAndroidVersion() {
        val old = DeviceProfile.find("KYOCERA", "E9999", 25)
        assertEquals(listOf(homeMenu), menus(old))
        assertNull(old.fileManager)
        assertEquals(listOf(settingsMenu, homeMenu), menus(DeviceProfile.find("Other", "E4610", 29)))
    }
}
