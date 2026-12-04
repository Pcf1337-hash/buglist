package com.buglist.presentation.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.buglist.presentation.theme.LocalMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Original vector motion: bounded to 2.8 seconds and paused when the screen is hidden. */
@Composable
internal fun NeonPortal(modifier: Modifier = Modifier) {
    val motion = LocalMotionEnabled.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var replay by remember { mutableIntStateOf(0) }
    val phase = remember { Animatable(1f) }
    LaunchedEffect(motion, replay, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (motion) {
                phase.snapTo(0f)
                phase.animateTo(1f, tween(2800, easing = LinearEasing))
            } else phase.snapTo(1f)
        }
    }
    Canvas(modifier.size(88.dp).clickable(
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        indication = null,
        enabled = motion, role = Role.Button, onClickLabel = "Neon-Animation abspielen",
        onClick = { replay++ }
    ).semantics { contentDescription = "Neon-Energieportal" }) {
        val cyan = Color(0xFF79EDFF)
        val pink = Color(0xFFFF7BD8)
        val t = phase.value
        val radius = size.minDimension * .34f
        // Layered vector strokes give the rings a soft edge without an offscreen blur.
        fun ring(color: Color, start: Float, sweep: Float, scale: Float) {
            val bounds = Size(radius * 2 * scale, radius * 2 * scale)
            val origin = center - Offset(bounds.width / 2, bounds.height / 2)
            for ((width, alpha) in listOf(9f to .06f, 4f to .17f, 1.4f to 1f)) {
                drawArc(color.copy(alpha = alpha), start, sweep, false, origin, bounds,
                    style = Stroke(width.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        ring(cyan, -90 + t * 360, 238f, 1f)
        ring(pink, 100 - t * 300, 184f, .73f)
        drawCircle(cyan.copy(alpha = .10f), radius * .42f)
        rotate(45f + t * 90f) {
            val half = radius * .16f
            drawRect(cyan, center - Offset(half, half), Size(half * 2, half * 2), style = Stroke(1.5.dp.toPx()))
        }
        val pulse = sin(PI.toFloat() * t).coerceAtLeast(0f)
        repeat(12) { index ->
            val angle = index * PI.toFloat() / 6f + t * .6f
            val distance = radius * (1.05f + .3f * pulse)
            val point = center + Offset(cos(angle), sin(angle)) * distance
            val color = if (index % 2 == 0) cyan else pink
            drawCircle(color.copy(alpha = .25f + pulse * .55f), (if (index % 3 == 0) 1.6f else .8f).dp.toPx(), point)
        }
    }
}
