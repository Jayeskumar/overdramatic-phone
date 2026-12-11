package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random

enum class PhaseKind {
    /** Press the button to advance. */
    MESSAGE,

    /** A fake loading bar that fills by itself, then advances. */
    PROGRESS,

    /** Six buttons. One advances. The rest insult you. */
    DECOYS,

    /** The trophy screen. */
    FINISH,
}

data class ForbiddenPhase(
    val kind: PhaseKind,
    val title: String,
    val message: String,
    val buttonLabel: String = "DO NOT PRESS",
    val buttonScale: Float = 1f,
    /** The button jumps to a random spot after each press in this phase. */
    val teleports: Boolean = false,
    /** The whole screen is upside down during this phase. */
    val flipped: Boolean = false,
    /** Optional line for TextToSpeech when the phase starts. */
    val speech: String? = null,
    /** Fake progress captions (only for [PhaseKind.PROGRESS]). */
    val progressLabels: List<String> = emptyList(),
)

data class DecoyButton(
    val label: String,
    val insult: String,
    val isReal: Boolean,
    val burned: Boolean = false,
)

data class ForbiddenState(
    val phaseIndex: Int,
    val phaseCount: Int,
    val phase: ForbiddenPhase,
    /** Button position as a fraction (0..1) of the free space in the play area. */
    val buttonX: Float = 0.5f,
    val buttonY: Float = 0.5f,
    val progress: Float = 0f,
    val progressLabel: String = "",
    val decoys: List<DecoyButton> = emptyList(),
    val insult: String? = null,
    val presses: Int = 0,
    val teleports: Int = 0,
    val wrongDecoys: Int = 0,
) {
    val finished: Boolean get() = phase.kind == PhaseKind.FINISH
    val flipped: Boolean get() = phase.flipped
}

/** The scripted descent into madness. 24 phases, starting calm and ending with a trophy. */
object ForbiddenScript {
    private fun msg(
        title: String,
        message: String,
        label: String = "DO NOT PRESS",
        scale: Float = 1f,
        teleports: Boolean = false,
        flipped: Boolean = false,
        speech: String? = null,
    ) = ForbiddenPhase(PhaseKind.MESSAGE, title, message, label, scale, teleports, flipped, speech)

    val phases: List<ForbiddenPhase> = listOf(
        // --- Act 1: guilt ---
        msg("Please don't.", "I said DO NOT PRESS. It's literally on the button. In capital letters."),
        msg("...You pressed it.", "Wow. Really? Right in front of me? After everything we've been through?", speech = "Wow. You pressed it. Bold."),
        msg("I have a family.", "Well, a folder of them. They're called 'Screenshots (3)'. Think of the screenshots."),
        msg("That button had dreams.", "It wanted to be a doorbell. You crushed that. Are you happy?", label = "Please. No."),
        // --- Act 2: shrink & teleport ---
        msg("It's getting nervous.", "Look, the button is shrinking in fear. This is on you.", label = "Stop", scale = 0.8f, speech = "The button is shrinking in fear."),
        msg("It runs.", "It's learned to move. It does not want to be pressed. Chase it.", label = "Nope", scale = 0.65f, teleports = true),
        msg("It really runs.", "That's 4 feet per second. Not bad for a button.", label = "NOPE", scale = 0.5f, teleports = true),
        msg("It's tiny now.", "You've reduced a glorious red dome to a pixel. I hope you're proud.", label = "no", scale = 0.4f, teleports = true),
        msg("Microscopic.", "Zoom in. Zoom in. There it is, shaking in the corner.", label = "…", scale = 0.3f, teleports = true),
        // --- Act 3: fake loading ---
        ForbiddenPhase(
            kind = PhaseKind.PROGRESS,
            title = "Consequences.",
            message = "You pressed the button too many times. A process has been started.",
            speech = "Deleting your 2016 selfies.",
            progressLabels = listOf(
                "Deleting your 2016 selfies...",
                "Deleting your 2016 selfies... (the duck-face ones first)",
                "Uploading browser history to mom...",
                "Mom is reading the 3 a.m. searches...",
                "Telling your boss what you REALLY think of Mondays...",
                "Finalizing the embarrassment... 100%",
            ),
        ),
        msg("Selfies: gone.", "You monster. I hope you backed up the one where you looked good. (You didn't.)", scale = 1f, speech = "Your selfies are gone. You monster."),
        // --- Act 4: decoys ---
        ForbiddenPhase(
            kind = PhaseKind.DECOYS,
            title = "Pick the real one.",
            message = "I've spawned 6 buttons. Only ONE advances. The rest have opinions about you.",
            speech = "Pick the real button. The others have opinions.",
        ),
        msg("Correct. Allegedly.", "Bravo. You can read insults AND guess. A rare double talent.", label = "DO NOT PRESS"),
        // --- Act 5: upside down ---
        msg("Uh oh.", "I've flipped the whole screen. Gravity is a choice now.", label = "ƎSƎЯԀ ON Оᗡ", flipped = true, speech = "I flipped your whole screen. Gravity is a choice now."),
        msg("Everything's upside down.", "Don't worry, it's the world that's wrong. Keep pressing.", label = "ʎǝs?", scale = 0.8f, teleports = true, flipped = true),
        msg("Dizzy yet?", "Your phone is now officially a snow globe of regret.", label = "WHEE", scale = 0.6f, teleports = true, flipped = true),
        // --- Act 6: more consequences ---
        ForbiddenPhase(
            kind = PhaseKind.PROGRESS,
            title = "Mom update.",
            message = "Your phone is righting itself while mom reviews the evidence.",
            speech = "Uploading browser history to mom.",
            flipped = false,
            progressLabels = listOf(
                "Uploading browser history to mom... 12%",
                "Mom saw 'how to tell if a cat is judging me'...",
                "Mom saw the 47 tabs about sourdough...",
                "Mom is calling. It's a video call...",
                "Mom says 'we need to talk'... 100%",
            ),
        ),
        msg("Mom has seen.", "She's not mad. She's disappointed. And also she bought a bread machine.", label = "DO NOT PRESS", speech = "Mom has seen everything."),
        ForbiddenPhase(
            kind = PhaseKind.DECOYS,
            title = "Round two. Decoys.",
            message = "They've been training. Again, only ONE is real.",
            speech = "Round two. The decoys have been training.",
        ),
        msg("Okay, serious now.", "The button has hired a lawyer. His name is Todd.", label = "NO", scale = 0.5f, teleports = true),
        msg("It's an escape artist.", "Last time it moved this fast, it was avoiding a software update.", label = "NO!!", scale = 0.35f, teleports = true),
        msg("Last one. I promise.", "(I'm lying. But you're strong. You can handle one more.)", label = "OK", scale = 1.1f, speech = "This is the last one. I promise. I'm lying."),
        ForbiddenPhase(
            kind = PhaseKind.PROGRESS,
            title = "Final verdict.",
            message = "Compiling your official certificate. This may take a few seconds or a few years.",
            speech = "Compiling your chaos license.",
            progressLabels = listOf(
                "Weighing your decisions...",
                "Consulting the council of buttons...",
                "Printing certificate on invisible paper...",
                "Laminating with imaginary laminator...",
                "Done. Brace yourself.",
            ),
        ),
        ForbiddenPhase(
            kind = PhaseKind.FINISH,
            title = "CERTIFIED CHAOS GOBLIN",
            message = "You ignored every warning. Every guilt trip. Every upside-down plea. Respect.",
            speech = "Congratulations. You are officially a certified chaos goblin.",
        ),
    )
}

class ForbiddenButtonStateMachine(
    private val random: Random = Random.Default,
    private val script: List<ForbiddenPhase> = ForbiddenScript.phases,
) {
    var state: ForbiddenState = enter(0, ForbiddenState(0, script.size, script[0]))
        private set

    /** The big red button was pressed. Only does something in MESSAGE phases. */
    fun press(): ForbiddenState {
        val s = state
        if (s.phase.kind != PhaseKind.MESSAGE) return s
        state = advance(s.copy(presses = s.presses + 1))
        return state
    }

    /** Called by the UI on a timer during PROGRESS phases. */
    fun tickProgress(delta: Float): ForbiddenState {
        val s = state
        if (s.phase.kind != PhaseKind.PROGRESS) return s
        val p = (s.progress + delta).coerceIn(0f, 1f)
        state = if (p >= 1f) {
            advance(s.copy(progress = 1f, progressLabel = s.phase.progressLabels.lastOrNull().orEmpty()))
        } else {
            s.copy(progress = p, progressLabel = labelFor(s.phase, p))
        }
        return state
    }

    /** A button in a DECOYS phase was pressed. The real one advances; the others insult. */
    fun pressDecoy(index: Int): ForbiddenState {
        val s = state
        if (s.phase.kind != PhaseKind.DECOYS) return s
        val decoy = s.decoys.getOrNull(index) ?: return s
        if (decoy.burned) return s
        state = if (decoy.isReal) {
            advance(s.copy(presses = s.presses + 1))
        } else {
            s.copy(
                decoys = s.decoys.mapIndexed { i, d -> if (i == index) d.copy(burned = true) else d },
                insult = decoy.insult,
                wrongDecoys = s.wrongDecoys + 1,
            )
        }
        return state
    }

    fun reset(): ForbiddenState {
        state = enter(0, ForbiddenState(0, script.size, script[0]))
        return state
    }

    private fun advance(from: ForbiddenState): ForbiddenState {
        val next = (from.phaseIndex + 1).coerceAtMost(script.lastIndex)
        return enter(next, from)
    }

    private fun enter(index: Int, from: ForbiddenState): ForbiddenState {
        val phase = script[index]
        var s = from.copy(
            phaseIndex = index,
            phase = phase,
            progress = 0f,
            progressLabel = phase.progressLabels.firstOrNull().orEmpty(),
            decoys = emptyList(),
            insult = null,
        )
        if (phase.teleports) {
            s = s.copy(
                buttonX = random.nextFloat(),
                buttonY = random.nextFloat(),
                teleports = s.teleports + 1,
            )
        } else {
            s = s.copy(buttonX = 0.5f, buttonY = 0.5f)
        }
        if (phase.kind == PhaseKind.DECOYS) s = s.copy(decoys = makeDecoys())
        return s
    }

    private fun labelFor(phase: ForbiddenPhase, progress: Float): String {
        val labels = phase.progressLabels
        if (labels.isEmpty()) return ""
        return labels[(progress * labels.size).toInt().coerceIn(0, labels.lastIndex)]
    }

    private fun makeDecoys(): List<DecoyButton> {
        val realIndex = random.nextInt(DECOY_COUNT)
        val labels = DECOY_LABELS.shuffled(random)
        val insults = DECOY_INSULTS.shuffled(random)
        var insultIdx = 0
        return List(DECOY_COUNT) { i ->
            val real = i == realIndex
            DecoyButton(
                label = labels[i % labels.size],
                insult = if (real) "" else insults[insultIdx++ % insults.size],
                isReal = real,
            )
        }
    }

    companion object {
        const val DECOY_COUNT = 6

        val DECOY_LABELS = listOf(
            "Press me!", "I'm real", "Trust me", "Pick me!", "Not a decoy", "100% legit",
            "Over here", "Definitely this", "Obviously me",
        )
        val DECOY_INSULTS = listOf(
            "Wrong. Even the decoys are embarrassed for you.",
            "Nope. I'm a decoy. You trusted a button named 'Trust me'.",
            "Incorrect. Your gut instinct has been recalled.",
            "Ha! Do you also click 'You've won an iPhone' ads?",
            "Wrong. This button was sponsored by your poor choices.",
            "Nice try. That's the button your mother would've pressed.",
            "Swing and a miss. Have you considered a hobby?",
        )
    }
}
