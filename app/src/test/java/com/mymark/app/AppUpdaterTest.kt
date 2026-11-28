package com.mymark.app

import com.mymark.app.update.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun newerReleaseIsDetected() {
        assertTrue(AppUpdater.isNewerVersion("1.2.0", "1.1.0"))
        assertTrue(AppUpdater.isNewerVersion("v1.10.0", "1.9.9"))
        assertTrue(AppUpdater.isNewerVersion("2.0.0", "1.99.99"))
    }

    @Test
    fun sameOrOlderReleaseIsNotAnUpdate() {
        assertFalse(AppUpdater.isNewerVersion("1.1.0", "1.1.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.1.0", "1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("1.0.9", "1.1.0"))
    }
}
