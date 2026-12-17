package com.example.engine

import kotlin.math.roundToInt

/**
 * Metacognitive & meta-recursive reflection engine inspired by phillipclapham/neuroweaver:
 * - Explores the 4 liminal boundaries: Truth, Perception, Consciousness, Reality
 * - Synthesizes a 2-Layer Protocol (Layer 1: Meta-Recursive Pre-Prompt Frame +
 *   Layer 2: Chart-Anchored Platforming Directive) grounded in the user's live BodyGraph mechanics
 * - Runs a deterministic 4-Depth Recursive Loop over any inquiry or paradox.
 */
enum class NeuroWeaverLens(
    val label: String,
    val subtitle: String,
    val coreAxiom: String,
) {
    TRUTH_BOUNDARY(
        label = "Truth & Epistemic Rigor",
        subtitle = "Distinguish direct empirical signal from inherited mental certainty",
        coreAxiom = "Separates raw observation from unexamined conditioning narratives.",
    ),
    PERCEPTION_FRAME(
        label = "Perception & Conditioning Filter",
        subtitle = "Inspect which open centers amplify external noise as personal belief",
        coreAxiom = "Treats every frame as a lens with selectable focal length, never the territory.",
    ),
    CONSCIOUSNESS_WITNESS(
        label = "Consciousness & Observer Loop",
        subtitle = "Observe the observer reacting to emotional, splenic, or mental waves",
        coreAxiom = "Places somatic Authority ahead of recursive rationalization.",
    ),
    REALITY_ARCHITECTURE(
        label = "Reality & Systems Topology",
        subtitle = "Map feedback loops, hidden leverage points, and second-order effects",
        coreAxiom = "Models systems by coupling constraints, delays, and emergent attractors.",
    ),
}

data class BoundaryVector(
    val label: String,
    val clarityScore: Int,
    val openCenterNote: String,
)

data class RecursiveLoopLayer(
    val depth: Int,
    val layerName: String,
    val promptQuestion: String,
    val synthesizedInsight: String,
)

data class NeuroWeaverAnalysis(
    val lens: NeuroWeaverLens,
    val inquiry: String,
    val depthLevel: Int,
    val boundaryVectors: List<BoundaryVector>,
    val compositeCoherence: Int,
    val layer1PrePrompt: String,
    val layer2PlatformingPrompt: String,
    val recursiveLoop: List<RecursiveLoopLayer>,
)

object NeuroWeaverEngine {

    val DEFAULT_INQUIRIES = listOf(
        "Where am I mistaking external urgency for my own Authority?",
        "What hidden assumption is constraining my current creative or strategic fork?",
        "Which undefined center story is pretending to be an objective limit?",
        "How does my Strategy reshape this dilemma if observed across a 72-hour wave?",
    )

    fun weave(
        chart: CalculatedChart,
        lens: NeuroWeaverLens,
        inquiry: String,
        depthLevel: Int = 4,
    ): NeuroWeaverAnalysis {
        val cleanInquiry = inquiry.trim().ifEmpty { DEFAULT_INQUIRIES.first() }
        val clampedDepth = depthLevel.coerceIn(2, 4)

        val headDefined = CenterId.HEAD in chart.definedCenters
        val ajnaDefined = CenterId.AJNA in chart.definedCenters
        val solarDefined = CenterId.SOLAR_PLEXUS in chart.definedCenters
        val spleenDefined = CenterId.SPLEEN in chart.definedCenters
        val gDefined = CenterId.G in chart.definedCenters

        val gp = GeneKeysEngine.buildGoldenPath(chart)
        val pSunKey = gp.bySphere(GoldenPathSphereId.LIFES_WORK).keySpec
        val pEarthKey = gp.bySphere(GoldenPathSphereId.EVOLUTION).keySpec

        val truthScore = (64 + if (ajnaDefined) 12 else 8 + if (spleenDefined) 10 else 4 + (chart.definedChannels.size * 2).coerceAtMost(10)).coerceIn(48, 97)
        val perceptionScore = (62 + (chart.undefinedCenters.size * 4).coerceAtMost(20) + if (!headDefined) 6 else 3).coerceIn(48, 97)
        val consciousnessScore = (66 + if (gDefined) 10 else 6 + if (solarDefined) 6 else 9).coerceIn(48, 97)
        val realityScore = (65 + (chart.definedCenters.size * 3).coerceAtMost(18) + if (CenterId.THROAT in chart.definedCenters) 8 else 4).coerceIn(48, 97)

        val vectors = listOf(
            BoundaryVector(
                label = "Truth",
                clarityScore = truthScore,
                openCenterNote = if (ajnaDefined) "Fixed Ajna conceptualization (${pSunKey.shadow} -> ${pSunKey.gift})" else "Open Ajna epistemic fluidity — holds multiple models lightly",
            ),
            BoundaryVector(
                label = "Perception",
                clarityScore = perceptionScore,
                openCenterNote = if (!headDefined) "Open Head filters pressure questions before mental attachment" else "Defined Head fuels consistent inquiry loops",
            ),
            BoundaryVector(
                label = "Consciousness",
                clarityScore = consciousnessScore,
                openCenterNote = "Authority (${chart.authority.name}) acts as witness anchor over ${chart.definition.name}",
            ),
            BoundaryVector(
                label = "Reality",
                clarityScore = realityScore,
                openCenterNote = "Evolution Gate ${pEarthKey.key}: ${pEarthKey.shadow} transmuted into ${pEarthKey.gift}",
            ),
        )

        val coherence = ((truthScore + perceptionScore + consciousnessScore + realityScore) / 4.0).roundToInt().coerceIn(1, 100)

        val layer1 = buildString {
            appendLine("[LAYER 1 · META-RECURSIVE PRE-PROMPT]")
            appendLine("Focus Boundary: ${lens.label}")
            appendLine("Core Axiom: ${lens.coreAxiom}")
            appendLine("Protocol: Suspend binary reaction; surface implicit premises; run $clampedDepth recursive passes inspecting premise -> perceptual bias -> somatic signal -> systemic feedback.")
        }.trim()

        val activeChannelsText = chart.definedChannels.take(3).joinToString(", ") { "${it.id} (${it.name})" }
            .ifEmpty { "Lunar Reflective Aperture (0 fixed channels)" }

        val layer2 = buildString {
            appendLine("[LAYER 2 · CHART-ANCHORED PLATFORMING DIRECTIVE]")
            appendLine("Subject Architecture: ${chart.type.name} | Strategy: ${chart.type.strategy} | Authority: ${chart.authority.name} | Profile: ${chart.profile.code}")
            appendLine("Primary Circuitry: $activeChannelsText")
            appendLine("Open Receptors (${chart.undefinedCenters.size}): ${chart.undefinedCenters.joinToString { it.name }}")
            appendLine("Life's Work Spectrum: Gate ${pSunKey.key} (${pSunKey.shadow} -> ${pSunKey.gift} -> ${pSunKey.siddhi})")
            appendLine("Inquiry Target: \"$cleanInquiry\"")
        }.trim()

        val allLayers = listOf(
            RecursiveLoopLayer(
                depth = 1,
                layerName = "Depth 1 · Surface Framing",
                promptQuestion = "What explicit claim or tension appears on the surface of \"$cleanInquiry\"?",
                synthesizedInsight = "Your ${chart.type.name} field initially registers this through ${chart.type.strategy}. Separate the raw event from urgency amplified in ${chart.undefinedCenters.take(2).joinToString { it.name }.ifEmpty { "defined motors" }}.",
            ),
            RecursiveLoopLayer(
                depth = 2,
                layerName = "Depth 2 · Perceptual Filter & Conditioning",
                promptQuestion = "Which open center or Gene Key shadow (${pSunKey.shadow}) is coloring the lens?",
                synthesizedInsight = if (ajnaDefined) {
                    "Defined Ajna seeks closure fast. Test whether certainty reflects genuine ${chart.authority.name} confirmation or premature mental synthesis."
                } else {
                    "Open Ajna absorbs surrounding certainty. Release the urge to lock one fixed answer before waiting out your ${chart.authority.name} cycle."
                },
            ),
            RecursiveLoopLayer(
                depth = 3,
                layerName = "Depth 3 · Observer-Observed Inversion",
                promptQuestion = "If the observer watches its own framing loop, what invariant remains?",
                synthesizedInsight = "Cross of ${chart.incarnationCross.name} (${chart.incarnationCross.quarter}) points from ${pEarthKey.shadow} toward ${pEarthKey.gift}. When ${chart.authority.name} settles, the question simplifies into one concrete experiment.",
            ),
            RecursiveLoopLayer(
                depth = 4,
                layerName = "Depth 4 · Meta-Recursive Action Protocol",
                promptQuestion = "What single reversible move honors both systemic leverage and somatic truth?",
                synthesizedInsight = "Anchor Profile ${chart.profile.code}: execute one low-regret test matching ${chart.type.strategy}, log the physical response after 24–72h, and feed observations back into Depth 1.",
            ),
        )

        return NeuroWeaverAnalysis(
            lens = lens,
            inquiry = cleanInquiry,
            depthLevel = clampedDepth,
            boundaryVectors = vectors,
            compositeCoherence = coherence,
            layer1PrePrompt = layer1,
            layer2PlatformingPrompt = layer2,
            recursiveLoop = allLayers.take(clampedDepth),
        )
    }
}
