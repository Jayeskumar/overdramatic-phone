package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PolygraphEngineTest {

    @Test
    fun forceLieAlwaysLies() {
        val e = PolygraphEngine(Random(1))
        repeat(100) {
            val v = e.verdict(RigMode.FORCE_LIE)
            assertTrue(v.isLie)
            assertTrue(v.headline in PolygraphEngine.LIE_HEADLINES)
        }
    }

    @Test
    fun forceTruthAlwaysTruth() {
        val e = PolygraphEngine(Random(2))
        repeat(100) {
            val v = e.verdict(RigMode.FORCE_TRUTH)
            assertFalse(v.isLie)
            assertTrue(v.headline in PolygraphEngine.TRUTH_HEADLINES)
        }
    }

    @Test
    fun randomModeProducesBothOutcomes() {
        val e = PolygraphEngine(Random(3))
        val results = List(200) { e.verdict(RigMode.RANDOM).isLie }
        assertTrue(results.any { it })
        assertTrue(results.any { !it })
    }

    @Test
    fun confidenceLooksSuspiciouslyHigh() {
        val e = PolygraphEngine(Random(4))
        repeat(100) { assertTrue(e.verdict(RigMode.RANDOM).confidence in 87..99) }
    }

    @Test
    fun rigModeCyclesRandomLieTruth() {
        assertEquals(RigMode.FORCE_LIE, RigMode.RANDOM.next())
        assertEquals(RigMode.FORCE_TRUTH, RigMode.FORCE_LIE.next())
        assertEquals(RigMode.RANDOM, RigMode.FORCE_TRUTH.next())
    }

    @Test
    fun scanProgressTakesAboutTwoAndAHalfSeconds() {
        assertEquals(0f, PolygraphEngine.scanProgress(0), 0f)
        assertEquals(0.5f, PolygraphEngine.scanProgress(1_250), 0.0001f)
        assertEquals(1f, PolygraphEngine.scanProgress(2_500), 0f)
        assertEquals(1f, PolygraphEngine.scanProgress(10_000), 0f)
        assertEquals(0f, PolygraphEngine.scanProgress(-5), 0f)
    }

    @Test
    fun heartbeatGetsFasterAsScanProgresses() {
        val start = PolygraphEngine.heartbeatIntervalMs(0f)
        val mid = PolygraphEngine.heartbeatIntervalMs(0.5f)
        val end = PolygraphEngine.heartbeatIntervalMs(1f)
        assertTrue(start > mid && mid > end)
        assertEquals(900L, start)
        assertEquals(280L, end)
        assertEquals(900L, PolygraphEngine.heartbeatIntervalMs(-1f))
        assertEquals(280L, PolygraphEngine.heartbeatIntervalMs(7f))
    }

    @Test
    fun ecgSpikesAtTheRPeakAndIsFlatElsewhere() {
        val peak = PolygraphEngine.ecgSample(0.33f, 1f)
        val baseline = PolygraphEngine.ecgSample(0.85f, 1f)
        assertTrue(peak > 0.8f)
        assertEquals(0f, baseline, 0.01f)
        val low = PolygraphEngine.ecgSample(0.33f, 0f)
        assertTrue(peak > low)
    }

    @Test
    fun speechIncludesHeadlineAndDetail() {
        val v = PolygraphVerdict("LEGALLY A LIE", "Even your fingerprint rolled its eyes.", true, 91)
        val s = PolygraphEngine.speechFor(v)
        assertTrue(s.startsWith("Legally a lie."))
        assertTrue(s.endsWith("rolled its eyes."))
    }
}
