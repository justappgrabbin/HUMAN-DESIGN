package com.example.engine

import android.content.Context
import java.time.Instant

enum class DreamRaveDomain(
    val displayName: String,
    val gates: List<Int>,
    val description: String,
) {
    LIGHT_FIELD(
        displayName = "Light Field (Transpersonal / Cosmic)",
        gates = listOf(1, 8, 20, 57, 62),
        description = "High-frequency creative witness, acoustic intuition, and dream recall articulation (Portal Gate 62).",
    ),
    EARTH_PLANE(
        displayName = "Earth Plane (Body / Embodied Rhythm)",
        gates = listOf(5, 12, 15, 27, 50),
        description = "Biological circadian maintenance, nurturing repair, values, and articulation pause (Portal Gate 12).",
    ),
    DEMON_REALM(
        displayName = "Demon Realm (Survival / Evolutionary Tension)",
        gates = listOf(19, 28, 38, 42, 53),
        description = "Limbic dread, existential risk, stamina, and pressure cycles processing unspoken waking tension (Portal Gate 19).",
    ),
}

enum class DreamRaveSleepingType(val label: String, val note: String) {
    REFLECTOR("Sleeping Reflector (Open 5-Center Matrix)", "No DreamRave channel is fixed; nocturnal field acts as pure mirror of household/planetary transits."),
    GENERATOR("Sleeping Generator", "DreamRave Sacral is defined (via 5-15, 27-50, or 42-53) generating steady nocturnal vitality."),
    MANIFESTING_GENERATOR("Sleeping Manifesting Generator", "DreamRave Sacral connects to Throat (plus 20-57 / 1-8 bridge) driving vivid kinetic dreaming."),
    MANIFESTOR("Sleeping Manifestor", "Sleeping Spleen or motor-to-Throat pathway drives autonomous nocturnal initiation."),
    PROJECTOR("Sleeping Projector", "Defined non-sacral channels (e.g., 1-8 or 28-38) filter sleep without fixed Sacral generation."),
}

data class DreamRaveChartReport(
    val activeCenters: List<CenterId>,
    val inactiveWakingCenters: List<CenterId>,
    val activeGates: List<Int>,
    val activeChannels: List<DefinedChannel>,
    val sleepingType: DreamRaveSleepingType,
    val domainBreakdown: Map<DreamRaveDomain, List<Int>>,
    val activePortals: List<Int>,
    val weakPointsOrConditioning: List<String>,
    val wakingVsSleepingComparison: String,
    val transitMergedGates: List<Int> = emptyList(),
    val transitDefinedChannels: List<DefinedChannel> = emptyList(),
    val transitBridgedNotice: String = "",
)

/**
 * Authentic 5-Center, 15-Gate DreamRave Matrix (Ra Uru Hu).
 * Sleep shuts down Head, Ajna, Heart/Ego, and Solar Plexus, leaving only
 * Root, Sacral, Spleen, G, and Throat with 15 gates across 3 domains and 6 channels.
 */
object DreamRaveEngine {

    val DREAM_CENTERS: Set<CenterId> = setOf(
        CenterId.ROOT,
        CenterId.SACRAL,
        CenterId.SPLEEN,
        CenterId.G,
        CenterId.THROAT,
    )

    val OFFLINE_CENTERS: Set<CenterId> = setOf(
        CenterId.HEAD,
        CenterId.AJNA,
        CenterId.HEART,
        CenterId.SOLAR_PLEXUS,
    )

    // 15 exact DreamRave gates across 3 realms (1, 8, 20, 57, 62 | 5, 12, 15, 27, 50 | 19, 28, 38, 42, 53)
    val DREAM_GATES: Set<Int> = setOf(
        1, 8, 20, 57, 62,
        5, 12, 15, 27, 50,
        19, 28, 38, 42, 53,
    )

    // The 6 DreamRave channels linking exclusively within the 5-center sleeping graph
    val DREAM_CHANNEL_IDS: Set<String> = setOf("1-8", "20-57", "5-15", "27-50", "28-38", "42-53")

    // The 3 Portal Gates connecting DreamRave domains back to emotional/mental waking memory (62 Light, 12 Earth, 19 Demon)
    val PORTAL_GATES: Map<Int, String> = mapOf(
        62 to "Portal of Mind & Detail (Light Field) — translates dream images into structured waking names.",
        12 to "Portal of Restraint & Caution (Earth Plane) — governs emotional voice crossover when asleep.",
        19 to "Portal of Approach & Need (Demon Realm) — sensitivity threshold for sleeping proximity and aura overlap.",
    )

    fun analyzeChart(
        chart: CalculatedChart,
        transitInstant: Instant? = null,
        context: Context? = null,
    ): DreamRaveChartReport {
        val constants = HdAssetLoader.constants(context)
        val natalDreamGates = chart.allActivatedGateNumbers.intersect(DREAM_GATES).toSortedSet()

        fun resolveDreamGraph(gateSet: Set<Int>): Pair<List<DefinedChannel>, List<CenterId>> {
            val chMetas = constants.channels.filter {
                DREAM_CHANNEL_IDS.contains(it.id) && gateSet.contains(it.gateA) && gateSet.contains(it.gateB)
            }
            val channels = chMetas.map { meta ->
                DefinedChannel(
                    id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                    centers = meta.centerA to meta.centerB, name = meta.name,
                    circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                    userLine = meta.userLine, personalityGates = emptyList(), designGates = emptyList(),
                )
            }
            val centers = channels.flatMap { listOf(it.centers.first, it.centers.second) }.distinct()
                .sortedBy { it.ordinal }
            return channels to centers
        }

        val (activeChannels, activeCenters) = resolveDreamGraph(natalDreamGates)

        val hasSacral = activeCenters.contains(CenterId.SACRAL)
        val hasThroat = activeCenters.contains(CenterId.THROAT)
        val has2057 = activeChannels.any { it.id == "20-57" }
        val sleepingType = when {
            activeChannels.isEmpty() -> DreamRaveSleepingType.REFLECTOR
            hasSacral && hasThroat && has2057 -> DreamRaveSleepingType.MANIFESTING_GENERATOR
            hasSacral -> DreamRaveSleepingType.GENERATOR
            has2057 -> DreamRaveSleepingType.MANIFESTOR
            else -> DreamRaveSleepingType.PROJECTOR
        }

        val domainMap = DreamRaveDomain.entries.associateWith { domain ->
            domain.gates.filter { natalDreamGates.contains(it) }
        }
        val activePortals = PORTAL_GATES.keys.filter { natalDreamGates.contains(it) }

        val weakPoints = buildList {
            if (natalDreamGates.isEmpty()) {
                add("Zero innate DreamRave gates: your sleeping matrix relies purely on room partners and planetary transits.")
            }
            if (activeChannels.isEmpty() && natalDreamGates.isNotEmpty()) {
                add("Sleeping Reflector matrix (${natalDreamGates.size} unbridged Dream gates): partner or partner's aura in the same bed easily bridges sleeping channels.")
            }
            domainMap.forEach { (dom, gList) ->
                if (dom == DreamRaveDomain.DEMON_REALM && gList.size >= 2) {
                    add("Strong Demon Realm cluster (Gates ${gList.joinToString()}): vivid struggle, existential pressure, or somatic tension during horizontal sleep.")
                }
            }
            activePortals.forEach { p ->
                add("Active Portal Gate $p: ${PORTAL_GATES[p]}")
            }
            if (chart.definedCenters.any { it in OFFLINE_CENTERS }) {
                val dropped = chart.definedCenters.filter { it in OFFLINE_CENTERS }.joinToString { it.displayName }
                add("Offline Waking Definition ($dropped): these waking centers disconnect horizontally — emotional or mental clarity pauses until upright wakefulness.")
            }
        }

        val comp = buildString {
            append("Waking Type: ${chart.type.name} (${chart.definedChannels.size} channels across ${chart.definedCenters.size}/9 centers) ")
            append("→ DreamRave Sleeping Type: ${sleepingType.label} (${activeChannels.size}/6 dream channels across ${activeCenters.size}/5 centers). ")
            append(
                if (activeChannels.isEmpty()) "Sleep drops fixed motor grooves and opens your 5-center vessel to circadian planetary conditioning."
                else "Retained sleeping pathways (${activeChannels.joinToString { it.id }}) shape nightly processing even when waking Head/Ajna/Heart/SolarPlexus go offline."
            )
        }

        var tMergedGates = emptyList<Int>()
        var tChannels = emptyList<DefinedChannel>()
        var tNotice = ""
        if (transitInstant != null) {
            val transit = CyclesCalculator.calculateTransitOverlay(chart, transitInstant, context, chart.zodiacFrame)
            val tDream = transit.transitGates.filter { DREAM_GATES.contains(it) }
            val combined = (natalDreamGates + tDream).toSortedSet()
            tMergedGates = combined.toList()
            val (tc, _) = resolveDreamGraph(combined)
            tChannels = tc
            val newCh = tc.filter { cand -> activeChannels.none { it.id == cand.id } }
            tNotice = if (newCh.isEmpty()) {
                "DreamRave transits (${tDream.size} sky dream gates) reinforce existing matrix without bridging new sleeping channels."
            } else {
                "Nocturnal Transit Bridge: Sky completes DreamRave channel(s) ${newCh.joinToString { "${it.id} (${it.name})" }}."
            }
        }

        return DreamRaveChartReport(
            activeCenters = activeCenters,
            inactiveWakingCenters = OFFLINE_CENTERS.filter { chart.definedCenters.contains(it) },
            activeGates = natalDreamGates.toList(),
            activeChannels = activeChannels,
            sleepingType = sleepingType,
            domainBreakdown = domainMap,
            activePortals = activePortals,
            weakPointsOrConditioning = weakPoints,
            wakingVsSleepingComparison = comp,
            transitMergedGates = tMergedGates,
            transitDefinedChannels = tChannels,
            transitBridgedNotice = tNotice,
        )
    }
}
