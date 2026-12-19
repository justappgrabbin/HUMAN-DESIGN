package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.engine.BirthInput
import com.example.engine.ResonanceMatchResult
import com.example.engine.ZodiacFrame
import com.example.firebase.FirestoreSocialAndPodsRepository
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.Resonance16Store
import com.example.firebase.ResonanceLinkStatus
import com.example.firebase.UiState
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.viewmodel.AtlasUiState
import com.example.ui.viewmodel.DeepMapKind
import com.example.ui.viewmodel.QuestionLensKind
import com.example.ui.viewmodel.TopicFocusKind
import java.time.Instant

enum class ResonanceMode(
    val label: String,
    val subtitle: String,
    val category: String,
    val testTag: String,
) {
    DIRECTORY(
        label = "Resonance Network & Beacon",
        subtitle = "Saved Circle pairing, Beacon profile & Exchange proposals",
        category = "Network & Exchange",
        testTag = "res_tab_directory",
    ),
    RESIDENT_IDENTITY(
        label = "Resident Identity & Preferences",
        subtitle = "Unified profile, skills, photo, consent toggles & Twin mirror",
        category = "Identity & Profile",
        testTag = "res_tab_resident_identity",
    ),
    PODS(
        label = "Collaborative Pods & Groups",
        subtitle = "Shared endeavors, Penta/Wa synergy, group chat & open roles",
        category = "Pods & Co-Creation",
        testTag = "res_tab_pods",
    ),
    OPPORTUNITY_ENGINE(
        label = "Enkronos Opportunity Engine",
        subtitle = "Discover, score (Leverage/Access/Alignment/Optionality) & outreach",
        category = "Opportunity & Strategy",
        testTag = "res_tab_opportunity",
    ),
    SOCIAL_CIRCLE(
        label = "Circle Feed, Stories & Chat",
        subtitle = "Circular stories, reaction posts, public rooms & direct chat",
        category = "Community & Messaging",
        testTag = "res_tab_social",
    ),
    SYNASTRY(
        label = "Synastry & Composite",
        subtitle = "Two-person BodyGraph composite & electromagnetic bridges",
        category = "Relational Synastry",
        testTag = "res_tab_synastry",
    ),
    PENTA_FORMS(
        label = "Penta, Wa & Forms",
        subtitle = "Family / BG5 group aura dynamics & vehicle forms",
        category = "Group Auric Dynamics",
        testTag = "res_tab_penta",
    ),
}

@Composable
fun ResonanceNetworkScreen(
    state: AtlasUiState,
    onSelectMapKind: (DeepMapKind) -> Unit,
    onSelectQuestionLens: (QuestionLensKind) -> Unit,
    onSelectTopicFocus: (TopicFocusKind) -> Unit,
    onSaveResonanceBeacon: (
        displayName: String,
        locationCity: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        openForExchange: Boolean,
        publishToCloud: Boolean,
    ) -> Unit,
    onProposeResonanceExchange: (ResonanceMatchResult, String) -> Unit,
    onRespondToResonanceLink: (String, ResonanceLinkStatus) -> Unit,
    onAskCoachForExchange: (ResonanceMatchResult) -> Unit,
    onUpdateTransitInstant: (Instant) -> Unit,
    onSelectTransitFrame: (ZodiacFrame) -> Unit,
    onUpdateProgressionInstant: (Instant) -> Unit,
    onSelectProgressionFrame: (ZodiacFrame) -> Unit,
    onUpdateReturnsYear: (Int) -> Unit,
    onSelectPartnerSavedChart: (String) -> Unit,
    onApplyCustomPartner: (BirthInput) -> Unit,
    r16Store: Resonance16Store,
    onSelectChart: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    socialRepo: FirestoreSocialAndPodsRepository? = null,
    opportunityAndSocialStore: OpportunityAndSocialStore? = null,
    onSaveResidentIdentity: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onBlockResident: (String, String) -> Unit = { _, _ -> },
    onReportContent: (String, String, String) -> Unit = { _, _, _ -> },
    onMarkNotificationRead: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var modeName by rememberSaveable { mutableStateOf(ResonanceMode.DIRECTORY.name) }
    val mode = ResonanceMode.entries.firstOrNull { it.name == modeName } ?: ResonanceMode.DIRECTORY

    BackHandler(enabled = mode != ResonanceMode.DIRECTORY) {
        modeName = ResonanceMode.DIRECTORY.name
    }

    val context = LocalContext.current
    val defaultSocialStore = remember(context) { OpportunityAndSocialStore(context) }
    val oppSocialStore = opportunityAndSocialStore ?: defaultSocialStore
    val chart = state.activeFrameChart ?: state.calculatedChart
    val savedCharts = (state.chartsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Resonance Network",
                style = MaterialTheme.typography.headlineSmall,
            )
            GroupedDropdownSelector(
                categoryLabel = "Resonance Workspace",
                selectedValue = mode,
                options = remember {
                    ResonanceMode.entries.map { m ->
                        DropdownOption(
                            value = m,
                            label = m.label,
                            subtitle = m.subtitle,
                            category = m.category,
                            testTag = m.testTag,
                        )
                    }
                },
                onSelect = { modeName = it.name },
                anchorTestTag = "resonance_mode_dropdown",
                leadingIcon = Icons.Outlined.Hub,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (mode) {
                ResonanceMode.DIRECTORY -> ReadingsAndLabScreen(
                    state = state,
                    onSelectMapKind = onSelectMapKind,
                    onSelectQuestionLens = onSelectQuestionLens,
                    onSelectTopicFocus = onSelectTopicFocus,
                    onAddExperiment = { _, _, _, _, _, _, _ -> },
                    onUpdateExperiment = { _, _, _ -> },
                    onDeleteExperiment = {},
                    onAddClaimTrial = { _, _, _, _ -> },
                    onResolveClaimTrial = { _, _, _ -> },
                    onDeleteClaimTrial = {},
                    onSaveResonanceBeacon = onSaveResonanceBeacon,
                    onProposeResonanceExchange = onProposeResonanceExchange,
                    onRespondToResonanceLink = onRespondToResonanceLink,
                    onAskCoachForExchange = onAskCoachForExchange,
                    r16Store = r16Store,
                    onSelectChart = onSelectChart,
                    onShowMessage = onShowMessage,
                    forcedSubTab = ReadingsSubTab.RESONANCE,
                    showHeaderAndSubTabs = false,
                )

                ResonanceMode.RESIDENT_IDENTITY -> {
                    if (chart == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select or create a birth chart first.")
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                ResidentIdentitySection(
                                    chart = chart,
                                    state = state,
                                    onSaveIdentity = onSaveResidentIdentity,
                                )
                            }
                        }
                    }
                }

                ResonanceMode.PODS -> {
                    if (chart == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select or create a birth chart first.")
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                PodsCollaborationSection(
                                    chart = chart,
                                    state = state,
                                    socialRepo = socialRepo,
                                    onShowMessage = onShowMessage,
                                )
                            }
                        }
                    }
                }

                ResonanceMode.SYNASTRY -> CyclesAndSynastryScreen(
                    state = state,
                    onUpdateTransitInstant = onUpdateTransitInstant,
                    onSelectTransitFrame = onSelectTransitFrame,
                    onUpdateProgressionInstant = onUpdateProgressionInstant,
                    onSelectProgressionFrame = onSelectProgressionFrame,
                    onUpdateReturnsYear = onUpdateReturnsYear,
                    onSelectPartnerSavedChart = onSelectPartnerSavedChart,
                    onApplyCustomPartner = onApplyCustomPartner,
                    forcedSubTab = CyclesSubTab.SYNASTRY,
                    showSubTabSelector = false,
                    showInspectorSheet = false,
                )

                ResonanceMode.PENTA_FORMS -> {
                    if (chart == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select or create a birth chart first.")
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                item {
                                    PentaWaAndFormsContent(
                                        chart = chart,
                                        savedCharts = savedCharts,
                                    )
                                }
                            }
                        }
                    }
                }

                ResonanceMode.OPPORTUNITY_ENGINE -> {
                    if (chart == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select or create a birth chart first.")
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                OpportunityEngineSection(
                                    chart = chart,
                                    selfBeacon = state.selfResonanceBeacon,
                                    matches = state.resonanceMatches,
                                    store = oppSocialStore,
                                    onShowMessage = onShowMessage,
                                    discoverableResidents = state.discoverableResidents,
                                    publicPods = state.publicPods,
                                )
                            }
                        }
                    }
                }

                ResonanceMode.SOCIAL_CIRCLE -> {
                    if (chart == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select or create a birth chart first.")
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                CircleSocialSection(
                                    chart = chart,
                                    savedCharts = savedCharts,
                                    store = oppSocialStore,
                                    state = state,
                                    socialRepo = socialRepo,
                                    onShowMessage = onShowMessage,
                                    onBlockResident = onBlockResident,
                                    onReportContent = onReportContent,
                                    onMarkNotificationRead = onMarkNotificationRead,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
