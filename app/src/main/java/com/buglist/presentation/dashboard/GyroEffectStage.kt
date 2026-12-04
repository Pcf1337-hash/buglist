package com.buglist.presentation.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.buglist.presentation.theme.*
import kotlinx.coroutines.launch
import kotlin.math.*

/** A dedicated scene, never floating over money or toolbar controls. */
@Composable
internal fun GyroEffectStage(
    modifier: Modifier = Modifier,
    effect: DashboardEffect = LocalDashboardEffect.current.resolve(LocalAppDesign.current),
    testPose: GyroPose? = null
) {
    if (effect == DashboardEffect.NONE) return
    val colors = LocalBugListPalette.current
    val motion = LocalMotionEnabled.current
    val strength = LocalGyroStrength.current
    var visible by remember { mutableStateOf(true) }
    val pose = rememberGyroPose(motion && LocalGyroEnabled.current && visible && effect != DashboardEffect.CHARM && testPose == null)
    val phase = remember(effect) { Animatable(0f) }
    val release = remember { Animatable(0f) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()
    val replay: () -> Unit = {
        if (motion) scope.launch { phase.animateTo(phase.value + (2 * PI).toFloat(), tween(2200, easing = FastOutSlowInEasing)) }
    }
    LaunchedEffect(motion, visible, effect) {
        if (motion && visible && effect != DashboardEffect.CHARM) {
            phase.animateTo(phase.value + (2 * PI).toFloat(), tween(2600, easing = FastOutSlowInEasing))
        } else {
            phase.stop()
            release.snapTo(0f)
        }
    }
    Box(modifier.fillMaxWidth().height(166.dp).onGloballyPositioned {
        val bounds = it.boundsInWindow()
        visible = bounds.width > 0 && bounds.height > 0
    }) {
        if (effect == DashboardEffect.CHARM) {
            CompositionLocalProvider(LocalGyroEnabled provides (LocalGyroEnabled.current && visible)) {
                GoldCharm(124.dp, Modifier.align(Alignment.CenterEnd).padding(end = 24.dp))
            }
        } else {
            Canvas(Modifier.fillMaxSize()
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null, enabled = motion, role = Role.Button, onClickLabel = "Lichtimpuls abspielen", onClick = replay)
                .pointerInput(motion) {
                    if (!motion) return@pointerInput
                    detectDragGestures(
                        onDragStart = { drag *= release.value; scope.launch { release.snapTo(1f) } },
                        onDragEnd = { scope.launch { release.animateTo(0f, spring(dampingRatio = 1f, stiffness = 160f)) } },
                        onDragCancel = { scope.launch { release.animateTo(0f, spring(dampingRatio = 1f, stiffness = 160f)) } }
                    ) { change, amount ->
                        change.consume()
                        drag = Offset((drag.x + amount.x / size.width * 4).coerceIn(-1f, 1f),
                            (drag.y + amount.y / size.height * 2).coerceIn(-1f, 1f))
                    }
                }
                .semantics { contentDescription = "${effect.title}, interaktive Vorschau" }
            ) {
                // Read motion in the draw phase: lists and labels do not recompose per frame.
                val sensed = testPose ?: pose.value
                val input = GyroPose((sensed.x * strength + drag.x * release.value).coerceIn(-1.5f, 1.5f),
                    (sensed.y * strength + drag.y * release.value).coerceIn(-1.5f, 1.5f), sensed.turn * strength)
                drawScene(effect, input, phase.value, colors.Gold)
            }
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 22.dp).widthIn(max = 132.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(effect.title, style = MaterialTheme.typography.titleLarge, color = colors.Gold)
            Text(when {
                effect == DashboardEffect.CHARM -> "Das Original"
                !motion -> "Bewegung pausiert"
                !LocalGyroEnabled.current -> "Ziehen zum Bewegen"
                else -> "Neigen oder ziehen"
            },
                style = MaterialTheme.typography.bodyMedium, color = colors.TextMuted)
        }
    }
}

private data class Vertex(val x: Float, val y: Float, val z: Float)
private class Projection(val center: Offset, val radius: Float, val pose: GyroPose) {
    fun point(v: Vertex): Offset {
        val ay = .35f + pose.x * .7f + pose.turn * .4f
        val ax = -.18f + pose.y * .6f
        val x = v.x * cos(ay) + v.z * sin(ay)
        val z = -v.x * sin(ay) + v.z * cos(ay)
        val y = v.y * cos(ax) - z * sin(ax)
        val depth = v.y * sin(ax) + z * cos(ax)
        val perspective = 1f / (1f + depth * .17f)
        return center + Offset(x, y) * (radius * perspective)
    }
}

private fun DrawScope.drawScene(effect: DashboardEffect, pose: GyroPose, phase: Float, accent: Color) {
    val origin = Offset(size.width * .73f + pose.x * 7.dp.toPx(), size.height * .5f + pose.y * 5.dp.toPx())
    val radius = minOf(size.height * .34f, size.width * .20f)
    val p = Projection(origin, radius, pose)
    // A soft floor reflection makes the objects float; it stays away from the copy.
    drawOval(accent.copy(alpha = .045f), origin + Offset(-radius, radius * 1.02f), Size(radius * 2, radius * .18f))
    when (effect) {
        DashboardEffect.PRISM -> drawPrism(p, phase, accent)
        DashboardEffect.SATURN -> drawSaturn(p, phase)
        DashboardEffect.COMPASS -> drawCompass(p, phase)
        else -> drawPortal(p, phase)
    }
}

private fun DrawScope.lightLine(a: Offset, b: Offset, color: Color, width: Float = 1.2f) {
    drawLine(color.copy(alpha = .08f), a, b, (width + 6).dp.toPx(), StrokeCap.Round)
    drawLine(color, a, b, width.dp.toPx(), StrokeCap.Round)
}

private fun DrawScope.lightArc(points: List<Offset>, color: Color, width: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    // One joined path avoids bright beads at the joints of individual line segments.
    drawPath(path, color.copy(alpha = .09f), style = Stroke((width + 6).dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawPrism(p: Projection, phase: Float, accent: Color) {
    val rotation = phase * .12f
    fun spin(v: Vertex) = Vertex(v.x * cos(rotation) - v.z * sin(rotation), v.y, v.x * sin(rotation) + v.z * cos(rotation))
    val vertices = listOf(Vertex(0f,-1.1f,0f), Vertex(-.7f,0f,-.7f), Vertex(.7f,0f,-.7f),
        Vertex(.7f,0f,.7f), Vertex(-.7f,0f,.7f), Vertex(0f,1.1f,0f)).map { p.point(spin(it)) }
    for (i in 1..4) {
        val next = i % 4 + 1
        for (pole in listOf(0,5)) {
            val path = Path().apply { moveTo(vertices[pole].x,vertices[pole].y); lineTo(vertices[i].x,vertices[i].y); lineTo(vertices[next].x,vertices[next].y); close() }
            drawPath(path, accent.copy(alpha = .035f + i * .018f))
            lightLine(vertices[pole],vertices[i],accent.copy(alpha = .5f + i * .10f))
        }
        lightLine(vertices[i],vertices[next],accent.copy(alpha = .8f))
    }
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=.65f),accent.copy(alpha=.06f),Color.Transparent),p.center,p.radius*.34f),p.radius*.34f,p.center)
    vertices.forEach { drawCircle(Color.White.copy(alpha=.85f),1.6.dp.toPx(),it) }
    repeat(10) { i ->
        val a = i * .628f + phase * .25f
        val point = p.point(Vertex(cos(a)*1.35f,sin(a)*.35f,sin(a)*1.35f))
        drawCircle(accent.copy(alpha=.35f),1.dp.toPx(),point)
    }
}

private fun DrawScope.drawSaturn(p: Projection, phase: Float) {
    val violet = Color(0xFFB7A2FF); val ice = Color(0xFF9CE8FF)
    fun ring(front: Boolean) {
        val start = if (front) 0f else PI.toFloat()
        fun point(a: Float) = p.point(Vertex(cos(a)*1.55f,sin(a)*.26f,sin(a)*.75f))
        lightArc((0..64).map { point(start + it * PI.toFloat()/64) }, violet.copy(alpha=.65f), 2f)
        repeat(3) { lane ->
            val a = start + .2f + lane * .95f
            lightArc((0..12).map { point(a + it * .026f) }, ice.copy(alpha=.85f), 1.2f)
        }
    }
    ring(false)
    val light = p.center + Offset(-p.radius*.25f + p.pose.x*p.radius*.25f,-p.radius*.25f + p.pose.y*p.radius*.25f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFEBDEFF),violet,Color(0xFF443665)),light,p.radius*1.35f),p.radius*.78f,p.center)
    drawCircle(violet.copy(alpha=.2f),p.radius*.82f,p.center,style=Stroke(1.dp.toPx()))
    ring(true)
    val a = phase * .55f + p.pose.x
    val moon = p.point(Vertex(cos(a)*1.45f,sin(a)*.8f,-.5f))
    drawCircle(ice.copy(alpha=.10f),6.dp.toPx(),moon)
    drawCircle(ice,2.7.dp.toPx(),moon)
    repeat(15) { i ->
        val x = p.center.x + sin(i*8.15f)*p.radius*1.65f
        val y = p.center.y + cos(i*4.77f)*p.radius*1.15f
        if ((Offset(x,y)-p.center).getDistance() > p.radius) drawCircle(ice.copy(alpha=.3f),.8.dp.toPx(),Offset(x,y))
    }
}

private fun DrawScope.drawCompass(p: Projection, phase: Float) {
    val gold = Color(0xFFF1CE82); val light = Color(0xFFFFF1CB)
    val outline = Path()
    repeat(65) { i ->
        val a = i*2*PI.toFloat()/64
        val point = p.point(Vertex(cos(a),sin(a),0f))
        if(i==0) outline.moveTo(point.x,point.y) else outline.lineTo(point.x,point.y)
    }
    outline.close()
    drawPath(outline,Brush.linearGradient(listOf(Color(0xFF3B2E18),gold.copy(alpha=.25f),Color(0xFF3B2E18)),p.center-Offset(p.radius,p.radius),p.center+Offset(p.radius,p.radius)))
    drawPath(outline,gold,style=Stroke(1.7.dp.toPx()))
    repeat(32) { i ->
        val a = i*2*PI.toFloat()/32
        val inner=if(i%4==0).78f else .88f
        lightLine(p.point(Vertex(cos(a)*inner,sin(a)*inner,0f)),p.point(Vertex(cos(a),sin(a),0f)),if(i%4==0)light else gold.copy(alpha=.5f),if(i%4==0)1.4f else .7f)
    }
    val a=phase*.18f+p.pose.turn*.8f
    val needle=Path()
    listOf(Vertex(sin(a)*.68f,-cos(a)*.68f,-.12f),Vertex(cos(a)*.18f,sin(a)*.18f,-.12f),
        Vertex(-sin(a)*.68f,cos(a)*.68f,-.12f),Vertex(-cos(a)*.18f,-sin(a)*.18f,-.12f)).forEachIndexed { i,v ->
        val point=p.point(v);if(i==0)needle.moveTo(point.x,point.y) else needle.lineTo(point.x,point.y)
    }
    needle.close();drawPath(needle,Brush.linearGradient(listOf(light,gold,Color(0xFF725322))))
    drawCircle(light,2.5.dp.toPx(),p.center)
    val gleam=p.point(Vertex(-.45f+p.pose.x*.3f,-.45f+p.pose.y*.3f,-.15f))
    drawCircle(Brush.radialGradient(listOf(light.copy(alpha=.25f),Color.Transparent),gleam,p.radius*.4f),p.radius*.4f,gleam)
}

private fun DrawScope.drawPortal(p: Projection, phase: Float) {
    val cyan=Color(0xFF79EDFF);val pink=Color(0xFFFF7BD8)
    drawCircle(Brush.radialGradient(listOf(pink.copy(alpha=.1f),Color.Transparent),p.center,p.radius*1.4f),p.radius*1.4f,p.center)
    repeat(3) { lane ->
        val r=1.15f-lane*.27f
        val start=phase*(if(lane%2==0)1f else -1f)+lane-lane*11*2*PI.toFloat()/64
        val color=if(lane%2==0)cyan else pink
        fun arc(from: Int, to: Int) = (from..to).map { i ->
            val a=start+i*2*PI.toFloat()/96
            p.point(Vertex(cos(a)*r,sin(a)*r,.12f*lane))
        }
        lightArc(arc(0,69),color.copy(alpha=.75f),1.2f)
        lightArc(arc(53,69),Color.White.copy(alpha=.75f),.65f)
    }
    repeat(16) { i ->
        val a=i*.3927f+phase*.35f
        val distance=1.3f + .07f*sin(phase+i)
        val point=p.point(Vertex(cos(a)*distance,sin(a)*distance,sin(a)*.3f))
        drawCircle(if(i%2==0)cyan.copy(alpha=.7f) else pink.copy(alpha=.6f),if(i%4==0)1.5.dp.toPx() else .7.dp.toPx(),point)
    }
    val core=Path();repeat(5){i->val a=i*PI.toFloat()/2+phase*.12f;val pt=p.point(Vertex(cos(a)*.18f,sin(a)*.18f,-.2f));if(i==0)core.moveTo(pt.x,pt.y) else core.lineTo(pt.x,pt.y)}
    drawPath(core,Color.White.copy(alpha=.9f),style=Stroke(1.5.dp.toPx()))
}
