package com.buglist.presentation.dashboard

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

internal data class GyroPose(val x: Float = 0f, val y: Float = 0f, val turn: Float = 0f)

/** Relative gravity avoids Euler pitch singularities when a phone is held upright. */
internal class GyroInput {
    private var reference: GyroPose? = null
    fun orientation(upX: Float, upZ: Float, heading: Float): GyroPose? {
        if (!upX.isFinite() || !upZ.isFinite() || !heading.isFinite()) return null
        val origin = reference ?: GyroPose(upX, upZ, heading).also { reference = it }
        val yaw = atan2(sin(heading - origin.turn), cos(heading - origin.turn))
        return GyroPose((upX - origin.x).times(1.8f).coerceIn(-1f, 1f),
            (upZ - origin.y).times(1.8f).coerceIn(-1f, 1f), (yaw * .4f).coerceIn(-1f, 1f))
    }
}

/** Exact critically damped integration: the same response at 60, 90 and 120 Hz. */
internal class GyroAxis {
    var position = 0f
        private set
    private var velocity = 0f
    fun advance(target: Float, seconds: Float): Boolean {
        if (!target.isFinite() || !seconds.isFinite() || seconds <= 0f) return false
        val dt = seconds.coerceAtMost(.05f)
        val omega = 13f
        val offset = position - target
        val step = (velocity + omega * offset) * dt
        val decay = exp(-omega * dt)
        position = target + (offset + step) * decay
        velocity = (velocity - omega * step) * decay
        if (abs(position - target) < .0008f && abs(velocity) < .006f) {
            position = target
            velocity = 0f
            return false
        }
        return true
    }
}
