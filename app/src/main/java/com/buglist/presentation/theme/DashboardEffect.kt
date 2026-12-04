package com.buglist.presentation.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class DashboardEffect(val id: String, val title: String, val detail: String) {
    AUTO("auto", "Passend zum Design", "Wechselt mit deinem Design"),
    PRISM("prism", "Holo-Prisma", "Schwebende Facetten und wanderndes Licht"),
    SATURN("saturn", "Ringplanet", "Ein kleiner Kosmos mit räumlichen Umlaufbahnen"),
    COMPASS("compass", "Solarkompass", "Goldene Lamellen und ein beweglicher Lichtkern"),
    PORTAL("portal", "Plasma-Portal", "Gegenläufige Energieringe und Lichtspuren"),
    CHARM("charm", "Mr. L", "Die originale AK mit ihrer Kette"),
    NONE("none", "Ohne Effekt", "Nur deine Übersicht");

    fun resolve(design: AppDesign): DashboardEffect = if (this != AUTO) this else when (design) {
        AppDesign.CLASSIC -> PRISM
        AppDesign.ORBIT -> SATURN
        AppDesign.GOLD -> COMPASS
        AppDesign.NEON -> PORTAL
    }

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

val LocalDashboardEffect = staticCompositionLocalOf { DashboardEffect.AUTO }
val LocalGyroEnabled = staticCompositionLocalOf { true }
val LocalGyroStrength = staticCompositionLocalOf { 1f }
