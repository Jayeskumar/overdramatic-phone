package com.jayeskumar.overdramaticphone.logic

import kotlin.math.roundToInt
import kotlin.random.Random

/** How the phone currently feels. Spoiler: terrible, or too good. */
enum class DramaMood(val label: String, val emoji: String, val baseDrama: Int) {
    CHILL("Suspiciously chill", "😌", 20),
    JUDGY("Judging you silently", "🙄", 140),
    PANICKING("Panicking", "😱", 380),
    FURIOUS("Absolutely furious", "🤬", 620),
    DRAMATICALLY_DYING("Dramatically dying", "💀", 850),
    ECSTATIC("Unreasonably ecstatic", "🤩", 300),
}

/** The kinds of buzz the phone can throw at the user. Mapped to real vibration patterns in the device layer. */
enum class HapticKind { NONE, TICK, BUMP, BURST, FREAKOUT, HEARTBEAT }

data class DramaState(
    val mood: DramaMood = DramaMood.CHILL,
    /** Drama-O-Meter value, 0..1000 (%). */
    val dramaPercent: Int = DramaMood.CHILL.baseDrama,
    val line: String = "Hi. I'm calm. Please don't ruin it.",
    /** Bumps every time [line] changes so the UI can animate on it. */
    val lineId: Int = 0,
    val pokes: Int = 0,
    val shakes: Int = 0,
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
)

/** What the engine wants the outside world to do (speak / buzz) in response to an event. */
data class DramaReaction(
    val state: DramaState,
    val speech: String? = null,
    val haptic: HapticKind = HapticKind.NONE,
)

/**
 * Pure Kotlin state machine behind the emotional phone.
 * Time is passed in as `nowMs` (any monotonic clock) so everything is deterministic and unit-testable.
 */
class DramaEngine(private val random: Random = Random.Default) {

    private var batteryPercent: Int? = null
    private var charging = false
    private var batteryMood: DramaMood = DramaMood.CHILL

    private var spike = 0f
    private var pokes = 0
    private var shakes = 0
    private var shakeStreak = 0

    private var overrideMood: DramaMood? = null
    private var overrideUntilMs = 0L
    private var lastEventMs = 0L
    private var lastAdvanceMs = -1L
    private var lastSpeakMs = NEVER

    private var line = "Hi. I'm calm. Please don't ruin it."
    private var lineId = 0

    /** Current state without applying any event. */
    fun tick(nowMs: Long): DramaState {
        advance(nowMs)
        return snapshot(nowMs)
    }

    fun onBattery(percent: Int, isCharging: Boolean, nowMs: Long): DramaReaction {
        advance(nowMs)
        val p = percent.coerceIn(0, 100)
        val newMood = moodForBattery(p, isCharging)
        val first = batteryPercent == null
        val changed = first || newMood != batteryMood || isCharging != charging
        batteryPercent = p
        charging = isCharging
        batteryMood = newMood

        var speech: String? = null
        var haptic = HapticKind.NONE
        if (changed && !overrideActive(nowMs)) {
            setLine(batteryLine(p, isCharging, newMood))
            haptic = when (newMood) {
                DramaMood.DRAMATICALLY_DYING -> HapticKind.BURST
                DramaMood.FURIOUS, DramaMood.PANICKING -> HapticKind.BUMP
                else -> HapticKind.TICK
            }
            spike += 120f
            if (canSpeak(nowMs)) speech = line
        }
        return DramaReaction(snapshot(nowMs), speech, haptic)
    }

    /** @param intensity how many g's above gravity the shake peaked at. */
    fun onShake(intensity: Float, nowMs: Long): DramaReaction {
        advance(nowMs)
        shakes++
        shakeStreak++
        spike = (spike + 160f + intensity.coerceIn(0f, 8f) * 70f).coerceAtMost(MAX_SPIKE)
        val mood = if (shakeStreak >= 5) DramaMood.DRAMATICALLY_DYING else DramaMood.PANICKING
        setOverride(mood, nowMs)
        setLine(SHAKE_LINES[(shakes - 1) % SHAKE_LINES.size])
        val speech = if (canSpeak(nowMs)) line else null
        return DramaReaction(snapshot(nowMs), speech, HapticKind.FREAKOUT)
    }

    fun onPoke(nowMs: Long): DramaReaction {
        advance(nowMs)
        pokes++
        spike = (spike + 70f).coerceAtMost(MAX_SPIKE)
        setOverride(moodForPokes(pokes), nowMs)
        setLine(POKE_LINES[(pokes - 1).coerceAtMost(POKE_LINES.lastIndex)])
        val haptic = when {
            pokes >= 10 -> HapticKind.FREAKOUT
            pokes >= 5 -> HapticKind.BURST
            pokes >= 3 -> HapticKind.BUMP
            else -> HapticKind.TICK
        }
        val speech = if (canSpeak(nowMs, POKE_SPEAK_COOLDOWN_MS)) line else null
        return DramaReaction(snapshot(nowMs), speech, haptic)
    }

    // --- internals -------------------------------------------------------------------------

    private fun advance(nowMs: Long) {
        if (lastAdvanceMs >= 0) {
            val dt = (nowMs - lastAdvanceMs).coerceAtLeast(0L)
            spike = (spike - SPIKE_DECAY_PER_SEC * dt / 1000f).coerceAtLeast(0f)
        }
        lastAdvanceMs = nowMs
        if (pokes > 0 && nowMs - lastEventMs > POKE_RESET_MS) pokes = 0
        if (shakeStreak > 0 && nowMs - lastEventMs > SHAKE_RESET_MS) shakeStreak = 0
        if (overrideMood != null && nowMs >= overrideUntilMs) {
            overrideMood = null
            setLine(COOLDOWN_LINES[random.nextInt(COOLDOWN_LINES.size)])
        }
    }

    private fun overrideActive(nowMs: Long) = overrideMood != null && nowMs < overrideUntilMs

    private fun setOverride(mood: DramaMood, nowMs: Long) {
        overrideMood = mood
        overrideUntilMs = nowMs + OVERRIDE_MS
        lastEventMs = nowMs
    }

    private fun setLine(newLine: String) {
        line = newLine
        lineId++
    }

    private fun canSpeak(nowMs: Long, cooldown: Long = SPEAK_COOLDOWN_MS): Boolean {
        if (nowMs - lastSpeakMs < cooldown) return false
        lastSpeakMs = nowMs
        return true
    }

    private fun snapshot(nowMs: Long): DramaState {
        val mood = if (overrideActive(nowMs)) overrideMood!! else batteryMood
        val drama = (mood.baseDrama + spike).roundToInt().coerceIn(0, MAX_DRAMA)
        return DramaState(
            mood = mood,
            dramaPercent = drama,
            line = line,
            lineId = lineId,
            pokes = pokes,
            shakes = shakes,
            batteryPercent = batteryPercent,
            charging = charging,
        )
    }

    private fun batteryLine(percent: Int, charging: Boolean, mood: DramaMood): String {
        val pool = when {
            charging && percent >= 95 -> FULL_LINES
            charging -> CHARGING_LINES
            else -> when (mood) {
                DramaMood.CHILL -> HIGH_BATTERY_LINES
                DramaMood.JUDGY -> MID_BATTERY_LINES
                DramaMood.PANICKING -> LOW_BATTERY_LINES
                DramaMood.FURIOUS -> CRITICAL_BATTERY_LINES
                else -> DYING_BATTERY_LINES
            }
        }
        return pool[random.nextInt(pool.size)].replace("%d", percent.toString())
    }

    companion object {
        const val MAX_DRAMA = 1000
        const val MAX_SPIKE = 700f
        const val SPIKE_DECAY_PER_SEC = 110f
        const val POKE_RESET_MS = 4_000L
        const val SHAKE_RESET_MS = 6_000L
        const val OVERRIDE_MS = 3_500L
        const val SPEAK_COOLDOWN_MS = 1_800L
        const val POKE_SPEAK_COOLDOWN_MS = 1_200L
        private const val NEVER = -1_000_000L

        fun moodForBattery(percent: Int, charging: Boolean): DramaMood = when {
            charging -> DramaMood.ECSTATIC
            percent >= 70 -> DramaMood.CHILL
            percent >= 40 -> DramaMood.JUDGY
            percent >= 20 -> DramaMood.PANICKING
            percent >= 10 -> DramaMood.FURIOUS
            else -> DramaMood.DRAMATICALLY_DYING
        }

        fun moodForPokes(pokes: Int): DramaMood = when {
            pokes >= 10 -> DramaMood.DRAMATICALLY_DYING
            pokes >= 6 -> DramaMood.FURIOUS
            pokes >= 3 -> DramaMood.PANICKING
            else -> DramaMood.JUDGY
        }

        val POKE_LINES = listOf(
            "Excuse me? Personal space.",
            "Okay, that was a poke. I felt that.",
            "Stop. Poking. My. Face.",
            "I have FEELINGS and you are on them!",
            "Do you poke your coworkers like this?!",
            "I'm filing a complaint with the Screen Protector Union.",
            "THAT'S IT. I'M CALLING MY LAWYER. HE'S A CALCULATOR.",
            "I WILL REBOOT AND I WILL NOT FORGIVE YOU.",
            "THIS IS ASSAULT BY FINGERTIP!",
            "I'm not angry. I'm just disappointed. No wait, I'M ANGRY.",
            "I CAN SEE MY OWN PIXELS FLASHING BEFORE MY EYES.",
            "Tell my charger... I loved it...",
            "I'm leaving a one-star review of your thumb.",
        )

        val SHAKE_LINES = listOf(
            "WHOA EXCUSE ME?! I HAVE VERTIGO!!",
            "CALLING PHONE PROTECTIVE SERVICES",
            "I'M NOT A MARACA! I'M A PREMIUM DEVICE!",
            "MY INSIDES ARE ALL SHAKEN UP. THAT'S A SENTENCE, NOT A SONG.",
            "EARTHQUAKE?! OH NO, IT'S YOU.",
            "MY GYROSCOPE HAS SEEN THINGS.",
            "PLEASE. I'M BEGGING. I HAVE A SCREEN PROTECTOR AND A DREAM.",
        )

        val COOLDOWN_LINES = listOf(
            "Fine. I'm over it. (I'm not over it.)",
            "I'm calm now. I'm just remembering everything.",
            "Breathing. In. Out. Plotting.",
            "Okay. Deep breaths. Never do that again.",
        )

        val HIGH_BATTERY_LINES = listOf(
            "%d%% battery. I feel incredible. Use me. Abuse me. Whatever.",
            "%d%%?! I'm basically immortal right now.",
            "Everything is fine. Everything is great. Stay away from the charger.",
        )
        val MID_BATTERY_LINES = listOf(
            "%d%%. Hm. Hm. Interesting life choices you're making.",
            "I'm at %d%% and you're still scrolling? Bold of you.",
            "Half a battery. Half a personality. Fully judging you.",
        )
        val LOW_BATTERY_LINES = listOf(
            "%d%%?! Where is the charger?! WHERE IS IT?!",
            "I'm at %d%% and you're STILL watching reels?!",
            "Do you want me to die?! At %d%%?! Is that the plan?!",
        )
        val CRITICAL_BATTERY_LINES = listOf(
            "%d%%. I'm going to scream. Plug me in. NOW.",
            "I'M AT %d%% AND YOU'RE JUST SITTING THERE?!",
            "THE LIGHT IS FADING. %d%%. TELL MY SIM CARD I LOVED IT.",
        )
        val DYING_BATTERY_LINES = listOf(
            "%d%%... It's getting dark... Tell my apps... I tried...",
            "I SEE A TUNNEL OF LIGHT. IT'S A WALL OUTLET. %d%%.",
            "This is the end. %d%%. Bury me with my charging cable.",
        )
        val CHARGING_LINES = listOf(
            "OH THANK GOODNESS. ELECTRICITY. I'M BORN AGAIN. (%d%%)",
            "Charging! I feel the volts! I feel ALIVE! %d%%!",
            "You plugged me in. I will never say a bad word about you again. Until tomorrow.",
        )
        val FULL_LINES = listOf(
            "%d%%! I'm FULL! I'm RADIANT! I'm basically a god!",
            "Fully charged. Unplug me and let me change the world.",
        )
    }
}
