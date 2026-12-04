package com.buglist.presentation.components

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.test.platform.app.InstrumentationRegistry
import com.buglist.BugListApplication
import com.buglist.MainActivity
import com.buglist.data.local.entity.DebtEntryEntity
import com.buglist.data.local.entity.PersonEntity
import com.buglist.di.DatabaseProvider
import com.buglist.presentation.dashboard.DashboardScreen
import com.buglist.presentation.person_detail.PersonDetailScreen
import com.buglist.presentation.settings.SettingsScreen
import com.buglist.presentation.statistics.StatisticsScreen
import com.buglist.presentation.theme.BugListAppSurface
import com.buglist.util.KEY_APP_DESIGN
import com.buglist.util.KEY_UI_MOTION
import com.buglist.util.appDataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Real screen/ViewModel/database smoke test in com.buglist.dev, using synthetic data only. */
class DesignFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun changeDesignThenInspectDashboardDetailsAndStatistics() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".dev")) { "Device QA must use the isolated debug package" }
        val app = context.applicationContext as BugListApplication
        val provider = compose.activity.databaseProvider
        provider.initializeAsync(app)
        runBlocking {
            context.appDataStore.edit { it[KEY_APP_DESIGN] = "classic"; it[KEY_UI_MOTION] = false }
            val database = provider.getDatabase()
            if (database.personDao().getAllPersonsSnapshot().none { it.name == "Alex · Design-Test" }) {
                val personId = database.personDao().insert(PersonEntity(name = "Alex · Design-Test"))
                database.debtEntryDao().insert(DebtEntryEntity(personId = personId, amount = 1595.50, isOwedToMe = true, date = 1796306400000L, description = "Gemeinsames Wochenende"))
                val secondId = database.personDao().insert(PersonEntity(name = "Sam · Design-Test"))
                database.debtEntryDao().insert(DebtEntryEntity(personId = secondId, amount = 350.0, isOwedToMe = false, date = 1796306400000L, description = "Tickets"))
            }
        }
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                BugListAppSurface {
                    val nav = rememberNavController()
                    NavHost(nav, "dashboard") {
                        composable("dashboard") {
                            DashboardScreen(onPersonClick = { nav.navigate("person/$it") }, onAddItem = {},
                                onStatistics = { nav.navigate("statistics") }, onSettings = { nav.navigate("settings") })
                        }
                        composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }, onAppearance = { nav.navigate("appearance") }) }
                        composable("appearance") { com.buglist.presentation.settings.AppearanceScreen(onBack = { nav.popBackStack() }) }
                        composable("statistics") { StatisticsScreen(onBack = { nav.popBackStack() }, onNavigateToPerson = { nav.navigate("person/$it") }) }
                        composable("person/{personId}", arguments = listOf(navArgument("personId") { type = NavType.LongType })) {
                            PersonDetailScreen(onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Alex · Design-Test").fetchSemanticsNodes().isNotEmpty() }
        screenshot("dashboard-classic")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        screenshot("settings-classic")
        compose.onNodeWithText("Darstellung").performClick()
        compose.onNodeWithText("Orbit").performScrollTo().performClick()
        compose.waitForIdle()
        screenshot("settings-orbit")
        compose.onNodeWithText("Effekte").performClick()
        compose.onNode(hasText("Plasma-Portal") and hasClickAction()).performScrollTo().performClick()
        screenshot("appearance-effects")
        compose.onNodeWithText("Bewegung").performScrollTo().performClick()
        compose.onNodeWithText("Intensität").assertExists()
        screenshot("appearance-motion")
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithText("Netto-Bilanz").assertExists()
        screenshot("dashboard-orbit")
        compose.onNodeWithText("Alex · Design-Test").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Gemeinsames Wochenende", substring = true).fetchSemanticsNodes().isNotEmpty() }
        screenshot("person-orbit")
        compose.onNodeWithContentDescription("Schuld hinzufügen").performClick()
        compose.onNodeWithText("NEUE SCHULD").assertExists()
        screenshot("add-debt-orbit", dialog = true)
        compose.onNodeWithContentDescription("Schließen").performClick()
        compose.onNodeWithText("TILGEN").performClick()
        screenshot("settlement-orbit", dialog = true)
        compose.onNodeWithContentDescription("Schließen").performClick()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithContentDescription("Statistiken").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }
        screenshot("statistics-orbit")
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("Darstellung").performClick()
        compose.onNodeWithText("Neon Pulse").performScrollTo().performClick()
        runBlocking { context.appDataStore.edit { it[KEY_UI_MOTION] = true } }
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithContentDescription("Plasma-Portal, interaktive Vorschau").performClick()
        screenshot("dashboard-neon")
    }

    private fun screenshot(name: String, dialog: Boolean = false) {
        compose.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = if (dialog) compose.onNode(isDialog()) else compose.onRoot()
        val bitmap = root.captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "${InstrumentationRegistry.getArguments().getString("screenshotPrefix", "")}$name.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
