package com.example.ui.screens

import com.example.engine.SwarmView
import com.example.ui.components.NoSwarm
import kotlinx.coroutines.flow.StateFlow
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Science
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
import androidx.compose.ui.unit.dp
import com.example.engine.ZodiacFrame
import com.example.firebase.ClaimOutcomeStatus
import com.example.firebase.ClaimTrial
import com.example.firebase.ExperimentVerdict
import com.example.firebase.LabFrameCategory
import com.example.firebase.MyLifeVaultEntry
import com.example.firebase.Resonance16Store
import com.example.firebase.UiState
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.viewmodel.AtlasUiState

enum class ScienceLabMode(
    val label: String,
    val subtitle: String,
    val category: String,
    val testTag: String,
) {
    EMPIRICAL_LAB(
        label = "Science Lab & 14-Day",
        subtitle = "Falsifiable claims calibration & somatic Authority experiments",
        category = "Empirical Self-Science",
        testTag = "science_tab_lab",
    ),
    MY_LIFE_VAULT(
        label = "My Life Private Vault & Twin",
        subtitle = "6-layer private cultivation vault, deliberate sharing & Mirror Twin",
        category = "Personal Vault & Agentic",
        testTag = "science_tab_my_life_vault",
    ),
    TRACKERS_PDF(
        label = "Trackers, Compare & PDF",
        subtitle = "28.5-Day Lunar, Emotional Wave, Conditioning/PHS & PDF",
        category = "Empirical Self-Science",
        testTag = "science_tab_trackers_pdf",
    ),
    MATTER_LAB(
        label = "Programmable Matter 24×24 & 48×48",
        subtitle = "Hanakata 576/2304-particle 13-well lattice, lam=0 & HPO search",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_matter_lab",
    ),
    AUTOMIND_SEARCH(
        label = "BM25 Papers & 6D Search",
        subtitle = "338 papers, 150 techniques, Study docs & Sealable 6D A/B tree",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_automind_search",
    ),
    DECISION_CABINET(
        label = "Decision Cabinet",
        subtitle = "Multi-advisor deliberation & post-decision outcome audit",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_decision_cabinet",
    ),
    CULTIVATION_STELLAR(
        label = "MyLife 6-Layer & Stellar",
        subtitle = "Opt-in 6-Layer autonomous cycle & Stellar Experiments/Provenance",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_cultivation_stellar",
    ),
    DAILY_ASSISTANCE(
        label = "Daily Check-In & Assistance",
        subtitle = "Date-keyed resonance/mood check-in, endeavors & evidence brief",
        category = "Personal Vault & Agentic",
        testTag = "science_tab_daily_assistance",
    ),
    PLAYABLE_EXPERIMENTS(
        label = "Playable A/B Experiences",
        subtitle = "Sealed 3/5-round hypothesis sessions & contradiction tracking",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_playable",
    ),
    KNOWLEDGE_LIBRARY(
        label = "Knowledge Library & Quotes",
        subtitle = "Multi-format upload, extractive summary & verbatim quote retrieval",
        category = "AutoMind 1.6 Engines",
        testTag = "science_tab_knowledge",
    ),
    SAGE_WORKFLOWS(
        label = "Sage Coach Workflows",
        subtitle = "Optional career, startup, crisis & contemplative reflection flows",
        category = "Cognitive & Probability Labs",
        testTag = "science_tab_sage_coach",
    ),
    NEUROWEAVER_LAB(
        label = "NeuroWeaver Metacognition",
        subtitle = "Meta-recursive 4-boundary lens & 2-layer pre-prompt protocol",
        category = "Cognitive & Probability Labs",
        testTag = "science_tab_neuroweaver",
    ),
    BEER_PROBABILITY(
        label = "Beer Probability & Monte Carlo",
        subtitle = "Mystery, Fifty & Misc puzzles with live convergence plots",
        category = "Cognitive & Probability Labs",
        testTag = "science_tab_beer_prob",
    ),
    APPS_EXTENSIONS(
        label = "Apps, Games & Activities",
        subtitle = "Custom https:// web tools, native activities & built-in Stellar Lab",
        category = "Extensions & Settings",
        testTag = "science_tab_apps",
    ),
    SETTINGS_ASSESSMENT(
        label = "Settings, Alerts & Resources",
        subtitle = "Daily local-time timed assessment & 7 r1.6 dev resources",
        category = "Extensions & Settings",
        testTag = "science_tab_settings",
    ),
}

@Composable
fun ScienceLabScreen(
    state: AtlasUiState,
    onAddExperiment: (day: Int, hypothesis: String, context: String, signal: String, action: String, outcome: String, verdict: ExperimentVerdict) -> Unit,
    onUpdateExperiment: (id: String, outcome: String, verdict: ExperimentVerdict) -> Unit,
    onDeleteExperiment: (id: String) -> Unit,
    onAddClaimTrial: (LabFrameCategory, String, String, Int) -> Unit,
    onResolveClaimTrial: (String, ClaimOutcomeStatus, String) -> Unit,
    onDeleteClaimTrial: (String) -> Unit,
    r16Store: Resonance16Store,
    onSelectChart: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onShareLabFinding: (ClaimTrial) -> Unit = {},
    onSaveVaultEntry: (id: String?, layerKey: String, title: String, content: String, moodOrEnergy: String, tagsCsv: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteVaultEntry: (String) -> Unit = {},
    onShareVaultToCircle: (MyLifeVaultEntry) -> Unit = {},
    onToggleDigitalTwin: (Boolean, String, ZodiacFrame) -> Unit = { _, _, _ -> },
    onDispatchSwarmProposal: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onTwinHears: (String) -> Unit = {},
    onTwinMeets: (String?) -> Unit = {},
    onTwinBack: () -> Unit = {},
    onTwinWear: (String, String) -> Unit = { _, _ -> },
    onTwinLookBack: () -> Unit = {},
    swarmView: StateFlow<SwarmView?> = NoSwarm,
    onImportStudyUri: (Uri) -> Unit = {},
    onAddStudyNote: (String, String) -> Unit = { _, _ -> },
    onToggleStudyDoc: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteStudyDoc: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var modeName by rememberSaveable { mutableStateOf(ScienceLabMode.EMPIRICAL_LAB.name) }
    val mode = ScienceLabMode.entries.firstOrNull { it.name == modeName } ?: ScienceLabMode.EMPIRICAL_LAB

    BackHandler(enabled = mode != ScienceLabMode.EMPIRICAL_LAB) {
        modeName = ScienceLabMode.EMPIRICAL_LAB.name
    }

    val chart = state.activeFrameChart ?: state.calculatedChart
    val savedCharts = (state.chartsState as? UiState.Success)?.data.orEmpty()
    val chartId = state.selectedChartId ?: "default"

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
                text = "Science & Research Lab",
                style = MaterialTheme.typography.headlineSmall,
            )
            GroupedDropdownSelector(
                categoryLabel = "Science & AutoMind Module",
                selectedValue = mode,
                options = remember {
                    ScienceLabMode.entries.map { m ->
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
                anchorTestTag = "science_mode_dropdown",
                leadingIcon = Icons.Outlined.Science,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (mode) {
                ScienceLabMode.EMPIRICAL_LAB -> ReadingsAndLabScreen(
                    state = state,
                    onSelectMapKind = {},
                    onSelectQuestionLens = {},
                    onSelectTopicFocus = {},
                    onAddExperiment = onAddExperiment,
                    onUpdateExperiment = onUpdateExperiment,
                    onDeleteExperiment = onDeleteExperiment,
                    onAddClaimTrial = onAddClaimTrial,
                    onResolveClaimTrial = onResolveClaimTrial,
                    onDeleteClaimTrial = onDeleteClaimTrial,
                    onSaveResonanceBeacon = { _, _, _, _, _, _, _ -> },
                    onProposeResonanceExchange = { _, _ -> },
                    onRespondToResonanceLink = { _, _ -> },
                    onAskCoachForExchange = {},
                    r16Store = r16Store,
                    onSelectChart = onSelectChart,
                    onShowMessage = onShowMessage,
                    onShareLabFinding = onShareLabFinding,
                    forcedSubTab = ReadingsSubTab.LAB,
                    showHeaderAndSubTabs = false,
                )

                ScienceLabMode.MY_LIFE_VAULT -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 820.dp)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            MyLifeVaultSection(
                                state = state,
                                onSaveVaultEntry = onSaveVaultEntry,
                                onDeleteVaultEntry = onDeleteVaultEntry,
                                onShareToCircle = onShareVaultToCircle,
                            )
                            DigitalTwinArchitectureSection(
                                state = state,
                                onToggleTwin = onToggleDigitalTwin,
                                onDispatchSwarmProposal = onDispatchSwarmProposal,
                                onTwinHears = onTwinHears,
                    onTwinMeets = onTwinMeets,
                                onTwinBack = onTwinBack,
                                onTwinWear = onTwinWear,
                                onTwinLookBack = onTwinLookBack,
                                swarmView = swarmView,
                            )
                        }
                    }
                }

                ScienceLabMode.NEUROWEAVER_LAB -> {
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
                                NeuroWeaverSection(
                                    chart = chart,
                                    onShowMessage = onShowMessage,
                                )
                            }
                        }
                    }
                }

                ScienceLabMode.BEER_PROBABILITY -> {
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
                                BeerProbabilitySection(chart = chart)
                            }
                        }
                    }
                }

                ScienceLabMode.PLAYABLE_EXPERIMENTS,
                ScienceLabMode.KNOWLEDGE_LIBRARY,
                ScienceLabMode.SAGE_WORKFLOWS,
                ScienceLabMode.APPS_EXTENSIONS,
                ScienceLabMode.SETTINGS_ASSESSMENT -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 820.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            item {
                                when (mode) {
                                    ScienceLabMode.PLAYABLE_EXPERIMENTS -> PlayableExperiencesSection(
                                        chartId = chartId,
                                        r16State = state.r16State,
                                        r16Store = r16Store,
                                        onShowMessage = onShowMessage,
                                    )
                                    ScienceLabMode.KNOWLEDGE_LIBRARY -> KnowledgeLibrarySection(
                                        studyDocs = state.studyDocs,
                                        onImportStudyUri = onImportStudyUri,
                                        onAddStudyNote = onAddStudyNote,
                                        onToggleStudyDoc = onToggleStudyDoc,
                                        onDeleteStudyDoc = onDeleteStudyDoc,
                                        onShowMessage = onShowMessage,
                                    )
                                    ScienceLabMode.SAGE_WORKFLOWS -> SageCoachWorkflowsSection(
                                        chartId = chartId,
                                        r16State = state.r16State,
                                        r16Store = r16Store,
                                        onShowMessage = onShowMessage,
                                    )
                                    ScienceLabMode.APPS_EXTENSIONS -> ResidentExtensionsSection(
                                        r16State = state.r16State,
                                        r16Store = r16Store,
                                        onOpenBuiltInStellarLab = { modeName = ScienceLabMode.CULTIVATION_STELLAR.name },
                                        onShowMessage = onShowMessage,
                                    )
                                    ScienceLabMode.SETTINGS_ASSESSMENT -> TimedAssessmentSettingsSection(
                                        r16State = state.r16State,
                                        r16Store = r16Store,
                                        onShowMessage = onShowMessage,
                                    )
                                    ScienceLabMode.EMPIRICAL_LAB,
                                    ScienceLabMode.MY_LIFE_VAULT,
                                    ScienceLabMode.NEUROWEAVER_LAB,
                                    ScienceLabMode.BEER_PROBABILITY,
                                    ScienceLabMode.TRACKERS_PDF,
                                    ScienceLabMode.MATTER_LAB,
                                    ScienceLabMode.AUTOMIND_SEARCH,
                                    ScienceLabMode.DECISION_CABINET,
                                    ScienceLabMode.CULTIVATION_STELLAR,
                                    ScienceLabMode.DAILY_ASSISTANCE -> Unit
                                }
                            }
                        }
                    }
                }

                else -> {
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
                                contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                item {
                                    when (mode) {
                                        ScienceLabMode.TRACKERS_PDF -> TrackersCompareAndPdfContent(
                                            chart = chart,
                                            chartId = chartId,
                                            savedCharts = savedCharts,
                                            r16State = state.r16State,
                                            r16Store = r16Store,
                                            onSelectChart = onSelectChart,
                                            onShowMessage = onShowMessage,
                                        )
                                        ScienceLabMode.MATTER_LAB -> ProgrammableMatterLabContent()
                                        ScienceLabMode.AUTOMIND_SEARCH -> AutoMindBm25AndSearchContent(
                                            chart = chart,
                                            studyDocs = state.studyDocs,
                                            chartId = chartId,
                                            r16Store = r16Store,
                                            onShowMessage = onShowMessage,
                                        )
                                        ScienceLabMode.DECISION_CABINET -> DecisionCabinetContent(
                                            chart = chart,
                                            chartId = chartId,
                                            r16State = state.r16State,
                                            r16Store = r16Store,
                                        )
                                        ScienceLabMode.CULTIVATION_STELLAR -> CultivationAndStellarContent(
                                            chart = chart,
                                            r16State = state.r16State,
                                            r16Store = r16Store,
                                            chartId = chartId,
                                            onShowMessage = onShowMessage,
                                        )
                                        ScienceLabMode.DAILY_ASSISTANCE -> DailyCheckInAndAssistanceSection(
                                            chart = chart,
                                            chartId = chartId,
                                            r16State = state.r16State,
                                            r16Store = r16Store,
                                            studyDocs = state.studyDocs,
                                            onShowMessage = onShowMessage,
                                        )
                                        ScienceLabMode.EMPIRICAL_LAB,
                                        ScienceLabMode.MY_LIFE_VAULT,
                                        ScienceLabMode.NEUROWEAVER_LAB,
                                        ScienceLabMode.BEER_PROBABILITY,
                                        ScienceLabMode.PLAYABLE_EXPERIMENTS,
                                        ScienceLabMode.KNOWLEDGE_LIBRARY,
                                        ScienceLabMode.SAGE_WORKFLOWS,
                                        ScienceLabMode.APPS_EXTENSIONS,
                                        ScienceLabMode.SETTINGS_ASSESSMENT -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
