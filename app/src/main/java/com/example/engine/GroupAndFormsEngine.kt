package com.example.engine

import android.content.Context

enum class PentaChannelStatus(val label: String) {
    COMPLETE("Active Skill (Both Gates)"),
    HALF_SHADOW("Shadow / Half-Skill (1 Gate Present)"),
    GAP("Penta Gap (Neither Gate Present)"),
}

data class PentaFunctionSlot(
    val channelId: String,
    val familyRole: String,
    val businessRole: String,
    val status: PentaChannelStatus,
    val upperGate: Int,
    val upperContributors: List<String>,
    val lowerGate: Int,
    val lowerContributors: List<String>,
    val coachingNote: String,
)

data class PentaAnalysisReport(
    val modeLabel: String, // "Family Penta" or "Business / BG5 Penta"
    val participantCount: Int,
    val participantNames: List<String>,
    val isTruePentaSize: Boolean, // 3..5 auras
    val functionalStrengthPercent: Int,
    val slots: List<PentaFunctionSlot>,
    val activeSkillsCount: Int,
    val gapsCount: Int,
    val conditioningNotes: List<String>,
    val compositeContrastNote: String,
)

data class WaAnalysisReport(
    val participantCount: Int,
    val groupScaleNote: String,
    val pentaSummary: PentaAnalysisReport,
    val alphaDirectionScorePct: Int,
    val collectiveDynamics: List<String>,
)

enum class DesignOfFormSpecies(
    val label: String,
    val centerStructure: String,
    val mechanicsSummary: String,
    val relevantGates: Set<Int>,
) {
    CELL(
        label = "Single Cell / Inanimate",
        centerStructure = "1 Active Gate Matrix (Gate 15 / Gate 3 / Gate 5)",
        mechanicsSummary = "Fixed magnetic monopole vector anchoring cellular metabolism (5–15 rhythm & 3–60 pulse) without individuality or reflective awareness.",
        relevantGates = setOf(3, 5, 15, 60),
    ),
    PLANT(
        label = "Plant Form",
        centerStructure = "2–3 Centers (Inverted Neutrino Stream: Earth ↑ · Sacral/G/Spleen)",
        mechanicsSummary = "Plant form flips Earth polarity upside-down to root into soil and reach phototropic sun, anchored in Gates 5, 10, 15, 27, 34, 57 without mental self-consciousness.",
        relevantGates = setOf(5, 10, 15, 27, 34, 50, 57),
    ),
    INSECT(
        label = "Insect Form",
        centerStructure = "5-Center Hive Geometry (Spleen · Sacral · G · Root · Throat)",
        mechanicsSummary = "Vertical instinctual hive integration via 5–15, 27–50, 10–20 (excluding human individualized 20–57) tuned strictly to swarm continuation.",
        relevantGates = setOf(5, 10, 15, 20, 27, 34, 42, 50, 53),
    ),
    BIRD_REPTILE_FISH(
        label = "Bird / Reptile / Fish",
        centerStructure = "5-Center Migratory & Territory Geometry",
        mechanicsSummary = "Magnetic migration, territory survival (38–28 / 57), and reproductive rhythm (5–15 / 59) operating cleanly without Ajna conceptuality or Solar Plexus drama.",
        relevantGates = setOf(5, 15, 27, 28, 38, 42, 50, 53, 57, 59),
    ),
    MAMMAL(
        label = "Mammal Form (15-Gate Matrix)",
        centerStructure = "5 Centers (Root · Sacral · Spleen · G · Throat) — Horizontal Spine",
        mechanicsSummary = "Authentic 15-gate Mammalian matrix (1, 5, 8, 12, 15, 19, 20, 27, 28, 38, 42, 50, 53, 57, 62): bridges mammalian pack bonding and emotional sensitivity toward humans via portal Gate 19/12/62.",
        relevantGates = DreamRaveEngine.DREAM_GATES,
    ),
    HUMAN(
        label = "9-Centered Human (Homo Sapiens in Transitus)",
        centerStructure = "All 9 Centers · 36 Channels · 64 Gates",
        mechanicsSummary = "Full neocortex self-reflected consciousness capable of Strategy & Authority and outer authority cognition.",
        relevantGates = (1..64).toSet(),
    ),
}

data class DesignOfFormReport(
    val species: DesignOfFormSpecies,
    val matchedActivations: List<PlanetaryActivation>,
    val activeGatesInForm: List<Int>,
    val definedChannelsInForm: List<DefinedChannel>,
    val diagnosticNote: String,
)

/**
 * Trans-Auric Penta (Family / BG5), Wa (9–16+ Auras), and Design of Forms Calculators.
 */
object GroupAndFormsEngine {

    private data class PentaChannelSpec(
        val channelId: String,
        val upperG: Int,
        val lowerG: Int,
        val familyRole: String,
        val businessRole: String,
        val gapNote: String,
    )

    // The exact 6 vertical Penta channels linking Sacral <-> G <-> Throat (12 gates)
    private val PENTA_CHANNELS = listOf(
        PentaChannelSpec("15-5", 15, 5, "Domestic Schedule & Ritual Rhythm", "Reliability & Workflow Punctuality", "Without 15-5, the group struggles with inconsistent timing, erratic energy routines, and unpredictable habits."),
        PentaChannelSpec("2-14", 2, 14, "Household Direction & Prosperity Fuel", "Vision Alignment & Capital Allocation", "Without 2-14, the group lacks unified material compass or sustained resource stewardship."),
        PentaChannelSpec("29-46", 29, 46, "Somatic Devotion & Resilience", "Capacity, Discovery & Project Commitment", "Without 29-46, promises outpace stamina and ventures stall before concrete milestones land."),
        PentaChannelSpec("13-33", 13, 33, "Family Memory, Secrets & Lore", "Organizational Accounting & Risk Memory", "Without 13-33, past lessons aren't recorded cleanly, causing recurring mistakes or forgotten agreements."),
        PentaChannelSpec("7-31", 7, 31, "Parental / Household Authority", "Executive Leadership & Strategic Focus", "Without 7-31, direction splinters into informal factions lacking acknowledged coordination."),
        PentaChannelSpec("1-8", 1, 8, "Creative Identity & Public Face", "Marketing, Promotion & Public Showcase", "Without 1-8, worthwhile internal work stays invisible or fails to inspire outside confidence."),
    )

    fun analyzePenta(
        participants: List<CalculatedChart>,
        isBusinessBg5: Boolean = true,
    ): PentaAnalysisReport {
        val gateHolders = mutableMapOf<Int, MutableList<String>>()
        participants.forEach { chart ->
            val pName = chart.input.name.ifBlank { "Member" }
            chart.allActivatedGateNumbers.forEach { g ->
                gateHolders.getOrPut(g) { mutableListOf() }.add(pName)
            }
        }

        val slots = PENTA_CHANNELS.map { spec ->
            val up = gateHolders[spec.upperG].orEmpty().distinct()
            val lo = gateHolders[spec.lowerG].orEmpty().distinct()
            val status = when {
                up.isNotEmpty() && lo.isNotEmpty() -> PentaChannelStatus.COMPLETE
                up.isNotEmpty() || lo.isNotEmpty() -> PentaChannelStatus.HALF_SHADOW
                else -> PentaChannelStatus.GAP
            }
            val coach = when (status) {
                PentaChannelStatus.COMPLETE ->
                    "Full functional strength anchored by ${up.joinToString()} (Gate ${spec.upperG}) ↔ ${lo.joinToString()} (Gate ${spec.lowerG})."
                PentaChannelStatus.HALF_SHADOW ->
                    "Half-skill shadow: attracts fixation on completing Gate ${if (up.isEmpty()) spec.upperG else spec.lowerG} via outside hires/allies."
                PentaChannelStatus.GAP -> spec.gapNote
            }
            PentaFunctionSlot(
                channelId = spec.channelId,
                familyRole = spec.familyRole,
                businessRole = spec.businessRole,
                status = status,
                upperGate = spec.upperG,
                upperContributors = up,
                lowerGate = spec.lowerG,
                lowerContributors = lo,
                coachingNote = coach,
            )
        }

        val activeCount = slots.count { it.status == PentaChannelStatus.COMPLETE }
        val gapsCount = slots.count { it.status == PentaChannelStatus.GAP }
        val pct = ((activeCount * 100.0) / 6.0).toInt()
        val conditioningNotes = buildList {
            if (participants.size !in 3..5) {
                add("Standard trans-auric Penta crystallizes strictly with 3–5 physical auras (${participants.size} selected). Smaller pairs form a Partnership Composite; 9+ enter Wa geometry.")
            }
            val sharedUpperThroat = slots.filter { it.channelId in listOf("13-33", "7-31", "1-8") && it.status == PentaChannelStatus.COMPLETE }
            if (sharedUpperThroat.isEmpty()) {
                add("Missing Upper-Penta Demonstration (G→Throat): group can work hard internally yet struggles to project clear leadership or market narrative.")
            }
            val sharedLowerSacral = slots.filter { it.channelId in listOf("15-5", "2-14", "29-46") && it.status == PentaChannelStatus.COMPLETE }
            if (sharedLowerSacral.isEmpty()) {
                add("Missing Lower-Penta Foundation (Sacral→G): group generates ideas but struggles with daily rhythm, capital stamina, or operational grounding.")
            }
        }

        return PentaAnalysisReport(
            modeLabel = if (isBusinessBg5) "Business / BG5 Penta" else "Family Penta",
            participantCount = participants.size,
            participantNames = participants.map { it.input.name },
            isTruePentaSize = participants.size in 3..5,
            functionalStrengthPercent = pct,
            slots = slots,
            activeSkillsCount = activeCount,
            gapsCount = gapsCount,
            conditioningNotes = conditioningNotes,
            compositeContrastNote = "Unlike a 2-person Composite (which merges all 36 channels across 9 centers for intimacy/dialogue), Penta ignores the Head, Ajna, Spleen, Solar Plexus, and Root — functioning as a trans-auric super-organism focused purely on the 12 core survival & production gates.",
        )
    }

    fun analyzeWa(
        participants: List<CalculatedChart>,
        isBusiness: Boolean = true,
    ): WaAnalysisReport {
        val penta = analyzePenta(participants, isBusiness)
        val alphaGates = listOf(7, 31, 45, 2, 14)
        val allGates = participants.flatMap { it.allActivatedGateNumbers }.toSet()
        val alphaPresent = alphaGates.count { allGates.contains(it) }
        val alphaPct = ((alphaPresent / alphaGates.size.toDouble()) * 100.0).toInt()
        val dynamics = buildList {
            add("Participant Count: ${participants.size} (${if (participants.size >= 9) "Full Wa Threshold (9–16 auras)" else "Pre-Wa Cluster — add ${9 - participants.size} more chart(s) to model full Wa locking"}).")
            add("In Wa dynamics, individual Type & Profile surrender to macro-aura organizational roles (Alpha direction, Tribal distribution 45/21, and Stabilizer Pentas).")
            if (allGates.contains(45)) add("Gate 45 (Gatherer / Monarch) present — Wa naturally centralizes executive governance around this node.")
        }
        return WaAnalysisReport(
            participantCount = participants.size,
            groupScaleNote = if (participants.size >= 9) "Active Wa Field (9+ Auras)" else "Sub-Wa Assembly (${participants.size}/9)",
            pentaSummary = penta,
            alphaDirectionScorePct = alphaPct,
            collectiveDynamics = dynamics,
        )
    }

    fun analyzeForm(
        chart: CalculatedChart,
        species: DesignOfFormSpecies,
        context: Context? = null,
    ): DesignOfFormReport {
        val constants = HdAssetLoader.constants(context)
        val allActs = (chart.personalityActivations + chart.designActivations)
            .filter { species.relevantGates.contains(it.gate) }
        val activeGates = allActs.map { it.gate }.toSortedSet().toList()
        val activeSet = activeGates.toSet()
        val channels = constants.channels.filter {
            activeSet.contains(it.gateA) && activeSet.contains(it.gateB)
        }.map { meta ->
            DefinedChannel(
                id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                centers = meta.centerA to meta.centerB, name = meta.name,
                circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                userLine = meta.userLine, personalityGates = emptyList(), designGates = emptyList(),
            )
        }
        val note = when (species) {
            DesignOfFormSpecies.HUMAN -> "9-centered Human imprint with ${chart.definedChannels.size} channels."
            else -> "For ${species.label}, the identical astronomical timestamp imprints ${activeGates.size} form-valid gate(s) (${activeGates.joinToString().ifEmpty { "None" }}). Human Ajna/Head/Ego/Solar-Plexus psychology does NOT exist in this vehicle."
        }
        return DesignOfFormReport(
            species = species,
            matchedActivations = allActs,
            activeGatesInForm = activeGates,
            definedChannelsInForm = channels,
            diagnosticNote = note,
        )
    }
}
