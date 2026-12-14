package com.example.firebase

import com.example.engine.CalculatedChart
import com.example.engine.SecondaryProgressionResult
import com.example.engine.ZodiacFrame
import com.example.ui.viewmodel.ConsultantMode
import com.example.ui.viewmodel.DraftSelfManual
import com.example.ui.viewmodel.ResonanceDistilledDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class AiConsultationRequest(
    val mode: ConsultantMode,
    val chart: CalculatedChart,
    val frameCharts: Map<ZodiacFrame, CalculatedChart>,
    val progression: SecondaryProgressionResult?,
    val activeManual: SelfManualProfile?,
    val claims: List<ClaimTrial>,
    val history: List<ConsultationMessage>,
    val userMessage: String,
    val attachedDocTitles: List<String>,
)

interface AiRepository {
    val isPlaceholderMode: Boolean

    fun streamConsultation(request: AiConsultationRequest): Flow<String>

    suspend fun synthesizeSelfManual(
        chart: CalculatedChart,
        nextVersion: Int,
        transcript: String,
    ): DraftSelfManual

    suspend fun distillResonanceProfile(
        chart: CalculatedChart,
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
        activeManual: SelfManualProfile?,
        transcript: String,
    ): ResonanceDistilledDraft
}

class PlaceholderAiRepository : AiRepository {
    override val isPlaceholderMode: Boolean = true

    override fun streamConsultation(request: AiConsultationRequest): Flow<String> = flow {
        val chart = request.chart
        val definedChannels = chart.definedChannels.joinToString { "${it.id} (${it.name})" }.ifEmpty { "None" }
        val openCenters = chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None" }
        val docsNote = if (request.attachedDocTitles.isNotEmpty()) {
            "Attached local study docs detected: ${request.attachedDocTitles.joinToString()}."
        } else {
            "No local study docs enabled."
        }

        val sampleResponse = when (request.mode) {
            ConsultantMode.CHART_READER -> buildString {
                appendLine("[Sample Response — Live Gemini AI requires Firebase setup]")
                appendLine()
                appendLine("1) Layer 1 — Verified Chart Facts (${chart.input.name})")
                appendLine("- Type & Strategy: ${chart.type.name} (${chart.type.strategyShort})")
                appendLine("- Inner Authority: ${chart.authority.name} · Profile: ${chart.profile.code} (${chart.profile.name})")
                appendLine("- Incarnation Cross: ${chart.incarnationCross.formatted}")
                appendLine("- Defined Channels: $definedChannels")
                appendLine("- Open Centers: $openCenters")
                appendLine("- $docsNote")
                appendLine()
                appendLine("2) Layer 2 — Sample Structural Hypothesis")
                appendLine("In response to \"${request.userMessage.take(120)}\": watch where your open centers ($openCenters) amplify external urgency before your ${chart.authority.name} authority settles.")
                appendLine()
                appendLine("3) Layer 3 — Sample Falsifiable Test")
                appendLine("Claim: Honoring ${chart.type.strategyShort} before committing reduces friction over the next 72 hours. | Test Criterion: Log 3 decisions in the Science Lab and compare energy 24 hours later. | Confidence: 65%")
            }

            ConsultantMode.LIFE_COACH -> buildString {
                appendLine("[Sample Response — Live Gemini AI requires Firebase setup]")
                appendLine()
                appendLine("Coaching Calibration for ${chart.input.name} (${chart.type.name} · ${chart.authority.name}):")
                appendLine("- Live focus: \"${request.userMessage.take(120)}\"")
                appendLine("- Next 72-Hour Action 1: Pause on one recurring obligation tied to your open centers ($openCenters) and check your ${chart.authority.name} signal before saying yes.")
                appendLine("- Next 72-Hour Action 2: Record one concrete before/after observation in the 14-Day Self-Experiment Log.")
                appendLine()
                appendLine("Claim: Following ${chart.authority.name} pacing improves decision clarity this week. | Test Criterion: Rate clarity 1–5 at decision time and 48 hours later. | Confidence: 60%")
            }

            ConsultantMode.MIMO_INTERVIEW -> buildString {
                appendLine("[Sample Response — Live Gemini AI requires Firebase setup]")
                appendLine()
                appendLine("Thank you for sharing that turning point. From your ${chart.profile.code} (${chart.type.name}) chart perspective, the tension between your defined channels ($definedChannels) and external pressure stands out.")
                appendLine()
                appendLine("Sample Follow-Up Question: Looking back at that choice, what recurring cost were you willing to pay—and what price did you refuse to accept?")
                appendLine()
                appendLine("Note: Enable Firebase to run live Gemini documentary interviews and personalized Self-Manual synthesis.")
            }

            ConsultantMode.CHOICE_ASSISTANT -> buildString {
                appendLine("[Sample Response — Live Gemini AI requires Firebase setup]")
                appendLine()
                appendLine("1. Sample Recommendation (Confidence: Provisional): Pause final commitment until your ${chart.authority.name} authority registers a clear somatic signal.")
                appendLine("2. The Real Question Underneath: Which option respects your ${chart.type.strategyShort} rhythm without compensating for open-center pressure ($openCenters)?")
                appendLine("3. Alignment & Trade-Off: Choosing alignment protects sustainable energy, while the alternative may offer faster short-term relief at a higher recovery cost.")
                appendLine("4. Minimum Reversible Experiment: Test the smaller, reversible slice of your leading option for 48 hours and log the outcome in the Lab.")
            }
        }

        delay(180L)
        emit(sampleResponse.trim())
    }

    override suspend fun synthesizeSelfManual(
        chart: CalculatedChart,
        nextVersion: Int,
        transcript: String,
    ): DraftSelfManual {
        delay(200L)
        val openCenters = chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None" }
        val definedChannels = chart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None" }
        return DraftSelfManual(
            version = nextVersion,
            title = "[Sample Draft] ${chart.input.name} Self-Manual V$nextVersion",
            valueHierarchy = "Sample placeholder (enable Firebase for live Gemini synthesis):\n1. Honoring ${chart.authority.name} authority timing.\n2. Protecting energy around open centers ($openCenters).\n3. Expressing ${chart.profile.code} (${chart.profile.name}) craft authentically.",
            decisionPrinciples = "1. Apply ${chart.type.strategyShort} before high-stakes commitments.\n2. Distinguish real energetic pull from borrowed urgency.\n3. Verify insights via reversible 48-hour experiments.",
            coreTension = "Balancing defined channel momentum ($definedChannels) with open-center receptivity ($openCenters).",
            operatingQuestions = "- Am I deciding from ${chart.authority.name} clarity or external pressure?\n- What recurring cost am I actually willing to pay here?\n- What evidence in 72 hours would disconfirm this choice?",
            fullMarkdown = buildString {
                appendLine("# [Sample Draft — Live AI Requires Firebase] ${chart.input.name} Self-Manual V$nextVersion")
                appendLine()
                appendLine("> Notice: This draft was generated locally as a sample placeholder because Firebase AI Logic is not enabled.")
                appendLine()
                appendLine("## Core Mechanics")
                appendLine("- **Type**: ${chart.type.name} (${chart.type.strategyShort})")
                appendLine("- **Inner Authority**: ${chart.authority.name}")
                appendLine("- **Profile**: ${chart.profile.code} (${chart.profile.name})")
                appendLine("- **Incarnation Cross**: ${chart.incarnationCross.formatted}")
                appendLine()
                appendLine("## Non-Diagnostic Framing")
                appendLine("This personal reflection artifact is for self-inquiry and testable experiments only.")
            },
        )
    }

    override suspend fun distillResonanceProfile(
        chart: CalculatedChart,
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
        activeManual: SelfManualProfile?,
        transcript: String,
    ): ResonanceDistilledDraft {
        delay(180L)
        val channels = chart.definedChannels.joinToString { it.name }.ifEmpty { chart.type.name }
        val openCenters = chart.undefinedCenters.take(3).joinToString { it.displayName }.ifEmpty { "balanced perspective" }
        return ResonanceDistilledDraft(
            locationCity = chart.input.placeLabel.orEmpty(),
            goalsAndDreams = "[Sample] Living the ${chart.incarnationCross.name} theme through ${chart.type.strategyShort} and testable experiments.",
            energeticOffering = "[Sample] ${chart.type.name} (${chart.profile.code}) strength through $channels.",
            seekingSupport = "[Sample] Grounded reflection and collaborative perspective around $openCenters.",
        )
    }
}
