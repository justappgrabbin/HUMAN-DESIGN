package com.example.engine

data class CabinetAdvisor(
    val id: String,
    val name: String,
    val domain: String,
    val coreQuestion: String,
    val critiqueLens: String,
)

data class AdvisorPerspectiveNote(
    val advisor: CabinetAdvisor,
    val observation: String,
    val tensionOrBlindSpot: String,
)

data class DecisionMapReport(
    val issueTitle: String,
    val contextSummary: String,
    val optionA: String,
    val optionB: String,
    val advisorNotes: List<AdvisorPerspectiveNote>,
    val reversibilityAssessment: String,
    val bodyGraphAuthorityCheck: String,
    val neutralNextExperiment: String,
)

enum class CultivationLayer(
    val title: String,
    val domainFocus: String,
    val defaultOptionA: String,
    val defaultOptionB: String,
) {
    BODY_OS("Body OS", "Sleep, digestion, somatic recovery & PHS alignment", "Eat/rest strictly when calm hunger & body readiness signal.", "Test scheduled intake under cognitive distraction and compare focus."),
    CRISIS_OS("Crisis OS", "Acute stress de-escalation & open-center pressure grounding", "Step out of auric room for 15 minutes before replying.", "Respond inside elevated room pressure and track regret lag."),
    TIME_OS("Time OS", "Rhythm, schedule boundaries & lunar/solar cycle pacing", "Protect 90-minute single-focus blocks aligned to energy curve.", "Batch reactive meetings into shared slots and measure exhaustion."),
    RELATIONSHIP_OS("Relationship OS", "Composite electromagnetic hooks & honest invitations", "Wait for genuine recognition/invitation before offering counsel.", "Initiate unsolicited guidance and observe pushback/drain."),
    DECISION_OS("Decision OS", "Inner Authority verification & reversible vs irreversible bets", "Delay non-urgent commitments by one full Authority wave/cycle.", "Commit mentally at peak excitement and audit clarity 72h later."),
    IDENTITY_OS("Identity OS", "G-Center stability, Role gates & North Star trajectory", "Choose spaces that reflect your natural frequency effortlessly.", "Force identity roles to fit group Penta pressure and log burnout."),
}

enum class EvidenceProgressionState(val stepIndex: Int, val label: String, val thresholdNote: String) {
    PREDICTED(1, "Predicted", "Initial chart or theoretical correspondence formulated before empirical test."),
    OBSERVED(2, "Observed", "At least one lived observation logged matching or challenging the prediction."),
    REPLICATED(3, "Replicated", "Repeated cleanly across multiple independent timestamps or contexts."),
    GENERALIZED(4, "Generalized", "Pattern holds across distinct people or zodiac/cycle sub-conditions."),
    ESTABLISHED(5, "Established", "Supported by rigorous source consensus or high-confidence multi-trial validation.");

    fun next(): EvidenceProgressionState = entries.firstOrNull { it.stepIndex == stepIndex + 1 } ?: this
}

data class StellarSystemSpec(
    val id: String,
    val name: String,
    val role: String,
    val coreQuestions: String,
)

/**
 * Native Kotlin implementation of AutoMind r1.6 Decision Cabinet, MyLife 6-Layer OS Cultivation,
 * and Stellar Lab 7-System Epistemic Provenance Tracker.
 */
object DecisionAndCultivationEngine {

    val ADVISORS: List<CabinetAdvisor> = listOf(
        CabinetAdvisor("analyst", "First-Principles Analyst", "Mechanism & Falsifiability", "What would disprove this hypothesis cleanly?", "Exposes disguised assumptions and conflation of correlation with causation."),
        CabinetAdvisor("munger", "Charlie Munger", "Inversion & Incentives", "How could this go predictably wrong?", "Surfaces perverse incentives, Lollapalooza compounding biases, and second-order ruin."),
        CabinetAdvisor("jung", "Carl Jung", "Shadow & Projection", "What unconscious part is running this urge?", "Highlights open-center projections and persona over-compensation."),
        CabinetAdvisor("laozi", "Laozi", "Wu Wei & Timing", "Where is effort fighting natural timing?", "Detects mental forcing against natural energetic rhythm."),
        CabinetAdvisor("drucker", "Peter Drucker", "Effectiveness & Feedback", "What measurable contribution happens in 30 days?", "Distinguishes busy motion from concrete irreversible results."),
        CabinetAdvisor("naval", "Naval Ravikant", "Leverage & Specific Knowledge", "Is this compounding specific knowledge or renting time?", "Calls out status games vs high-leverage authentic output."),
        CabinetAdvisor("rogers", "Carl Rogers", "Unconditional Self-Regard", "Is this choice driven by guilt or genuine congruence?", "Identifies borrowed 'shoulds' conditioning authentic experience."),
        CabinetAdvisor("hd_strategist", "BodyGraph Authority Lens", "Somatic Strategy & Authority", "Does the body's Inner Authority confirm right now?", "Separates mental rationalization (Ajna/Head) from somatic Strategy."),
        CabinetAdvisor("seneca", "Seneca", "Premeditatio Malorum", "If the downside lands, is recovery bounded?", "Tests antifragility and emotional poise under worst-case friction."),
        CabinetAdvisor("meadows", "Donella Meadows", "Systems & Leverage Points", "Which feedback loop actually drives this behavior?", "Identifies reinforcing traps vs high-leverage rule changes."),
    )

    val STELLAR_SYSTEMS: List<StellarSystemSpec> = listOf(
        StellarSystemSpec("stellar_proximology", "Stellar Proximology", "Astronomical & Ephemeris Precision Layer", "Validates planetary geometry, topocentric houses, -88° Design arcs, and astrocartography accuracy."),
        StellarSystemSpec("synthia", "Synthia", "Symbolic Cross-Frame Synthesis", "Bridges Tropical, Sidereal, Draconic, Boolean 6-bit matrices, and Western/Jyotish translations."),
        StellarSystemSpec("youniverse", "YOU-N-I-VERSE", "Multi-Body & Trans-Auric Mechanics", "Studies Composites, Family/Business Pentas, Wa structures, and DreamRave sleeping shifts."),
        StellarSystemSpec("resonance_network", "Resonance Network", "Electromagnetic & Cooperative Pairing", "Models channel completions, harmonic gate bridges, and non-swiping cooperative synergy."),
        StellarSystemSpec("hd_growth", "HumanDesigned Growth", "Strategy, Authority & PHS/Rave Psych Experiment", "Tests 16 Variables, Determinations, Environments, Motivations, and not-self audit hypotheses."),
        StellarSystemSpec("adaptive_coupling", "Adaptive Coupling Systems", "Hanakata Lattice & Coupled Oscillators", "Explores puckered-sheet dynamics, basin transitions, and multi-well coupling metaphors."),
        StellarSystemSpec("pathways_purpose", "Pathways to Purpose", "MyLife 6-Layer Cultivation & Decision Cabinet", "Integrates reversible decision maps, outcome reviews, and grounded daily A/B self-calibration."),
    )

    fun buildDecisionMap(
        issueTitle: String,
        contextSummary: String,
        optionA: String,
        optionB: String,
        selectedAdvisorIds: Set<String>,
        chart: CalculatedChart?,
    ): DecisionMapReport {
        val chosenAdvisors = ADVISORS.filter { it.id in selectedAdvisorIds }
            .ifEmpty { ADVISORS.take(4) }

        val typeName = chart?.type?.name ?: "Chart"
        val authName = chart?.authority?.name ?: "Inner Authority"
        val openCenters = chart?.undefinedCenters?.joinToString { it.displayName } ?: "Open centers"

        val notes = chosenAdvisors.map { adv ->
            val obs = when (adv.id) {
                "hd_strategist" -> "For $typeName with $authName Authority, verify whether '$optionA' vs '$optionB' actually passed Strategy & Authority rather than urgent mental rehearsal."
                "munger" -> "Invert '$issueTitle': avoid committing irreversible time or capital before testing a small reversible slice of Option A vs B."
                "jung" -> "Audit $openCenters for borrowed urgency—ask whether Option A/B answers your genuine path or tries to prove worth."
                "drucker" -> "Define one 14-day measurable indicator separating Option A from Option B before dedicating full focus."
                "laozi" -> "Notice which option drops resistance without forcing external validation."
                else -> "${adv.coreQuestion} Apply this specifically to comparing '$optionA' vs '$optionB'."
            }
            AdvisorPerspectiveNote(
                advisor = adv,
                observation = obs,
                tensionOrBlindSpot = adv.critiqueLens,
            )
        }

        val revCheck = if (contextSummary.contains("quit", true) || contextSummary.contains("move", true) || contextSummary.contains("contract", true)) {
            "Two-way vs One-way Door Alert: Elements of this choice appear sticky or multi-month. Carve out a 7-day reversible micro-probe before signing or exiting."
        } else {
            "Reversible Decision Frame: Test a low-cost trial of the preferred option with a scheduled review date 72 hours out."
        }

        val authCheck = if (chart != null) {
            "${chart.type.name} Strategy: ${chart.type.strategyShort} | Inner Authority: ${chart.authority.name}. Do not finalize emotionally charged choices at peak wave."
        } else {
            "Load a birth chart to overlay somatic Inner Authority and open-center conditioning checks."
        }

        val neutralExperiment = "A/B Test: Run Option A framing for 48 hours without irreversible commitments; compare body signal clarity, sleep quality, and follow-through against Option B criteria before deciding."

        return DecisionMapReport(
            issueTitle = issueTitle.ifBlank { "Untitled Decision" },
            contextSummary = contextSummary,
            optionA = optionA.ifBlank { "Wait / Gather More Real Signal" },
            optionB = optionB.ifBlank { "Execute Bounded Pilot Step" },
            advisorNotes = notes,
            reversibilityAssessment = revCheck,
            bodyGraphAuthorityCheck = authCheck,
            neutralNextExperiment = neutralExperiment,
        )
    }

    fun buildCultivationAssistanceBrief(
        northStar: String,
        quarterGoal: String,
        currentPattern: String,
        riskSignal: String,
        soundingBoard: String,
        chart: CalculatedChart?,
        activeLayer: CultivationLayer,
    ): String {
        val chartLine = if (chart != null) {
            "Active Chart: ${chart.input.name} · ${chart.type.name} · ${chart.authority.name} · ${chart.profile.code} · Variables ${chart.variables.code}"
        } else {
            "Active Chart: None loaded"
        }
        return buildString {
            appendLine("=== MyLife 6-Layer Assistance Brief ===")
            appendLine(chartLine)
            appendLine("Focus Layer: ${activeLayer.title} (${activeLayer.domainFocus})")
            appendLine("North Star: ${northStar.ifBlank { "Not specified yet" }}")
            appendLine("90-Day Experiment Focus: ${quarterGoal.ifBlank { "Not specified yet" }}")
            appendLine("Observed Current Pattern: ${currentPattern.ifBlank { "No pattern recorded yet" }}")
            appendLine("Early Risk / Not-Self Signal: ${riskSignal.ifBlank { "Track open-center tension & rushed yeses" }}")
            appendLine("Sounding Board Question: ${soundingBoard.ifBlank { "What small reversible experiment clarifies this week?" }}")
            appendLine("Neutral Two-Option Probe:")
            appendLine("• Option A: ${activeLayer.defaultOptionA}")
            appendLine("• Option B: ${activeLayer.defaultOptionB}")
            appendLine("Provenance Boundary: Personal cultivation scaffold only; all outcomes must be verified empirically in real life.")
        }
    }
}
