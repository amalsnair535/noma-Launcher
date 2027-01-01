package com.freelauncher.app

import com.freelauncher.app.data.models.AppCategory
import com.freelauncher.app.data.models.AppItem
import com.freelauncher.app.data.service.InstalledAppMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedAppsResilienceTest {

    private val sampleApps = listOf(
        AppItem(
            id = "com.whatsapp/com.whatsapp.HomeActivity",
            packageName = "com.whatsapp",
            activityName = "com.whatsapp.HomeActivity",
            label = "WhatsApp",
            category = AppCategory.COMMUNICATION,
            categoryId = "COMMUNICATION",
            categoryTitle = "COMMUNICATION",
            monogram = "WA"
        ),
        AppItem(
            id = "com.google.android.youtube/com.google.android.youtube.MainActivity",
            packageName = "com.google.android.youtube",
            activityName = "com.google.android.youtube.MainActivity",
            label = "YouTube",
            category = AppCategory.MEDIA,
            categoryId = "MEDIA",
            categoryTitle = "MEDIA",
            monogram = "YT"
        ),
        AppItem(
            id = "com.whatsapp/com.whatsapp.HomeActivity#user_10",
            packageName = "com.whatsapp",
            activityName = "com.whatsapp.HomeActivity",
            label = "WhatsApp (Dual)",
            category = AppCategory.COMMUNICATION,
            categoryId = "COMMUNICATION",
            categoryTitle = "COMMUNICATION",
            monogram = "WA",
            userSerialNumber = 10L,
            isDualApp = true
        )
    )

    @Test
    fun testFindAppForPinnedId_ExactMatch() {
        val match = InstalledAppMatcher.findAppForPinnedId(
            "com.whatsapp/com.whatsapp.HomeActivity",
            sampleApps
        )
        assertNotNull(match)
        assertEquals("com.whatsapp/com.whatsapp.HomeActivity", match?.id)
    }

    @Test
    fun testFindAppForPinnedId_ActivityRenamedAfterAppUpdate() {
        // App was pinned as OldActivity, but Play Store update renamed activity to HomeActivity
        val match = InstalledAppMatcher.findAppForPinnedId(
            "com.whatsapp/com.whatsapp.OldMainActivity",
            sampleApps
        )
        assertNotNull(match)
        assertEquals("com.whatsapp/com.whatsapp.HomeActivity", match?.id)
    }

    @Test
    fun testFindAppForPinnedId_PackageOnlyId() {
        // App was pinned using package-only ID "com.google.android.youtube"
        val match = InstalledAppMatcher.findAppForPinnedId(
            "com.google.android.youtube",
            sampleApps
        )
        assertNotNull(match)
        assertEquals("com.google.android.youtube/com.google.android.youtube.MainActivity", match?.id)
    }

    @Test
    fun testFindAppForPinnedId_DualAppProfileSerial() {
        // Dual app pinned with user serial number
        val match = InstalledAppMatcher.findAppForPinnedId(
            "com.whatsapp/com.whatsapp.OldActivity#user_10",
            sampleApps
        )
        assertNotNull(match)
        assertEquals("com.whatsapp/com.whatsapp.HomeActivity#user_10", match?.id)
        assertTrue(match?.isDualApp == true)
    }

    @Test
    fun testFindAppForPinnedId_MissingApp_ReturnsNull() {
        val match = InstalledAppMatcher.findAppForPinnedId(
            "com.uninstalled.app/com.uninstalled.app.MainActivity",
            sampleApps
        )
        assertNull(match)
    }
}
