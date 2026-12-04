package com.buglist.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.buglist.presentation.dashboard.GyroEffectStage
import com.buglist.presentation.dashboard.GyroPose
import com.buglist.presentation.theme.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class GyroVisualTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allFiveScenesRenderAndFollowTheSameBoundedPose() {
        var pose by mutableStateOf(GyroPose())
        compose.setContent {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                listOf(DashboardEffect.PRISM to AppDesign.CLASSIC, DashboardEffect.SATURN to AppDesign.ORBIT,
                    DashboardEffect.COMPASS to AppDesign.GOLD, DashboardEffect.PORTAL to AppDesign.NEON,
                    DashboardEffect.CHARM to AppDesign.GOLD).forEach { (effect, design) ->
                    CompositionLocalProvider(LocalBugListPalette provides design.palette(), LocalAppDesign provides design,
                        LocalMotionEnabled provides false, LocalGyroEnabled provides false) {
                        MaterialTheme(typography = BugListTypography) {
                            Surface(color = design.palette().Background) {
                                GyroEffectStage(effect = effect, testPose = pose)
                            }
                        }
                    }
                }
            }
        }
        val neutral = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.runOnIdle { pose = GyroPose(.65f, -.3f, .3f) }
        val tilted = compose.onRoot().captureToImage().asAndroidBitmap()
        assertFalse("The scene geometry must react to pose changes", neutral.sameAs(tilted))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "gyro-effects.png").outputStream().use {
            tilted.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        compose.onNodeWithContentDescription("Holo-Prisma, interaktive Vorschau").assertIsNotEnabled()
    }
}
