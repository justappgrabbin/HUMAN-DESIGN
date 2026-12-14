package com.example.engine

import android.content.Context

enum class LineFixingState(val symbol: String, val label: String) {
    EXALTED("▲", "Exalted"),
    DETRIMENT("▼", "Detriment"),
    JUXTAPOSED("✴", "Juxtaposed (Both Present)"),
    UNFIXED("—", "Neutral / Unfixed"),
}

data class ResolvedLineMechanic(
    val gate: Int,
    val line: Int,
    val title: String,
    val exaltedPlanet: PlanetBody,
    val exaltedNote: String,
    val detrimentPlanet: PlanetBody,
    val detrimentNote: String,
    val fixingState: LineFixingState,
    val fixingReason: String,
)

data class CompleteGateInspectionReport(
    val gate: Int,
    val name: String,
    val hexagram: String,
    val keyword: String,
    val center: CenterId,
    val quarter: String,
    val isActivatedInChart: Boolean,
    val isHangingGate: Boolean,
    val isDefinedChannelGate: Boolean,
    val harmonicPartnerGates: List<Int>,
    val codonInfo: GeneticCodonInfo,
    val booleanInfo: BooleanHexagramInfo,
    val lines: List<ResolvedLineMechanic>,
    val activeChartLines: List<Pair<String, PlanetaryActivation>>,
    val epistemicRecord: SourceRecord,
)

/**
 * 384-Line Mechanics, Planetary Exaltation/Detriment Fixing & Chart-Wide Line Inspector.
 */
object LineMechanicsEngine {

    private val ALL_LINES: Map<Int, List<RawLineEntry>> by lazy {
        LineCatalogPart1.GATES_1_TO_32 + LineCatalogPart2.GATES_33_TO_64
    }

    fun rawLine(gate: Int, line: Int): RawLineEntry {
        val list = ALL_LINES[gate].orEmpty()
        return list.firstOrNull { it.line == line }
            ?: RawLineEntry(line, "Line $line", PlanetBody.SUN, "", PlanetBody.EARTH, "")
    }

    fun allLinesForGate(gate: Int): List<RawLineEntry> = ALL_LINES[gate].orEmpty()

    /**
     * Resolves whether a line in a chart is Exalted (▲), Detriment (▼), Juxtaposed (✴), or Unfixed (—)
     * according to traditional Human Design fixing rules:
     * 1. Native activation by the line's own exalted or detriment planet, OR
     * 2. Another planet in the chart carrying an activation of the exalted/detriment planet's gate, OR
     * 3. Harmonic opposite gate across a channel carrying the exalted/detriment planet at the same/harmonic line.
     */
    fun resolveFixing(
        chart: CalculatedChart?,
        gate: Int,
        line: Int,
        activatingBody: PlanetBody? = null,
        context: Context? = null,
    ): ResolvedLineMechanic {
        val raw = rawLine(gate, line)
        if (chart == null) {
            return ResolvedLineMechanic(
                gate = gate,
                line = line,
                title = raw.title,
                exaltedPlanet = raw.exaltedPlanet,
                exaltedNote = raw.exaltedNote,
                detrimentPlanet = raw.detrimentPlanet,
                detrimentNote = raw.detrimentNote,
                fixingState = LineFixingState.UNFIXED,
                fixingReason = "Load a chart to inspect chart-specific planetary fixing.",
            )
        }

        val allActs = chart.personalityActivations + chart.designActivations
        val sameGateLineActs = allActs.filter { it.gate == gate && it.line == line }
        val sameGateBodies = sameGateLineActs.map { it.body }.toSet()

        // Harmonic partner gates sharing a channel with `gate`
        val constants = HdAssetLoader.constants(context)
        val partnerGates = constants.channels
            .filter { it.gateA == gate || it.gateB == gate }
            .map { if (it.gateA == gate) it.gateB else it.gateA }
            .toSet()

        val harmonicActs = allActs.filter { it.gate in partnerGates }
        val harmonicBodies = harmonicActs.map { it.body }.toSet()

        val directExalt = activatingBody == raw.exaltedPlanet || raw.exaltedPlanet in sameGateBodies
        val directDet = activatingBody == raw.detrimentPlanet || raw.detrimentPlanet in sameGateBodies
        val harmonicExalt = raw.exaltedPlanet in harmonicBodies
        val harmonicDet = raw.detrimentPlanet in harmonicBodies

        val hasExalt = directExalt || harmonicExalt
        val hasDet = directDet || harmonicDet

        val state = when {
            hasExalt && hasDet -> LineFixingState.JUXTAPOSED
            hasExalt -> LineFixingState.EXALTED
            hasDet -> LineFixingState.DETRIMENT
            else -> LineFixingState.UNFIXED
        }

        val reason = when (state) {
            LineFixingState.JUXTAPOSED -> buildString {
                append("Both ${raw.exaltedPlanet.displayName} (Exaltation) and ${raw.detrimentPlanet.displayName} (Detriment) ")
                append("fix Line $gate.$line across your gate or harmonic channel — creating juxtaposed oscillation.")
            }
            LineFixingState.EXALTED -> if (directExalt) {
                "Directly exalted by ${raw.exaltedPlanet.displayName} in Gate $gate.$line."
            } else {
                "Fixed in Exaltation via harmonic ${raw.exaltedPlanet.displayName} in connected gate (${partnerGates.joinToString()})."
            }
            LineFixingState.DETRIMENT -> if (directDet) {
                "Directly in Detriment by ${raw.detrimentPlanet.displayName} in Gate $gate.$line."
            } else {
                "Fixed in Detriment via harmonic ${raw.detrimentPlanet.displayName} in connected gate (${partnerGates.joinToString()})."
            }
            LineFixingState.UNFIXED -> "Neither ${raw.exaltedPlanet.displayName} nor ${raw.detrimentPlanet.displayName} fixes this line directly or harmonically — open to transit & aura expression."
        }

        return ResolvedLineMechanic(
            gate = gate,
            line = line,
            title = raw.title,
            exaltedPlanet = raw.exaltedPlanet,
            exaltedNote = raw.exaltedNote,
            detrimentPlanet = raw.detrimentPlanet,
            detrimentNote = raw.detrimentNote,
            fixingState = state,
            fixingReason = reason,
        )
    }

    fun inspectGate(
        gate: Int,
        chart: CalculatedChart? = null,
        context: Context? = null,
    ): CompleteGateInspectionReport {
        val constants = HdAssetLoader.constants(context)
        val meta = constants.gatesMeta[gate] ?: GateMetaData(gate, CenterId.G, "Q1", "Gate $gate", "Hexagram $gate", "")
        val partners = constants.channels
            .filter { it.gateA == gate || it.gateB == gate }
            .map { if (it.gateA == gate) it.gateB else it.gateA }
            .distinct()

        val activeActs = buildList {
            chart?.personalityActivations?.filter { it.gate == gate }?.forEach { add("Personality" to it) }
            chart?.designActivations?.filter { it.gate == gate }?.forEach { add("Design" to it) }
        }
        val activeSet = chart?.allActivatedGateNumbers ?: emptySet()
        val isDefinedChannel = chart?.definedChannels?.any { it.gates.first == gate || it.gates.second == gate } == true
        val isActive = activeSet.contains(gate)

        val resolvedLines = (1..6).map { l ->
            val directBody = activeActs.firstOrNull { it.second.line == l }?.second?.body
            resolveFixing(chart, gate, l, directBody, context)
        }

        return CompleteGateInspectionReport(
            gate = gate,
            name = meta.name,
            hexagram = meta.hexagram,
            keyword = meta.keyword,
            center = meta.center,
            quarter = constants.quarterMeta[meta.quarter]?.name ?: meta.quarter,
            isActivatedInChart = isActive,
            isHangingGate = isActive && !isDefinedChannel,
            isDefinedChannelGate = isDefinedChannel,
            harmonicPartnerGates = partners,
            codonInfo = GeneticCodonCatalog.forGate(gate),
            booleanInfo = AstrologyTranslationEngine.booleanInfoForGate(gate),
            lines = resolvedLines,
            activeChartLines = activeActs,
            epistemicRecord = SourceCitationEngine.REGISTRY.first { it.id == "hd.lines.384" },
        )
    }
}
