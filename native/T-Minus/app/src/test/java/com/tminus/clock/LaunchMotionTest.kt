package com.tminus.clock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchMotionTest {
    @Test fun launchIsBrief() { assertEquals(850L, LAUNCH_DURATION_MS) }
    @Test fun loadingAcceleratesFromSlowToFast() {
        val early = launchProgress(0.25f) - launchProgress(0f)
        val late = launchProgress(1f) - launchProgress(0.75f)
        assertTrue(late > early * 10f)
        assertEquals(0f, launchProgress(0f), 0f)
        assertEquals(1f, launchProgress(1f), 0f)
    }
}