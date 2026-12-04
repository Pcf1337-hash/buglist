package com.buglist.presentation.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buglist.presentation.components.AmountText
import com.buglist.presentation.theme.*
import kotlin.math.cos
import kotlin.math.sin

/** A finite entrance animation. No perpetual render loop or sensor work behind the ledger. */
@Composable
internal fun OrbitBalanceHeader(totalBalance: Double, totalOwedToMe: Double, totalIOwe: Double) {
    val colors = LocalBugListPalette.current
    val design = LocalAppDesign.current
    val motion = LocalMotionEnabled.current
    val reveal = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion, design) {
        if (motion) reveal.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) else reveal.snapTo(1f)
    }
    val shape = RoundedCornerShape(24.dp)
    Surface(
        color = colors.SurfaceCard, shape = shape,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()
            .border(1.dp, colors.BorderSubtle, shape)
    ) {
        Box(Modifier.clip(shape)) {
            if (design != AppDesign.NEON) Canvas(Modifier.align(Alignment.TopEnd).size(160.dp, 120.dp)) {
                val origin = Offset(size.width * .84f, size.height * .1f)
                for (radius in listOf(42.dp.toPx(), 70.dp.toPx(), 98.dp.toPx())) {
                    drawCircle(colors.Gold.copy(alpha = .14f), radius, origin, style = Stroke(1.dp.toPx()))
                }
                val angle = (0.8f + reveal.value * .7f)
                val point = origin + Offset(cos(angle) * 70.dp.toPx(), sin(angle) * 70.dp.toPx())
                drawCircle(colors.Gold, 4.dp.toPx(), point)
                drawCircle(colors.Gold.copy(alpha = .12f), 9.dp.toPx(), point)
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (design == AppDesign.NEON) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("NEON PULSE", style = MaterialTheme.typography.titleLarge, color = colors.Gold)
                            Text("Dein Überblick", style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
                        }
                        NeonPortal()
                    }
                } else Text("DEIN ÜBERBLICK", style = MaterialTheme.typography.labelLarge, color = colors.TextMuted)
                Column(Modifier.graphicsLayer {
                    alpha = .5f + reveal.value * .5f
                    translationY = (1f - reveal.value) * 12.dp.toPx()
                }) {
                    Text("Netto-Bilanz", style = MaterialTheme.typography.bodyLarge, color = colors.TextSecondary)
                    AmountText(totalBalance, fontSize = 60.sp, modifier = Modifier.fillMaxWidth())
                }
                HorizontalDivider(color = colors.BorderSubtle)
                // Flow keeps labels and amounts usable with large accessibility font sizes.
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OrbitBalanceStat("Schuldet mir", totalOwedToMe, true, Modifier.weight(1f).widthIn(min = 124.dp))
                    OrbitBalanceStat("Ich schulde", totalIOwe, false, Modifier.weight(1f).widthIn(min = 124.dp))
                }
            }
        }
    }
}

@Composable
private fun OrbitBalanceStat(label: String, amount: Double, incoming: Boolean, modifier: Modifier) {
    val colors = LocalBugListPalette.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(if (incoming) Icons.Default.SouthWest else Icons.Default.NorthEast, null,
                tint = if (incoming) colors.DebtGreen else colors.DebtRed, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
        }
        AmountText(if (incoming) amount else -amount, fontSize = 28.sp)
    }
}
