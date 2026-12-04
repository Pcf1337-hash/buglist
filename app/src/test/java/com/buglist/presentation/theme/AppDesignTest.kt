package com.buglist.presentation.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class AppDesignTest {
    @Test fun unknownAndMissingDesignKeepExistingAppearance() {
        assertEquals(AppDesign.CLASSIC, AppDesign.fromId(null))
        assertEquals(AppDesign.CLASSIC, AppDesign.fromId("future-design"))
        assertEquals(AppDesign.ORBIT, AppDesign.fromId("orbit"))
    }

    @Test fun allDesignsKeepReadableTextAndFinancialColors() {
        AppDesign.entries.forEach { design ->
            val palette = design.palette()
            listOf(palette.Background, palette.SurfaceCard, palette.SurfaceElevated, palette.SurfaceHigh).forEach { background ->
                listOf(palette.TextPrimary, palette.TextSecondary, palette.TextMuted, palette.Gold, palette.DebtGreen, palette.DebtRed).forEach { foreground ->
                    assertTrue("${design.title}: insufficient contrast $foreground on $background", contrast(foreground, background) >= 4.5)
                }
            }
            assertTrue(contrast(palette.Background, palette.Gold) >= 4.5)
        }
    }

    private fun luminance(color: Color): Double {
        fun linear(value: Float): Double = if (value <= .04045f) value / 12.92 else ((value + .055) / 1.055).pow(2.4)
        return .2126 * linear(color.red) + .7152 * linear(color.green) + .0722 * linear(color.blue)
    }
    private fun contrast(a: Color, b: Color): Double {
        val first = luminance(a); val second = luminance(b)
        return (maxOf(first, second) + .05) / (minOf(first, second) + .05)
    }
}
