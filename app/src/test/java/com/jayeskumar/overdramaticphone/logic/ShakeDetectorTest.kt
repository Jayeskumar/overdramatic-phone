package com.jayeskumar.overdramaticphone.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShakeDetectorTest {
    @Test
    fun restingPhoneIsNotAShake() {
        val d = ShakeDetector()
        assertNull(d.onSample(0f, 0f, 9.81f, 0))
    }

    @Test
    fun violentSampleIsAShake() {
        val d = ShakeDetector()
        val intensity = d.onSample(25f, 10f, 20f, 0)
        assertNotNull(intensity)
        assertEquals(true, intensity!! > 1f)
    }

    @Test
    fun cooldownPreventsDoubleCounting() {
        val d = ShakeDetector(cooldownMs = 1_000)
        assertNotNull(d.onSample(30f, 0f, 0f, 0))
        assertNull(d.onSample(30f, 0f, 0f, 500))
        assertNotNull(d.onSample(30f, 0f, 0f, 1_500))
    }
}
