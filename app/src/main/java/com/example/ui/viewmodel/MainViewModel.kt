package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.engine.ActivatedGateSummary
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.BirthInput
import com.example.engine.CalculatedChart
import com.example.engine.CenterId
import com.example.engine.CompositeAnalyzer
import com.example.engine.CompositeChartResult
import com.example.engine.CyclesCalculator
import com.example.engine.DefinedChannel
import com.example.engine.LifeReturnsResult
import com.example.engine.PlanetaryActivation
import com.example.engine.ResonanceEngine
import com.example.engine.ResonanceMatchResult
import com.example.engine.SecondaryProgressionResult
import com.example.engine.SensitivityAnalyzer
import com.example.engine.SensitivityReport
import com.example.engine.TransitOverlayResult
import com.example.engine.ZodiacFrame
import com.example.firebase.ClaimOutcomeStatus
import com.example.firebase.ClaimTrial
import com.example.firebase.ExperimentVerdict
import com.example.firebase.HumanDesignStore
import com.example.firebase.LabFrameCategory
import com.example.firebase.LocalChartCircleMeta
import com.example.firebase.NodeCalculationMode
import com.example.firebase.Resonance16Snapshot
import com.example.firebase.Resonance16Store
import com.example.firebase.ResonanceBeacon
import com.example.firebase.ResonanceLink
import com.example.firebase.ResonanceLinkStatus
import com.example.firebase.ResonanceRepository
import com.example.firebase.SavedChart
import com.example.firebase.ScienceCalibrationSummary
import com.example.firebase.SelfExperimentEntry
import com.example.firebase.SelfManualProfile
import com.example.firebase.StudyLibraryStore
import com.example.firebase.StudyReferenceDoc
import com.example.firebase.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

sealed interface InspectorTarget {
    data class Center(val centerId: CenterId) : InspectorTarget
    data class Channel(val channel: DefinedChannel) : InspectorTarget
    data class Gate(val gate: ActivatedGateSummary) : InspectorTarget
    data class RawGate(val gateNumber: Int) : InspectorTarget
    data class Activation(val sideLabel: String, val activation: PlanetaryActivation) : InspectorTarget
    data class Variable(val shortCode: String) : InspectorTarget
}

enum class DeepMapKind(val wireKey: String, val title: String, val subtitle: String) {
    BODY("body", "Body & Stress Rhythm", "How your body enters commitments, verifies via Inner Authority, and resets under open-center pressure."),
    TALENT("talent", "Talent & Craft", "How Profile lines mature innate gates and channels into repeatable signature mastery."),
    WEALTH("wealth", "Wealth & Value Delivery", "How value creation, promise boundaries, and right-channel delivery turn capacity into sustainable income."),
    RELATIONSHIP("relationship", "Relationship Dynamics", "How your aura meets others, emotional & open-center boundaries, and network alignment."),
    MISSION("mission", "Life Mission & Cross", "How your Incarnation Cross unfolds naturally through aligned decisions rather than forced labels."),
    CHANNELS("channels", "Defined Channels", "Complete structural view of every full channel, embodied expression, common misuse, and real-life practice."),
}

enum class QuestionLensKind(val title: String, val subtitle: String) {
    COMPREHENSIVE("Comprehensive 5-Question Reading", "Airtight whole-chart lens across Decision, Action Rhythm, Energy, Conditioning Traps, and Environment."),
    WORK_DIRECTION("Work Direction & Environment", "Motor capacity, communication pathway, split-bridge hunger, and team dynamics."),
    ENTREPRENEURSHIP("Entrepreneurship & Building", "Starting force vs pacing, Will/Heart pricing confidence, and sustainable iteration cadence."),
    INTIMATE_RELATIONSHIPS("Intimate Relationships", "Emotional wave timing, open Spleen retention habits, G-center identity shifts, and partner magnetism."),
}

enum class TopicFocusKind(val title: String) {
    OVERVIEW("Whole-Chart Overview"),
    GROWTH("Inner Growth & Conditioning"),
    CAREER("Career & Craft Fit"),
    RELATIONSHIP("Connection & Boundaries"),
    TALENT("Innate Strengths"),
    DECISION("Decision & Pressure Audit"),
    EMOTION("Emotional Rhythm"),
    INTUITION("Body & Intuition Signals"),
    VOICE("Expression & Visibility"),
    IDENTITY("Identity & Direction"),
    DRIVE("Action & Pacing"),
    SPIRIT("Meaning & Quarter Theme"),
}

data class AtlasUiState(
    val chartsState: UiState<List<SavedChart>> = UiState.Loading,
    val selectedChartId: String? = null,
    val calculatedChart: CalculatedChart? = null,
    val selectedZodiacFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
    val allFrameCharts: Map<ZodiacFrame, CalculatedChart> = emptyMap(),
    val sensitivityReport: SensitivityReport? = null,
    val isCalculatingChart: Boolean = false,
    val chartCalculationError: String? = null,
    val experiments: List<SelfExperimentEntry> = emptyList(),
    val claimTrials: List<ClaimTrial> = emptyList(),
    val calibrationSummary: ScienceCalibrationSummary = ScienceCalibrationSummary(0, 0, null, null, emptyList()),
    val selfManuals: List<SelfManualProfile> = emptyList(),
    val selectedMapKind: DeepMapKind = DeepMapKind.BODY,
    val selectedQuestionLens: QuestionLensKind = QuestionLensKind.COMPREHENSIVE,
    val selectedTopicFocus: TopicFocusKind = TopicFocusKind.OVERVIEW,
    val transitInstant: Instant = Instant.now(),
    val transitFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
    val transitOverlay: TransitOverlayResult? = null,
    val progressionInstant: Instant = Instant.now(),
    val progressionFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
    val secondaryProgression: SecondaryProgressionResult? = null,
    val returnsReferenceYear: Int = LocalDate.now(ZoneOffset.UTC).year,
    val lifeReturns: LifeReturnsResult? = null,
    val partnerChartId: String? = null,
    val customPartnerInput: BirthInput = BirthInput(
        name = "Partner Chart",
        birthDate = "1992-01-03",
        birthTime = "18:45",
        timezoneId = "Asia/Shanghai",
        utcOffsetMinutes = 480,
        placeLabel = "Shanghai",
    ),
    val useCustomPartner: Boolean = false,
    val compositeResult: CompositeChartResult? = null,
    val inspectorTarget: InspectorTarget? = null,
    val selfResonanceBeacon: ResonanceBeacon? = null,
    val resonanceMatches: List<ResonanceMatchResult> = emptyList(),
    val cloudBeaconsCount: Int = 0,
    val myResonanceLinks: List<ResonanceLink> = emptyList(),
    val r16State: Resonance16Snapshot = Resonance16Snapshot(),
    val studyDocs: List<StudyReferenceDoc> = emptyList(),
    val isSignedInUser: Boolean = false,
    val snackbarMessage: String? = null,
) {
    val activeFrameChart: CalculatedChart?
        get() = allFrameCharts[selectedZodiacFrame] ?: calculatedChart
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val appContext: Context,
    private val userId: String,
    private val repository: HumanDesignStore,
    private val studyLibrary: StudyLibraryStore,
    private val resonanceRepository: ResonanceRepository,
) : ViewModel() {

    val r16Store = Resonance16Store(appContext)

    private val _uiState = MutableStateFlow(
        AtlasUiState(isSignedInUser = false, r16State = r16Store.stateFlow.value)
    )
    val uiState: StateFlow<AtlasUiState> = _uiState.asStateFlow()

    private val activeChartIdFlow = MutableStateFlow<String?>(null)
    private var seededDefaultForAccount = false
    private val savedBeaconBaseCache = mutableMapOf<String, ResonanceBeacon>()
    private var recomputeJob: Job? = null

    init {
        observeUserCharts()
        observeActiveChartChildren()
        observeResonanceNetwork()
        observeResonance16AndStudyDocs()
    }

    private fun observeResonance16AndStudyDocs() {
        viewModelScope.launch {
            try {
                r16Store.stateFlow.collectLatest { snap ->
                    _uiState.update { it.copy(r16State = snap) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage) }
            }
        }
        viewModelScope.launch {
            try {
                studyLibrary.docsFlow.collectLatest { docs ->
                    _uiState.update { it.copy(studyDocs = docs) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage) }
            }
        }
    }

    private fun observeUserCharts() {
        viewModelScope.launch {
            repository.observeCharts(userId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update {
                        it.copy(chartsState = UiState.Error(e.localizedMessage ?: "Unable to load saved charts."))
                    }
                }
                .collectLatest { charts ->
                    if (charts.isEmpty() && !seededDefaultForAccount) {
                        seededDefaultForAccount = true
                        repository.createChart(
                            userId = userId,
                            name = "Default Sample Chart",
                            birthDate = "1988-10-09",
                            birthTime = "09:15",
                            timezoneId = "America/New_York",
                            utcOffsetMinutes = -240,
                            uncertaintyMinutes = 30,
                            nodeMode = NodeCalculationMode.TRUE,
                            placeLabel = "New York, NY",
                            primaryChart = true,
                            latitudeDeg = 40.7128,
                            longitudeDeg = -74.0060,
                        )
                        return@collectLatest
                    }

                    val currentSelected = _uiState.value.selectedChartId
                    val active = charts.firstOrNull { it.id == currentSelected }
                        ?: charts.firstOrNull { it.primaryChart }
                        ?: charts.firstOrNull()

                    _uiState.update {
                        it.copy(
                            chartsState = UiState.Success(charts),
                            selectedChartId = active?.id,
                        )
                    }

                    if (active != null && activeChartIdFlow.value != active.id) {
                        activeChartIdFlow.value = active.id
                    }
                    if (active != null) {
                        recomputeAllForChart(active, charts)
                    }
                }
        }
    }

    private fun observeActiveChartChildren() {
        viewModelScope.launch {
            activeChartIdFlow
                .flatMapLatest { chartId ->
                    if (chartId.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeExperiments(userId, chartId)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(snackbarMessage = e.localizedMessage) }
                }
                .collectLatest { list ->
                    _uiState.update { it.copy(experiments = list) }
                }
        }

        viewModelScope.launch {
            activeChartIdFlow
                .flatMapLatest { chartId ->
                    if (chartId.isNullOrBlank()) flowOf(emptyList())
                    else studyLibrary.observeClaims(chartId)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(snackbarMessage = e.localizedMessage) }
                }
                .collectLatest { claims ->
                    val summary = StudyLibraryStore.computeCalibration(claims)
                    _uiState.update { it.copy(claimTrials = claims, calibrationSummary = summary) }
                }
        }

        viewModelScope.launch {
            activeChartIdFlow
                .flatMapLatest { chartId ->
                    if (chartId.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeSelfManuals(userId, chartId)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(snackbarMessage = e.localizedMessage) }
                }
                .collectLatest { manuals ->
                    _uiState.update { it.copy(selfManuals = manuals) }
                }
        }
    }

    private fun observeResonanceNetwork() {
        viewModelScope.launch {
            combine(
                _uiState.map { Triple(it.selectedChartId, it.calculatedChart, it.allFrameCharts) }.distinctUntilChanged(),
                _uiState.map { (it.chartsState as? UiState.Success)?.data.orEmpty() }.distinctUntilChanged(),
                resonanceRepository.localCircleMetaFlow,
                resonanceRepository.observeOwnCloudBeacon(userId),
                resonanceRepository.observeOpenCloudBeacons(userId),
            ) { activeTriple, savedCharts, localMetaMap, ownCloudBeacon, cloudBeacons ->
                val (selectedId, tropChart, frameCharts) = activeTriple
                if (selectedId.isNullOrBlank() || tropChart == null) {
                    Triple(null, emptyList<ResonanceMatchResult>(), cloudBeacons.size)
                } else {
                    withContext(Dispatchers.Default) {
                        val meta = localMetaMap[selectedId]
                        val defaultOffering = tropChart.definedChannels.take(2)
                            .joinToString(", ") { "${it.id} ${it.name}" }
                            .ifBlank { "${tropChart.type.name} clarity (${tropChart.authority.name})" }
                        val resolvedLocation = meta?.locationCity?.takeIf { it.isNotBlank() }
                            ?: ownCloudBeacon?.locationCity?.takeIf { it.isNotBlank() }
                            ?: tropChart.input.placeLabel.orEmpty().ifBlank { tropChart.input.timezoneId }
                        val resolvedGoals = meta?.goalsAndDreams?.takeIf { it.isNotBlank() }
                            ?: ownCloudBeacon?.goalsAndDreams.orEmpty()
                        val resolvedOffering = meta?.energeticOffering?.takeIf { it.isNotBlank() }
                            ?: ownCloudBeacon?.energeticOffering?.takeIf { it.isNotBlank() }
                            ?: defaultOffering
                        val resolvedSeeking = meta?.seekingSupport?.takeIf { it.isNotBlank() }
                            ?: ownCloudBeacon?.seekingSupport.orEmpty()
                        val resolvedOpen = meta?.openForExchange ?: ownCloudBeacon?.openForExchange ?: true
                        val resolvedName = ownCloudBeacon?.displayName?.takeIf { it.isNotBlank() }
                            ?: tropChart.input.name

                        val selfBeacon = ResonanceEngine.beaconFromCharts(
                            userId = userId,
                            displayName = resolvedName,
                            tropicalChart = tropChart,
                            allFrameCharts = frameCharts,
                            locationCity = resolvedLocation,
                            goalsAndDreams = resolvedGoals,
                            energeticOffering = resolvedOffering,
                            seekingSupport = resolvedSeeking,
                            openForExchange = resolvedOpen,
                        )

                        val localMatches = savedCharts
                            .filter { it.id != selectedId }
                            .map { other ->
                                val cacheKey = "${other.id}_${other.birthDate}_${other.birthTime}_${other.timezoneId}_${other.utcOffsetMinutes}_${other.nodeMode}_${other.name}_${other.placeLabel.orEmpty()}"
                                val baseBeacon = synchronized(savedBeaconBaseCache) {
                                    savedBeaconBaseCache[cacheKey]
                                } ?: ResonanceEngine.savedChartToBeacon(other, appContext).also { built ->
                                    synchronized(savedBeaconBaseCache) {
                                        savedBeaconBaseCache[cacheKey] = built
                                    }
                                }
                                val otherMeta = localMetaMap[other.id]
                                val mergedCandidate = if (otherMeta != null) {
                                    baseBeacon.copy(
                                        locationCity = otherMeta.locationCity.ifBlank { baseBeacon.locationCity },
                                        goalsAndDreams = otherMeta.goalsAndDreams.ifBlank { baseBeacon.goalsAndDreams },
                                        energeticOffering = otherMeta.energeticOffering.ifBlank { baseBeacon.energeticOffering },
                                        seekingSupport = otherMeta.seekingSupport.ifBlank { baseBeacon.seekingSupport },
                                        openForExchange = otherMeta.openForExchange,
                                    )
                                } else {
                                    baseBeacon
                                }
                                ResonanceEngine.scoreMatch(selfBeacon, mergedCandidate, isLocalCircle = true, context = appContext)
                            }

                        val cloudMatches = cloudBeacons.map { peer ->
                            ResonanceEngine.scoreMatch(selfBeacon, peer, isLocalCircle = false, context = appContext)
                        }

                        val combined = (localMatches + cloudMatches).sortedByDescending { it.totalScore }
                        Triple(selfBeacon, combined, cloudBeacons.size)
                    }
                }
            }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Resonance scoring error.") }
                }
                .collectLatest { (selfBeacon, matches, cloudCount) ->
                    _uiState.update {
                        it.copy(
                            selfResonanceBeacon = selfBeacon,
                            resonanceMatches = matches,
                            cloudBeaconsCount = cloudCount,
                            isSignedInUser = false,
                        )
                    }
                }
        }

        viewModelScope.launch {
            resonanceRepository.observeMyResonanceLinks(userId)
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collectLatest { links ->
                    _uiState.update { it.copy(myResonanceLinks = links) }
                }
        }
    }

    private fun SavedChart.toBirthInput(): BirthInput = BirthInput(
        name = name.ifBlank { "Chart" },
        birthDate = birthDate,
        birthTime = birthTime,
        timezoneId = timezoneId,
        utcOffsetMinutes = utcOffsetMinutes.toInt(),
        uncertaintyMinutes = uncertaintyMinutes.toInt(),
        nodeMode = NodeCalculationMode.fromWire(nodeMode),
        placeLabel = placeLabel,
        latitudeDeg = latitudeDeg,
        longitudeDeg = longitudeDeg,
    )

    private fun recomputeAllForChart(saved: SavedChart, allCharts: List<SavedChart>) {
        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingChart = _uiState.value.calculatedChart == null, chartCalculationError = null) }
            try {
                val transitTime = _uiState.value.transitInstant
                val tFrame = _uiState.value.transitFrame
                val progTime = _uiState.value.progressionInstant
                val pFrame = _uiState.value.progressionFrame
                val refYear = _uiState.value.returnsReferenceYear
                val useCustom = _uiState.value.useCustomPartner
                val customPartner = _uiState.value.customPartnerInput
                val otherSaved = allCharts.firstOrNull { it.id == _uiState.value.partnerChartId && it.id != saved.id }
                    ?: allCharts.firstOrNull { it.id != saved.id }

                val input = saved.toBirthInput()

                // Phase 1: Fast primary Tropical chart + sensitivity so BodyGraph appears immediately
                val (tropicalChart, sensitivity) = withContext(Dispatchers.Default) {
                    val trop = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.TROPICAL, appContext)
                    val sens = SensitivityAnalyzer.analyzeSensitivity(trop, appContext)
                    trop to sens
                }
                _uiState.update {
                    it.copy(
                        isCalculatingChart = false,
                        calculatedChart = tropicalChart,
                        allFrameCharts = mapOf(ZodiacFrame.TROPICAL to tropicalChart),
                        sensitivityReport = sensitivity,
                    )
                }

                // Phase 2: Secondary coordinate frames
                val frameMap = withContext(Dispatchers.Default) {
                    ZodiacFrame.entries.associateWith { frame ->
                        if (frame == ZodiacFrame.TROPICAL) tropicalChart
                        else BodyGraphAnalyzer.calculateChartInFrame(input, frame, appContext)
                    }
                }
                _uiState.update { it.copy(allFrameCharts = frameMap) }

                // Phase 3: Transit, progression, multi-decade life returns, and composite
                val secondary = withContext(Dispatchers.Default) {
                    val transit = CyclesCalculator.calculateTransitOverlay(
                        frameMap.getValue(tFrame),
                        transitTime,
                        appContext,
                        tFrame,
                    )
                    val progression = CyclesCalculator.calculateSecondaryProgression(
                        frameMap.getValue(pFrame),
                        progTime,
                        pFrame,
                        appContext,
                    )
                    val returns = CyclesCalculator.calculateLifeReturns(tropicalChart, refYear, appContext)
                    val partnerInput = if (!useCustom && otherSaved != null) {
                        otherSaved.toBirthInput()
                    } else {
                        customPartner
                    }
                    val partnerChart = BodyGraphAnalyzer.calculateChart(partnerInput, appContext)
                    val composite = CompositeAnalyzer.analyzeComposite(tropicalChart, partnerChart, appContext)
                    Triple(transit, progression, returns to composite)
                }

                _uiState.update {
                    it.copy(
                        transitOverlay = secondary.first,
                        secondaryProgression = secondary.second,
                        lifeReturns = secondary.third.first,
                        compositeResult = secondary.third.second,
                        partnerChartId = otherSaved?.id ?: it.partnerChartId,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCalculatingChart = false,
                        chartCalculationError = e.localizedMessage ?: "Failed to calculate astronomical chart.",
                    )
                }
            }
        }
    }

    fun selectChart(chartId: String) {
        val charts = (_uiState.value.chartsState as? UiState.Success)?.data.orEmpty()
        val chosen = charts.firstOrNull { it.id == chartId } ?: return
        _uiState.update { it.copy(selectedChartId = chosen.id) }
        activeChartIdFlow.value = chosen.id
        recomputeAllForChart(chosen, charts)
    }

    fun selectZodiacFrame(frame: ZodiacFrame) {
        _uiState.update { it.copy(selectedZodiacFrame = frame, inspectorTarget = null) }
    }

    fun saveChart(
        existingId: String?,
        input: BirthInput,
        primaryChart: Boolean,
    ) {
        viewModelScope.launch {
            val result = if (existingId.isNullOrBlank()) {
                repository.createChart(
                    userId = userId,
                    name = input.name,
                    birthDate = input.birthDate,
                    birthTime = input.birthTime,
                    timezoneId = input.timezoneId,
                    utcOffsetMinutes = input.utcOffsetMinutes,
                    uncertaintyMinutes = input.uncertaintyMinutes,
                    nodeMode = input.nodeMode,
                    placeLabel = input.placeLabel,
                    primaryChart = primaryChart,
                    latitudeDeg = input.latitudeDeg,
                    longitudeDeg = input.longitudeDeg,
                )
            } else {
                repository.updateChart(
                    userId = userId,
                    chartId = existingId,
                    name = input.name,
                    birthDate = input.birthDate,
                    birthTime = input.birthTime,
                    timezoneId = input.timezoneId,
                    utcOffsetMinutes = input.utcOffsetMinutes,
                    uncertaintyMinutes = input.uncertaintyMinutes,
                    nodeMode = input.nodeMode,
                    placeLabel = input.placeLabel,
                    primaryChart = primaryChart,
                    latitudeDeg = input.latitudeDeg,
                    longitudeDeg = input.longitudeDeg,
                ).map { existingId }
            }
            result.onSuccess { id ->
                _uiState.update {
                    it.copy(
                        selectedChartId = id,
                        snackbarMessage = "Chart saved and synchronized.",
                    )
                }
                activeChartIdFlow.value = id
            }.onFailure { err ->
                _uiState.update {
                    it.copy(snackbarMessage = err.localizedMessage ?: "Unable to save chart.")
                }
            }
        }
    }

    fun deleteChart(chartId: String) {
        viewModelScope.launch {
            repository.deleteChart(userId, chartId)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Chart deleted.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Delete failed.") }
                }
        }
    }

    fun selectMapKind(kind: DeepMapKind) {
        _uiState.update { it.copy(selectedMapKind = kind) }
    }

    fun selectQuestionLens(lens: QuestionLensKind) {
        _uiState.update { it.copy(selectedQuestionLens = lens) }
    }

    fun selectTopicFocus(topic: TopicFocusKind) {
        _uiState.update { it.copy(selectedTopicFocus = topic) }
    }

    fun openInspector(target: InspectorTarget?) {
        _uiState.update { it.copy(inspectorTarget = target) }
    }

    fun updateTransitInstant(newInstant: Instant) {
        recomputeTransit(newInstant, _uiState.value.transitFrame)
    }

    fun selectTransitFrame(frame: ZodiacFrame) {
        recomputeTransit(_uiState.value.transitInstant, frame)
    }

    private fun recomputeTransit(instant: Instant, frame: ZodiacFrame) {
        val baseChart = _uiState.value.allFrameCharts[frame] ?: _uiState.value.calculatedChart ?: return
        _uiState.update { it.copy(transitInstant = instant, transitFrame = frame) }
        viewModelScope.launch {
            try {
                val transit = withContext(Dispatchers.Default) {
                    CyclesCalculator.calculateTransitOverlay(baseChart, instant, appContext, frame)
                }
                _uiState.update { it.copy(transitOverlay = transit) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Transit calculation error.") }
            }
        }
    }

    fun updateProgressionInstant(newInstant: Instant) {
        recomputeProgression(newInstant, _uiState.value.progressionFrame)
    }

    fun selectProgressionFrame(frame: ZodiacFrame) {
        recomputeProgression(_uiState.value.progressionInstant, frame)
    }

    private fun recomputeProgression(instant: Instant, frame: ZodiacFrame) {
        val baseChart = _uiState.value.allFrameCharts[frame] ?: _uiState.value.calculatedChart ?: return
        _uiState.update { it.copy(progressionInstant = instant, progressionFrame = frame) }
        viewModelScope.launch {
            try {
                val prog = withContext(Dispatchers.Default) {
                    CyclesCalculator.calculateSecondaryProgression(baseChart, instant, frame, appContext)
                }
                _uiState.update { it.copy(secondaryProgression = prog) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Progression calculation error.") }
            }
        }
    }

    fun updateReturnsYear(year: Int) {
        val chart = _uiState.value.calculatedChart ?: return
        val clamped = year.coerceIn(1900, 2100)
        _uiState.update { it.copy(returnsReferenceYear = clamped) }
        viewModelScope.launch {
            try {
                val returns = withContext(Dispatchers.Default) {
                    CyclesCalculator.calculateLifeReturns(chart, clamped, appContext)
                }
                _uiState.update { it.copy(lifeReturns = returns) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Returns calculation error.") }
            }
        }
    }

    fun selectPartnerSavedChart(chartId: String) {
        val charts = (_uiState.value.chartsState as? UiState.Success)?.data.orEmpty()
        val partner = charts.firstOrNull { it.id == chartId } ?: return
        val primary = _uiState.value.calculatedChart ?: return
        _uiState.update { it.copy(partnerChartId = chartId, useCustomPartner = false) }
        viewModelScope.launch {
            try {
                val composite = withContext(Dispatchers.Default) {
                    val pChart = BodyGraphAnalyzer.calculateChart(partner.toBirthInput(), appContext)
                    CompositeAnalyzer.analyzeComposite(primary, pChart, appContext)
                }
                _uiState.update { it.copy(compositeResult = composite) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Synastry calculation error.") }
            }
        }
    }

    fun applyCustomPartnerInput(input: BirthInput) {
        val primary = _uiState.value.calculatedChart ?: return
        _uiState.update { it.copy(customPartnerInput = input, useCustomPartner = true) }
        viewModelScope.launch {
            try {
                val composite = withContext(Dispatchers.Default) {
                    val pChart = BodyGraphAnalyzer.calculateChart(input, appContext)
                    CompositeAnalyzer.analyzeComposite(primary, pChart, appContext)
                }
                _uiState.update { it.copy(compositeResult = composite) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Synastry calculation error.") }
            }
        }
    }

    fun addExperiment(
        dayNumber: Int,
        hypothesis: String,
        contextText: String,
        somaticSignal: String,
        actionTaken: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ) {
        val chartId = _uiState.value.selectedChartId ?: return
        viewModelScope.launch {
            repository.addExperiment(
                userId = userId,
                chartId = chartId,
                dayNumber = dayNumber,
                hypothesis = hypothesis,
                contextText = contextText,
                somaticSignal = somaticSignal,
                actionTaken = actionTaken,
                outcome = outcome,
                verdict = verdict,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Experiment day logged.") }
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to save log.") }
            }
        }
    }

    fun updateExperimentOutcome(
        experimentId: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ) {
        viewModelScope.launch {
            repository.updateExperimentOutcome(userId, experimentId, outcome, verdict)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Experiment outcome updated.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.localizedMessage) }
                }
        }
    }

    fun deleteExperiment(experimentId: String) {
        viewModelScope.launch {
            repository.deleteExperiment(userId, experimentId)
        }
    }

    fun addClaimTrial(
        frameCategory: LabFrameCategory,
        claimStatement: String,
        observableCriterion: String,
        confidencePct: Int,
    ) {
        val chartId = _uiState.value.selectedChartId ?: return
        studyLibrary.addClaimTrial(
            chartId = chartId,
            frameCategory = frameCategory,
            claimStatement = claimStatement,
            observableCriterion = observableCriterion,
            confidencePct = confidencePct,
        )
        _uiState.update { it.copy(snackbarMessage = "Hypothesis logged in Science Lab.") }
    }

    fun resolveClaimTrial(
        claimId: String,
        status: ClaimOutcomeStatus,
        evidenceNotes: String,
    ) {
        studyLibrary.resolveClaimTrial(claimId, status, evidenceNotes)
        _uiState.update { it.copy(snackbarMessage = "Science Lab verdict recorded.") }
    }

    fun deleteClaimTrial(claimId: String) {
        studyLibrary.deleteClaimTrial(claimId)
    }

    fun saveResonanceBeaconProfile(
        displayName: String,
        locationCity: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        openForExchange: Boolean,
        alsoPublishToCloud: Boolean,
    ) {
        val chartId = _uiState.value.selectedChartId ?: return
        val chart = _uiState.value.calculatedChart ?: return
        val frameCharts = _uiState.value.allFrameCharts

        resonanceRepository.saveLocalCircleMeta(
            LocalChartCircleMeta(
                chartId = chartId,
                locationCity = locationCity.trim(),
                goalsAndDreams = goalsAndDreams.trim(),
                energeticOffering = energeticOffering.trim(),
                seekingSupport = seekingSupport.trim(),
                openForExchange = openForExchange,
            )
        )

        if (!alsoPublishToCloud) {
            _uiState.update { it.copy(snackbarMessage = "Resonance Beacon saved for Saved Circle matching.") }
            return
        }

        _uiState.update {
            it.copy(snackbarMessage = "Saved locally. Cloud Resonance Network publishing requires Firebase setup.")
        }
    }

    fun proposeResonanceExchange(
        match: ResonanceMatchResult,
        customProposal: String,
    ) {
        if (match.isLocalCircle) {
            _uiState.update {
                it.copy(snackbarMessage = "Saved Circle chart — ask the Life Coach for a joint plan or share the exchange card directly.")
            }
            return
        }
        val selfBeacon = _uiState.value.selfResonanceBeacon ?: return
        val proposalText = customProposal.trim().ifBlank { match.suggestedExchange }
        viewModelScope.launch {
            resonanceRepository.proposeResonanceLink(
                toBeacon = match.candidate,
                fromName = selfBeacon.displayName,
                resonanceScore = match.totalScore,
                electromagneticChannels = match.electromagneticChannels,
                exchangeProposal = proposalText,
                locationNote = match.locationMatchNote,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Energetic exchange link proposed to ${match.candidate.displayName}.") }
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Unable to propose link.") }
            }
        }
    }

    fun respondToResonanceLink(linkId: String, nextStatus: ResonanceLinkStatus) {
        viewModelScope.launch {
            resonanceRepository.updateLinkStatus(linkId, nextStatus)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Resonance link updated: ${nextStatus.label}.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Unable to update link.") }
                }
        }
    }

    fun saveMechanicNote(key: String, note: String) {
        r16Store.saveMechanicNote(key, note)
        _uiState.update { it.copy(snackbarMessage = "Mechanic note saved.") }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(
        private val context: Context,
        private val userId: String,
        private val repository: HumanDesignStore,
        private val studyLibrary: StudyLibraryStore,
        private val resonanceRepository: ResonanceRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(context.applicationContext, userId, repository, studyLibrary, resonanceRepository) as T
        }
    }
}
