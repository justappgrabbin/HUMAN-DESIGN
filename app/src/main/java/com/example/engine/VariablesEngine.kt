package com.example.engine

data class PhsDeterminationSpec(
    val color: Int,
    val name: String,
    val conditionLeft: String,
    val conditionRight: String,
    val activeCondition: String,
    val biochemicalFocus: String,
    val practicalGuidance: String,
)

data class PhsCognitionSpec(
    val tone: Int,
    val name: String,
    val senseCategory: String, // Inner vs Outer
    val orientation: ArrowDirection,
    val cognitiveProcess: String,
    val practicalExample: String,
)

data class PhsEnvironmentSpec(
    val color: Int,
    val name: String,
    val orientationLeft: String,
    val orientationRight: String,
    val activeOrientation: String,
    val energeticRole: String,
    val practicalExample: String,
)

data class RaveMotivationSpec(
    val color: Int,
    val name: String,
    val transferenceColor: Int,
    val transferenceName: String,
    val activeRole: String,
    val processingMode: String, // Strategic (L) vs Receptive (R)
    val shadowedPattern: String,
    val practicalGuidance: String,
)

data class RavePerspectiveSpec(
    val color: Int,
    val name: String,
    val distractionColor: Int,
    val distractionName: String,
    val activeView: String,
    val fieldOrientation: String, // Focused L vs Peripheral R
    val personalitySensoryNote: String,
    val practicalGuidance: String,
)

data class BaseOrientationSpec(
    val base: Int,
    val name: String,
    val crystalFrequency: String,
    val establishedTeaching: String,
    val unresolvedNote: String,
)

data class VariableArrowDetail(
    val label: String,
    val shortCode: String, // D, E, P, M
    val sourcePlanet: String,
    val activation: PlanetaryActivation,
    val direction: ArrowDirection,
    val directionMeaning: String,
    val colorName: String,
    val toneMeaning: String,
    val baseSpec: BaseOrientationSpec,
    val combinedSummary: String,
)

data class Variable16ConfigProfile(
    val code: String, // e.g. "PLR DRR"
    val orientationTuple: String, // e.g. "Left Perspective · Right Motivation · Right Body · Right Environment"
    val archetypeTitle: String,
    val strategicVsReceptiveRatio: String,
    val combinedMechanics: String,
    val practicalExamples: List<String>,
)

data class CompleteVariablesReport(
    val code: String,
    val isQuadRight: Boolean,
    val isQuadLeft: Boolean,
    val determinationArrow: VariableArrowDetail,
    val environmentArrow: VariableArrowDetail,
    val perspectiveArrow: VariableArrowDetail,
    val motivationArrow: VariableArrowDetail,
    val determinationSpec: PhsDeterminationSpec,
    val designCognitionSpec: PhsCognitionSpec,
    val environmentSpec: PhsEnvironmentSpec,
    val perspectiveSpec: RavePerspectiveSpec,
    val motivationSpec: RaveMotivationSpec,
    val personalityCognitionSpec: PhsCognitionSpec,
    val sixteenConfig: Variable16ConfigProfile,
    val phsFormSynthesis: String,
    val ravePsychTrajectorySynthesis: String,
    val medicalDisclaimer: String,
)

object VariablesEngine {

    const val PHS_NON_MEDICAL_DISCLAIMER =
        "Non-Medical Educational Framing: Primary Health System (PHS) mechanics describe traditional Human Design dietary & environmental experimentation hypotheses (Ra Uru Hu). They are NOT medical advice, clinical nutrition, or diagnostic health prescriptions."

    fun buildReport(chart: CalculatedChart): CompleteVariablesReport {
        val dSun = chart.designActivations.first { it.body == PlanetBody.SUN }
        val dNode = chart.designActivations.first { it.body == PlanetBody.NORTH_NODE }
        val pSun = chart.personalityActivations.first { it.body == PlanetBody.SUN }
        val pNode = chart.personalityActivations.first { it.body == PlanetBody.NORTH_NODE }

        val detSpec = determinationFor(dSun.color, dSun.tone)
        val dCog = cognitionFor(dSun.tone)
        val envSpec = environmentFor(dNode.color, dNode.tone)
        val persSpec = perspectiveFor(pNode.color, pNode.tone)
        val motSpec = motivationFor(pSun.color, pSun.tone)
        val pCog = cognitionFor(pSun.tone)

        val dDir = if (dSun.tone <= 3) ArrowDirection.L else ArrowDirection.R
        val eDir = if (dNode.tone <= 3) ArrowDirection.L else ArrowDirection.R
        val pDir = if (pNode.tone <= 3) ArrowDirection.L else ArrowDirection.R
        val mDir = if (pSun.tone <= 3) ArrowDirection.L else ArrowDirection.R

        val code = "P${pDir.name}${mDir.name} D${dDir.name}${eDir.name}"
        val sixteen = profileForCode(pDir, mDir, dDir, eDir)

        val detArrow = VariableArrowDetail(
            label = "Determination / Digestion",
            shortCode = "D",
            sourcePlanet = "Design Sun",
            activation = dSun,
            direction = dDir,
            directionMeaning = if (dDir == ArrowDirection.L) "Left (Active Brain — consistent rhythmic fueling)" else "Right (Passive Brain — fluid, spacious intake)",
            colorName = detSpec.name,
            toneMeaning = "Tone ${dSun.tone} (${dCog.name})",
            baseSpec = baseOrientationFor(dSun.base),
            combinedSummary = "${detSpec.name}: ${detSpec.activeCondition} via ${dCog.name} cognition.",
        )

        val envArrow = VariableArrowDetail(
            label = "Environment",
            shortCode = "E",
            sourcePlanet = "Design Nodes (N/S)",
            activation = dNode,
            direction = eDir,
            directionMeaning = if (eDir == ArrowDirection.L) "Left (Observed — environment watches/engages your consistency)" else "Right (Observer — you take in the setting passively without forcing fit)",
            colorName = envSpec.name,
            toneMeaning = "Tone ${dNode.tone} (${cognitionFor(dNode.tone).name})",
            baseSpec = baseOrientationFor(dNode.base),
            combinedSummary = "${envSpec.name}: ${envSpec.activeOrientation} posture along your Nodal trajectory.",
        )

        val perArrow = VariableArrowDetail(
            label = "Perspective / View",
            shortCode = "P",
            sourcePlanet = "Personality Nodes (N/S)",
            activation = pNode,
            direction = pDir,
            directionMeaning = if (pDir == ArrowDirection.L) "Left (Focused View — specific thematic lens along Nodal trajectory)" else "Right (Peripheral View — wide observational canvas along Nodal trajectory)",
            colorName = persSpec.name,
            toneMeaning = "Tone ${pNode.tone} (${cognitionFor(pNode.tone).name})",
            baseSpec = baseOrientationFor(pNode.base),
            combinedSummary = "${persSpec.name} view; Distraction polarity -> ${persSpec.distractionName} (C${persSpec.distractionColor}).",
        )

        val motArrow = VariableArrowDetail(
            label = "Motivation / Awareness",
            shortCode = "M",
            sourcePlanet = "Personality Sun",
            activation = pSun,
            direction = mDir,
            directionMeaning = if (mDir == ArrowDirection.L) "Left (Strategic Mind — intentional categorization & conceptual comparison)" else "Right (Receptive Mind — witness memory awaiting being drawn out)",
            colorName = motSpec.name,
            toneMeaning = "Tone ${pSun.tone} (${pCog.name})",
            baseSpec = baseOrientationFor(pSun.base),
            combinedSummary = "${motSpec.name}; Transference polarity -> ${motSpec.transferenceName} (C${motSpec.transferenceColor}).",
        )

        val phsSynthesis = buildString {
            append("Design Sun sits in Gate ${dSun.gate}.${dSun.line} C${dSun.color} T${dSun.tone} B${dSun.base}, setting ${detSpec.name} (${detSpec.activeCondition}) ")
            append("filtered by Tone ${dSun.tone} ${dCog.name}. Design Nodes anchor Gate ${dNode.gate}.${dNode.line} C${dNode.color} T${dNode.tone} B${dNode.base} in ")
            append("${envSpec.name} (${envSpec.activeOrientation}). When nutrition & bodily intake follow ${detSpec.activeCondition} inside an aligned ${envSpec.name} setting, ")
            append("bodily brain resistance lowers so ${dCog.name} cognition sharpens naturally in service of the 9-centered form.")
        }

        val psychSynthesis = buildString {
            append("Personality Nodes in Gate ${pNode.gate}.${pNode.line} C${pNode.color} T${pNode.tone} B${pNode.base} set a ${persSpec.fieldOrientation} ")
            append("(${persSpec.name}) view, while Personality Sun in Gate ${pSun.gate}.${pSun.line} C${pSun.color} T${pSun.tone} B${pSun.base} governs ")
            append("${motSpec.processingMode} cognition motivated by ${motSpec.name}. Watch harmonic pull toward Distraction (${persSpec.distractionName}) ")
            append("and Transference (${motSpec.transferenceName}) whenever mind acts as pseudo-authority instead of observing the Nodal trajectory.")
        }

        return CompleteVariablesReport(
            code = code,
            isQuadRight = pDir == ArrowDirection.R && mDir == ArrowDirection.R && dDir == ArrowDirection.R && eDir == ArrowDirection.R,
            isQuadLeft = pDir == ArrowDirection.L && mDir == ArrowDirection.L && dDir == ArrowDirection.L && eDir == ArrowDirection.L,
            determinationArrow = detArrow,
            environmentArrow = envArrow,
            perspectiveArrow = perArrow,
            motivationArrow = motArrow,
            determinationSpec = detSpec,
            designCognitionSpec = dCog,
            environmentSpec = envSpec,
            perspectiveSpec = persSpec,
            motivationSpec = motSpec,
            personalityCognitionSpec = pCog,
            sixteenConfig = sixteen,
            phsFormSynthesis = phsSynthesis,
            ravePsychTrajectorySynthesis = psychSynthesis,
            medicalDisclaimer = PHS_NON_MEDICAL_DISCLAIMER,
        )
    }

    fun determinationFor(color: Int, tone: Int): PhsDeterminationSpec {
        val isLeft = tone <= 3
        return when (color) {
            1 -> PhsDeterminationSpec(
                color = 1,
                name = "Appetite",
                conditionLeft = "Consecutive (One simple food/element at a time)",
                conditionRight = "Alternating (Distinct ingredients cycled calmly)",
                activeCondition = if (isLeft) "Consecutive Appetite" else "Alternating Appetite",
                biochemicalFocus = "Monolithic simplicity of singular elements rather than complex blended dishes.",
                practicalGuidance = if (isLeft) "Finish one clean ingredient or dish completely before introducing the next."
                else "Keep separate single elements distinct rather than mashed or homogenized blends.",
            )
            2 -> PhsDeterminationSpec(
                color = 2,
                name = "Taste",
                conditionLeft = "Open (Seasonally broad, self-selected variety)",
                conditionRight = "Closed (Repeating trusted, specific favorites)",
                activeCondition = if (isLeft) "Open Taste" else "Closed Taste",
                biochemicalFocus = "Refined gustatory discrimination aligned with instinctive seasonal or consistent preferences.",
                practicalGuidance = if (isLeft) "Honor shifting seasonal tastes without forcing rigid unchanging menus."
                else "Do not feel pressured to constantly experiment; thrive on a clean core set of favored foods.",
            )
            3 -> PhsDeterminationSpec(
                color = 3,
                name = "Thirst",
                conditionLeft = "Hot (Warming foods/liquids above body temperature)",
                conditionRight = "Cold (Cooling foods/liquids below body temperature)",
                activeCondition = if (isLeft) "Hot Thirst" else "Cold Thirst",
                biochemicalFocus = "Thermal fluid/digestive readiness centered on temperature differential.",
                practicalGuidance = if (isLeft) "Experiment with warm meals, broths, and room-to-warm beverages rather than iced drinks."
                else "Experiment with cool/raw or below-body-temperature foods and refreshing cool hydration.",
            )
            4 -> PhsDeterminationSpec(
                color = 4,
                name = "Touch",
                conditionLeft = "Calm (Peaceful, undisturbed low-stimulation atmosphere)",
                conditionRight = "Nervous (Active ambient energy or light motion around eating)",
                activeCondition = if (isLeft) "Calm Touch" else "Nervous Touch",
                biochemicalFocus = "Nervous-system atmosphere & tactile sensory tone surrounding intake.",
                practicalGuidance = if (isLeft) "Eat only once physically settled in quiet, calm conditions rather than tense rooms."
                else "Allow gentle background bustle, lively movement, or non-stagnant ambience rather than forced silence.",
            )
            5 -> PhsDeterminationSpec(
                color = 5,
                name = "Sound",
                conditionLeft = "High (Resonant acoustics, music, lively soundscape)",
                conditionRight = "Low (Quiet, hushed, soft acoustic environment)",
                activeCondition = if (isLeft) "High Sound" else "Low Sound",
                biochemicalFocus = "Acoustic resonance affecting vagal tone and assimilation.",
                practicalGuidance = if (isLeft) "Notice how pleasant voice, music, or resonant ambient sound accompanies clearer digestion."
                else "Seek soft, muted acoustic spaces without harsh loud clatter during meals.",
            )
            else -> PhsDeterminationSpec(
                color = 6,
                name = "Light",
                conditionLeft = "Direct (Daylight / bright direct illumination)",
                conditionRight = "Indirect (Dusk, candlelight, dim or after-dark light)",
                activeCondition = if (isLeft) "Direct Light" else "Indirect Light",
                biochemicalFocus = "Solar-circadian illumination sensitivity around digestion & wakefulness.",
                practicalGuidance = if (isLeft) "Notice heightened digestive clarity in natural daylight / brightly lit hours."
                else "Observe calmer assimilation in shaded, ambient, or evening low-light settings.",
            )
        }
    }

    fun cognitionFor(tone: Int): PhsCognitionSpec {
        val dir = if (tone <= 3) ArrowDirection.L else ArrowDirection.R
        return when (tone) {
            1 -> PhsCognitionSpec(
                1, "Smell", "Splenic Sensory (Left / Strategic)", dir,
                "Olfactory chemical resonance signaling instantly what supports or drains bodily vitality.",
                "Notice subtle scent cues of foods, rooms, and environments before touching or committing.",
            )
            2 -> PhsCognitionSpec(
                2, "Taste", "Splenic Sensory (Left / Strategic)", dir,
                "Direct contact discrimination sensing essence, quality, and compatibility.",
                "Test compatibility through crisp qualitative savoring rather than rushing through choices.",
            )
            3 -> PhsCognitionSpec(
                3, "Outer Vision", "Ajna Conceptual (Left / Strategic)", dir,
                "External visual scanning of geometry, form, layout, and observable appearances.",
                "Pay attention to visual presentation, spatial cleanliness, and immediate physical aesthetics.",
            )
            4 -> PhsCognitionSpec(
                4, "Inner Vision", "Ajna Conceptual (Right / Receptive)", dir,
                "Internal mental imagery, quiet visualization, and non-forced inner pattern impressions.",
                "Trust quiet mental pictures and spatial impressions without straining to inspect every physical detail.",
            )
            5 -> PhsCognitionSpec(
                5, "Feeling", "Solar Plexus Wave (Right / Receptive)", dir,
                "Vibrational / electromagnetic empathy reading the energetic charge in people, spaces, and food.",
                "Track whether an object, room, or commitment feels settled or prickly in your field.",
            )
            else -> PhsCognitionSpec(
                6, "Touch", "Solar Plexus / Tactile (Right / Receptive)", dir,
                "Tactile/kinesthetic ground contact registering texture, solidity, and somatic presence.",
                "Touch materials, feel texture/temperature, and let physical contact inform discernment.",
            )
        }
    }

    fun environmentFor(color: Int, tone: Int): PhsEnvironmentSpec {
        val isLeft = tone <= 3
        return when (color) {
            1 -> PhsEnvironmentSpec(
                1, "Caves",
                "Selective (Controlled single entry, clear boundary)",
                "Blending (Cozy enclosed nook shared smoothly with right allies)",
                if (isLeft) "Selective Caves" else "Blending Caves",
                "Security, clear back-to-the-wall orientation, controlled threshold and sightline.",
                "Work or rest where you control who enters your acoustic/visual field rather than open bullpens.",
            )
            2 -> PhsEnvironmentSpec(
                2, "Markets",
                "Internal (Specialized curated exchange inside trusted halls)",
                "External (Dynamic public bazaar, bustling cross-pollination)",
                if (isLeft) "Internal Markets" else "External Markets",
                "Active circulation of value, ideas, skills, and mutual exchange.",
                "Cafés, studios, bookstores, trade floors, or digital hubs where meaningful exchange circulates naturally.",
            )
            3 -> PhsEnvironmentSpec(
                3, "Kitchens",
                "Wet (Dense collaborative chemistry, warm/humid mixing)",
                "Dry (Clear alchemy, crisp workshop or analytical craft)",
                if (isLeft) "Wet Kitchens" else "Dry Kitchens",
                "Transformation, compounding ingredients/projects, living laboratories.",
                "Collaborative labs, studios, gardens, or home workspaces where raw elements transform into finished craft.",
            )
            4 -> PhsEnvironmentSpec(
                4, "Mountains",
                "Active (Elevated climb, energetic engagement at heights)",
                "Passive (Elevated vantage point, clear long-horizon oversight)",
                if (isLeft) "Active Mountains" else "Passive Mountains",
                "Perspective above everyday friction, clean air, elevated focus.",
                "Upper floors, hilltop towns, elevated desks, and quiet retreats overlooking wide horizons.",
            )
            5 -> PhsEnvironmentSpec(
                5, "Valleys",
                "Narrow (Intimate acoustic channel, close direct exchange)",
                "Wide (Open thoroughfare where diverse news and voices travel)",
                if (isLeft) "Narrow Valleys" else "Wide Valleys",
                "Ground-level acoustics, direct information flow, civic connection.",
                "Lively street-level studios, town squares, or team rooms where voices and real news pass cleanly.",
            )
            else -> PhsEnvironmentSpec(
                6, "Shores",
                "Natural (Organic coastlines, forests edges, biological borders)",
                "Artificial (Cities by water, cultural thresholds, architectural edges)",
                if (isLeft) "Natural Shores" else "Artificial Shores",
                "Transition zones where two distinct worlds meet.",
                "Parks by water, neighborhood borders, interdisciplinary crossings bridging two distinct worlds.",
            )
        }
    }

    fun perspectiveFor(color: Int, tone: Int): RavePerspectiveSpec {
        val distr = when (color) { 1 -> 4; 2 -> 5; 3 -> 6; 4 -> 1; 5 -> 2; else -> 3 }
        val distrName = perspectiveName(distr)
        val isLeft = tone <= 3
        val field = if (isLeft) "Focused (Left View)" else "Peripheral (Right View)"
        val sensory = "Personality Sensory Tone $tone (${cognitionFor(tone).name})"
        return when (color) {
            1 -> RavePerspectiveSpec(1, "Survival", distr, distrName, "Ground-level awareness of what endures, heals, or threatens viability", field, sensory, "Track what practically keeps life viable; watch distraction into anxious Wanting (C4).")
            2 -> RavePerspectiveSpec(2, "Possibility", distr, distrName, "Sees emerging patterns and latent futures inside the present scene", field, sensory, "Notice potential doorways cleanly; avoid obsessing over Probability odds (C5).")
            3 -> RavePerspectiveSpec(3, "Power", distr, distrName, "Reads structural leverage, hierarchy, leadership, and real capability", field, sensory, "Observe true competence vs hollow posturing; avoid over-personalizing events (C6).")
            4 -> RavePerspectiveSpec(4, "Wanting", distr, distrName, "Distinguishes real deficiency and genuine desire vs surplus", field, sensory, "Notice what people genuinely need or lack; guard against survival-panic distortion (C1).")
            5 -> RavePerspectiveSpec(5, "Probability", distr, distrName, "Weighs realistic frequency, statistical likelihood, and workable timing", field, sensory, "See likely outcomes calmly; guard against naive wishful Possibility (C2).")
            else -> RavePerspectiveSpec(6, "Personal", distr, distrName, "Sees directly through intimate human experience and inner witness", field, sensory, "Value subjective depth as real data; avoid mistaking external Power struggles as your truth (C3).")
        }
    }

    fun motivationFor(color: Int, tone: Int): RaveMotivationSpec {
        val trans = when (color) { 1 -> 4; 2 -> 5; 3 -> 6; 4 -> 1; 5 -> 2; else -> 3 }
        val transName = motivationName(trans)
        val isLeft = tone <= 3
        val proc = if (isLeft) "Strategic (Left Mind — active focused inquiry)" else "Receptive (Right Mind — outer-authority witness)"
        return when (color) {
            1 -> RaveMotivationSpec(1, "Fear", trans, transName, "Investigative urge to verify safety, foundations, and root truth", proc, "Transference to Need (C4): trying to fix everyone else's material shortfalls instead of grounding truth.", "Share deep investigative insight cleanly when asked.")
            2 -> RaveMotivationSpec(2, "Hope", trans, transName, "Calm patient trust in timing and eventual unfolding without forcing control", proc, "Transference to Guilt (C5): scrambling nervously to fix and rescue outcomes.", "Let patience settle decisions; notice self-blame as transference.")
            3 -> RaveMotivationSpec(3, "Desire", trans, transName, "Driven leadership appetite to initiate meaningful momentum and guide action", proc, "Transference to Innocence (C6): acting falsely detached as though nothing matters.", "Own clean desire to lead or build once Strategy & Authority invite.")
            4 -> RaveMotivationSpec(4, "Need", trans, transName, "Practical urge to identify and supply what is concretely lacking in the system", proc, "Transference to Fear (C1): spiraling into abstract research rather than fixing what is needed.", "Focus on concrete usefulness rather than speculative fear.")
            5 -> RaveMotivationSpec(5, "Guilt", trans, transName, "Natural urge to fix broken conditions and guide corrective action responsibly", proc, "Transference to Hope (C2): passively wishing problems fix themselves.", "Step in cleanly when invited to repair a real issue; drop artificial detachment.")
            else -> RaveMotivationSpec(6, "Innocence", trans, transName, "Pure non-agendized presence observing life without manipulative goal-chasing", proc, "Transference to Desire (C3): pushing ambitious agendas just to force results.", "Let clarity arrive without calculating angle or agenda.")
        }
    }

    fun baseOrientationFor(base: Int): BaseOrientationSpec = when (base) {
        1 -> BaseOrientationSpec(1, "Base 1 · Individual / Reactive (Cave)", "Reactivity & Survival Frequency", "Root frequency of individual boundary and primal physical presence (Gate-to-crystal anchor).", "Secondary behavioral correlation between Base 1..5 and personality traits is NOT established in primary Ra Uru Hu texts.")
        2 -> BaseOrientationSpec(2, "Base 2 · Mind / Integrative (Touch/Mental)", "Mental & Dual Frequency", "Establishes perceptual bridge resonance between body mechanics and dualistic awareness.", "Exact lifestyle prescriptions per Base remain unestablished.")
        3 -> BaseOrientationSpec(3, "Base 3 · Action / Kinetic (Body)", "Movement & Experiential Frequency", "Physical kinetic frequency anchoring bodily presence in space.", "Exact lifestyle prescriptions per Base remain unestablished.")
        4 -> BaseOrientationSpec(4, "Base 4 · Manifestation / World", "Material Expression Frequency", "Relates physical presence to tangible environmental manifestation.", "Exact lifestyle prescriptions per Base remain unestablished.")
        else -> BaseOrientationSpec(5, "Base 5 · Separation / Space (Trans-auric)", "Universal / Spatial Frequency", "Highest frequency in the 5-Base geometry relating individual consciousness to space & collective field.", "Exact lifestyle prescriptions per Base remain unestablished.")
    }

    fun profileForCode(p: ArrowDirection, m: ArrowDirection, d: ArrowDirection, e: ArrowDirection): Variable16ConfigProfile {
        val code = "P${p.name}${m.name} D${d.name}${e.name}"
        val leftCount = listOf(p, m, d, e).count { it == ArrowDirection.L }
        val ratio = "${leftCount}L / ${4 - leftCount}R"
        val tuple = "${if (p == ArrowDirection.L) "Focused" else "Peripheral"} View · ${if (m == ArrowDirection.L) "Strategic" else "Receptive"} Mind · ${if (d == ArrowDirection.L) "Active" else "Passive"} Brain · ${if (e == ArrowDirection.L) "Observed" else "Observer"} Environment"

        val title = when (code) {
            "PLL DLL" -> "Quad Left · The Focused Strategist"
            "PRR DRR" -> "Quad Right · The Receptive Mirror"
            "PLL DLR" -> "Focused Strategist in Fluid World"
            "PLL DRL" -> "Focused Mind, Receptive Vessel"
            "PLL DRR" -> "Focused Strategist in Peripheral Body"
            "PLR DLL" -> "Focused Observer with Deep Mind Archive"
            "PLR DLR" -> "Focused Observer in Spacious Setting"
            "PLR DRL" -> "Focused Mind Mirror in Observed Body"
            "PLR DRR" -> "Focused Lens inside Pure Receptive Vehicle"
            "PRL DLL" -> "Wide-Angle Strategist in Structured Form"
            "PRL DLR" -> "Wide-Angle Strategist & Fluid Environment"
            "PRL DRL" -> "Wide-Angle Strategist, Passive Vessel"
            "PRL DRR" -> "Peripheral Strategic Mind, Receptive Body"
            "PRR DLL" -> "Receptive Consciousness in Strategic Body"
            "PRR DLR" -> "Receptive Mind in Active Body / Observer Setting"
            else -> "Receptive Mind in Receptive Body / Observed Setting"
        }

        val combined = buildString {
            append("$code ($ratio): ")
            append(
                when {
                    leftCount == 4 -> "Pure Strategic configuration. Memory relies on deliberate indexing, structured habits, active physical fuel rhythm, and narrow targeted observation."
                    leftCount == 0 -> "Pure Receptive configuration. Information enters organically through wide absorption; brilliance appears when others draw insights out rather than via rigid memorization drills."
                    d == ArrowDirection.L && m == ArrowDirection.R -> "Split-mode bridge: your brain/body prefers consistent rhythmic structure (D-Left), while your conscious mind absorbs freely without forcing linear recall (M-Right)."
                    d == ArrowDirection.R && m == ArrowDirection.L -> "Fluid-vessel Strategist: your body resists rigid schedules (D-Right), yet your conscious mind excels at organizing clear frameworks and intentional models (M-Left)."
                    else -> "Hybrid Variable blending active strategic focus ($leftCount Left arrow(s)) with spacious receptive sensitivity (${4 - leftCount} Right arrow(s))."
                }
            )
            append(
                if (e == ArrowDirection.L) " In your Environment you are actively drawn out and seen for what you embody."
                else " In your Environment you absorb the collective field as an unforced observer."
            )
        }

        val examples = listOf(
            if (d == ArrowDirection.L) "Study/work with steady meals & repeatable physical anchor times." else "Keep workspace fluid; avoid overly rigid mechanical eating or grinding schedules.",
            if (m == ArrowDirection.L) "Use written outlines, structured tags, and spaced recall for conscious clarity." else "Capture raw impressions loosely and let conversation or trusted prompts draw out your recall.",
            if (p == ArrowDirection.L) "Commit to one clear problem lens at a time instead of trying to track every side thread." else "Leave peripheral margins open; insights often come from side details you weren't hunting.",
        )

        return Variable16ConfigProfile(code, tuple, title, ratio, combined, examples)
    }

    fun all16Profiles(): List<Variable16ConfigProfile> {
        val dirs = listOf(ArrowDirection.L, ArrowDirection.R)
        return buildList {
            for (p in dirs) for (m in dirs) for (d in dirs) for (e in dirs) {
                add(profileForCode(p, m, d, e))
            }
        }
    }

    private fun perspectiveName(c: Int) = when (c) {
        1 -> "Survival"; 2 -> "Possibility"; 3 -> "Power"; 4 -> "Wanting"; 5 -> "Probability"; else -> "Personal"
    }

    private fun motivationName(c: Int) = when (c) {
        1 -> "Fear"; 2 -> "Hope"; 3 -> "Desire"; 4 -> "Need"; 5 -> "Guilt"; else -> "Innocence"
    }
}
