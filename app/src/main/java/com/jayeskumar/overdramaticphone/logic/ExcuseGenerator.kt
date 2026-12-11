package com.jayeskumar.overdramaticphone.logic

import kotlin.random.Random

enum class AlibiCategory(val label: String) {
    LATE_TO_WORK("Late to Work"),
    GHOSTED_TEXT("Ghosted a Text"),
    MISSED_DEADLINE("Missed Deadline"),
    CANCELLED_PLANS("Cancelled Plans"),
    BROKE_PROD("Broke Prod on Friday"),
}

enum class ChaosLevel(val level: Int, val label: String) {
    SEMI_BELIEVABLE(1, "Semi-Believable"),
    SUSPICIOUS(2, "Suspicious"),
    UNHINGED(3, "Completely Unhinged");

    companion object {
        /** Maps a slider value (1f..3f) to the nearest level. */
        fun fromSlider(value: Float): ChaosLevel = when {
            value < 1.5f -> SEMI_BELIEVABLE
            value < 2.5f -> SUSPICIOUS
            else -> UNHINGED
        }
    }
}

enum class HrRisk(val label: String) {
    LOW("LOW"),
    MODERATE("MODERATE"),
    HIGH("HIGH"),
    CALL_LEGAL("CALL LEGAL"),
}

data class Excuse(
    val text: String,
    val category: AlibiCategory,
    val chaos: ChaosLevel,
    /** Fake "believability" 0..100. */
    val believability: Int,
    val hrRisk: HrRisk,
)

class ExcuseGenerator(private val random: Random = Random.Default) {

    /**
     * @param avoid a previously shown excuse text; the generator will not repeat it (when more than one option exists).
     */
    fun generate(category: AlibiCategory, chaos: ChaosLevel, avoid: String? = null): Excuse {
        val pool = POOL.getValue(category).getValue(chaos)
        val candidates = pool.filter { avoid == null || !avoid.startsWith(it) }.ifEmpty { pool }
        val base = candidates[random.nextInt(candidates.size)]
        val garnishes = GARNISH.getValue(chaos)
        val text = base + garnishes[random.nextInt(garnishes.size)]
        val believability = when (chaos) {
            ChaosLevel.SEMI_BELIEVABLE -> random.nextInt(62, 93)
            ChaosLevel.SUSPICIOUS -> random.nextInt(22, 56)
            ChaosLevel.UNHINGED -> random.nextInt(0, 10)
        }
        return Excuse(text, category, chaos, believability, hrRiskFor(chaos, believability))
    }

    companion object {
        fun hrRiskFor(chaos: ChaosLevel, believability: Int): HrRisk = when (chaos) {
            ChaosLevel.SEMI_BELIEVABLE -> if (believability >= 80) HrRisk.LOW else HrRisk.MODERATE
            ChaosLevel.SUSPICIOUS -> if (believability >= 40) HrRisk.MODERATE else HrRisk.HIGH
            ChaosLevel.UNHINGED -> if (believability < 4) HrRisk.CALL_LEGAL else HrRisk.HIGH
        }

        private val GARNISH: Map<ChaosLevel, List<String>> = mapOf(
            ChaosLevel.SEMI_BELIEVABLE to listOf("", " Won't happen again.", " Thanks for understanding."),
            ChaosLevel.SUSPICIOUS to listOf("", " I have a screenshot somewhere.", " Ask anyone. Actually, don't.", " It's a whole thing."),
            ChaosLevel.UNHINGED to listOf(
                " I have three witnesses and a raccoon.",
                " I've already notified the proper authorities.",
                " Please don't google it.",
                " I can provide a drawing.",
            ),
        )

        private fun pools(l1: List<String>, l2: List<String>, l3: List<String>) = mapOf(
            ChaosLevel.SEMI_BELIEVABLE to l1,
            ChaosLevel.SUSPICIOUS to l2,
            ChaosLevel.UNHINGED to l3,
        )

        val POOL: Map<AlibiCategory, Map<ChaosLevel, List<String>>> = mapOf(
            AlibiCategory.LATE_TO_WORK to pools(
                listOf(
                    "My train was delayed, and the replacement bus was a rolling disaster.",
                    "Traffic was brutal and my GPS kept rerouting me around an accident.",
                    "My alarm didn't go off. Turns out my phone updated overnight and decided it was Sunday.",
                    "I got stuck behind a very slow garbage truck on a road with no overtaking lane.",
                ),
                listOf(
                    "A pigeon followed me to the station and I felt responsible for its emotional wellbeing.",
                    "My neighbour's cat sat on my car and every time I moved it, it filed a complaint with its eyes.",
                    "The elevator and I disagreed about which floor was real. I lost.",
                    "I took a shortcut my map swore existed. It was a corn maze. It wasn't even harvest season.",
                ),
                listOf(
                    "I was abducted by a very polite UFO, and they insisted on a full onboarding before releasing me.",
                    "My shadow called in sick, and I couldn't leave without it for legal reasons.",
                    "A wizard turned my commute into a three-hour musical and I had to stay for the second act.",
                    "I got elected mayor of a roundabout and the swearing-in ceremony ran long.",
                ),
            ),
            AlibiCategory.GHOSTED_TEXT to pools(
                listOf(
                    "My phone was on silent and I only saw it now. Sorry!",
                    "I read it, meant to reply, and then life happened. Classic me.",
                    "My battery died and I forgot to charge it until just now.",
                    "I was in a dead zone for most of the day. Reception was basically a rumor.",
                ),
                listOf(
                    "I typed a reply so perfect it deserved a better moment, and then I lost the draft.",
                    "My thumbs went on strike over working conditions.",
                    "I replied in my head so convincingly that I assumed it was sent.",
                    "My phone autocorrected 'hey' to a legal threat and I panicked.",
                ),
                listOf(
                    "Your text arrived during a solar eclipse and my phone considers that a sacred pause.",
                    "My phone ran away to join a circus. I only got it back after it did a triple flip.",
                    "I was replaced by a lookalike for 48 hours and he is not a texter.",
                    "A raccoon swapped my phone for an identical-looking potato, and I replied with it. Check your messages for starch.",
                ),
            ),
            AlibiCategory.MISSED_DEADLINE to pools(
                listOf(
                    "I underestimated how long the last 10% would take. Sending it first thing tomorrow.",
                    "A last-minute dependency blocked me and I didn't flag it early enough.",
                    "I had the wrong date in my calendar. Entirely my mistake.",
                    "My laptop crashed and the autosave wasn't as auto as promised.",
                ),
                listOf(
                    "The file saved perfectly, into a folder that apparently doesn't exist anymore.",
                    "My coffee and I disagreed about priorities and the coffee won.",
                    "I was ready to submit, but the 'Submit' button looked at me funny.",
                    "Time works differently on my side of the desk. Please check your clocks.",
                ),
                listOf(
                    "The deadline traveled back in time and I only noticed after it passed.",
                    "I did finish it, but a seagull stole the USB stick and I can't prove it.",
                    "My report was eaten by a dragon who claims it's within its rights.",
                    "I fell into a time loop on Tuesday and it took 11 Tuesdays to escape.",
                ),
            ),
            AlibiCategory.CANCELLED_PLANS to pools(
                listOf(
                    "Something came up at the last minute. I'm really sorry, can we reschedule?",
                    "I'm completely drained and I won't be good company tonight.",
                    "My ride fell through and I couldn't sort out an alternative in time.",
                    "I woke up with a headache that's gotten steadily worse. Rain check?",
                ),
                listOf(
                    "My couch has developed a gravitational pull I'm not trained to resist.",
                    "I re-read the plan and my heart said 'not today'. My heart is rarely wrong.",
                    "My houseplants are going through something and I can't leave them alone.",
                    "My neighbour's dog has appointed me its emotional support human and I can't leave now.",
                ),
                listOf(
                    "I've been called to judge a rooster beauty pageant. It's an honor I can't decline.",
                    "My evil twin is attending in my place, so I'd keep your valuables close.",
                    "I accidentally became the chosen one in a small, local prophecy.",
                    "The moon looked at me wrong and I'm legally required to stay indoors.",
                ),
            ),
            AlibiCategory.BROKE_PROD to pools(
                listOf(
                    "A small config change I thought was safe touched more than I expected. Rolling back now.",
                    "The migration worked in staging, but production had surprises I should have checked.",
                    "I merged right before the weekend, which in hindsight was optimism over wisdom.",
                    "A missing null check. It's always a missing null check.",
                ),
                listOf(
                    "It worked on my machine. My machine is clearly the only one of us in a good mood.",
                    "The tests passed, which is exactly what should have made me suspicious.",
                    "I only changed a comment. The comment, however, had trust issues.",
                    "The deploy bot and I had a miscommunication, and the bot has the receipts.",
                ),
                listOf(
                    "A rogue squirrel chewed through the data-center cable, and I take full responsibility as its manager.",
                    "Mercury is in retrograde and so is my branch.",
                    "The database achieved sentience, read our docs, and quit.",
                    "I accidentally replaced all the prod config with song lyrics. The system is now emotional, and so am I.",
                ),
            ),
        )
    }
}
