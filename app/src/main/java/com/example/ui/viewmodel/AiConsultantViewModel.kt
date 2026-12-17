package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.engine.CalculatedChart
import com.example.engine.ResonanceMatchResult
import com.example.engine.SecondaryProgressionResult
import com.example.engine.ZodiacFrame
import com.example.firebase.AiConsultationRequest
import com.example.firebase.AiRepository
import com.example.firebase.ClaimTrial
import com.example.firebase.ConsultationMessage
import com.example.firebase.HumanDesignStore
import com.example.firebase.LocalSynthesisAiRepository
import com.example.firebase.SelfManualProfile
import com.example.firebase.StudyLibraryStore
import com.example.firebase.StudyReferenceDoc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AiConsultantViewModel"

enum class ConsultantMode(val label: String, val subtitle: String) {
    CHART_READER(
        "Chart & Multi-Frame",
        "Strict 3-layer Human Design & Draconic/Sidereal/Boolean readings grounded in your active charts and Study Library PDFs."
    ),
    LIFE_COACH(
        "Life Coach & Claims",
        "Practical weekly coaching calibrated by your Inner Authority, Science Lab hit-rates, and testable behavioral claims."
    ),
    MIMO_INTERVIEW(
        "Self-Manual Interview",
        "Mimo-inspired documentary interview exploring turning points and real trade-offs to synthesize your Personal Self-Manual."
    ),
    CHOICE_ASSISTANT(
        "Choice Assistant",
        "Structural decision analysis combining your Inner Authority with your consented Self-Manual value hierarchy."
    ),
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class DraftSelfManual(
    val version: Int,
    val title: String,
    val valueHierarchy: String,
    val decisionPrinciples: String,
    val coreTension: String,
    val operatingQuestions: String,
    val fullMarkdown: String,
)

data class ResonanceDistilledDraft(
    val locationCity: String,
    val goalsAndDreams: String,
    val energeticOffering: String,
    val seekingSupport: String,
)

data class AiConsultantUiState(
    val mode: ConsultantMode = ConsultantMode.CHART_READER,
    val messages: List<ConsultationMessage> = emptyList(),
    val streamState: AiStreamState = AiStreamState.Idle,
    val draftSelfManual: DraftSelfManual? = null,
    val isSynthesizingManual: Boolean = false,
    val draftResonanceProfile: ResonanceDistilledDraft? = null,
    val isDistillingResonance: Boolean = false,
    val savedManuals: List<SelfManualProfile> = emptyList(),
    val studyDocs: List<StudyReferenceDoc> = emptyList(),
    val claims: List<ClaimTrial> = emptyList(),
    val isAiPlaceholderMode: Boolean = true,
    val infoMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiConsultantViewModel(
    private val userId: String,
    private val repository: HumanDesignStore,
    private val studyLibrary: StudyLibraryStore,
    private val aiRepository: AiRepository = LocalSynthesisAiRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AiConsultantUiState(isAiPlaceholderMode = aiRepository.isPlaceholderMode)
    )
    val uiState: StateFlow<AiConsultantUiState> = _uiState.asStateFlow()

    private val chartIdFlow = MutableStateFlow<String?>(null)
    private var currentChart: CalculatedChart? = null
    private var currentFrameCharts: Map<ZodiacFrame, CalculatedChart> = emptyMap()
    private var currentProgression: SecondaryProgressionResult? = null

    init {
        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeConsultations(userId, cid)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(streamState = AiStreamState.Error(e.localizedMessage ?: "Failed to load messages.")) }
                }
                .collectLatest { msgs ->
                    _uiState.update { it.copy(messages = msgs) }
                }
        }

        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeSelfManuals(userId, cid)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collectLatest { manuals ->
                    _uiState.update { it.copy(savedManuals = manuals) }
                }
        }

        viewModelScope.launch {
            try {
                studyLibrary.docsFlow.collectLatest { docs ->
                    _uiState.update { it.copy(studyDocs = docs) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else studyLibrary.observeClaims(cid)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collectLatest { claims ->
                    _uiState.update { it.copy(claims = claims) }
                }
        }
    }

    fun bindChart(
        chartId: String?,
        chart: CalculatedChart?,
        frameCharts: Map<ZodiacFrame, CalculatedChart> = emptyMap(),
        progression: SecondaryProgressionResult? = null,
    ) {
        currentChart = chart
        currentFrameCharts = frameCharts
        currentProgression = progression
        if (chartId != chartIdFlow.value) {
            chartIdFlow.value = chartId
            _uiState.update { it.copy(draftSelfManual = null, streamState = AiStreamState.Idle) }
        }
    }

    fun setMode(mode: ConsultantMode) {
        _uiState.update { it.copy(mode = mode, streamState = AiStreamState.Idle) }
    }

    fun importStudyDocument(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { studyLibrary.importDocumentUri(uri) }
            result.onSuccess { doc ->
                _uiState.update { it.copy(infoMessage = "Added '${doc.title}' to local Study Library.") }
            }.onFailure { err ->
                _uiState.update { it.copy(infoMessage = err.localizedMessage ?: "Import failed.") }
            }
        }
    }

    fun addStudyNote(title: String, body: String) {
        if (body.isBlank()) return
        val doc = studyLibrary.addNoteDoc(title, body)
        _uiState.update { it.copy(infoMessage = "Saved note '${doc.title}' to Study Library.") }
    }

    fun toggleStudyDoc(docId: String, enabled: Boolean) {
        studyLibrary.toggleDocEnabled(docId, enabled)
    }

    fun deleteStudyDoc(docId: String) {
        studyLibrary.deleteDoc(docId)
    }

    fun sendUserMessage(text: String) {
        val clean = text.trim()
        val cid = chartIdFlow.value ?: return
        val chart = currentChart ?: return
        if (clean.isEmpty() || _uiState.value.streamState is AiStreamState.Loading || _uiState.value.streamState is AiStreamState.Streaming) {
            return
        }

        val currentMode = _uiState.value.mode
        val priorMessages = _uiState.value.messages.takeLast(14)
        val activeManual = _uiState.value.savedManuals.firstOrNull { it.consentedForChoiceSupport }
        val activeClaims = _uiState.value.claims

        viewModelScope.launch {
            _uiState.update { it.copy(streamState = AiStreamState.Loading) }
            try {
                repository.addConsultationMessage(
                    userId = userId,
                    chartId = cid,
                    role = "user",
                    content = clean,
                    mapContext = currentMode.label,
                )

                val enabledDocs = withContext(Dispatchers.IO) { studyLibrary.getEnabledDocsSnapshot() }
                val request = AiConsultationRequest(
                    mode = currentMode,
                    chart = chart,
                    frameCharts = currentFrameCharts,
                    progression = currentProgression,
                    activeManual = activeManual,
                    claims = activeClaims,
                    history = priorMessages,
                    userMessage = clean,
                    attachedDocTitles = enabledDocs.map { it.title },
                    attachedDocs = enabledDocs,
                )

                val sb = StringBuilder()
                aiRepository.streamConsultation(request).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        sb.append(chunk)
                        _uiState.update { it.copy(streamState = AiStreamState.Streaming(sb.toString())) }
                    }
                }
                val fullText = sb.toString().trim()
                if (fullText.isNotEmpty()) {
                    repository.addConsultationMessage(
                        userId = userId,
                        chartId = cid,
                        role = "assistant",
                        content = fullText,
                        mapContext = currentMode.label,
                    )
                }
                _uiState.update { it.copy(streamState = AiStreamState.Idle) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI consultant failed", e)
                _uiState.update {
                    it.copy(streamState = AiStreamState.Error(e.localizedMessage ?: "Consultation request failed."))
                }
            }
        }
    }

    fun analyzeChoiceDilemma(
        dilemma: String,
        optionA: String,
        optionB: String,
        stakeAndCost: String,
    ) {
        val structuredPrompt = buildString {
            appendLine("Structured Choice Support Request:")
            appendLine("- Real dilemma: $dilemma")
            appendLine("- Option A: $optionA")
            appendLine("- Option B: $optionB")
            if (stakeAndCost.isNotBlank()) appendLine("- Known fears/costs/context: $stakeAndCost")
        }
        setMode(ConsultantMode.CHOICE_ASSISTANT)
        sendUserMessage(structuredPrompt)
    }

    fun synthesizeSelfManualDraft() {
        val chart = currentChart ?: return
        val evidenceTranscript = _uiState.value.messages
            .filter { it.content.isNotBlank() }
            .takeLast(20)
            .joinToString("\n") { "${it.role.uppercase()}: ${it.content}" }

        if (evidenceTranscript.isBlank()) {
            _uiState.update {
                it.copy(infoMessage = "Share at least 1–2 real decisions or turning points in the interview first so your Self-Manual isn't generic.")
            }
            return
        }

        val nextVersion = ((_uiState.value.savedManuals.maxOfOrNull { it.version } ?: 0L) + 1L).toInt()

        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizingManual = true, streamState = AiStreamState.Idle) }
            try {
                val draft = aiRepository.synthesizeSelfManual(
                    chart = chart,
                    nextVersion = nextVersion,
                    transcript = evidenceTranscript,
                )
                _uiState.update {
                    it.copy(
                        isSynthesizingManual = false,
                        draftSelfManual = draft,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Self-Manual synthesis failed", e)
                _uiState.update {
                    it.copy(
                        isSynthesizingManual = false,
                        streamState = AiStreamState.Error(e.localizedMessage ?: "Failed to synthesize Self-Manual."),
                    )
                }
            }
        }
    }

    fun saveConsentedSelfManual(allowChoiceSupportMemory: Boolean) {
        val cid = chartIdFlow.value ?: return
        val draft = _uiState.value.draftSelfManual ?: return
        viewModelScope.launch {
            repository.saveSelfManual(
                userId = userId,
                chartId = cid,
                version = draft.version,
                title = draft.title,
                valueHierarchy = draft.valueHierarchy,
                decisionPrinciples = draft.decisionPrinciples,
                coreTension = draft.coreTension,
                operatingQuestions = draft.operatingQuestions,
                fullMarkdown = draft.fullMarkdown,
                consentedForChoiceSupport = allowChoiceSupportMemory,
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        draftSelfManual = null,
                        infoMessage = if (allowChoiceSupportMemory) {
                            "Saved Self-Manual V${draft.version} with Choice Assistant authorization."
                        } else {
                            "Saved Self-Manual V${draft.version} as document only."
                        },
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(infoMessage = err.localizedMessage ?: "Save failed.") }
            }
        }
    }

    fun dismissDraftManual() {
        _uiState.update { it.copy(draftSelfManual = null) }
    }

    fun distillResonanceProfileFromCoach() {
        val chart = currentChart ?: return
        val transcript = _uiState.value.messages
            .filter { it.content.isNotBlank() }
            .takeLast(18)
            .joinToString("\n") { "${it.role.uppercase()}: ${it.content}" }
        val activeManual = _uiState.value.savedManuals.firstOrNull { it.consentedForChoiceSupport }

        viewModelScope.launch {
            _uiState.update { it.copy(isDistillingResonance = true, infoMessage = null) }
            try {
                val draft = aiRepository.distillResonanceProfile(
                    chart = chart,
                    frameCharts = currentFrameCharts,
                    progression = currentProgression,
                    activeManual = activeManual,
                    transcript = transcript,
                )
                _uiState.update {
                    it.copy(
                        isDistillingResonance = false,
                        draftResonanceProfile = draft,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Resonance distillation failed", e)
                _uiState.update {
                    it.copy(
                        isDistillingResonance = false,
                        infoMessage = e.localizedMessage ?: "Failed to distill Resonance Beacon.",
                    )
                }
            }
        }
    }

    fun dismissDraftResonanceProfile() {
        _uiState.update { it.copy(draftResonanceProfile = null) }
    }

    fun requestCustomExchangeCoachPlan(match: ResonanceMatchResult) {
        val cand = match.candidate
        val prompt = buildString {
            appendLine("Design an Energetic Exchange Plan with ${cand.displayName} (Score: ${match.totalScore}%).")
            appendLine("Type & Authority: ${cand.hdType} · ${cand.authority} · Profile ${cand.profileCode}")
            appendLine("Electromagnetic Bridges: ${match.electromagneticChannels.joinToString("; ").ifEmpty { "None" }}")
        }
        setMode(ConsultantMode.LIFE_COACH)
        sendUserMessage(prompt)
    }

    fun deleteSelfManual(manualId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteSelfManual(userId, manualId) }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(infoMessage = e.localizedMessage ?: "Delete failed.") }
                }
        }
    }

    fun clearHistory() {
        val ids = _uiState.value.messages.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.clearConsultations(userId, ids) }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(infoMessage = e.localizedMessage ?: "Clear history failed.") }
                }
        }
    }

    fun clearInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    class Factory(
        private val userId: String,
        private val repository: HumanDesignStore,
        private val studyLibrary: StudyLibraryStore,
        private val aiRepository: AiRepository = LocalSynthesisAiRepository(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiConsultantViewModel(userId, repository, studyLibrary, aiRepository) as T
        }
    }
}
