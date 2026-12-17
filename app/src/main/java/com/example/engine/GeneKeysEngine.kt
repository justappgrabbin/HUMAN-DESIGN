package com.example.engine

enum class GoldenPathSequence(val label: String, val subtitle: String) {
    ACTIVATION("Activation Sequence", "Genius & Core Stability (Life's Work · Evolution · Radiance · Purpose)"),
    VENUS("Venus Sequence", "Relationships & Heart Opening (Attraction · IQ · EQ · SQ · Core)"),
    PEARL("Pearl Sequence", "Prosperity & Service (Vocation · Culture · Brand · Pearl)"),
}

enum class GoldenPathSphereId(
    val id: String,
    val title: String,
    val sequence: GoldenPathSequence,
    val side: String,
    val body: PlanetBody,
    val roleSummary: String,
    val pathwayLabel: String,
) {
    LIFES_WORK(
        id = "lifes_work",
        title = "Life's Work",
        sequence = GoldenPathSequence.ACTIVATION,
        side = "Personality",
        body = PlanetBody.SUN,
        roleSummary = "Your natural genius and visible creative expression in the world (also Brand in the Pearl Sequence).",
        pathwayLabel = "Prime Gift",
    ),
    EVOLUTION(
        id = "evolution",
        title = "Evolution",
        sequence = GoldenPathSequence.ACTIVATION,
        side = "Personality",
        body = PlanetBody.EARTH,
        roleSummary = "Your deepest developmental challenge—the growth catalyst grounding Life's Work.",
        pathwayLabel = "Pathway of Challenge (Sun → Earth)",
    ),
    RADIANCE(
        id = "radiance",
        title = "Radiance",
        sequence = GoldenPathSequence.ACTIVATION,
        side = "Design",
        body = PlanetBody.SUN,
        roleSummary = "What keeps your body and nervous system luminous, healthy, and magnetically resonant.",
        pathwayLabel = "Pathway of Breakthrough (P-Earth → D-Sun)",
    ),
    PURPOSE(
        id = "purpose",
        title = "Purpose",
        sequence = GoldenPathSequence.ACTIVATION,
        side = "Design",
        body = PlanetBody.EARTH,
        roleSummary = "Hidden somatic fulfillment anchored in your DNA—revealed when the first three spheres harmonise.",
        pathwayLabel = "Pathway of Core Stability (D-Sun → D-Earth)",
    ),
    ATTRACTION(
        id = "attraction",
        title = "Attraction",
        sequence = GoldenPathSequence.VENUS,
        side = "Design",
        body = PlanetBody.MOON,
        roleSummary = "The resonant field drawing specific relationships, allies, and lessons into your orbit.",
        pathwayLabel = "Pathway of Dharma (Purpose → Attraction)",
    ),
    IQ(
        id = "iq",
        title = "IQ (Mental Sphere)",
        sequence = GoldenPathSequence.VENUS,
        side = "Personality",
        body = PlanetBody.VENUS,
        roleSummary = "Mental conditioning crystalized between ages 14–21; transforms defensive intellect into insight.",
        pathwayLabel = "Pathway of Karma (Attraction → IQ)",
    ),
    EQ(
        id = "eq",
        title = "EQ (Emotional Sphere)",
        sequence = GoldenPathSequence.VENUS,
        side = "Personality",
        body = PlanetBody.MARS,
        roleSummary = "Emotional defense patterns formed between ages 7–14; blooms into emotional maturity.",
        pathwayLabel = "Pathway of Intelligence (IQ → EQ)",
    ),
    SQ(
        id = "sq",
        title = "SQ (Spiritual Quotient)",
        sequence = GoldenPathSequence.VENUS,
        side = "Design",
        body = PlanetBody.VENUS,
        roleSummary = "Core emotional imprint from ages 0–7; softens into unconditional gentleness and heart rhythm.",
        pathwayLabel = "Pathway of Love (EQ → SQ)",
    ),
    CORE_VOCATION(
        id = "core_vocation",
        title = "Core / Vocation",
        sequence = GoldenPathSequence.VENUS,
        side = "Design",
        body = PlanetBody.MARS,
        roleSummary = "Deepest ancestral core wound (conception imprint) that transforms into your true Vocation.",
        pathwayLabel = "Pathway of Realisation (SQ → Core)",
    ),
    CULTURE(
        id = "culture",
        title = "Culture",
        sequence = GoldenPathSequence.PEARL,
        side = "Design",
        body = PlanetBody.JUPITER,
        roleSummary = "The collaborative social fractal and ethos where your work naturally thrives.",
        pathwayLabel = "Pathway of Initiative (Vocation → Culture)",
    ),
    PEARL(
        id = "pearl",
        title = "Pearl",
        sequence = GoldenPathSequence.PEARL,
        side = "Personality",
        body = PlanetBody.JUPITER,
        roleSummary = "Effortless abundance, synchronicity, and generous harvest arising when Vocation, Culture & Brand align.",
        pathwayLabel = "Pathway of Service (Brand → Pearl)",
    ),
}

data class GoldenPathSpherePlacement(
    val sphere: GoldenPathSphereId,
    val activation: PlanetaryActivation,
    val keySpec: GeneKeySpec,
    val lineRoleTitle: String,
    val lineFrequencyNote: String,
    val codonInfo: GeneticCodonInfo,
)

data class GoldenPathProfile(
    val zodiacFrame: ZodiacFrame,
    val spheres: List<GoldenPathSpherePlacement>,
    val pathwaySummary: String,
) {
    fun bySphere(id: GoldenPathSphereId): GoldenPathSpherePlacement =
        spheres.first { it.sphere == id }

    fun spheresForSequence(seq: GoldenPathSequence): List<GoldenPathSpherePlacement> = when (seq) {
        GoldenPathSequence.ACTIVATION -> listOf(
            bySphere(GoldenPathSphereId.LIFES_WORK),
            bySphere(GoldenPathSphereId.EVOLUTION),
            bySphere(GoldenPathSphereId.RADIANCE),
            bySphere(GoldenPathSphereId.PURPOSE),
        )
        GoldenPathSequence.VENUS -> listOf(
            bySphere(GoldenPathSphereId.ATTRACTION),
            bySphere(GoldenPathSphereId.IQ),
            bySphere(GoldenPathSphereId.EQ),
            bySphere(GoldenPathSphereId.SQ),
            bySphere(GoldenPathSphereId.CORE_VOCATION),
        )
        GoldenPathSequence.PEARL -> listOf(
            bySphere(GoldenPathSphereId.CORE_VOCATION),
            bySphere(GoldenPathSphereId.CULTURE),
            bySphere(GoldenPathSphereId.LIFES_WORK),
            bySphere(GoldenPathSphereId.PEARL),
        )
    }
}

/**
 * Gene Keys & The Golden Path engine inspired by schokee/Astrolo's Hologenetic profile architecture.
 * Computes all 11 Hologenetic Spheres across Activation, Venus, and Pearl Sequences from any
 * multi-frame ephemeris chart (Tropical / Draconic Mean / Draconic True / Fagan Sidereal).
 */
object GeneKeysEngine {

    private val ALL_KEYS: Map<Int, GeneKeySpec> by lazy {
        GeneKeysCatalogPart1.KEYS_1_TO_32 + GeneKeysCatalogPart2.KEYS_33_TO_64
    }

    fun keyForGate(gate: Int): GeneKeySpec =
        ALL_KEYS[gate] ?: ALL_KEYS.getValue(1)

    fun allKeys(): List<GeneKeySpec> = (1..64).map { keyForGate(it) }

    fun lineThemeForSphere(sphere: GoldenPathSphereId, line: Int): Pair<String, String> = when (sphere) {
        GoldenPathSphereId.LIFES_WORK -> when (line) {
            1 -> "Line 1 — Creator" to "Builds solid personal mastery and original depth before stepping outward."
            2 -> "Line 2 — Dancer" to "Natural unforced flow; flourishes when called into spontaneous creative expression."
            3 -> "Line 3 — Changemaker" to "Catalyses progress through direct trial, humour, and resilient experimentation."
            4 -> "Line 4 — Server" to "Turns warmth, network trust, and human connection into enduring influence."
            5 -> "Line 5 — Fixer" to "Organises practical solutions on a wide scale when summoned by clean alignment."
            else -> "Line 6 — Teacher" to "Embodies living perspective and holistic leadership across life's three stages."
        }
        GoldenPathSphereId.EVOLUTION -> when (line) {
            1 -> "Line 1 — Self-Empowerment" to "Transforms insecurity by cultivating grounded inner foundations."
            2 -> "Line 2 — Passion" to "Turns boredom or avoidance into vibrant magnetic enthusiasm."
            3 -> "Line 3 — Adaptation" to "Learns agility through embracing mistakes without hardening."
            4 -> "Line 4 — Friendship" to "Heals isolation by trusting loyal, heart-led community."
            5 -> "Line 5 — Practicality" to "Grounds lofty ideals into concrete, sustainable systems."
            else -> "Line 6 — Vision" to "Matures beyond personal worry into wide-horizon patience."
        }
        GoldenPathSphereId.RADIANCE, GoldenPathSphereId.PURPOSE -> when (line) {
            1 -> "Line 1 — Solitude & Bone" to "Physical vitality thrives on quiet private space and steady inner rhythm."
            2 -> "Line 2 — Marriage & Ease" to "Radiates wellness through intimate, unforced, harmonic partnerships."
            3 -> "Line 3 — Interaction & Movement" to "Vitality flourishes through playful variety, travel, and trial."
            4 -> "Line 4 — Friendship & Breath" to "Thrives inside resonant circles where warmth circulates freely."
            5 -> "Line 5 — Impact & Alignment" to "Radiates clarity through purposeful public alignment and clean boundaries."
            else -> "Line 6 — Stillness & Horizon" to "Embodies calm trust and perspective beyond temporary fluctuations."
        }
        GoldenPathSphereId.ATTRACTION -> when (line) {
            1 -> "Line 1 — Fertility / Instinct" to "Draws deep instinctive chemistry seeking safety and honesty."
            2 -> "Line 2 — Lure / Natural" to "Attracts admirers effortlessly whenever completely unpretentious."
            3 -> "Line 3 — Pleasure / Play" to "Bonds through adventure, laughter, and shared life trials."
            4 -> "Line 4 — Friendship / Trust" to "Attracted to deep platonic warmth as the root of all intimacy."
            5 -> "Line 5 — Projection / Mystery" to "Draws intense projections; blossoms through transparent boundaries."
            else -> "Line 6 — Vision / Soulmate" to "Seeks spacious kindred spirits honouring truth and stillness."
        }
        GoldenPathSphereId.IQ, GoldenPathSphereId.EQ, GoldenPathSphereId.SQ -> when (line) {
            1 -> "Line 1 — Self-Inquiry" to "Transforms guardedness by investigating roots with gentle patience."
            2 -> "Line 2 — Ease & Expression" to "Dissolves tension through playful expression and lighter touch."
            3 -> "Line 3 — Openness & Humour" to "Turns relational awkwardness or trial into forgiving laughter."
            4 -> "Line 4 — Kindness & Dialogue" to "Softens mental or emotional defences through candid warmth."
            5 -> "Line 5 — Forgiveness & Clarity" to "Releases projections by taking calm responsibility for inner state."
            else -> "Line 6 — Tenderness & Wisdom" to "Holds human frailty with compassionate perspective."
        }
        GoldenPathSphereId.CORE_VOCATION -> when (line) {
            1 -> "Line 1 — Producer" to "Wound of inadequacy dissolves into original deep creation and security."
            2 -> "Line 2 — Promoter / Marketer" to "Wound heals into natural enthusiasm amplifying what truly sparkles."
            3 -> "Line 3 — Innovator" to "Core instability transforms into adaptive alchemy and entrepreneurial flair."
            4 -> "Line 4 — Connector" to "Rejection wound opens into network alchemy uniting allies."
            5 -> "Line 5 — Leader" to "Projection tension transforms into universal service and stewardship."
            else -> "Line 6 — Philanthropist" to "Separateness matures into visionary service uplifting the whole."
        }
        GoldenPathSphereId.CULTURE -> when (line) {
            1 -> "Line 1 — Individual / Self" to "Thrives in intimate, focused environments protecting deep autonomy."
            2 -> "Line 2 — Partnership" to "Flourishes in tight one-to-one creative duos with natural rapport."
            3 -> "Line 3 — Small Team" to "Comes alive in nimble, experimental units without rigid bureaucracy."
            4 -> "Line 4 — Network" to "Feeds on vibrant community hubs, hubs of shared friendship and craft."
            5 -> "Line 5 — Organisation / Global" to "Built for scalable ecosystems touching wide public audiences."
            else -> "Line 6 — Synarchy / Collective" to "Resonates with fluid, self-organising networks serving humanity."
        }
        GoldenPathSphereId.PEARL -> when (line) {
            1 -> "Line 1 — Selfish to Sovereign" to "Prosperity blossoms when honouring intrinsic craft first."
            2 -> "Line 2 — Ease & Synchronicity" to "Abundance arrives along paths of playful simplicity and grace."
            3 -> "Line 3 — Exploration & Celebration" to "Wealth circulates through joyful sharing and fearless experimentation."
            4 -> "Line 4 — Charity & Generosity" to "True harvest multiplies through loving support of allies and community."
            5 -> "Line 5 — Power & Service" to "Effortless abundance comes through solving universal human needs cleanly."
            else -> "Line 6 — Witness & Simplicity" to "Fulfillment feels effortless, quiet, and deeply interconnected."
        }
    }

    fun buildGoldenPath(chart: CalculatedChart): GoldenPathProfile {
        val placements = GoldenPathSphereId.entries.map { sphere ->
            val list = if (sphere.side == "Personality") chart.personalityActivations else chart.designActivations
            val act = list.firstOrNull { it.body == sphere.body } ?: list.first()
            val keySpec = keyForGate(act.gate)
            val (lineTitle, lineNote) = lineThemeForSphere(sphere, act.line)
            GoldenPathSpherePlacement(
                sphere = sphere,
                activation = act,
                keySpec = keySpec,
                lineRoleTitle = lineTitle,
                lineFrequencyNote = lineNote,
                codonInfo = GeneticCodonCatalog.forGate(act.gate),
            )
        }
        val lw = placements.first { it.sphere == GoldenPathSphereId.LIFES_WORK }
        val ev = placements.first { it.sphere == GoldenPathSphereId.EVOLUTION }
        val pearl = placements.first { it.sphere == GoldenPathSphereId.PEARL }
        val summary = "Golden Path Prime Axis (${chart.zodiacFrame.shortLabel}): " +
            "Life's Work ${lw.keySpec.key}.${lw.activation.line} (${lw.keySpec.shadow} → ${lw.keySpec.gift}) " +
            "grounded by Evolution ${ev.keySpec.key}.${ev.activation.line} (${ev.keySpec.gift}), " +
            "flowering into Pearl ${pearl.keySpec.key}.${pearl.activation.line} (${pearl.keySpec.siddhi})."

        return GoldenPathProfile(
            zodiacFrame = chart.zodiacFrame,
            spheres = placements,
            pathwaySummary = summary,
        )
    }
}
