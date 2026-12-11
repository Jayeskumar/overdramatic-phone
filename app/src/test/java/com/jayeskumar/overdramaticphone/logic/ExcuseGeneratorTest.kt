package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcuseGeneratorTest {

    @Test
    fun everyCategoryAndChaosLevelHasExcuses() {
        for (c in AlibiCategory.values()) {
            for (l in ChaosLevel.values()) {
                val pool = ExcuseGenerator.POOL.getValue(c).getValue(l)
                assertTrue("$c/$l needs at least 4 excuses", pool.size >= 4)
                assertEquals(pool.size, pool.toSet().size)
            }
        }
    }

    @Test
    fun generatesTextForEverything() {
        val g = ExcuseGenerator(Random(1))
        for (c in AlibiCategory.values()) for (l in ChaosLevel.values()) {
            val e = g.generate(c, l)
            assertTrue(e.text.isNotBlank())
            assertEquals(c, e.category)
            assertEquals(l, e.chaos)
            assertTrue(e.believability in 0..100)
        }
    }

    @Test
    fun believabilityDropsAsChaosRises() {
        val g = ExcuseGenerator(Random(99))
        repeat(50) {
            val calm = g.generate(AlibiCategory.LATE_TO_WORK, ChaosLevel.SEMI_BELIEVABLE).believability
            val mid = g.generate(AlibiCategory.LATE_TO_WORK, ChaosLevel.SUSPICIOUS).believability
            val wild = g.generate(AlibiCategory.LATE_TO_WORK, ChaosLevel.UNHINGED).believability
            assertTrue(calm in 62..92)
            assertTrue(mid in 22..55)
            assertTrue(wild in 0..9)
            assertTrue(calm > mid && mid > wild)
        }
    }

    @Test
    fun hrRiskMapping() {
        assertEquals(HrRisk.LOW, ExcuseGenerator.hrRiskFor(ChaosLevel.SEMI_BELIEVABLE, 90))
        assertEquals(HrRisk.MODERATE, ExcuseGenerator.hrRiskFor(ChaosLevel.SEMI_BELIEVABLE, 65))
        assertEquals(HrRisk.MODERATE, ExcuseGenerator.hrRiskFor(ChaosLevel.SUSPICIOUS, 50))
        assertEquals(HrRisk.HIGH, ExcuseGenerator.hrRiskFor(ChaosLevel.SUSPICIOUS, 25))
        assertEquals(HrRisk.HIGH, ExcuseGenerator.hrRiskFor(ChaosLevel.UNHINGED, 8))
        assertEquals(HrRisk.CALL_LEGAL, ExcuseGenerator.hrRiskFor(ChaosLevel.UNHINGED, 1))
    }

    @Test
    fun doesNotRepeatPreviousExcuse() {
        val g = ExcuseGenerator(Random(5))
        var prev = g.generate(AlibiCategory.BROKE_PROD, ChaosLevel.UNHINGED)
        repeat(100) {
            val next = g.generate(AlibiCategory.BROKE_PROD, ChaosLevel.UNHINGED, avoid = prev.text)
            assertNotEquals(prev.text, next.text)
            prev = next
        }
    }

    @Test
    fun sliderMapsToChaosLevels() {
        assertEquals(ChaosLevel.SEMI_BELIEVABLE, ChaosLevel.fromSlider(1f))
        assertEquals(ChaosLevel.SEMI_BELIEVABLE, ChaosLevel.fromSlider(1.4f))
        assertEquals(ChaosLevel.SUSPICIOUS, ChaosLevel.fromSlider(2f))
        assertEquals(ChaosLevel.UNHINGED, ChaosLevel.fromSlider(2.6f))
        assertEquals(ChaosLevel.UNHINGED, ChaosLevel.fromSlider(3f))
    }

    @Test
    fun categoryLabelsMatchTheSpec() {
        assertEquals(
            listOf("Late to Work", "Ghosted a Text", "Missed Deadline", "Cancelled Plans", "Broke Prod on Friday"),
            AlibiCategory.values().map { it.label },
        )
    }
}
