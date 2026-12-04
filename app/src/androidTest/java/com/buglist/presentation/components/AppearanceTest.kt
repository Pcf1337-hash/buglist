package com.buglist.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.buglist.presentation.dashboard.OrbitBalanceHeader
import com.buglist.presentation.settings.AppearanceSection
import com.buglist.presentation.theme.*
import com.buglist.util.KEY_APP_DESIGN
import com.buglist.util.KEY_UI_MOTION
import com.buglist.util.appDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Isolated Compose host: renders only synthetic values, never opens a user's ledger. */
class AppearanceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectingDesignPersistsAndUpdatesTheRootTheme() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        runBlocking { context.appDataStore.edit { it[KEY_APP_DESIGN] = "classic"; it[KEY_UI_MOTION] = false } }
        compose.setContent {
            BugListAppSurface {
                val design = LocalAppDesign.current
                val scope = rememberCoroutineScope()
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    AppearanceSection(design) { selected ->
                        scope.launch { context.appDataStore.edit { it[KEY_APP_DESIGN] = selected.id } }
                    }
                    androidx.compose.material3.Text("Aktiv: ${design.id}")
                }
            }
        }
        compose.onNodeWithText("Orbit").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Aktiv: orbit").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Aktiv: orbit").assertExists()
        compose.onAllNodes(isSelected() and hasClickAction()).assertCountEquals(1)
        compose.onNodeWithText("Gold").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Aktiv: gold").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Aktiv: gold").assertExists()
    }

    @Test fun captureThemesAndLargeTextWithSyntheticLedger() {
        var design by mutableStateOf(AppDesign.ORBIT)
        var fontScale by mutableFloatStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalBugListPalette provides design.palette(), LocalAppDesign provides design,
                LocalMotionEnabled provides false, LocalDensity provides Density(density.density, fontScale)
            ) {
                MaterialTheme(typography = BugListTypography) {
                    Surface(color = design.palette().Background) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            com.buglist.presentation.dashboard.GyroEffectStage(effect = DashboardEffect.AUTO.resolve(design), testPose = com.buglist.presentation.dashboard.GyroPose(.55f, -.3f, .2f))
                            OrbitBalanceHeader(1245.50, 1595.50, 350.0)
                            AppearanceSection(design) { design = it }
                        }
                    }
                }
            }
        }
        AppDesign.entries.forEach { selected ->
            compose.runOnIdle { design = selected }
            saveScreenshot("appearance-${selected.id}")
        }
        compose.runOnIdle { design = AppDesign.ORBIT; fontScale = 1.5f }
        saveScreenshot("appearance-orbit-large-text")
        compose.onNodeWithText("Netto-Bilanz").assertIsDisplayed()
    }

    private fun saveScreenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.getExternalFilesDir(null), "${InstrumentationRegistry.getArguments().getString("screenshotPrefix", "")}$name.png")
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        file.outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
