package com.local.tvweblauncher

import org.junit.Assert.assertEquals
import org.junit.Test

class PointerMovementTest {
    @Test
    fun horizontalStepUsesMinimumAt720pWidth() {
        assertEquals(56f, PointerMovement.horizontalStep(width = 1280, minimum = 56f), 0.001f)
    }

    @Test
    fun horizontalStepScalesAt1080pWidth() {
        assertEquals(76.8f, PointerMovement.horizontalStep(width = 1920, minimum = 56f), 0.001f)
    }

    @Test
    fun horizontalStepScalesAt4kWidth() {
        assertEquals(153.6f, PointerMovement.horizontalStep(width = 3840, minimum = 56f), 0.001f)
    }

    @Test
    fun verticalStepScalesAt1080pHeight() {
        assertEquals(75.6f, PointerMovement.verticalStep(height = 1080, minimum = 56f), 0.001f)
    }
}
