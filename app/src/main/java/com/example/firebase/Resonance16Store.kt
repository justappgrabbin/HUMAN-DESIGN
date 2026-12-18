package com.example.firebase

import android.content.Context
import com.example.engine.CultivationLayer
import com.example.engine.EvidenceProgressionState
import com.example.engine.R16WorkflowsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class EmotionalWaveLogEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val waveLevel: Int, // -3 (low) .. +3 (high)
    val note: String,
    val contextTag: String,
)

data class ConditioningAuditEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val centerName: String,
    val triggerNote: String,
    val bodyResponse: String,
    val boundaryShift: String,
)

data class PhsExperimentEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val focusDomain: String, // "Determination" | "Environment" | "Cognition" | "Motivation"
    val protocolNote: String,
    val observedDigestiveOrFocusResponse: String,
)

data class DecisionDeliberationRecord(
    val id: String,
    val chartId: String,
    val createdAtMs: Long,
    val issueTitle: String,
    val optionA: String,
    val optionB: String,
    val chosenDirection: String,
    val reversibilityNote: String,
    val outcomeStatus: String, // "Pending Review" | "Confirmed Helpful" | "Mixed" | "Regret / Reversed"
    val outcomeNotes: String,
)

data class CultivationProfile(
    val northStar: String = "",
    val quarterGoal: String = "",
    val currentPattern: String = "",
    val riskSignal: String = "",
    val soundingBoard: String = "",
    val enabled: Boolean = false,
    val initialLayer: Int = 2,
)

data class CultivationTrialEntry(
    val id: String,
    val layer: CultivationLayer,
    val optionA: String,
    val optionB: String,
    val outcomeNote: String,
    val createdAtMs: Long,
)

data class DailyCheckInEntry(
    val id: String,
    val chartId: String,
    val logDate: String, // YYYY-MM-DD (unique per chartId + date)
    val resonanceScore: Int, // 0..4
    val moodScore: Int, // 0..4
    val note: String,
    val selectedTags: List<String>,
    val updatedAtMs: Long,
)

data class EndeavorEntry(
    val id: String,
    val chartId: String,
    val title: String,
    val domain: String,
    val purpose: String,
    val nextAction: String,
    val milestone: String,
    val reviewDate: String,
    val completed: Boolean,
    val createdAtMs: Long,
)

data class PlayableExperimentEntry(
    val id: String,
    val chartId: String,
    val title: String,
    val source: String, // "AutoMind 6D" | "Cultivation Practice" | "Manual"
    val predictionStatement: String,
    val optionA: String,
    val optionB: String,
    val targetOption: String,
    val prompts: List<String>,
    val rounds: Int,
    val choices: List<String>,
    val status: String, // "Sealed" | "Supported" | "Contradicted" | "Inconclusive"
    val observedProportion: Double?,
    val outcomeSummary: String,
    val layerNumber: Int?,
    val createdAtMs: Long,
)

data class CultivationCycleEntry(
    val id: String,
    val chartId: String,
    val triggerSource: String,
    val layerNumber: Int,
    val status: String,
    val rationale: String,
    val predictionId: String?,
    val createdAtMs: Long,
)

data class SageCoachSessionEntry(
    val id: String,
    val chartId: String,
    val skillId: String, // "career" | "startup" | "crisis" | "spiritual"
    val title: String,
    val answers: List<String>,
    val createdAtMs: Long,
)

data class StellarExperimentEntry(
    val id: String,
    val systemId: String,
    val title: String,
    val question: String,
    val hypothesis: String,
    val program: String,
    val createdAtMs: Long,
)

data class StellarObservationEntry(
    val id: String,
    val experimentId: String,
    val observationText: String,
    val sourceLabel: String,
    val createdAtMs: Long,
)

data class StellarFindingEntry(
    val id: String,
    val systemId: String,
    val statement: String,
    val evidenceState: EvidenceProgressionState,
    val verificationNote: String,
    val updatedAtMs: Long,
    val experimentId: String? = null,
    val reviewedPublic: Boolean = false,
)

data class ResidentExtensionEntry(
    val id: String,
    val name: String,
    val kind: String, // "lab" | "app" | "game" | "functionality" | "activity"
    val description: String,
    val launchUrl: String,
    val assessmentPrompt: String,
    val enabled: Boolean,
    val builtin: Boolean,
    val createdAtMs: Long,
)

data class AssessmentSettings(
    val enabled: Boolean = false,
    val assessmentTimeHhMm: String = "18:00",
    val extensionId: String = "stellar-lab",
    val updatedAtMs: Long = 0L,
)

data class AssessmentRecordEntry(
    val id: String,
    val extensionId: String,
    val extensionName: String,
    val scheduledDate: String, // YYYY-MM-DD
    val response: String,
    val createdAtMs: Long,
)

data class Resonance16Snapshot(
    val mechanicNotes: Map<String, String> = emptyMap(), // key e.g. "gate:41", "channel:1-8", "variable:D"
    val emotionalWaveLogs: List<EmotionalWaveLogEntry> = emptyList(),
    val conditioningAudits: List<ConditioningAuditEntry> = emptyList(),
    val phsLogs: List<PhsExperimentEntry> = emptyList(),
    val deliberations: List<DecisionDeliberationRecord> = emptyList(),
    val cultivationProfile: CultivationProfile = CultivationProfile(),
    val cultivationTrials: List<CultivationTrialEntry> = emptyList(),
    val stellarFindings: List<StellarFindingEntry> = emptyList(),
    // Additive r1.6 collections
    val dailyCheckIns: List<DailyCheckInEntry> = emptyList(),
    val endeavors: List<EndeavorEntry> = emptyList(),
    val playableExperiments: List<PlayableExperimentEntry> = emptyList(),
    val cultivationCycles: List<CultivationCycleEntry> = emptyList(),
    val coachSessions: List<SageCoachSessionEntry> = emptyList(),
    val stellarExperiments: List<StellarExperimentEntry> = emptyList(),
    val stellarObservations: List<StellarObservationEntry> = emptyList(),
    val extensions: List<ResidentExtensionEntry> = listOf(BUILTIN_STELLAR_EXTENSION),
    val assessmentSettings: AssessmentSettings = AssessmentSettings(),
    val assessmentRecords: List<AssessmentRecordEntry> = emptyList(),
) {
    companion object {
        val BUILTIN_STELLAR_EXTENSION = ResidentExtensionEntry(
            id = "stellar-lab",
            name = "Stellar Proximology Lab",
            kind = "lab",
            description = "Native experiments, independent observations, reviewed findings, evidence states, and 7-system registry.",
            launchUrl = "",
            assessmentPrompt = "What did you observe in Stellar Lab today, and what evidence supports it?",
            enabled = true,
            builtin = true,
            createdAtMs = 0L,
        )
    }
}

/**
 * Local JSON persistence store for all advanced HD self-exploration logs, per-mechanic notes,
 * Decision Cabinet deliberations, MyLife 6-Layer OS Cultivation, Playable Experiences,
 * Daily Check-Ins, Sage Coach Workflows, Stellar Lab provenance entries, Resident Extensions,
 * and Daily Local-Time App Assessments.
 */
class Resonance16Store(context: Context) {
    private val file = File(context.applicationContext.filesDir, "resonance16_store.json")
    private val lock = Any()
    private val _state = MutableStateFlow(load())
    val stateFlow: StateFlow<Resonance16Snapshot> = _state.asStateFlow()

    fun saveMechanicNote(key: String, note: String) {
        mutate { snap ->
            val updated = snap.mechanicNotes.toMutableMap()
            val trimmed = note.trim().take(2000)
            if (trimmed.isEmpty()) updated.remove(key) else updated[key] = trimmed
            snap.copy(mechanicNotes = updated)
        }
    }

    fun addEmotionalWaveLog(chartId: String, waveLevel: Int, note: String, contextTag: String) {
        val entry = EmotionalWaveLogEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            waveLevel = waveLevel.coerceIn(-3, 3),
            note = note.trim().take(500),
            contextTag = contextTag.trim().take(80),
        )
        mutate { it.copy(emotionalWaveLogs = listOf(entry) + it.emotionalWaveLogs) }
    }

    fun deleteEmotionalWaveLog(id: String) {
        mutate { it.copy(emotionalWaveLogs = it.emotionalWaveLogs.filterNot { e -> e.id == id }) }
    }

    fun addConditioningAudit(chartId: String, centerName: String, triggerNote: String, bodyResponse: String, boundaryShift: String) {
        val entry = ConditioningAuditEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            centerName = centerName.trim().take(60),
            triggerNote = triggerNote.trim().take(400),
            bodyResponse = bodyResponse.trim().take(400),
            boundaryShift = boundaryShift.trim().take(400),
        )
        mutate { it.copy(conditioningAudits = listOf(entry) + it.conditioningAudits) }
    }

    fun deleteConditioningAudit(id: String) {
        mutate { it.copy(conditioningAudits = it.conditioningAudits.filterNot { e -> e.id == id }) }
    }

    fun addPhsLog(chartId: String, focusDomain: String, protocolNote: String, responseNote: String) {
        val entry = PhsExperimentEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            focusDomain = focusDomain.trim().take(40),
            protocolNote = protocolNote.trim().take(400),
            observedDigestiveOrFocusResponse = responseNote.trim().take(500),
        )
        mutate { it.copy(phsLogs = listOf(entry) + it.phsLogs) }
    }

    fun saveDecisionDeliberation(
        chartId: String,
        issueTitle: String,
        optionA: String,
        optionB: String,
        chosenDirection: String,
        reversibilityNote: String,
    ) {
        val entry = DecisionDeliberationRecord(
            id = newId(),
            chartId = chartId,
            createdAtMs = System.currentTimeMillis(),
            issueTitle = issueTitle.trim().take(200),
            optionA = optionA.trim().take(300),
            optionB = optionB.trim().take(300),
            chosenDirection = chosenDirection.trim().take(200),
            reversibilityNote = reversibilityNote.trim().take(300),
            outcomeStatus = "Pending Review",
            outcomeNotes = "",
        )
        mutate { it.copy(deliberations = listOf(entry) + it.deliberations) }
    }

    fun updateDeliberationOutcome(id: String, status: String, notes: String) {
        mutate { snap ->
            snap.copy(
                deliberations = snap.deliberations.map { d ->
                    if (d.id != id) d else d.copy(outcomeStatus = status, outcomeNotes = notes.trim().take(600))
                }
            )
        }
    }

    fun saveCultivationProfile(profile: CultivationProfile, chartId: String = "default") {
        val wasEnabled = _state.value.cultivationProfile.enabled
        mutate { it.copy(cultivationProfile = profile) }
        if (profile.enabled) {
            val trigger = if (!wasEnabled) "cultivation-enabled" else "profile-updated"
            triggerCultivationCycle(chartId, trigger)
        }
    }

    fun triggerCultivationCycle(chartId: String, triggerSource: String): CultivationCycleEntry {
        val snap = _state.value
        val profile = snap.cultivationProfile
        val layerEnum = CultivationLayer.entries.getOrElse((profile.initialLayer - 1).coerceIn(0, 5)) { CultivationLayer.CRISIS_OS }
        val proto = R16WorkflowsEngine.protocolForLayer(layerEnum)

        val existingOpen = snap.playableExperiments.firstOrNull {
            it.chartId == chartId && it.source == "Cultivation Practice" && it.status == "Sealed"
        }
        val latestCompleted = snap.playableExperiments.firstOrNull {
            it.chartId == chartId && it.source == "Cultivation Practice" && it.status != "Sealed"
        }

        if (existingOpen != null && triggerSource == "profile-updated") {
            val cycle = CultivationCycleEntry(
                id = newId(),
                chartId = chartId,
                triggerSource = triggerSource,
                layerNumber = proto.layerNumber,
                status = "active_prediction_retained",
                rationale = "Retained active sealed prediction '${existingOpen.title}' for observation before issuing a new dose.",
                predictionId = existingOpen.id,
                createdAtMs = System.currentTimeMillis(),
            )
            mutate { it.copy(cultivationCycles = listOf(cycle) + it.cultivationCycles) }
            return cycle
        }

        val target = if (latestCompleted?.status == "Contradicted") {
            R16WorkflowsEngine.flipTargetOnContradiction(proto, latestCompleted.targetOption)
        } else {
            proto.defaultTarget
        }
        val statement = "In this 3-response session only, resident will choose '$target' at least twice (>= 0.67)."
        val sealed = PlayableExperimentEntry(
            id = newId(),
            chartId = chartId,
            title = "MyLife L${proto.layerNumber} · ${proto.protocolTitle}",
            source = "Cultivation Practice",
            predictionStatement = statement,
            optionA = proto.defaultTarget,
            optionB = proto.alternativeOption,
            targetOption = target,
            prompts = proto.prompts,
            rounds = 3,
            choices = emptyList(),
            status = "Sealed",
            observedProportion = null,
            outcomeSummary = "",
            layerNumber = proto.layerNumber,
            createdAtMs = System.currentTimeMillis(),
        )
        val reason = if (latestCompleted?.status == "Contradicted") {
            "Prior practice expectation was contradicted; switched next hypothesis to '$target'."
        } else {
            "Seeded L${proto.layerNumber} (${proto.layer.title}) 3-round observation session from profile & daily evidence."
        }
        val cycle = CultivationCycleEntry(
            id = newId(),
            chartId = chartId,
            triggerSource = triggerSource,
            layerNumber = proto.layerNumber,
            status = "prediction_seeded",
            rationale = reason,
            predictionId = sealed.id,
            createdAtMs = System.currentTimeMillis(),
        )
        mutate {
            it.copy(
                playableExperiments = listOf(sealed) + it.playableExperiments,
                cultivationCycles = listOf(cycle) + it.cultivationCycles,
            )
        }
        return cycle
    }

    fun sealPlayableExperiment(
        chartId: String,
        title: String,
        source: String,
        predictionStatement: String,
        optionA: String,
        optionB: String,
        targetOption: String,
        prompts: List<String>,
        rounds: Int = 3,
        layerNumber: Int? = null,
    ): PlayableExperimentEntry {
        val cleanPrompts = prompts.ifEmpty {
            List(rounds.coerceIn(1, 5)) { r ->
                "Round ${r + 1}: On '$title', which response matched your actual observation?"
            }
        }
        val entry = PlayableExperimentEntry(
            id = newId(),
            chartId = chartId,
            title = title.trim().take(180),
            source = source.trim().take(60),
            predictionStatement = predictionStatement.trim().take(500),
            optionA = optionA.trim().take(240),
            optionB = optionB.trim().take(240),
            targetOption = targetOption.trim().take(240),
            prompts = cleanPrompts,
            rounds = rounds.coerceIn(1, 5),
            choices = emptyList(),
            status = "Sealed",
            observedProportion = null,
            outcomeSummary = "",
            layerNumber = layerNumber,
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(playableExperiments = listOf(entry) + it.playableExperiments) }
        return entry
    }

    fun completePlayableExperiment(experimentId: String, choices: List<String>): PlayableExperimentEntry? {
        val targetExp = _state.value.playableExperiments.firstOrNull { it.id == experimentId } ?: return null
        val outcome = R16WorkflowsEngine.evaluatePlaySession(
            targetOption = targetExp.targetOption,
            operator = ">=",
            expectedValue = 2.0 / 3.0,
            expectedRounds = targetExp.rounds,
            choices = choices,
        )
        val updated = targetExp.copy(
            choices = choices,
            status = outcome.status,
            observedProportion = outcome.observedProportion,
            outcomeSummary = outcome.summary,
        )
        mutate { snap ->
            snap.copy(
                playableExperiments = snap.playableExperiments.map { if (it.id == experimentId) updated else it }
            )
        }
        if (updated.source == "Cultivation Practice" && _state.value.cultivationProfile.enabled) {
            triggerCultivationCycle(updated.chartId, "observed-outcome")
        }
        return updated
    }

    fun saveDailyCheckIn(
        chartId: String,
        logDate: String,
        resonanceScore: Int,
        moodScore: Int,
        note: String,
        tags: List<String>,
    ): DailyCheckInEntry {
        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val entry = DailyCheckInEntry(
            id = newId(),
            chartId = chartId,
            logDate = logDate.trim(),
            resonanceScore = resonanceScore.coerceIn(0, 4),
            moodScore = moodScore.coerceIn(0, 4),
            note = note.trim().take(1500),
            selectedTags = cleanTags,
            updatedAtMs = System.currentTimeMillis(),
        )
        mutate { snap ->
            val filtered = snap.dailyCheckIns.filterNot { it.chartId == chartId && it.logDate == entry.logDate }
            snap.copy(dailyCheckIns = (listOf(entry) + filtered).sortedByDescending { it.logDate })
        }
        return entry
    }

    fun addEndeavor(
        chartId: String,
        title: String,
        domain: String,
        purpose: String,
        nextAction: String,
        milestone: String,
        reviewDate: String,
    ): EndeavorEntry {
        val entry = EndeavorEntry(
            id = newId(),
            chartId = chartId,
            title = title.trim().take(200),
            domain = domain.trim().ifBlank { "project" },
            purpose = purpose.trim().take(600),
            nextAction = nextAction.trim().take(400),
            milestone = milestone.trim().take(240),
            reviewDate = reviewDate.trim().take(32),
            completed = false,
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(endeavors = listOf(entry) + it.endeavors) }
        return entry
    }

    fun toggleEndeavorCompleted(id: String) {
        mutate { snap ->
            snap.copy(
                endeavors = snap.endeavors.map { if (it.id == id) it.copy(completed = !it.completed) else it }
            )
        }
    }

    fun addCultivationTrial(layer: CultivationLayer, optionA: String, optionB: String, outcomeNote: String) {
        val entry = CultivationTrialEntry(
            id = newId(),
            layer = layer,
            optionA = optionA.trim().take(300),
            optionB = optionB.trim().take(300),
            outcomeNote = outcomeNote.trim().take(400),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(cultivationTrials = listOf(entry) + it.cultivationTrials) }
    }

    fun saveCoachSession(chartId: String, skillId: String, title: String, answers: List<String>): SageCoachSessionEntry {
        val entry = SageCoachSessionEntry(
            id = newId(),
            chartId = chartId,
            skillId = skillId,
            title = title.trim().take(120),
            answers = answers.map { it.trim().take(1000) },
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(coachSessions = listOf(entry) + it.coachSessions) }
        return entry
    }

    fun addStellarExperiment(
        systemId: String,
        title: String,
        question: String,
        hypothesis: String,
        program: String = "Stellar Proximology",
    ): StellarExperimentEntry {
        val entry = StellarExperimentEntry(
            id = newId(),
            systemId = systemId,
            title = title.trim().take(200),
            question = question.trim().take(1000),
            hypothesis = hypothesis.trim().take(1000),
            program = program.trim().ifBlank { "Stellar Proximology" }.take(120),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(stellarExperiments = listOf(entry) + it.stellarExperiments) }
        return entry
    }

    fun addStellarObservation(experimentId: String, observationText: String, sourceLabel: String = "resident"): StellarObservationEntry {
        val entry = StellarObservationEntry(
            id = newId(),
            experimentId = experimentId,
            observationText = observationText.trim().take(1500),
            sourceLabel = sourceLabel.trim().take(80),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(stellarObservations = listOf(entry) + it.stellarObservations) }
        return entry
    }

    fun addStellarFinding(
        systemId: String,
        statement: String,
        verificationNote: String,
        evidenceState: EvidenceProgressionState = EvidenceProgressionState.PREDICTED,
        experimentId: String? = null,
        reviewedPublic: Boolean = false,
    ) {
        val entry = StellarFindingEntry(
            id = newId(),
            systemId = systemId,
            statement = statement.trim().take(400),
            evidenceState = evidenceState,
            verificationNote = verificationNote.trim().take(400),
            updatedAtMs = System.currentTimeMillis(),
            experimentId = experimentId,
            reviewedPublic = reviewedPublic,
        )
        mutate { it.copy(stellarFindings = listOf(entry) + it.stellarFindings) }
    }

    fun advanceStellarFindingState(id: String) {
        mutate { snap ->
            snap.copy(
                stellarFindings = snap.stellarFindings.map { f ->
                    if (f.id != id) f else f.copy(evidenceState = f.evidenceState.next(), updatedAtMs = System.currentTimeMillis())
                }
            )
        }
    }

    fun addResidentExtension(
        name: String,
        kind: String,
        description: String,
        launchUrl: String,
        assessmentPrompt: String,
    ): Result<ResidentExtensionEntry> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Extension name is required"))
        val cleanKind = kind.trim().lowercase()
        if (cleanKind !in setOf("app", "game", "functionality", "activity")) {
            return Result.failure(IllegalArgumentException("Unknown extension kind"))
        }
        val validatedUrl = R16WorkflowsEngine.validateExtensionUrl(launchUrl).getOrElse {
            return Result.failure(it)
        }
        val entry = ResidentExtensionEntry(
            id = newId(),
            name = cleanName.take(120),
            kind = cleanKind,
            description = description.trim().take(600),
            launchUrl = validatedUrl,
            assessmentPrompt = assessmentPrompt.trim().ifBlank { "What did you notice while using $cleanName?" }.take(500),
            enabled = true,
            builtin = false,
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(extensions = it.extensions + entry) }
        return Result.success(entry)
    }

    fun setExtensionEnabled(extensionId: String, enabled: Boolean): Boolean {
        if (extensionId == "stellar-lab") return false
        mutate { snap ->
            snap.copy(
                extensions = snap.extensions.map { if (it.id == extensionId) it.copy(enabled = enabled) else it }
            )
        }
        return true
    }

    fun saveAssessmentSettings(enabled: Boolean, timeHhMm: String, extensionId: String): Result<AssessmentSettings> {
        val cleanTime = timeHhMm.trim()
        if (!Regex("""^([01]\d|2[0-3]):[0-5]\d$""").matches(cleanTime)) {
            return Result.failure(IllegalArgumentException("Time must be 24-hour HH:MM (e.g. 18:00)"))
        }
        val next = AssessmentSettings(
            enabled = enabled,
            assessmentTimeHhMm = cleanTime,
            extensionId = extensionId,
            updatedAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(assessmentSettings = next) }
        return Result.success(next)
    }

    fun recordAssessmentResponse(
        extensionId: String,
        scheduledDate: String,
        responseText: String,
    ): Result<AssessmentRecordEntry> {
        val snap = _state.value
        val ext = snap.extensions.firstOrNull { it.id == extensionId }
            ?: return Result.failure(IllegalArgumentException("Extension not found"))
        if (snap.assessmentRecords.any { it.extensionId == extensionId && it.scheduledDate == scheduledDate }) {
            return Result.failure(IllegalArgumentException("Assessment already recorded for '${ext.name}' on $scheduledDate"))
        }
        val cleanResponse = responseText.trim()
        if (cleanResponse.isEmpty()) return Result.failure(IllegalArgumentException("Enter your observation before storing"))
        val entry = AssessmentRecordEntry(
            id = newId(),
            extensionId = ext.id,
            extensionName = ext.name,
            scheduledDate = scheduledDate,
            response = cleanResponse.take(2000),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(assessmentRecords = listOf(entry) + it.assessmentRecords) }
        return Result.success(entry)
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)

    private fun mutate(transform: (Resonance16Snapshot) -> Resonance16Snapshot) {
        synchronized(lock) {
            val next = transform(_state.value)
            _state.value = next
            save(next)
        }
    }

    private fun load(): Resonance16Snapshot = runCatching {
        if (!file.exists()) return Resonance16Snapshot()
        val root = JSONObject(file.readText())
        val notesObj = root.optJSONObject("mechanicNotes") ?: JSONObject()
        val notes = buildMap<String, String> {
            val keys = notesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, notesObj.getString(k))
            }
        }
        val waveArr = root.optJSONArray("emotionalWaveLogs") ?: JSONArray()
        val waves = (0 until waveArr.length()).map { i ->
            val o = waveArr.getJSONObject(i)
            EmotionalWaveLogEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                waveLevel = o.optInt("waveLevel", 0),
                note = o.optString("note", ""),
                contextTag = o.optString("contextTag", ""),
            )
        }
        val condArr = root.optJSONArray("conditioningAudits") ?: JSONArray()
        val conds = (0 until condArr.length()).map { i ->
            val o = condArr.getJSONObject(i)
            ConditioningAuditEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                centerName = o.optString("centerName", ""),
                triggerNote = o.optString("triggerNote", ""),
                bodyResponse = o.optString("bodyResponse", ""),
                boundaryShift = o.optString("boundaryShift", ""),
            )
        }
        val phsArr = root.optJSONArray("phsLogs") ?: JSONArray()
        val phs = (0 until phsArr.length()).map { i ->
            val o = phsArr.getJSONObject(i)
            PhsExperimentEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                focusDomain = o.optString("focusDomain", "Determination"),
                protocolNote = o.optString("protocolNote", ""),
                observedDigestiveOrFocusResponse = o.optString("observedDigestiveOrFocusResponse", ""),
            )
        }
        val delArr = root.optJSONArray("deliberations") ?: JSONArray()
        val dels = (0 until delArr.length()).map { i ->
            val o = delArr.getJSONObject(i)
            DecisionDeliberationRecord(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
                issueTitle = o.optString("issueTitle", ""),
                optionA = o.optString("optionA", ""),
                optionB = o.optString("optionB", ""),
                chosenDirection = o.optString("chosenDirection", ""),
                reversibilityNote = o.optString("reversibilityNote", ""),
                outcomeStatus = o.optString("outcomeStatus", "Pending Review"),
                outcomeNotes = o.optString("outcomeNotes", ""),
            )
        }
        val cpObj = root.optJSONObject("cultivationProfile")
        val cp = if (cpObj != null) CultivationProfile(
            northStar = cpObj.optString("northStar", ""),
            quarterGoal = cpObj.optString("quarterGoal", ""),
            currentPattern = cpObj.optString("currentPattern", ""),
            riskSignal = cpObj.optString("riskSignal", ""),
            soundingBoard = cpObj.optString("soundingBoard", ""),
            enabled = cpObj.optBoolean("enabled", false),
            initialLayer = cpObj.optInt("initialLayer", 2),
        ) else CultivationProfile()

        val ctArr = root.optJSONArray("cultivationTrials") ?: JSONArray()
        val cts = (0 until ctArr.length()).map { i ->
            val o = ctArr.getJSONObject(i)
            CultivationTrialEntry(
                id = o.getString("id"),
                layer = runCatching { CultivationLayer.valueOf(o.optString("layer", "BODY_OS")) }.getOrDefault(CultivationLayer.BODY_OS),
                optionA = o.optString("optionA", ""),
                optionB = o.optString("optionB", ""),
                outcomeNote = o.optString("outcomeNote", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }
        val sfArr = root.optJSONArray("stellarFindings") ?: JSONArray()
        val sfs = (0 until sfArr.length()).map { i ->
            val o = sfArr.getJSONObject(i)
            StellarFindingEntry(
                id = o.getString("id"),
                systemId = o.optString("systemId", "stellar_proximology"),
                statement = o.optString("statement", ""),
                evidenceState = runCatching { EvidenceProgressionState.valueOf(o.optString("evidenceState", "PREDICTED")) }.getOrDefault(EvidenceProgressionState.PREDICTED),
                verificationNote = o.optString("verificationNote", ""),
                updatedAtMs = o.optLong("updatedAtMs", 0L),
                experimentId = o.optString("experimentId").takeIf { it.isNotBlank() },
                reviewedPublic = o.optBoolean("reviewedPublic", false),
            )
        }

        val dailyArr = root.optJSONArray("dailyCheckIns") ?: JSONArray()
        val dailies = (0 until dailyArr.length()).map { i ->
            val o = dailyArr.getJSONObject(i)
            val tagsA = o.optJSONArray("selectedTags") ?: JSONArray()
            DailyCheckInEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                logDate = o.optString("logDate", ""),
                resonanceScore = o.optInt("resonanceScore", 2),
                moodScore = o.optInt("moodScore", 2),
                note = o.optString("note", ""),
                selectedTags = (0 until tagsA.length()).map { tagsA.getString(it) },
                updatedAtMs = o.optLong("updatedAtMs", 0L),
            )
        }

        val endArr = root.optJSONArray("endeavors") ?: JSONArray()
        val ends = (0 until endArr.length()).map { i ->
            val o = endArr.getJSONObject(i)
            EndeavorEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                title = o.optString("title", ""),
                domain = o.optString("domain", "project"),
                purpose = o.optString("purpose", ""),
                nextAction = o.optString("nextAction", ""),
                milestone = o.optString("milestone", ""),
                reviewDate = o.optString("reviewDate", ""),
                completed = o.optBoolean("completed", false),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val playArr = root.optJSONArray("playableExperiments") ?: JSONArray()
        val plays = (0 until playArr.length()).map { i ->
            val o = playArr.getJSONObject(i)
            val pA = o.optJSONArray("prompts") ?: JSONArray()
            val cA = o.optJSONArray("choices") ?: JSONArray()
            PlayableExperimentEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                title = o.optString("title", ""),
                source = o.optString("source", "Manual"),
                predictionStatement = o.optString("predictionStatement", ""),
                optionA = o.optString("optionA", ""),
                optionB = o.optString("optionB", ""),
                targetOption = o.optString("targetOption", ""),
                prompts = (0 until pA.length()).map { pA.getString(it) },
                rounds = o.optInt("rounds", 3),
                choices = (0 until cA.length()).map { cA.getString(it) },
                status = o.optString("status", "Sealed"),
                observedProportion = if (o.has("observedProportion") && !o.isNull("observedProportion")) o.getDouble("observedProportion") else null,
                outcomeSummary = o.optString("outcomeSummary", ""),
                layerNumber = if (o.has("layerNumber") && !o.isNull("layerNumber")) o.getInt("layerNumber") else null,
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val cycArr = root.optJSONArray("cultivationCycles") ?: JSONArray()
        val cycs = (0 until cycArr.length()).map { i ->
            val o = cycArr.getJSONObject(i)
            CultivationCycleEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                triggerSource = o.optString("triggerSource", ""),
                layerNumber = o.optInt("layerNumber", 1),
                status = o.optString("status", ""),
                rationale = o.optString("rationale", ""),
                predictionId = o.optString("predictionId").takeIf { it.isNotBlank() },
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val coachArr = root.optJSONArray("coachSessions") ?: JSONArray()
        val coaches = (0 until coachArr.length()).map { i ->
            val o = coachArr.getJSONObject(i)
            val ansA = o.optJSONArray("answers") ?: JSONArray()
            SageCoachSessionEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                skillId = o.optString("skillId", "career"),
                title = o.optString("title", ""),
                answers = (0 until ansA.length()).map { ansA.getString(it) },
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val seArr = root.optJSONArray("stellarExperiments") ?: JSONArray()
        val ses = (0 until seArr.length()).map { i ->
            val o = seArr.getJSONObject(i)
            StellarExperimentEntry(
                id = o.getString("id"),
                systemId = o.optString("systemId", "stellar_proximology"),
                title = o.optString("title", ""),
                question = o.optString("question", ""),
                hypothesis = o.optString("hypothesis", ""),
                program = o.optString("program", "Stellar Proximology"),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val soArr = root.optJSONArray("stellarObservations") ?: JSONArray()
        val sos = (0 until soArr.length()).map { i ->
            val o = soArr.getJSONObject(i)
            StellarObservationEntry(
                id = o.getString("id"),
                experimentId = o.optString("experimentId", ""),
                observationText = o.optString("observationText", ""),
                sourceLabel = o.optString("sourceLabel", "resident"),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val extArr = root.optJSONArray("extensions") ?: JSONArray()
        val customExts = (0 until extArr.length()).mapNotNull { i ->
            val o = extArr.getJSONObject(i)
            val id = o.getString("id")
            if (id == "stellar-lab") null else ResidentExtensionEntry(
                id = id,
                name = o.optString("name", ""),
                kind = o.optString("kind", "app"),
                description = o.optString("description", ""),
                launchUrl = o.optString("launchUrl", ""),
                assessmentPrompt = o.optString("assessmentPrompt", ""),
                enabled = o.optBoolean("enabled", true),
                builtin = false,
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        val setObj = root.optJSONObject("assessmentSettings")
        val settings = if (setObj != null) AssessmentSettings(
            enabled = setObj.optBoolean("enabled", false),
            assessmentTimeHhMm = setObj.optString("assessmentTimeHhMm", "18:00"),
            extensionId = setObj.optString("extensionId", "stellar-lab"),
            updatedAtMs = setObj.optLong("updatedAtMs", 0L),
        ) else AssessmentSettings()

        val recArr = root.optJSONArray("assessmentRecords") ?: JSONArray()
        val recs = (0 until recArr.length()).map { i ->
            val o = recArr.getJSONObject(i)
            AssessmentRecordEntry(
                id = o.getString("id"),
                extensionId = o.optString("extensionId", ""),
                extensionName = o.optString("extensionName", ""),
                scheduledDate = o.optString("scheduledDate", ""),
                response = o.optString("response", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }

        Resonance16Snapshot(
            mechanicNotes = notes,
            emotionalWaveLogs = waves,
            conditioningAudits = conds,
            phsLogs = phs,
            deliberations = dels,
            cultivationProfile = cp,
            cultivationTrials = cts,
            stellarFindings = sfs,
            dailyCheckIns = dailies,
            endeavors = ends,
            playableExperiments = plays,
            cultivationCycles = cycs,
            coachSessions = coaches,
            stellarExperiments = ses,
            stellarObservations = sos,
            extensions = listOf(Resonance16Snapshot.BUILTIN_STELLAR_EXTENSION) + customExts,
            assessmentSettings = settings,
            assessmentRecords = recs,
        )
    }.getOrDefault(Resonance16Snapshot())

    private fun save(snap: Resonance16Snapshot) {
        val root = JSONObject()
        root.put("mechanicNotes", JSONObject().apply {
            snap.mechanicNotes.forEach { (k, v) -> put(k, v) }
        })
        root.put("emotionalWaveLogs", JSONArray().apply {
            snap.emotionalWaveLogs.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("waveLevel", e.waveLevel); put("note", e.note); put("contextTag", e.contextTag)
                })
            }
        })
        root.put("conditioningAudits", JSONArray().apply {
            snap.conditioningAudits.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("centerName", e.centerName); put("triggerNote", e.triggerNote)
                    put("bodyResponse", e.bodyResponse); put("boundaryShift", e.boundaryShift)
                })
            }
        })
        root.put("phsLogs", JSONArray().apply {
            snap.phsLogs.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("focusDomain", e.focusDomain); put("protocolNote", e.protocolNote)
                    put("observedDigestiveOrFocusResponse", e.observedDigestiveOrFocusResponse)
                })
            }
        })
        root.put("deliberations", JSONArray().apply {
            snap.deliberations.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("chartId", d.chartId); put("createdAtMs", d.createdAtMs)
                    put("issueTitle", d.issueTitle); put("optionA", d.optionA); put("optionB", d.optionB)
                    put("chosenDirection", d.chosenDirection); put("reversibilityNote", d.reversibilityNote)
                    put("outcomeStatus", d.outcomeStatus); put("outcomeNotes", d.outcomeNotes)
                })
            }
        })
        root.put("cultivationProfile", JSONObject().apply {
            put("northStar", snap.cultivationProfile.northStar)
            put("quarterGoal", snap.cultivationProfile.quarterGoal)
            put("currentPattern", snap.cultivationProfile.currentPattern)
            put("riskSignal", snap.cultivationProfile.riskSignal)
            put("soundingBoard", snap.cultivationProfile.soundingBoard)
            put("enabled", snap.cultivationProfile.enabled)
            put("initialLayer", snap.cultivationProfile.initialLayer)
        })
        root.put("cultivationTrials", JSONArray().apply {
            snap.cultivationTrials.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("layer", t.layer.name); put("optionA", t.optionA)
                    put("optionB", t.optionB); put("outcomeNote", t.outcomeNote); put("createdAtMs", t.createdAtMs)
                })
            }
        })
        root.put("stellarFindings", JSONArray().apply {
            snap.stellarFindings.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("systemId", f.systemId); put("statement", f.statement)
                    put("evidenceState", f.evidenceState.name); put("verificationNote", f.verificationNote)
                    put("updatedAtMs", f.updatedAtMs)
                    put("experimentId", f.experimentId ?: "")
                    put("reviewedPublic", f.reviewedPublic)
                })
            }
        })
        root.put("dailyCheckIns", JSONArray().apply {
            snap.dailyCheckIns.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("chartId", d.chartId); put("logDate", d.logDate)
                    put("resonanceScore", d.resonanceScore); put("moodScore", d.moodScore)
                    put("note", d.note); put("selectedTags", JSONArray(d.selectedTags))
                    put("updatedAtMs", d.updatedAtMs)
                })
            }
        })
        root.put("endeavors", JSONArray().apply {
            snap.endeavors.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("title", e.title)
                    put("domain", e.domain); put("purpose", e.purpose); put("nextAction", e.nextAction)
                    put("milestone", e.milestone); put("reviewDate", e.reviewDate)
                    put("completed", e.completed); put("createdAtMs", e.createdAtMs)
                })
            }
        })
        root.put("playableExperiments", JSONArray().apply {
            snap.playableExperiments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("chartId", p.chartId); put("title", p.title)
                    put("source", p.source); put("predictionStatement", p.predictionStatement)
                    put("optionA", p.optionA); put("optionB", p.optionB); put("targetOption", p.targetOption)
                    put("prompts", JSONArray(p.prompts)); put("rounds", p.rounds)
                    put("choices", JSONArray(p.choices)); put("status", p.status)
                    if (p.observedProportion != null) put("observedProportion", p.observedProportion)
                    put("outcomeSummary", p.outcomeSummary)
                    if (p.layerNumber != null) put("layerNumber", p.layerNumber)
                    put("createdAtMs", p.createdAtMs)
                })
            }
        })
        root.put("cultivationCycles", JSONArray().apply {
            snap.cultivationCycles.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("chartId", c.chartId); put("triggerSource", c.triggerSource)
                    put("layerNumber", c.layerNumber); put("status", c.status); put("rationale", c.rationale)
                    put("predictionId", c.predictionId ?: ""); put("createdAtMs", c.createdAtMs)
                })
            }
        })
        root.put("coachSessions", JSONArray().apply {
            snap.coachSessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("chartId", s.chartId); put("skillId", s.skillId)
                    put("title", s.title); put("answers", JSONArray(s.answers)); put("createdAtMs", s.createdAtMs)
                })
            }
        })
        root.put("stellarExperiments", JSONArray().apply {
            snap.stellarExperiments.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("systemId", e.systemId); put("title", e.title)
                    put("question", e.question); put("hypothesis", e.hypothesis)
                    put("program", e.program); put("createdAtMs", e.createdAtMs)
                })
            }
        })
        root.put("stellarObservations", JSONArray().apply {
            snap.stellarObservations.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id); put("experimentId", o.experimentId)
                    put("observationText", o.observationText); put("sourceLabel", o.sourceLabel)
                    put("createdAtMs", o.createdAtMs)
                })
            }
        })
        root.put("extensions", JSONArray().apply {
            snap.extensions.filterNot { it.builtin }.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("name", e.name); put("kind", e.kind)
                    put("description", e.description); put("launchUrl", e.launchUrl)
                    put("assessmentPrompt", e.assessmentPrompt); put("enabled", e.enabled)
                    put("createdAtMs", e.createdAtMs)
                })
            }
        })
        root.put("assessmentSettings", JSONObject().apply {
            put("enabled", snap.assessmentSettings.enabled)
            put("assessmentTimeHhMm", snap.assessmentSettings.assessmentTimeHhMm)
            put("extensionId", snap.assessmentSettings.extensionId)
            put("updatedAtMs", snap.assessmentSettings.updatedAtMs)
        })
        root.put("assessmentRecords", JSONArray().apply {
            snap.assessmentRecords.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("extensionId", r.extensionId); put("extensionName", r.extensionName)
                    put("scheduledDate", r.scheduledDate); put("response", r.response); put("createdAtMs", r.createdAtMs)
                })
            }
        })
        file.writeText(root.toString())
    }
}
