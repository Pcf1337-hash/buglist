package com.buglist.presentation.dashboard

import com.buglist.presentation.theme.AppDesign
import com.buglist.presentation.theme.DashboardEffect
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI

class GyroMotionTest {
    @Test fun firstReadingIsNeutralAndInvalidSamplesAreIgnored() {
        val input = GyroInput()
        assertNull(input.orientation(Float.NaN, 0f, 0f))
        assertEquals(GyroPose(), input.orientation(.3f, .7f, 2f))
        assertNull(input.orientation(0f, Float.POSITIVE_INFINITY, 0f))
    }
    @Test fun headingWrapDoesNotJumpWhenCrossingPi() {
        val input = GyroInput()
        input.orientation(0f, 0f, PI.toFloat() - .02f)
        assertTrue(kotlin.math.abs(input.orientation(0f, 0f, -PI.toFloat() + .02f)!!.turn) < .02f)
    }
    @Test fun uprightTiltIsBoundedWithoutEulerPitchJumps() {
        val input = GyroInput()
        input.orientation(0f, .01f, 0f)
        val pose = input.orientation(1f, 1f, 5f)!!
        assertTrue(pose.x in -1f..1f && pose.y in -1f..1f && pose.turn in -1f..1f)
    }
    @Test fun dampingIsConsistentAcrossRefreshRatesAndDoesNotOvershoot() {
        fun response(hz: Int): Float {
            val axis = GyroAxis()
            repeat(hz / 2) { axis.advance(1f, 1f / hz); assertTrue(axis.position in 0f..1f) }
            return axis.position
        }
        assertEquals(response(60), response(120), .0001f)
        assertEquals(response(90), response(120), .0001f)
    }
    @Test fun springSettlesAndStopsRequestingFrames() {
        val axis = GyroAxis()
        repeat(180) { axis.advance(-.7f, 1f / 60f) }
        assertFalse(axis.advance(-.7f, 1f / 60f))
        assertEquals(-.7f, axis.position, .0001f)
    }
    @Test fun automaticEffectsAndManualChoiceSurviveDesignChanges() {
        assertEquals(DashboardEffect.PRISM, DashboardEffect.AUTO.resolve(AppDesign.CLASSIC))
        assertEquals(DashboardEffect.SATURN, DashboardEffect.AUTO.resolve(AppDesign.ORBIT))
        assertEquals(DashboardEffect.COMPASS, DashboardEffect.AUTO.resolve(AppDesign.GOLD))
        assertEquals(DashboardEffect.PORTAL, DashboardEffect.AUTO.resolve(AppDesign.NEON))
        AppDesign.entries.forEach { assertEquals(DashboardEffect.CHARM, DashboardEffect.CHARM.resolve(it)) }
        assertEquals(DashboardEffect.AUTO, DashboardEffect.fromId("future-effect"))
    }
}
