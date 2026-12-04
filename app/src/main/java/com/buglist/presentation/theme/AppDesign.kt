package com.buglist.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Stable storage IDs: labels can change without resetting a user's choice. */
enum class AppDesign(val id: String, val title: String, val subtitle: String) {
    CLASSIC("classic", "Cyan", "Das vertraute BugList-Design"),
    ORBIT("orbit", "Orbit", "Tiefes Violett. Klare Konturen. Neue Perspektive."),
    GOLD("gold", "Gold", "Warmes Gold auf dunklem Graphit"),
    NEON("neon", "Neon Pulse", "Cyan, Pink und ein interaktives Energieportal");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

@Immutable
data class BugListPalette(
    val Background: Color = Color(0xFF070B14),
    val SurfaceDark: Color = Background,
    val SurfaceCard: Color = Color(0xFF0E1626),
    val SurfaceElevated: Color = Color(0xFF17243A),
    val SurfaceOverlay: Color = Color(0xFF1C2C46),
    val Surface: Color = Color(0xFF121C30),
    val SurfaceHigh: Color = SurfaceOverlay,
    val Gold: Color = Color(0xFF7AD7F0),
    val GoldDim: Color = Color(0xFF6AA0B4),
    val GoldGlow: Color = Gold.copy(alpha = 0.2f),
    val BorderGold: Color = Gold.copy(alpha = 0.5f),
    val TextPrimary: Color = Color(0xFFF4F8FB),
    val TextSecondary: Color = Color(0xFFC5D4E0),
    val TextMuted: Color = Color(0xFF9BB0C2),
    val Platinum: Color = TextPrimary,
    val Muted: Color = TextMuted,
    val DebtGreen: Color = Color(0xFF3DDC97),
    val DebtGreenDim: Color = Color(0xFF1FA87A),
    val DebtRed: Color = Color(0xFFFF6B86),
    val DebtRedDim: Color = Color(0xFFD63A52),
    val StatusOpen: Color = Gold,
    val StatusPartial: Color = Color(0xFFF0B429),
    val StatusPaid: Color = DebtGreen,
    val StatusCancelled: Color = TextMuted,
    val Orange: Color = Color(0xFFF0B429),
    val BorderSubtle: Color = Color(0xFF24344C),
    val Divider: Color = BorderSubtle,
    val White: Color = Color.White,
    val Transparent: Color = Color.Transparent
)

fun AppDesign.palette(): BugListPalette = when (this) {
    AppDesign.CLASSIC -> BugListPalette()
    AppDesign.ORBIT -> BugListPalette(
        Background = Color(0xFF0B0B16), SurfaceCard = Color(0xFF151525),
        Surface = Color(0xFF19192E), SurfaceElevated = Color(0xFF24243D),
        SurfaceOverlay = Color(0xFF2C2C48), Gold = Color(0xFFBCACFF),
        GoldDim = Color(0xFF9486BD), TextSecondary = Color(0xFFD2CEE6),
        TextMuted = Color(0xFFA8A3C1), BorderSubtle = Color(0xFF39354F)
    )
    AppDesign.NEON -> BugListPalette(
        Background = Color(0xFF060C14), SurfaceCard = Color(0xFF0C1925),
        Surface = Color(0xFF10202E), SurfaceElevated = Color(0xFF142C3B),
        SurfaceOverlay = Color(0xFF1B3444), Gold = Color(0xFF79EDFF),
        GoldDim = Color(0xFF77A8B1), TextSecondary = Color(0xFFD1E5ED),
        TextMuted = Color(0xFFABC5CE), BorderSubtle = Color(0xFF2D4B5B)
    )
    AppDesign.GOLD -> BugListPalette(
        Background = Color(0xFF11100E), SurfaceCard = Color(0xFF1B1915),
        Surface = Color(0xFF211E19), SurfaceElevated = Color(0xFF2B2720),
        SurfaceOverlay = Color(0xFF353025), Gold = Color(0xFFF1CE82),
        GoldDim = Color(0xFFB39B69), TextSecondary = Color(0xFFE0D7C6),
        TextMuted = Color(0xFFB7AB97), BorderSubtle = Color(0xFF463E30)
    )
}

val LocalBugListPalette = staticCompositionLocalOf { BugListPalette() }
val LocalAppDesign = staticCompositionLocalOf { AppDesign.CLASSIC }
val LocalMotionEnabled = staticCompositionLocalOf { true }
