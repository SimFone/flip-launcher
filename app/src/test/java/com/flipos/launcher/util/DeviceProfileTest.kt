package com.flipos.launcher.util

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
    fun unknownPhonesGoByAndroidVersion() {
        val old = DeviceProfile.find("KYOCERA", "E9999", 25)
        assertEquals(listOf(homeMenu), menus(old))
        assertNull(old.fileManager)
        assertEquals(listOf(settingsMenu, homeMenu), menus(DeviceProfile.find("Other", "E4610", 29)))
    }
}
