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
    fun latestTagIsParsedFromRedirectLocation() {
        assertTrue(
            AppUpdater.latestTagFromLocation(
                "https://github.com/astanabesta/MyMark/releases/tag/v1.3.2"
            ) == "v1.3.2"
        )
        assertTrue(
            AppUpdater.latestTagFromLocation(
                "https://api.github.com/repos/astanabesta/MyMark/releases/tags/v1.3.2"
            ) == "v1.3.2"
        )
        assertTrue(
            AppUpdater.latestTagFromLocation(
                "https://github.com/astanabesta/MyMark/releases/tags/v2.0.0?src=app"
            ) == "v2.0.0"
        )
        assertTrue(AppUpdater.latestTagFromLocation("https://github.com/astanabesta/MyMark/releases") == null)
        assertTrue(AppUpdater.latestTagFromLocation(null) == null)
    }

    @Test
    fun sameOrOlderReleaseIsNotAnUpdate() {
        assertFalse(AppUpdater.isNewerVersion("1.1.0", "1.1.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.1.0", "1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("1.0.9", "1.1.0"))
    }
}
