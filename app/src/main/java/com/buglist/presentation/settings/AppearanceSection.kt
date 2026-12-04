package com.buglist.presentation.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.buglist.presentation.theme.*

@Composable
internal fun AppearanceSection(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    val colors = LocalBugListPalette.current
    val motion = LocalMotionEnabled.current
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("DEIN LOOK", style = MaterialTheme.typography.labelLarge, color = colors.TextMuted)
        Text("Eine App. Dein Stil.", style = MaterialTheme.typography.headlineMedium, color = colors.TextPrimary)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppDesign.entries.forEach { design ->
                val palette = remember(design) { design.palette() }
                val active = selected == design
                val border by animateColorAsState(
                    if (active) colors.Gold else colors.BorderSubtle,
                    tween(if (motion) 220 else 0), label = "design_selection"
                )
                val shape = RoundedCornerShape(16.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(colors.SurfaceCard)
                        .border(if (active) 2.dp else 1.dp, border, shape)
                        .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(design) })
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Canvas(Modifier.size(64.dp, 72.dp).clip(RoundedCornerShape(10.dp)).background(palette.Background)) {
                        drawCircle(palette.Gold.copy(alpha = 0.3f), 18.dp.toPx(), Offset(size.width * .9f, size.height * .25f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                        drawLine(palette.Gold, Offset(10.dp.toPx(), 20.dp.toPx()), Offset(34.dp.toPx(), 20.dp.toPx()), 3.dp.toPx())
                        drawLine(palette.TextPrimary, Offset(10.dp.toPx(), 33.dp.toPx()), Offset(43.dp.toPx(), 33.dp.toPx()), 5.dp.toPx())
                        drawRoundRect(palette.SurfaceElevated, Offset(8.dp.toPx(), 46.dp.toPx()), androidx.compose.ui.geometry.Size(size.width - 16.dp.toPx(), 16.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(design.title, style = MaterialTheme.typography.titleLarge, color = colors.TextPrimary)
                        Text(design.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
                    }
                    RadioButton(selected = active, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = colors.Gold, unselectedColor = colors.TextMuted))
                }
            }
        }
    }
}
