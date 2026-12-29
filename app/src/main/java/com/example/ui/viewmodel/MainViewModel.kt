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
import com.example.engine.DefaultSynthiaSwarmBridge
import com.example.engine.DefinedChannel
import com.example.engine.DigitalTwinAgent
import com.example.engine.LifeReturnsResult
import com.example.engine.Named
import com.example.engine.NamedKind
import com.example.engine.OntologicalAddress
import com.example.engine.PlanetaryActivation
import com.example.engine.ResonanceEngine
import com.example.engine.ResonanceMatchResult
import com.example.engine.SecondaryProgressionResult
import com.example.engine.SensitivityAnalyzer
import com.example.engine.SensitivityReport
import com.example.engine.TransitOverlayResult
import com.example.engine.TwinCharacter
import com.example.engine.TwinCharacterStore
import com.example.engine.SwarmView
import com.example.engine.TwinSwarm
import com.example.engine.TwinSwarmProposal
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTraits
import com.example.engine.TwinTriggerEngine
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import com.example.firebase.ClaimOutcomeStatus
import com.example.firebase.ClaimTrial
import com.example.firebase.ExperimentVerdict
import com.example.firebase.FirestoreSocialAndPodsRepository
import com.example.firebase.HumanDesignStore
import com.example.firebase.InAppNotification
import com.example.firebase.LabFrameCategory
import com.example.firebase.LocalChartCircleMeta
import com.example.firebase.MyLifeVaultEntry
import com.example.firebase.NodeCalculationMode
import com.example.firebase.PodRecord
import com.example.firebase.ProvenanceEvidenceState
import com.example.firebase.Resonance16Snapshot
import com.example.firebase.Resonance16Store
import com.example.firebase.ResonanceBeacon
import com.example.firebase.ResonanceLink
import com.example.firebase.ResonanceLinkStatus
import com.example.firebase.ResonanceRepository
import com.example.firebase.RecordTimestamp
import com.example.firebase.ResidentProfile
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
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val currentUserId: String = "local-guest",
    val cloudSyncActive: Boolean = false,
    val ownResidentProfile: ResidentProfile? = null,
    val discoverableResidents: List<ResidentProfile> = emptyList(),
    val publicPods: List<PodRecord> = emptyList(),
    val myPods: List<PodRecord> = emptyList(),
    val myLifeVaultEntries: List<MyLifeVaultEntry> = emptyList(),
    val notifications: List<InAppNotification> = emptyList(),
    val blockedUids: Set<String> = emptySet(),
    val digitalTwinAgent: DigitalTwinAgent = DigitalTwinAgent(
        ownerUid = "local-guest",
        name = "Mirror Companion",
        address = OntologicalAddress.forResidentTwin("local-guest"),
        enabled = false,
    ),
    val swarmProposalHistory: List<TwinSwarmProposal> = emptyList(),
    val twinCanGoBack: Boolean = false,
    val twinLookCanGoBack: Boolean = false,
    val twinWithChartId: String? = null,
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
    private val socialAndPodsRepo: FirestoreSocialAndPodsRepository? = null,
) : ViewModel() {

    val r16Store = Resonance16Store(appContext)
    private val isCloudAccount: Boolean =
        socialAndPodsRepo != null &&
            userId.isNotBlank() &&
            !userId.startsWith("local") &&
            !userId.startsWith("test_")
    private val swarmBridge = DefaultSynthiaSwarmBridge()

    private val _uiState = MutableStateFlow(
        AtlasUiState(
            isSignedInUser = isCloudAccount,
            currentUserId = userId,
            cloudSyncActive = isCloudAccount,
            r16State = r16Store.stateFlow.value,
            digitalTwinAgent = DigitalTwinAgent(
                ownerUid = userId,
                name = "Mirror Companion",
                address = OntologicalAddress.forResidentTwin(userId),
                enabled = false,
            ),
        )
    )
    val uiState: StateFlow<AtlasUiState> = _uiState.asStateFlow()

    private val activeChartIdFlow = MutableStateFlow<String?>(null)
    private var seededDefaultForAccount = false
    private val savedBeaconBaseCache = mutableMapOf<String, ResonanceBeacon>()
    private var recomputeJob: Job? = null
    private var twinTraitsJob: Job? = null
    private var twinTraitsInput: BirthInput? = null
    private var twinOwn: TwinTraits? = null
    private var twinCompany: TwinTraits? = null
    private var twinMeetJob: Job? = null
    private val twinCharacterStore = TwinCharacterStore(appContext, userId)
    private val twinPast = ArrayDeque<TwinTriggerState>()
    private var twinSwarm: TwinSwarm? = null
    private var twinSwarmOf: BirthInput? = null
    private val twinSwarmTurn = Mutex()
    private val _swarmView = MutableStateFlow<SwarmView?>(null)

    /** Kept apart from [uiState], so that the swarm moving does not redraw the whole app. */
    val swarmView: StateFlow<SwarmView?> = _swarmView.asStateFlow()
    private val twinTriggerPrefs by lazy { appContext.getSharedPreferences("twin_triggers", Context.MODE_PRIVATE) }

    init {
        viewModelScope.launch { showTwinCharacter { twinCharacterStore.read() } }
        observeUserCharts()
        observeActiveChartChildren()
        observeResonanceNetwork()
        observeResonance16AndStudyDocs()
        observeCloudSocialPodsAndVault()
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
                            name = SAMPLE_CHART_NAME,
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

                    giveTwinItsTraits(charts)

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

    /** The twin takes its traits from its person's own chart, then keeps them moving with the sky. */
    private fun giveTwinItsTraits(charts: List<SavedChart>) {
        val input = twinSourceChart(charts)?.toBirthInput()
        if (input == twinTraitsInput && (input == null || twinTraitsJob?.isActive == true)) return
        twinTraitsInput = input
        twinTraitsJob?.cancel()
        twinMeetJob?.cancel()
        twinOwn = null
        twinCompany = null
        // Never leave the previous person's traits on the twin while the new ones are worked out.
        twinPast.clear()
        val before = TwinTriggerEngine.fromJson(input?.let { twinTriggerPrefs.getString(twinTriggerKey(it), null) })
        _uiState.update {
            it.copy(digitalTwinAgent = it.digitalTwinAgent.copy(traits = null, triggers = before), twinCanGoBack = false, twinWithChartId = null)
        }
        if (input == null) return
        twinTraitsJob = viewModelScope.launch {
            try {
                val own = withContext(Dispatchers.Default) { TwinTraitEngine.fromBirth(input, appContext) }
                twinOwn = own
                while (true) {
                    showTwinNow(own)
                    delay(TWIN_SKY_REFRESH_MS)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.localizedMessage ?: "Unable to give the twin its traits.") }
            }
        }
    }

    /** The twin as it is this moment: its own chart, the sky, and whoever it is with. */
    private suspend fun showTwinNow(own: TwinTraits) {
        val company = twinCompany
        val live = withContext(Dispatchers.Default) { TwinTraitEngine.underSky(own, context = appContext, company = company) }
        if (own !== twinOwn || company !== twinCompany) return
        _uiState.update {
            val twin = it.digitalTwinAgent
            it.copy(
                digitalTwinAgent = twin.copy(
                    traits = live,
                    triggers = TwinTriggerEngine.rest(twin.triggers, System.currentTimeMillis()),
                ),
            )
        }
    }

    /** The twin meets someone whose chart is saved here, or is by itself again with null. Its own traits stay as they are. */
    fun twinMeets(chartId: String?) {
        val own = twinOwn ?: return
        val chart = (_uiState.value.chartsState as? UiState.Success)?.data?.firstOrNull { it.id == chartId }
        twinMeetJob?.cancel()
        twinMeetJob = viewModelScope.launch {
            try {
                twinCompany = chart?.let { withContext(Dispatchers.Default) { TwinTraitEngine.fromBirth(it.toBirthInput(), appContext) } }
                _uiState.update { it.copy(twinWithChartId = chart?.id) }
                showTwinNow(own)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "The twin could not meet that chart.") }
            }
        }
    }

    private fun twinTriggerKey(input: BirthInput) = "$userId/${input.toString().hashCode()}"

    /** Something said to the twin, or written while it is switched on. Its letters do the rest. */
    fun twinHears(text: String) {
        val twin = _uiState.value.digitalTwinAgent
        val traits = twin.traits ?: return
        if (text.none { it.isLetter() }) return
        val after = TwinTriggerEngine.trigger(twin.triggers, traits, text, System.currentTimeMillis(), appContext)
        rememberTwinStep(twin.triggers)
        keepTwinTriggers(after)
    }

    /**
     * One moment of the swarm round the twin. It moves while the twin is switched on and the app is open. [places] are
     * the parts of the app by name, and the first is the one the person is in. [things] are what has a name on the screen
     * there now, down to the decorations, all of it within reach.
     */
    suspend fun twinSwarmMoves(places: List<String>, things: List<String> = emptyList()) = twinSwarmTurn.withLock {
        val state = _uiState.value
        val input = twinTraitsInput
        val traits = state.digitalTwinAgent.traits?.takeIf { state.digitalTwinAgent.enabled && input != null } ?: run {
            _swarmView.value = null
            return@withLock
        }
        val others = (state.chartsState as? UiState.Success)?.data.orEmpty().filter { it.toBirthInput() != input }
        val near = places.mapIndexed { i, name -> Named(name, NamedKind.PLACE, i == 0) } +
            others.map { Named(it.name, NamedKind.PERSON, it.id == state.twinWithChartId) } +
            state.myPods.map { Named(it.name, NamedKind.THING, false) }
        val known = near.map { it.name }.toSet()
        val reached = near + things.distinct().filter { it !in known }.map { Named(it, NamedKind.THING, true) }
        val now = System.currentTimeMillis()
        val key = "swarm/${twinTriggerKey(input!!)}"
        val (after, view) = withContext(Dispatchers.Default) {
            val swarm = twinSwarm?.takeIf { twinSwarmOf == input } ?: TwinSwarm(appContext, input.hashCode()).also {
                it.remember(twinTriggerPrefs.getString(key, null), traits)
                twinSwarm = it
                twinSwarmOf = input
            }
            swarm.surround(traits, reached)
            val words = swarm.move(now)
            if (words.isNotEmpty()) twinTriggerPrefs.edit().putString(key, swarm.toJson()).apply()
            words.fold(state.digitalTwinAgent.triggers) { s, w -> TwinTriggerEngine.matched(s, traits, w, now, appContext) } to swarm.view()
        }
        _swarmView.value = view
        val before = _uiState.value.digitalTwinAgent.triggers
        // If something was said to it in the meantime that stands, and the next word lands on top of it.
        if (after !== state.digitalTwinAgent.triggers && before === state.digitalTwinAgent.triggers && input == twinTraitsInput) {
            rememberTwinStep(before)
            keepTwinTriggers(after)
        }
    }

    private fun rememberTwinStep(before: TwinTriggerState) {
        twinPast.addLast(before)
        if (twinPast.size > TWIN_STEPS_BACK) twinPast.removeFirst()
    }

    /** The character made in the station goes on the twin. */
    fun twinWears(lookJson: String, pictureBase64: String) {
        viewModelScope.launch { showTwinCharacter { twinCharacterStore.wear(lookJson, pictureBase64) } }
    }

    fun twinLookGoesBack() {
        viewModelScope.launch { showTwinCharacter { twinCharacterStore.goBack() } }
    }

    private suspend fun showTwinCharacter(change: () -> TwinCharacter?) {
        try {
            val (character, back) = withContext(Dispatchers.IO) { change() to twinCharacterStore.canGoBack }
            _uiState.update { it.copy(digitalTwinAgent = it.digitalTwinAgent.copy(character = character), twinLookCanGoBack = back) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update { it.copy(snackbarMessage = "That character could not be saved.") }
        }
    }

    /** Take back the last thing that reached the twin, one at a time. */
    fun twinGoesBack() {
        keepTwinTriggers(twinPast.removeLastOrNull() ?: return)
    }

    private fun keepTwinTriggers(triggers: TwinTriggerState) {
        _uiState.update {
            it.copy(digitalTwinAgent = it.digitalTwinAgent.copy(triggers = triggers), twinCanGoBack = twinPast.isNotEmpty())
        }
        twinTraitsInput?.let { twinTriggerPrefs.edit().putString(twinTriggerKey(it), TwinTriggerEngine.toJson(triggers)).apply() }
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
                            isSignedInUser = isCloudAccount,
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

        if (!alsoPublishToCloud && !isCloudAccount) {
            _uiState.update { it.copy(snackbarMessage = "Resonance Beacon saved for Saved Circle matching.") }
            return
        }

        if (!alsoPublishToCloud) {
            _uiState.update { it.copy(snackbarMessage = "Resonance Beacon saved locally for Saved Circle matching.") }
            return
        }

        if (!isCloudAccount) {
            _uiState.update {
                it.copy(snackbarMessage = "Saved locally. Sign in with Google to publish on the Cloud Resonance Network.")
            }
            return
        }

        viewModelScope.launch {
            val beacon = ResonanceEngine.beaconFromCharts(
                userId = userId,
                displayName = displayName,
                tropicalChart = chart,
                allFrameCharts = frameCharts,
                locationCity = locationCity,
                goalsAndDreams = goalsAndDreams,
                energeticOffering = energeticOffering,
                seekingSupport = seekingSupport,
                openForExchange = openForExchange,
            )
            resonanceRepository.upsertOwnCloudBeacon(beacon)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Resonance Beacon published to Cloud Network.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Cloud Beacon sync failed.") }
                }
        }
    }

    private fun observeCloudSocialPodsAndVault() {
        val repo = socialAndPodsRepo ?: return
        if (!isCloudAccount) return

        viewModelScope.launch {
            repo.observeBlockedUids(userId).catch { if (it is CancellationException) throw it }
                .collectLatest { blocked ->
                    _uiState.update { it.copy(blockedUids = blocked) }
                }
        }
        viewModelScope.launch {
            repo.observeOwnResidentProfile(userId).catch { if (it is CancellationException) throw it }
                .collectLatest { own ->
                    _uiState.update { state ->
                        val updatedTwin = if (own != null) {
                            state.digitalTwinAgent.copy(
                                enabled = own.digitalTwinEnabled,
                                name = own.digitalTwinName.ifBlank { state.digitalTwinAgent.name },
                                address = OntologicalAddress.parse(own.digitalTwinAddress)
                                    ?: OntologicalAddress.forResidentTwin(userId),
                            )
                        } else state.digitalTwinAgent
                        state.copy(ownResidentProfile = own, digitalTwinAgent = updatedTwin)
                    }
                }
        }
        viewModelScope.launch {
            combine(
                repo.observeDiscoverableResidents(userId),
                repo.observeBlockedUids(userId),
            ) { residents, blocked ->
                residents.filter { it.userId !in blocked }
            }.catch { if (it is CancellationException) throw it }
                .collectLatest { filtered ->
                    _uiState.update { it.copy(discoverableResidents = filtered) }
                }
        }
        viewModelScope.launch {
            repo.observeAccessiblePods(userId).catch { if (it is CancellationException) throw it }
                .collectLatest { pods ->
                    _uiState.update {
                        it.copy(
                            myPods = pods.filter { p -> userId in p.memberUids },
                            publicPods = pods.filter { p -> p.visibility == "public" },
                        )
                    }
                }
        }
        viewModelScope.launch {
            repo.observeMyLifeVault(userId).catch { if (it is CancellationException) throw it }
                .collectLatest { entries ->
                    _uiState.update { it.copy(myLifeVaultEntries = entries) }
                }
        }
        viewModelScope.launch {
            repo.observeNotifications(userId).catch { if (it is CancellationException) throw it }
                .collectLatest { notifs ->
                    _uiState.update { it.copy(notifications = notifs) }
                }
        }
    }

    fun saveFullResidentIdentity(
        displayName: String,
        locationCity: String,
        interestsCsv: String,
        skillsCsv: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        endeavors: String,
        discoverable: Boolean,
        shareLocation: Boolean,
        openForExchange: Boolean,
        avatarBase64: String?,
        digitalTwinEnabled: Boolean,
        digitalTwinName: String,
    ) {
        val chartId = _uiState.value.selectedChartId ?: return
        val chart = _uiState.value.calculatedChart ?: return
        val frameCharts = _uiState.value.allFrameCharts
        val beacon = ResonanceEngine.beaconFromCharts(
            userId = userId,
            displayName = displayName,
            tropicalChart = chart,
            allFrameCharts = frameCharts,
            locationCity = locationCity,
            goalsAndDreams = goalsAndDreams,
            energeticOffering = energeticOffering,
            seekingSupport = seekingSupport,
            openForExchange = openForExchange,
        )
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
        val profile = ResidentProfile(
            id = userId,
            userId = userId,
            displayName = beacon.displayName,
            hdType = beacon.hdType,
            authority = beacon.authority,
            profileCode = beacon.profileCode,
            incarnationCross = beacon.incarnationCross,
            incarnationQuarter = beacon.incarnationQuarter,
            definedCenters = beacon.definedCenters,
            activatedGates = beacon.activatedGates,
            sunEarthGateLines = beacon.sunEarthGateLines,
            draconicMeanSunGate = beacon.draconicMeanSunGate,
            draconicTrueSunGate = beacon.draconicTrueSunGate,
            faganSunGate = beacon.faganSunGate,
            locationCity = locationCity.trim(),
            timezoneId = beacon.timezoneId,
            utcOffsetMinutes = beacon.utcOffsetMinutes,
            interests = interestsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            goalsAndDreams = goalsAndDreams.trim(),
            energeticOffering = energeticOffering.trim(),
            seekingSupport = seekingSupport.trim(),
            endeavors = endeavors.trim(),
            discoverable = discoverable,
            shareLocation = shareLocation,
            openForExchange = openForExchange,
            avatarBase64 = avatarBase64,
            digitalTwinEnabled = digitalTwinEnabled,
            digitalTwinName = digitalTwinName.trim().ifBlank { "Mirror Companion" },
            digitalTwinAddress = OntologicalAddress.forResidentTwin(userId).uri,
        )
        _uiState.update { state ->
            state.copy(
                ownResidentProfile = profile,
                digitalTwinAgent = state.digitalTwinAgent.copy(
                    enabled = digitalTwinEnabled,
                    name = profile.digitalTwinName,
                    lastUpdatedMs = System.currentTimeMillis(),
                ),
            )
        }
        val repo = socialAndPodsRepo
        if (!isCloudAccount || repo == null) {
            _uiState.update { it.copy(snackbarMessage = "Resident identity saved locally.") }
            return
        }
        viewModelScope.launch {
            repo.upsertResidentProfile(profile)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Resident identity saved & synchronized to Resonance Network.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Resident identity sync failed.") }
                }
        }
    }

    fun saveMyLifeVaultEntry(
        id: String?,
        layerKey: String,
        title: String,
        content: String,
        moodOrEnergy: String,
        tagsCsv: String,
    ) {
        val entry = MyLifeVaultEntry(
            id = id.orEmpty(),
            userId = userId,
            layerKey = layerKey,
            title = title.trim(),
            content = content.trim(),
            moodOrEnergy = moodOrEnergy.trim(),
            tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            sharedToCircle = false,
        )
        val repo = socialAndPodsRepo
        if (!isCloudAccount || repo == null) {
            _uiState.update { it.copy(snackbarMessage = "Sign in with Google to save to cloud My Life Vault.") }
            return
        }
        viewModelScope.launch {
            repo.upsertMyLifeVaultEntry(entry)
                .onSuccess {
                    // Only a twin that is switched on reads along, and it keeps the lines it made, never the words.
                    if (_uiState.value.digitalTwinAgent.enabled) twinHears("${entry.title}\n${entry.content}")
                    _uiState.update { it.copy(snackbarMessage = "Saved to private My Life Vault.") }
                }
                .onFailure { err -> _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Vault save failed.") } }
        }
    }

    fun deleteMyLifeVaultEntry(entryId: String) {
        val repo = socialAndPodsRepo ?: return
        if (!isCloudAccount) return
        viewModelScope.launch {
            repo.deleteMyLifeVaultEntry(userId, entryId)
                .onSuccess { _uiState.update { it.copy(snackbarMessage = "Removed from My Life Vault.") } }
        }
    }

    fun shareMyLifeEntryToCircle(entry: MyLifeVaultEntry) {
        val repo = socialAndPodsRepo
        val chart = _uiState.value.calculatedChart
        if (!isCloudAccount || repo == null) {
            _uiState.update { it.copy(snackbarMessage = "Sign in with Google to share deliberately to Circle Social.") }
            return
        }
        val authorName = _uiState.value.ownResidentProfile?.displayName?.ifBlank { null }
            ?: chart?.input?.name ?: "Resident"
        val badge = chart?.let { "${it.type.name} · ${it.profile.code}" } ?: "Resident"
        viewModelScope.launch {
            repo.createPost(
                authorId = userId,
                authorName = authorName,
                authorBadge = badge,
                authorAvatarBase64 = _uiState.value.ownResidentProfile?.avatarBase64,
                tag = "MyLife Milestone",
                bodyText = "${entry.title}\n\n${entry.content}",
                imageBase64 = null,
                visibility = "public",
                provenanceState = ProvenanceEvidenceState.DIRECT_OBSERVATION,
            ).onSuccess {
                repo.upsertMyLifeVaultEntry(entry.copy(sharedToCircle = true))
                _uiState.update { it.copy(snackbarMessage = "Shared selected milestone to Circle Social.") }
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Share failed.") }
            }
        }
    }

    fun shareLabFindingToCircle(claim: ClaimTrial) {
        val repo = socialAndPodsRepo
        val chart = _uiState.value.calculatedChart
        if (!isCloudAccount || repo == null) {
            _uiState.update { it.copy(snackbarMessage = "Sign in with Google to publish Science Lab findings to Circle Social.") }
            return
        }
        val prov = when (claim.status) {
            ClaimOutcomeStatus.PENDING -> ProvenanceEvidenceState.HYPOTHESIS
            ClaimOutcomeStatus.PARTIAL -> ProvenanceEvidenceState.DIRECT_OBSERVATION
            ClaimOutcomeStatus.CONFIRMED -> ProvenanceEvidenceState.VERIFIED_RESULT
            ClaimOutcomeStatus.FALSIFIED -> ProvenanceEvidenceState.DIRECT_OBSERVATION
        }
        val authorName = _uiState.value.ownResidentProfile?.displayName?.ifBlank { null }
            ?: chart?.input?.name ?: "Researcher"
        val badge = chart?.let { "${it.type.name} · ${it.profile.code}" } ?: "Science Lab"
        val body = buildString {
            appendLine("[${claim.frameCategory.label} · ${prov.displayLabel} · ${claim.confidencePct}% confidence]")
            appendLine("Claim: ${claim.claimStatement}")
            if (claim.observableCriterion.isNotBlank()) appendLine("Criterion: ${claim.observableCriterion}")
            if (claim.evidenceNotes.isNotBlank()) append("Evidence: ${claim.evidenceNotes}")
        }.trim()
        viewModelScope.launch {
            repo.createPost(
                authorId = userId,
                authorName = authorName,
                authorBadge = badge,
                authorAvatarBase64 = _uiState.value.ownResidentProfile?.avatarBase64,
                tag = "Science Lab Finding",
                bodyText = body,
                imageBase64 = null,
                visibility = "public",
                provenanceState = prov,
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Published Science Lab finding (${prov.displayLabel}) to Circle.") }
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Publish failed.") }
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        val repo = socialAndPodsRepo ?: return
        if (!isCloudAccount) return
        viewModelScope.launch { repo.markNotificationRead(userId, notificationId) }
    }

    fun blockResident(targetUid: String, reason: String = "Hidden by resident") {
        val repo = socialAndPodsRepo ?: return
        if (!isCloudAccount || targetUid == userId) return
        viewModelScope.launch {
            repo.blockResident(userId, targetUid, reason)
                .onSuccess { _uiState.update { it.copy(snackbarMessage = "Resident blocked and removed from feeds.") } }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        val repo = socialAndPodsRepo ?: return
        if (!isCloudAccount) return
        viewModelScope.launch {
            repo.submitReport(userId, targetType, targetId, reason)
                .onSuccess { _uiState.update { it.copy(snackbarMessage = "Report submitted for review.") } }
        }
    }

    fun toggleDigitalTwin(enabled: Boolean, name: String, frameFocus: ZodiacFrame) {
        val cleanName = name.trim().ifBlank { "Mirror Companion" }
        _uiState.update { state ->
            val note = if (enabled) "Twin enabled with read-only vault boundary ($cleanName)" else "Twin paused by resident"
            state.copy(
                digitalTwinAgent = state.digitalTwinAgent.copy(
                    enabled = enabled,
                    name = cleanName,
                    activeFrameFocus = frameFocus,
                    developmentalNotes = (listOf(note) + state.digitalTwinAgent.developmentalNotes).take(12),
                    lastUpdatedMs = System.currentTimeMillis(),
                ),
                snackbarMessage = if (enabled) "Mirror Twin active (requires approval for external dispatches)." else "Mirror Twin paused.",
            )
        }
        val own = _uiState.value.ownResidentProfile
        val repo = socialAndPodsRepo
        if (isCloudAccount && repo != null && own != null) {
            viewModelScope.launch {
                repo.upsertResidentProfile(
                    own.copy(
                        digitalTwinEnabled = enabled,
                        digitalTwinName = cleanName,
                        digitalTwinAddress = OntologicalAddress.forResidentTwin(userId).uri,
                    )
                )
            }
        }
    }

    fun dispatchSwarmProposal(targetAddressUri: String, intent: String, requiresHumanApproval: Boolean) {
        val target = swarmBridge.resolveAddress(targetAddressUri)
        if (target == null) {
            _uiState.update { it.copy(snackbarMessage = "Invalid ontological address. Use onto://namespace/id/aspect.") }
            return
        }
        val proposal = swarmBridge.proposeHandoff(
            twin = _uiState.value.digitalTwinAgent,
            targetAddress = target,
            intent = intent,
            requiresExplicitApproval = requiresHumanApproval,
        )
        _uiState.update { state ->
            state.copy(
                swarmProposalHistory = (listOf(proposal) + state.swarmProposalHistory).take(10),
                snackbarMessage = proposal.protocolNote,
            )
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

    companion object {
        private const val SAMPLE_CHART_NAME = "Default Sample Chart"

        /** How many things that reached the twin, said to it or spelled by its swarm, can be taken back one at a time. */
        private const val TWIN_STEPS_BACK = 60

        /** The Moon, the fastest body, crosses a line in a little under two hours. */
        private const val TWIN_SKY_REFRESH_MS = 30L * 60L * 1000L

        /**
         * Whose chart the twin is made from: the one marked primary, or else the first the person added.
         * The seeded sample only counts while there is nothing else, and saving a friend changes nothing.
         */
        internal fun twinSourceChart(charts: List<SavedChart>): SavedChart? {
            val real = charts.filter { it.name != SAMPLE_CHART_NAME }
            return real.firstOrNull { it.primaryChart }
                ?: real.minByOrNull { it.createdAt ?: RecordTimestamp() }
                ?: charts.firstOrNull()
        }
    }

    class Factory(
        private val context: Context,
        private val userId: String,
        private val repository: HumanDesignStore,
        private val studyLibrary: StudyLibraryStore,
        private val resonanceRepository: ResonanceRepository,
        private val socialAndPodsRepo: FirestoreSocialAndPodsRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                appContext = context.applicationContext,
                userId = userId,
                repository = repository,
                studyLibrary = studyLibrary,
                resonanceRepository = resonanceRepository,
                socialAndPodsRepo = socialAndPodsRepo,
            ) as T
        }
    }
}
