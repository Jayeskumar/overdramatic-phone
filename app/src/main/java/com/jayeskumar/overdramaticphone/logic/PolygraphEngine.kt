package com.jayeskumar.overdramaticphone.logic

import kotlin.math.exp
import kotlin.random.Random

/** The secret prank setting. Cycled by tapping the version label. */
enum class RigMode(val label: String) {
    RANDOM("Random"),
    FORCE_LIE("Force LIE"),
    FORCE_TRUTH("Force TRUTH");

    fun next(): RigMode = entries[(ordinal + 1) % entries.size]
}

data class PolygraphVerdict(
    val headline: String,
    val detail: String,
    val isLie: Boolean,
    /** Completely made-up "confidence" 0..100. */
    val confidence: Int,
)

/** A 100% fake lie detector. Any resemblance to science is a coincidence. */
class PolygraphEngine(private val random: Random = Random.Default) {

    fun verdict(rig: RigMode): PolygraphVerdict {
        val lie = when (rig) {
            RigMode.RANDOM -> random.nextBoolean()
            RigMode.FORCE_LIE -> true
            RigMode.FORCE_TRUTH -> false
        }
        val headlines = if (lie) LIE_HEADLINES else TRUTH_HEADLINES
        val details = if (lie) LIE_DETAILS else TRUTH_DETAILS
        return PolygraphVerdict(
            headline = headlines[random.nextInt(headlines.size)],
            detail = details[random.nextInt(details.size)],
            isLie = lie,
            confidence = random.nextInt(87, 100),
        )
    }

    companion object {
        const val SCAN_DURATION_MS = 2_500L

        fun scanProgress(heldMs: Long): Float = (heldMs.toFloat() / SCAN_DURATION_MS).coerceIn(0f, 1f)

        /** Time between haptic heartbeat pulses: starts relaxed, ends panicked. */
        fun heartbeatIntervalMs(progress: Float): Long {
            val p = progress.coerceIn(0f, 1f)
            return (900f - (900f - 280f) * p).toLong()
        }

        fun speechFor(verdict: PolygraphVerdict): String =
            "${verdict.headline.lowercase().replaceFirstChar { it.uppercase() }}. ${verdict.detail}"

        private fun bump(x: Float, center: Float, width: Float): Float {
            val d = (x - center) / width
            return exp(-d * d)
        }

        /**
         * One cartoon ECG heartbeat. [beatPhase] is 0..1 through a single beat, the result is roughly -1..1.
         * [intensity] (0..1) makes the R-spike taller.
         */
        fun ecgSample(beatPhase: Float, intensity: Float): Float {
            val x = beatPhase.coerceIn(0f, 1f)
            val i = intensity.coerceIn(0f, 1f)
            val p = 0.12f * bump(x, 0.15f, 0.05f)
            val q = -0.18f * bump(x, 0.30f, 0.012f)
            val r = (0.65f + 0.35f * i) * bump(x, 0.33f, 0.013f)
            val s = -0.28f * bump(x, 0.365f, 0.013f)
            val t = 0.22f * bump(x, 0.60f, 0.06f)
            return p + q + r + s + t
        }

        val LIE_HEADLINES = listOf(
            "PANTS ACTIVELY ON FIRE",
            "LEGALLY A LIE",
            "PINOCCHIO CALLED, HE WANTS HIS NOSE BACK",
            "FICTION. PURE FICTION.",
            "THAT'S A BIG FAT FIB",
        )
        val LIE_DETAILS = listOf(
            "Sweat levels: Niagara. Eye twitch: confirmed.",
            "Our scientists (one intern) are disgusted.",
            "Your pulse just filed for a restraining order.",
            "Even your fingerprint rolled its eyes.",
        )
        val TRUTH_HEADLINES = listOf(
            "SUSPICIOUSLY TRUE",
            "SHOCKINGLY HONEST",
            "TRUTH. WE ARE ALL DISTURBED.",
            "100% FACTS (GROSS)",
            "NO LIES DETECTED. WEIRD.",
        )
        val TRUTH_DETAILS = listOf(
            "Pulse steady. Eye contact: unsettling.",
            "We checked twice. We're annoyed.",
            "The machine is as surprised as you are.",
            "Honesty detected. Please seek help.",
        )
    }
}
