package com.flipos.launcher.util

import com.flipos.launcher.data.UpdateChecker.CHECK_INTERVAL_MS
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyUpdateCheckTest {

    private val now = 1_800_000_000_000L

    @Test
    fun `due a week after the last check, or when never checked`() {
        assertTrue(WeeklyUpdateCheck.isDue(now, last = 0L))
        assertTrue(WeeklyUpdateCheck.isDue(now, last = now - CHECK_INTERVAL_MS))
        assertFalse(WeeklyUpdateCheck.isDue(now, last = now - CHECK_INTERVAL_MS + 1))
        assertFalse(WeeklyUpdateCheck.isDue(now, last = now))
    }

    @Test
    fun `due when the clock was turned back`() {
        assertTrue(WeeklyUpdateCheck.isDue(now, last = now + 1))
    }
}
