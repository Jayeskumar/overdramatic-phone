package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DramaEngineTest {

    private fun engine() = DramaEngine(Random(42))

    @Test
    fun batteryMoodThresholds() {
        assertEquals(DramaMood.CHILL, DramaEngine.moodForBattery(100, false))
        assertEquals(DramaMood.CHILL, DramaEngine.moodForBattery(70, false))
        assertEquals(DramaMood.JUDGY, DramaEngine.moodForBattery(69, false))
        assertEquals(DramaMood.JUDGY, DramaEngine.moodForBattery(40, false))
        assertEquals(DramaMood.PANICKING, DramaEngine.moodForBattery(39, false))
        assertEquals(DramaMood.PANICKING, DramaEngine.moodForBattery(20, false))
        assertEquals(DramaMood.FURIOUS, DramaEngine.moodForBattery(19, false))
        assertEquals(DramaMood.FURIOUS, DramaEngine.moodForBattery(10, false))
        assertEquals(DramaMood.DRAMATICALLY_DYING, DramaEngine.moodForBattery(9, false))
        assertEquals(DramaMood.DRAMATICALLY_DYING, DramaEngine.moodForBattery(1, false))
    }

    @Test
    fun chargingAlwaysEcstatic() {
        assertEquals(DramaMood.ECSTATIC, DramaEngine.moodForBattery(3, true))
        assertEquals(DramaMood.ECSTATIC, DramaEngine.moodForBattery(100, true))
    }

    @Test
    fun lowBatteryMakesPhoneDramatic() {
        val e = engine()
        val r = e.onBattery(5, false, 1_000)
        assertEquals(DramaMood.DRAMATICALLY_DYING, r.state.mood)
        assertEquals(5, r.state.batteryPercent)
        assertFalse(r.state.charging)
        assertTrue(r.state.dramaPercent >= DramaMood.DRAMATICALLY_DYING.baseDrama)
        assertNotNull(r.speech)
        assertEquals(HapticKind.BURST, r.haptic)
    }

    @Test
    fun highBatteryIsChill() {
        val r = engine().onBattery(95, false, 0)
        assertEquals(DramaMood.CHILL, r.state.mood)
        assertTrue(r.state.dramaPercent < 200)
    }

    @Test
    fun plugInChargerMakesPhoneEcstatic() {
        val e = engine()
        e.onBattery(8, false, 0)
        val r = e.onBattery(8, true, 10_000)
        assertEquals(DramaMood.ECSTATIC, r.state.mood)
        assertTrue(r.state.charging)
    }

    @Test
    fun sameMoodBatteryTickDoesNotRepeatSpeech() {
        val e = engine()
        e.onBattery(80, false, 0)
        val again = e.onBattery(79, false, 10_000)
        assertNull(again.speech)
        assertEquals(79, again.state.batteryPercent)
    }

    @Test
    fun batteryPercentIsClamped() {
        assertEquals(100, engine().onBattery(250, false, 0).state.batteryPercent)
        assertEquals(0, engine().onBattery(-4, false, 0).state.batteryPercent)
    }

    @Test
    fun shakeTriggersPanicAndFreakoutHaptic() {
        val e = engine()
        e.onBattery(90, false, 0)
        val r = e.onShake(2f, 5_000)
        assertEquals(DramaMood.PANICKING, r.state.mood)
        assertEquals(HapticKind.FREAKOUT, r.haptic)
        assertEquals(1, r.state.shakes)
        assertEquals("WHOA EXCUSE ME?! I HAVE VERTIGO!!", r.state.line)
        assertTrue(r.state.dramaPercent > 400)
    }

    @Test
    fun secondShakeCallsProtectiveServices() {
        val e = engine()
        e.onShake(2f, 1_000)
        val r = e.onShake(2f, 3_000)
        assertEquals("CALLING PHONE PROTECTIVE SERVICES", r.state.line)
        assertEquals(2, r.state.shakes)
    }

    @Test
    fun manyShakesMakePhoneDramaticallyDie() {
        val e = engine()
        var r = e.onShake(3f, 0)
        for (i in 1..4) r = e.onShake(3f, i * 500L)
        assertEquals(DramaMood.DRAMATICALLY_DYING, r.state.mood)
    }

    @Test
    fun dramaIsCappedAt1000() {
        val e = engine()
        e.onBattery(1, false, 0)
        var r = e.onShake(8f, 0)
        for (i in 1..30) r = e.onShake(8f, i * 10L)
        assertEquals(1000, r.state.dramaPercent)
    }

    @Test
    fun pokesEscalate() {
        val e = engine()
        e.onBattery(90, false, 0)
        assertEquals(DramaMood.JUDGY, e.onPoke(100).state.mood)
        e.onPoke(200)
        assertEquals(DramaMood.PANICKING, e.onPoke(300).state.mood)
        e.onPoke(400); e.onPoke(500)
        assertEquals(DramaMood.FURIOUS, e.onPoke(600).state.mood)
        e.onPoke(700); e.onPoke(800); e.onPoke(900)
        val r = e.onPoke(1_000)
        assertEquals(10, r.state.pokes)
        assertEquals(DramaMood.DRAMATICALLY_DYING, r.state.mood)
        assertEquals(HapticKind.FREAKOUT, r.haptic)
    }

    @Test
    fun pokeLinesEscalateAndNeverRunOut() {
        val e = engine()
        var r = e.onPoke(0)
        assertEquals(DramaEngine.POKE_LINES.first(), r.state.line)
        for (i in 1..40) r = e.onPoke(i * 50L)
        assertEquals(DramaEngine.POKE_LINES.last(), r.state.line)
    }

    @Test
    fun speechIsRateLimited() {
        val e = engine()
        val first = e.onPoke(0)
        val second = e.onPoke(100)
        assertNotNull(first.speech)
        assertNull(second.speech)
        assertNotNull(e.onPoke(5_000).speech)
    }

    @Test
    fun dramaDecaysBackToBaseline() {
        val e = engine()
        e.onBattery(90, false, 0)
        val spiked = e.onShake(4f, 1_000).state.dramaPercent
        val later = e.tick(60_000)
        assertTrue(later.dramaPercent < spiked)
        assertEquals(DramaMood.CHILL, later.mood)
        assertEquals(DramaMood.CHILL.baseDrama, later.dramaPercent)
    }

    @Test
    fun pokeCounterResetsAfterQuietPeriod() {
        val e = engine()
        e.onPoke(0); e.onPoke(100)
        assertEquals(0, e.tick(10_000).pokes)
        assertEquals(1, e.onPoke(10_500).state.pokes)
    }
}
