package com.example.engine

/** The awareness a pair of colors or a pair of tones belongs to. */
enum class AwarenessPair(val label: String) {
    SPLENIC("Splenic"), AJNA("Ajna"), SOLAR_PLEXUS("Solar Plexus");

    companion object {
        /** 1-2, 3-4, 5-6. */
        fun of(number: Int): AwarenessPair = entries[(number - 1) / 2]
    }
}

/** The five bases in their own order, 1 to 5. */
enum class BaseDimension(val dimension: String, val field: String, val mode: String, val question: String) {
    MOVEMENT("Movement", "Individuality", "Reactive", "Where?"),
    EVOLUTION("Evolution", "Mind", "Integrative", "What?"),
    BEING("Being", "Body", "Objective", "When?"),
    DESIGN("Design", "Ego", "Progressive", "Why?"),
    SPACE("Space", "Personality", "Subjective", "Who?"),
}

/**
 * What is under the line of one planet: its color, tone and base, in the words of Ra Uru Hu's table of the three
 * (the Colors book, p. 40). A color is a slider with two ends, and the tone under it says which end: tones 1 to 3 the
 * left, 4 to 6 the right, the same rule the app's arrows use.
 */
data class BelowLine(val activation: PlanetaryActivation, val conscious: Boolean) {
    val response: String get() = COLORS[activation.color - 1].first
    val direction: ArrowDirection get() = if (activation.tone <= 3) ArrowDirection.L else ArrowDirection.R
    val mode: String get() = COLORS[activation.color - 1].second.let { if (direction == ArrowDirection.L) it.first else it.second }
    val otherMode: String get() = COLORS[activation.color - 1].second.let { if (direction == ArrowDirection.L) it.second else it.first }
    val theme: String get() = TONES[activation.tone - 1].first
    val sense: String get() = TONES[activation.tone - 1].second
    val colorAwareness: AwarenessPair get() = AwarenessPair.of(activation.color)
    val toneAwareness: AwarenessPair get() = AwarenessPair.of(activation.tone)
    val base: BaseDimension get() = BaseDimension.entries[activation.base - 1]

    private companion object {
        val COLORS = listOf(
            "Fear" to ("Communalist" to "Separatist"),
            "Hope" to ("Theist" to "Anti-theist"),
            "Desire" to ("Leader" to "Follower"),
            "Need" to ("Master" to "Novice"),
            "Guilt" to ("Conditioner" to "Conditioned"),
            "Innocence" to ("Observer" to "Observed"),
        )
        val TONES = listOf(
            "Security" to "Smell", "Uncertainty" to "Taste", "Action" to "Outer Vision",
            "Meditation" to "Inner Vision", "Judgement" to "Feeling", "Acceptance" to "Touch",
        )
    }
}
