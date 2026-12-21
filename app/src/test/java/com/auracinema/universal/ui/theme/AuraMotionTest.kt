package com.auracinema.universal.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class AuraMotionTest {
    @Test
    fun preservesRequestedDurationWhenSystemAnimationsAreEnabled() {
        assertEquals(180L, AuraMotion.resolveDuration(180L, animationsEnabled = true))
    }

    @Test
    fun disablesMotionWhenSystemAnimationsAreOff() {
        assertEquals(0L, AuraMotion.resolveDuration(180L, animationsEnabled = false))
    }

    @Test
    fun zeroDurationRemainsImmediate() {
        assertEquals(0L, AuraMotion.resolveDuration(0L, animationsEnabled = true))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeDuration() {
        AuraMotion.resolveDuration(-1L, animationsEnabled = true)
    }
}
