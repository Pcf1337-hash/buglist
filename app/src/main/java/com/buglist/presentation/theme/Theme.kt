package com.buglist.presentation.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import kotlinx.coroutines.flow.catch
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buglist.util.appDataStore
import com.buglist.util.KEY_APP_DESIGN
import com.buglist.util.KEY_UI_MOTION
import com.buglist.util.KEY_DASHBOARD_EFFECT
import com.buglist.util.KEY_GYRO_ENABLED
import com.buglist.util.KEY_GYRO_STRENGTH
import com.buglist.util.KEY_AMBIENT_MOTION
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Shared Material 3 roles for the selectable BugList designs.
 *
 * Maps the street-style design palette to Material 3 color roles.
 * Each design keeps the high-contrast dark surfaces used by the app.
 */
private val BugListShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun colorScheme(BugListColors: BugListPalette) = darkColorScheme(
    primary            = BugListColors.Gold,
    onPrimary          = BugListColors.SurfaceDark,
    primaryContainer   = BugListColors.GoldDim,
    onPrimaryContainer = BugListColors.SurfaceDark,

    secondary            = BugListColors.TextPrimary,
    onSecondary          = BugListColors.SurfaceDark,
    secondaryContainer   = BugListColors.SurfaceElevated,
    onSecondaryContainer = BugListColors.TextPrimary,

    tertiary   = BugListColors.DebtGreen,
    onTertiary = BugListColors.SurfaceDark,

    error   = BugListColors.DebtRed,
    onError = BugListColors.SurfaceDark,

    background   = BugListColors.SurfaceDark,
    onBackground = BugListColors.TextPrimary,

    surface          = BugListColors.SurfaceCard,
    onSurface        = BugListColors.TextPrimary,
    surfaceVariant   = BugListColors.SurfaceElevated,
    onSurfaceVariant = BugListColors.TextSecondary,

    outline        = BugListColors.BorderSubtle,
    outlineVariant = BugListColors.TextMuted,

    surfaceContainerLowest = BugListColors.SurfaceDark,
    surfaceContainerLow = BugListColors.SurfaceCard,
    surfaceContainer = BugListColors.Surface,
    surfaceContainerHigh = BugListColors.SurfaceElevated,
    surfaceContainerHighest = BugListColors.SurfaceHigh,

    scrim            = BugListColors.SurfaceDark,
    inverseSurface   = BugListColors.TextPrimary,
    inverseOnSurface = BugListColors.SurfaceDark,
    inversePrimary   = BugListColors.GoldDim,
)

/** Preferences are collected above navigation, so changing design preserves the back stack. */
@Composable
fun BugListAppSurface(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences by androidx.compose.runtime.remember(context) {
        context.appDataStore.data.catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    if (preferences == null) {
        Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xFF0B0B16)) {}
        return
    }
    val design = AppDesign.fromId(preferences?.get(KEY_APP_DESIGN))
    val palette = androidx.compose.runtime.remember(design) { design.palette() }
    val motion = (preferences?.get(KEY_UI_MOTION) ?: true) && systemAnimationsEnabled()
    androidx.compose.runtime.CompositionLocalProvider(
        LocalBugListPalette provides palette,
        LocalAppDesign provides design,
        LocalMotionEnabled provides motion,
        LocalDashboardEffect provides if (preferences?.get(KEY_AMBIENT_MOTION) == false) DashboardEffect.NONE else DashboardEffect.fromId(preferences?.get(KEY_DASHBOARD_EFFECT)),
        LocalGyroEnabled provides (preferences?.get(KEY_GYRO_ENABLED) ?: true),
        LocalGyroStrength provides (preferences?.get(KEY_GYRO_STRENGTH)?.takeIf { it.isFinite() }?.coerceIn(.35f, 1.65f) ?: 1f)
    ) {
        MaterialTheme(
            colorScheme = colorScheme(palette),
            typography = BugListTypography,
            shapes = BugListShapes
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = palette.SurfaceDark) { content() }
        }
    }
}

@Composable
private fun systemAnimationsEnabled(): Boolean {
    val resolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
    var enabled by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(android.animation.ValueAnimator.areAnimatorsEnabled()) }
    androidx.compose.runtime.DisposableEffect(resolver) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { enabled = android.animation.ValueAnimator.areAnimatorsEnabled() }
        }
        resolver.registerContentObserver(android.provider.Settings.Global.getUriFor(android.provider.Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}
