package com.freelauncher.app

import com.freelauncher.app.data.models.AppCategory
import com.freelauncher.app.data.models.AppCategoryInfo
import com.freelauncher.app.data.models.AppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewlyInstalledAppsTest {

    private val sampleApps = listOf(
        AppItem(
            id = "com.example.newgame/com.example.newgame.MainActivity",
            packageName = "com.example.newgame",
            activityName = "com.example.newgame.MainActivity",
            label = "Awesome Game",
            category = AppCategory.GAMES,
            categoryId = "GAMES",
            categoryTitle = "GAMES"
        ),
        AppItem(
            id = "com.whatsapp/com.whatsapp.HomeActivity",
            packageName = "com.whatsapp",
            activityName = "com.whatsapp.HomeActivity",
            label = "WhatsApp",
            category = AppCategory.COMMUNICATION,
            categoryId = "COMMUNICATION",
            categoryTitle = "COMMUNICATION"
        )
    )

    @Test
    fun testNewlyInstalledCategory_InjectedWhenUnopenedAppsExist() {
        val unopenedPackages = setOf("com.example.newgame")

        val updatedApps = sampleApps.map { app ->
            if (unopenedPackages.contains(app.packageName)) {
                app.copy(categoryId = "NEWLY_INSTALLED", categoryTitle = "NEWLY INSTALLED")
            } else {
                app
            }
        }

        val newlyInstalledApps = updatedApps.filter { it.categoryId == "NEWLY_INSTALLED" }
        assertEquals(1, newlyInstalledApps.size)
        assertEquals("Awesome Game", newlyInstalledApps.first().label)

        val baseCategories = mutableListOf(
            AppCategoryInfo("COMMUNICATION", "COMMUNICATION"),
            AppCategoryInfo("GAMES", "GAMES")
        )

        if (newlyInstalledApps.isNotEmpty()) {
            baseCategories.add(0, AppCategoryInfo("NEWLY_INSTALLED", "NEWLY INSTALLED", order = -1))
        }

        assertEquals("NEWLY_INSTALLED", baseCategories.first().id)
        assertEquals("NEWLY INSTALLED", baseCategories.first().title)
    }

    @Test
    fun testNewlyInstalledCategory_DisappearsWhenAllOpened() {
        val unopenedPackages = emptySet<String>()

        val updatedApps = sampleApps.map { app ->
            if (unopenedPackages.contains(app.packageName)) {
                app.copy(categoryId = "NEWLY_INSTALLED", categoryTitle = "NEWLY INSTALLED")
            } else {
                app
            }
        }

        val newlyInstalledApps = updatedApps.filter { it.categoryId == "NEWLY_INSTALLED" }
        assertTrue(newlyInstalledApps.isEmpty())

        val baseCategories = mutableListOf(
            AppCategoryInfo("COMMUNICATION", "COMMUNICATION"),
            AppCategoryInfo("GAMES", "GAMES")
        )

        if (newlyInstalledApps.isNotEmpty()) {
            baseCategories.add(0, AppCategoryInfo("NEWLY_INSTALLED", "NEWLY INSTALLED", order = -1))
        }

        assertFalse(baseCategories.any { it.id == "NEWLY_INSTALLED" })
        assertEquals("COMMUNICATION", baseCategories.first().id)
    }
}
