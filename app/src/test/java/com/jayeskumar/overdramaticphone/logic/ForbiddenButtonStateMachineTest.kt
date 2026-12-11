package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForbiddenButtonStateMachineTest {

    private fun machine(seed: Int = 1) = ForbiddenButtonStateMachine(Random(seed))

    /** Drives the machine until it reaches the FINISH phase using only legal moves. */
    private fun playToTheEnd(m: ForbiddenButtonStateMachine) {
        var guard = 0
        while (!m.state.finished && guard++ < 1_000) {
            when (m.state.phase.kind) {
                PhaseKind.MESSAGE -> m.press()
                PhaseKind.PROGRESS -> m.tickProgress(0.25f)
                PhaseKind.DECOYS -> m.pressDecoy(m.state.decoys.indexOfFirst { it.isReal })
                PhaseKind.FINISH -> Unit
            }
        }
    }

    @Test
    fun scriptHasMoreThanTwentyPhasesAndAllKinds() {
        val kinds = ForbiddenScript.phases.map { it.kind }.toSet()
        assertTrue(ForbiddenScript.phases.size > 20)
        assertEquals(PhaseKind.values().toSet(), kinds)
        assertEquals(PhaseKind.FINISH, ForbiddenScript.phases.last().kind)
        assertTrue(ForbiddenScript.phases.any { it.flipped })
        assertTrue(ForbiddenScript.phases.any { it.teleports })
        assertTrue(ForbiddenScript.phases.any { it.buttonScale < 0.5f })
    }

    @Test
    fun startsAtPhaseZeroNotFinished() {
        val s = machine().state
        assertEquals(0, s.phaseIndex)
        assertFalse(s.finished)
        assertEquals(0, s.presses)
    }

    @Test
    fun pressAdvancesMessagePhase() {
        val m = machine()
        val s = m.press()
        assertEquals(1, s.phaseIndex)
        assertEquals(1, s.presses)
    }

    @Test
    fun fullPlaythroughReachesTrophy() {
        val m = machine(7)
        playToTheEnd(m)
        assertTrue(m.state.finished)
        assertEquals(ForbiddenScript.phases.lastIndex, m.state.phaseIndex)
        assertTrue(m.state.presses > 10)
        assertTrue(m.state.teleports > 0)
    }

    @Test
    fun pressingAfterTheEndDoesNothing() {
        val m = machine()
        playToTheEnd(m)
        val before = m.state
        assertEquals(before, m.press())
        assertEquals(before, m.pressDecoy(0))
        assertEquals(before, m.tickProgress(1f))
    }

    @Test
    fun teleportPhasesMoveTheButtonWithinBounds() {
        val m = machine(3)
        val seen = mutableSetOf<Pair<Float, Float>>()
        var guard = 0
        while (!m.state.finished && guard++ < 500) {
            val s = m.state
            assertTrue(s.buttonX in 0f..1f && s.buttonY in 0f..1f)
            if (s.phase.teleports) seen += s.buttonX to s.buttonY
            when (s.phase.kind) {
                PhaseKind.MESSAGE -> m.press()
                PhaseKind.PROGRESS -> m.tickProgress(0.5f)
                PhaseKind.DECOYS -> m.pressDecoy(s.decoys.indexOfFirst { it.isReal })
                PhaseKind.FINISH -> Unit
            }
        }
        assertTrue(seen.size > 3)
    }

    @Test
    fun progressFillsThenAdvances() {
        val m = machine()
        while (m.state.phase.kind != PhaseKind.PROGRESS) m.press()
        val index = m.state.phaseIndex
        val half = m.tickProgress(0.5f)
        assertEquals(index, half.phaseIndex)
        assertEquals(0.5f, half.progress, 0.0001f)
        assertTrue(half.progressLabel.isNotEmpty())
        val done = m.tickProgress(0.6f)
        assertEquals(index + 1, done.phaseIndex)
    }

    @Test
    fun pressDoesNothingDuringProgress() {
        val m = machine()
        while (m.state.phase.kind != PhaseKind.PROGRESS) m.press()
        val before = m.state
        assertEquals(before, m.press())
    }

    @Test
    fun decoyPhaseHasSixButtonsAndExactlyOneReal() {
        val m = machine(11)
        while (m.state.phase.kind != PhaseKind.DECOYS) {
            if (m.state.phase.kind == PhaseKind.PROGRESS) m.tickProgress(1f) else m.press()
        }
        val decoys = m.state.decoys
        assertEquals(6, decoys.size)
        assertEquals(1, decoys.count { it.isReal })
        decoys.filter { !it.isReal }.forEach { assertTrue(it.insult.isNotBlank()) }
    }

    @Test
    fun wrongDecoyInsultsAndGetsBurned() {
        val m = machine(11)
        while (m.state.phase.kind != PhaseKind.DECOYS) {
            if (m.state.phase.kind == PhaseKind.PROGRESS) m.tickProgress(1f) else m.press()
        }
        val phaseIndex = m.state.phaseIndex
        val wrong = m.state.decoys.indexOfFirst { !it.isReal }
        val s = m.pressDecoy(wrong)
        assertEquals(phaseIndex, s.phaseIndex)
        assertNotNull(s.insult)
        assertTrue(s.decoys[wrong].burned)
        assertEquals(1, s.wrongDecoys)
        // Pressing the same burned decoy again does nothing.
        assertEquals(s, m.pressDecoy(wrong))
    }

    @Test
    fun realDecoyAdvances() {
        val m = machine(5)
        while (m.state.phase.kind != PhaseKind.DECOYS) {
            if (m.state.phase.kind == PhaseKind.PROGRESS) m.tickProgress(1f) else m.press()
        }
        val phaseIndex = m.state.phaseIndex
        val s = m.pressDecoy(m.state.decoys.indexOfFirst { it.isReal })
        assertEquals(phaseIndex + 1, s.phaseIndex)
        assertTrue(s.decoys.isEmpty())
    }

    @Test
    fun outOfRangeDecoyIsIgnored() {
        val m = machine()
        val before = m.state
        assertEquals(before, m.pressDecoy(99))
        assertEquals(before, m.pressDecoy(-1))
    }

    @Test
    fun resetGoesBackToTheStart() {
        val m = machine()
        playToTheEnd(m)
        val s = m.reset()
        assertEquals(0, s.phaseIndex)
        assertEquals(0, s.presses)
        assertEquals(0, s.teleports)
        assertFalse(s.finished)
    }
}
