package com.flipos.launcher.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAppsNotificationTest {

    @Test
    fun `shows only when wanted and another app is Home`() {
        assertTrue(OpenAppsNotification.shouldShow(enabled = true, isHome = false))
        assertFalse(OpenAppsNotification.shouldShow(enabled = true, isHome = true))
        assertFalse(OpenAppsNotification.shouldShow(enabled = false, isHome = false))
        assertFalse(OpenAppsNotification.shouldShow(enabled = false, isHome = true))
    }
}
