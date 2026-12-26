package com.flipos.launcher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRedirectsTest {

    @Test
    fun sonimHomeShortcutScreensOpenKeysAndButtons() {
        val keys = SettingsRedirects.Target.SHORTCUT_KEYS
        assertEquals(keys, SettingsRedirects.match("com.android.settings", "com.android.settings.Settings\$HomeShortcutSettingsActivity", ""))
        assertEquals(keys, SettingsRedirects.match("com.sonim.borqs.launcher", "com.sonim.borqs.launcher.HomeNavigationKeys", ""))
        assertNull(SettingsRedirects.match("com.android.settings", "com.android.settings.Settings", "Settings"))
    }
}
