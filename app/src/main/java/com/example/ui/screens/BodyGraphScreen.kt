package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.BirthInput
import com.example.engine.CalculatedChart
import com.example.engine.HdAssetLoader
import com.example.engine.PlanetaryActivation
import com.example.engine.ReadingContentEngine
import com.example.engine.SensitivityReport
import com.example.engine.ZodiacFrame
import com.example.firebase.NodeCalculationMode
import com.example.firebase.SavedChart
import com.example.firebase.UiState
import com.example.ui.components.ChartEditorSheet
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.components.MechanicInspectorSheet
import com.example.ui.components.RaveBodyGraphSection
import com.example.ui.viewmodel.AtlasUiState
import com.example.ui.viewmodel.DeepMapKind
import com.example.ui.viewmodel.InspectorTarget
import com.example.ui.viewmodel.QuestionLensKind
import com.example.ui.viewmodel.TopicFocusKind
import java.time.Instant

private enum class BodyGraphSubTab(
    val label: String,
    val subtitle: String,
    val category: String,
    val testTag: String,
) {
    GRAPH("BodyGraph", "Interactive Rave chart, planet tables & channels", "Core Mechanics", "bg_subtab_graph"),
    VARIABLES_PHS("Variables & PHS", "4 Transformation arrows, PHS & 16 configurations", "Core Mechanics", "bg_subtab_variables_phs"),
    RAVE_PSYCH("Rave Psychology", "Motivation, Transference, Perspective & Base", "Core Mechanics", "bg_subtab_rave_psych"),
    LINES_384("384 Lines & Codons", "64 Gates, exaltations, detriments & amino acids", "Core Mechanics", "bg_subtab_lines_384"),
    DREAMRAVE("DreamRave", "Nocturnal 5-Center sleeping matrix & portals", "Core Mechanics", "bg_subtab_dreamrave"),
    PENTA_FORMS("Penta, Wa & Forms", "Family / BG5 group dynamics & non-human forms", "Core Mechanics", "bg_subtab_penta_forms"),
    DEEP_MAPS("Deep Maps", "Body, Talent, Wealth, Relationship & Mission", "Readings & Insights", "readings_subtab_deep_maps"),
    LENSES("Lenses & Audit", "3-Layer Audit, 4 Question Lenses & 12 Topics", "Readings & Insights", "readings_subtab_lenses"),
    BODY_CAREER("Body & Career", "Career rhythm, environment & 9-center map", "Readings & Insights", "readings_subtab_body_career"),
    TRANSITS("Transits", "Daily transit sky overlay & temporary channels", "Cycles & Sky", "cycles_subtab_transits"),
    MANDALA_ASTRO("Mandala & Astro", "360° Wheel, Houses, Relocation, Jyotish & 2027", "Cycles & Sky", "cycles_subtab_mandala_astro"),
    PROGRESSIONS("Progressions", "Secondary progressions (1 day = 1 year)", "Cycles & Sky", "cycles_subtab_progressions"),
    ASTRO_BOOLEAN("Astro-HD & Boolean", "6-bit hexagram vectors & Lo Shu squares", "Cycles & Sky", "cycles_subtab_astro_boolean"),
    RETURNS("Life Returns", "Solar, Saturn, Uranus & Chiron return passes", "Cycles & Sky", "cycles_subtab_returns"),
    GENE_KEYS("Gene Keys & Golden Path", "Hologenetic 11 Spheres: Shadow, Gift & Siddhi", "Readings & Insights", "bg_subtab_gene_keys"),
    DAILY_HOROSCOPE("Daily Horoscope & Sky", "Live transit horoscope, 4 vibe meters & 12-sign pulse", "Readings & Insights", "readings_subtab_horoscope"),
    YIJING_HEXAGRAMS("YiJing Hexagram Lab", "Nuclear, Opposite & Inverted 64-Hexagram geometry", "Core Mechanics", "bg_subtab_yijing"),
    TAIBU_BAZI("BaZi & Taibu Divination", "Four Pillars (八字), Wu Xing, Meihua Yishu & Xiao Liuren", "Core Mechanics", "bg_subtab_taibu_bazi"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyGraphScreen(
    state: AtlasUiState,
    onSelectChart: (String) -> Unit,
    onSelectZodiacFrame: (ZodiacFrame) -> Unit,
    onSaveChart: (existingId: String?, BirthInput, primary: Boolean) -> Unit,
    onDeleteChart: (String) -> Unit,
    onOpenInspector: (InspectorTarget?) -> Unit,
    onSaveMechanicNote: (String, String) -> Unit = { _, _ -> },
    onSelectMapKind: (DeepMapKind) -> Unit = {},
    onSelectQuestionLens: (QuestionLensKind) -> Unit = {},
    onSelectTopicFocus: (TopicFocusKind) -> Unit = {},
    onUpdateTransitInstant: (Instant) -> Unit = {},
    onSelectTransitFrame: (ZodiacFrame) -> Unit = {},
    onUpdateProgressionInstant: (Instant) -> Unit = {},
    onSelectProgressionFrame: (ZodiacFrame) -> Unit = {},
    onUpdateReturnsYear: (Int) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }

    var subTabName by rememberSaveable { mutableStateOf(BodyGraphSubTab.GRAPH.name) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    val coreFocusedTabs = remember {
        setOf(
            BodyGraphSubTab.GRAPH,
            BodyGraphSubTab.VARIABLES_PHS,
            BodyGraphSubTab.DEEP_MAPS,
            BodyGraphSubTab.LENSES,
            BodyGraphSubTab.TRANSITS,
            BodyGraphSubTab.GENE_KEYS,
        )
    }
    val subTab = BodyGraphSubTab.entries.firstOrNull { it.name == subTabName } ?: BodyGraphSubTab.GRAPH
    var editingExistingChart by remember { mutableStateOf<SavedChart?>(null) }
    var showCreateChartSheet by remember { mutableStateOf(false) }
    var showTrustChainDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = subTab != BodyGraphSubTab.GRAPH) {
        subTabName = BodyGraphSubTab.GRAPH.name
    }

    val chartsList = (state.chartsState as? UiState.Success)?.data.orEmpty()
    val activeSaved = chartsList.firstOrNull { it.id == state.selectedChartId }
    val chart = state.activeFrameChart

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChartSwitcherHeader(
                    charts = chartsList,
                    selectedChartId = state.selectedChartId,
                    onSelectChart = onSelectChart,
                    onCreateNew = { showCreateChartSheet = true },
                    onEditCurrent = { editingExistingChart = activeSaved },
                )

                if (chart != null) {
                    val isReadingTab = subTab == BodyGraphSubTab.DEEP_MAPS ||
                        subTab == BodyGraphSubTab.LENSES ||
                        subTab == BodyGraphSubTab.BODY_CAREER
                    val visibleTabs = remember(focusMode) {
                        if (focusMode) BodyGraphSubTab.entries.filter { it in coreFocusedTabs }
                        else BodyGraphSubTab.entries
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GroupedDropdownSelector(
                            categoryLabel = if (focusMode) "Essential Views (Minimal Focus)" else "Chart, Readings & Cycles Explorer",
                            selectedValue = subTab,
                            options = remember(visibleTabs) {
                                visibleTabs.map { entry ->
                                    DropdownOption(
                                        value = entry,
                                        label = entry.label,
                                        subtitle = entry.subtitle,
                                        category = entry.category,
                                        testTag = entry.testTag,
                                    )
                                }
                            },
                            onSelect = { subTabName = it.name },
                            anchorTestTag = "bg_view_dropdown",
                            leadingIcon = Icons.Outlined.Explore,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = focusMode,
                            onClick = {
                                val next = !focusMode
                                focusMode = next
                                if (next && subTab !in coreFocusedTabs) {
                                    subTabName = BodyGraphSubTab.GRAPH.name
                                }
                            },
                            label = { Text("Focus") },
                            modifier = Modifier.testTag("bg_focus_mode_toggle"),
                        )
                        if (isReadingTab) {
                            ShareReadingBookletButton(
                                chart = state.calculatedChart ?: chart,
                                sensitivity = state.sensitivityReport,
                                constants = constants,
                                onShowMessage = onShowMessage,
                            )
                        }
                    }
                }
            }

            if (state.chartsState is UiState.Loading || (state.isCalculatingChart && chart == null)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Computing Tropical, Draconic Mean/True & Fagan-Bradley ephemeris...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (state.chartsState is UiState.Error) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.chartsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (chart != null) {
                when (subTab) {
                    BodyGraphSubTab.GRAPH -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                    // 2) Birth Timestamp, Sensitivity Pill & Calculation Trust Chain
                    item {
                        ChartMetadataRibbon(
                            chart = chart,
                            sensitivity = state.sensitivityReport,
                            onOpenTrustChain = { showTrustChainDialog = true },
                            onEditBirthTime = { editingExistingChart = activeSaved },
                        )
                    }

                    // 2b) Multi-Frame Consciousness Layer Selector (Tropical / Draconic Mean / Draconic True / Fagan Sidereal)
                    item {
                        ZodiacFrameLayerSelector(
                            selectedFrame = state.selectedZodiacFrame,
                            activeChart = chart,
                            onSelectFrame = onSelectZodiacFrame,
                        )
                    }

                    // 3) Interactive Authentic Rave BodyGraph + Symmetrical Planet Tables + Variables
                    item {
                        RaveBodyGraphSection(
                            chart = chart,
                            selectedInspector = state.inspectorTarget,
                            onSelectInspector = onOpenInspector,
                        )
                    }

                    // 4) 4-Column Quick Mechanics Grid + Incarnation Cross
                    item {
                        QuickMechanicsCard(chart = chart)
                    }

                    // 4b) Astrology Placements Table (Sign, Element, Modality, Decan, Dignity + Gate.Line)
                    item {
                        AstrologyPlacementsSection(
                            chart = chart,
                            onSelectActivation = { side, act ->
                                onOpenInspector(InspectorTarget.Activation(side, act))
                            },
                        )
                    }

                    // 5) "First Know These Three Things"
                    item {
                        FirstThreeThingsSection(chart = chart)
                    }

                    // 6) Defined Channels Expanded Cards
                    item {
                        DefinedChannelsSection(
                            chart = chart,
                            onSelectChannel = { ch -> onOpenInspector(InspectorTarget.Channel(ch)) },
                        )
                    }

                    // 7) Circuitry Balance & Hanging / Split-Bridge Gates
                    item {
                            CircuitryAndHangingSection(
                                chart = chart,
                                constants = constants,
                            )
                        }

                        item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }

                    BodyGraphSubTab.VARIABLES_PHS,
                    BodyGraphSubTab.RAVE_PSYCH,
                    BodyGraphSubTab.LINES_384,
                    BodyGraphSubTab.DREAMRAVE,
                    BodyGraphSubTab.PENTA_FORMS -> {
                        val initialVfTab = when (subTab) {
                            BodyGraphSubTab.VARIABLES_PHS -> VariablesFormsTab.VARIABLES_PHS
                            BodyGraphSubTab.RAVE_PSYCH -> VariablesFormsTab.RAVE_PSYCH
                            BodyGraphSubTab.LINES_384 -> VariablesFormsTab.LINES_384
                            BodyGraphSubTab.DREAMRAVE -> VariablesFormsTab.DREAMRAVE
                            BodyGraphSubTab.PENTA_FORMS -> VariablesFormsTab.PENTA_WA_FORMS
                            BodyGraphSubTab.GRAPH,
                            BodyGraphSubTab.DEEP_MAPS,
                            BodyGraphSubTab.LENSES,
                            BodyGraphSubTab.BODY_CAREER,
                            BodyGraphSubTab.TRANSITS,
                            BodyGraphSubTab.MANDALA_ASTRO,
                            BodyGraphSubTab.PROGRESSIONS,
                            BodyGraphSubTab.ASTRO_BOOLEAN,
                            BodyGraphSubTab.RETURNS,
                            BodyGraphSubTab.GENE_KEYS,
                            BodyGraphSubTab.DAILY_HOROSCOPE,
                            BodyGraphSubTab.YIJING_HEXAGRAMS,
                            BodyGraphSubTab.TAIBU_BAZI -> VariablesFormsTab.VARIABLES_PHS
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                VariablesAndFormsSection(
                                    chart = chart,
                                    savedCharts = chartsList,
                                    initialTab = initialVfTab,
                                    transitInstant = state.transitInstant,
                                    showTabSelector = false,
                                    onInspectGateNumber = { gateNum -> onOpenInspector(InspectorTarget.RawGate(gateNum)) },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }

                    BodyGraphSubTab.DEEP_MAPS,
                    BodyGraphSubTab.LENSES,
                    BodyGraphSubTab.BODY_CAREER -> {
                        val readingTab = when (subTab) {
                            BodyGraphSubTab.DEEP_MAPS -> ReadingsSubTab.DEEP_MAPS
                            BodyGraphSubTab.LENSES -> ReadingsSubTab.LENSES
                            else -> ReadingsSubTab.BODY_CAREER
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ReadingsAndLabScreen(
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
                                onSaveResonanceBeacon = { _, _, _, _, _, _, _ -> },
                                onProposeResonanceExchange = { _, _ -> },
                                onRespondToResonanceLink = { _, _ -> },
                                onAskCoachForExchange = {},
                                onShowMessage = onShowMessage,
                                forcedSubTab = readingTab,
                                showHeaderAndSubTabs = false,
                            )
                        }
                    }

                    BodyGraphSubTab.TRANSITS,
                    BodyGraphSubTab.MANDALA_ASTRO,
                    BodyGraphSubTab.PROGRESSIONS,
                    BodyGraphSubTab.ASTRO_BOOLEAN,
                    BodyGraphSubTab.RETURNS -> {
                        val cycleTab = when (subTab) {
                            BodyGraphSubTab.TRANSITS -> CyclesSubTab.TRANSITS
                            BodyGraphSubTab.MANDALA_ASTRO -> CyclesSubTab.MANDALA_ASTRO
                            BodyGraphSubTab.PROGRESSIONS -> CyclesSubTab.PROGRESSIONS
                            BodyGraphSubTab.ASTRO_BOOLEAN -> CyclesSubTab.ASTRO_BOOLEAN
                            BodyGraphSubTab.RETURNS -> CyclesSubTab.RETURNS
                            BodyGraphSubTab.GRAPH,
                            BodyGraphSubTab.VARIABLES_PHS,
                            BodyGraphSubTab.RAVE_PSYCH,
                            BodyGraphSubTab.LINES_384,
                            BodyGraphSubTab.DREAMRAVE,
                            BodyGraphSubTab.PENTA_FORMS,
                            BodyGraphSubTab.DEEP_MAPS,
                            BodyGraphSubTab.LENSES,
                            BodyGraphSubTab.BODY_CAREER,
                            BodyGraphSubTab.GENE_KEYS,
                            BodyGraphSubTab.DAILY_HOROSCOPE,
                            BodyGraphSubTab.YIJING_HEXAGRAMS,
                            BodyGraphSubTab.TAIBU_BAZI -> CyclesSubTab.TRANSITS
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            CyclesAndSynastryScreen(
                                state = state,
                                onUpdateTransitInstant = onUpdateTransitInstant,
                                onSelectTransitFrame = onSelectTransitFrame,
                                onUpdateProgressionInstant = onUpdateProgressionInstant,
                                onSelectProgressionFrame = onSelectProgressionFrame,
                                onUpdateReturnsYear = onUpdateReturnsYear,
                                onSelectPartnerSavedChart = {},
                                onApplyCustomPartner = {},
                                onInspectGate = { gateNum -> onOpenInspector(InspectorTarget.RawGate(gateNum)) },
                                onDismissInspector = { onOpenInspector(null) },
                                onSaveMechanicNote = onSaveMechanicNote,
                                forcedSubTab = cycleTab,
                                showSubTabSelector = false,
                                showInspectorSheet = false,
                            )
                        }
                    }

                    BodyGraphSubTab.GENE_KEYS -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                GeneKeysGoldenPathSection(
                                    chart = chart,
                                    onInspectGate = { gateNum -> onOpenInspector(InspectorTarget.RawGate(gateNum)) },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }

                    BodyGraphSubTab.YIJING_HEXAGRAMS -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                YiJingHexagramLabSection(
                                    chart = chart,
                                    onInspectGate = { gateNum -> onOpenInspector(InspectorTarget.RawGate(gateNum)) },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }

                    BodyGraphSubTab.TAIBU_BAZI -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                TaibuBaZiSection(
                                    chart = chart,
                                    onInspectGate = { gateNum -> onOpenInspector(InspectorTarget.RawGate(gateNum)) },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }

                    BodyGraphSubTab.DAILY_HOROSCOPE -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                DailyHoroscopeSection(
                                    chart = chart,
                                    transitInstant = state.transitInstant,
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showCreateChartSheet) {
        ChartEditorSheet(
            title = "New Birth Chart",
            initialInput = BirthInput(),
            initialPrimary = chartsList.isEmpty(),
            allowDelete = false,
            onDismiss = { showCreateChartSheet = false },
            onSave = { input, primary ->
                showCreateChartSheet = false
                onSaveChart(null, input, primary)
            },
        )
    }

    editingExistingChart?.let { saved ->
        ChartEditorSheet(
            title = "Edit Birth Chart",
            initialInput = BirthInput(
                name = saved.name,
                birthDate = saved.birthDate,
                birthTime = saved.birthTime,
                timezoneId = saved.timezoneId,
                utcOffsetMinutes = saved.utcOffsetMinutes.toInt(),
                uncertaintyMinutes = saved.uncertaintyMinutes.toInt(),
                nodeMode = NodeCalculationMode.fromWire(saved.nodeMode),
                placeLabel = saved.placeLabel,
                latitudeDeg = saved.latitudeDeg,
                longitudeDeg = saved.longitudeDeg,
            ),
            initialPrimary = saved.primaryChart,
            allowDelete = chartsList.size > 1,
            onDismiss = { editingExistingChart = null },
            onSave = { input, primary ->
                editingExistingChart = null
                onSaveChart(saved.id, input, primary)
            },
            onDelete = {
                editingExistingChart = null
                onDeleteChart(saved.id)
            },
        )
    }

    if (showTrustChainDialog && chart != null) {
        AlertDialog(
            onDismissRequest = { showTrustChainDialog = false },
            title = { Text("Calculation Trust Chain (${chart.zodiacFrame.label})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Every planetary activation is computed natively on-device with no remote ephemeris proxies:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text("• Planetary Engine: Embedded VSOP87B/D (Sun through Neptune), Meeus Ch. 47 Lunar Theory + True/Mean Nodes, Meeus Ch. 37 Pluto, and 15-day Chiron ephemeris.", style = MaterialTheme.typography.bodySmall)
                    Text("• Frame Anchor: ${chart.frameAnchorNote.ifBlank { chart.zodiacFrame.roleSubtitle }}", style = MaterialTheme.typography.bodySmall)
                    Text("• Design Moment: Regula-falsi solver targeting exact -88.0000° solar arc before Personality Sun (Residual error: ${"%.6f".format(chart.solarArcErrorDeg)}°).", style = MaterialTheme.typography.bodySmall)
                    Text("• Mandala Substructure: Exact 1/192° rational base arithmetic (302° Rave Wheel offset; 64 Gates x 6 Lines x 6 Colors x 6 Tones x 5 Bases).", style = MaterialTheme.typography.bodySmall)
                    Text("• Birth UTC: ${chart.birthUtcIso}\n• Design UTC: ${chart.designUtcIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrustChainDialog = false }) { Text("Close") }
            },
        )
    }

    state.inspectorTarget?.let { target ->
        if (chart != null) {
            MechanicInspectorSheet(
                target = target,
                chart = chart,
                constants = constants,
                r16State = state.r16State,
                onSaveNote = onSaveMechanicNote,
                onDismiss = { onOpenInspector(null) },
            )
        }
    }
}

@Composable
private fun ZodiacFrameLayerSelector(
    selectedFrame: ZodiacFrame,
    activeChart: CalculatedChart,
    onSelectFrame: (ZodiacFrame) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "CONSCIOUSNESS LAYER (PERSONALITY SUN ANCHOR)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            GroupedDropdownSelector(
                categoryLabel = "Consciousness Layer (Personality Sun Anchor)",
                selectedValue = selectedFrame,
                options = remember {
                    ZodiacFrame.entries.map { frame ->
                        val title = when (frame) {
                            ZodiacFrame.TROPICAL -> "Tropical (Form)"
                            ZodiacFrame.DRACONIC_MEAN -> "Draconic Mean (Indiv.)"
                            ZodiacFrame.DRACONIC_TRUE -> "Draconic True (Ego)"
                            ZodiacFrame.SIDEREAL_FAGAN -> "Fagan Sidereal (Mind)"
                        }
                        DropdownOption(
                            value = frame,
                            label = title,
                            subtitle = frame.roleTitle,
                            testTag = "frame_chip_${frame.id}",
                        )
                    }
                },
                onSelect = onSelectFrame,
                anchorTestTag = "zodiac_frame_dropdown",
                leadingIcon = Icons.Outlined.Layers,
                compact = true,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${selectedFrame.label} — ${selectedFrame.roleTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = activeChart.frameAnchorNote.ifBlank { selectedFrame.roleSubtitle },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChartSwitcherHeader(
    charts: List<SavedChart>,
    selectedChartId: String?,
    onSelectChart: (String) -> Unit,
    onCreateNew: () -> Unit,
    onEditCurrent: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (charts.isNotEmpty()) {
            val selectedValue = if (charts.any { it.id == selectedChartId }) selectedChartId!! else charts.first().id
            GroupedDropdownSelector(
                categoryLabel = "Birth Chart (${charts.size} saved)",
                selectedValue = selectedValue,
                options = remember(charts) {
                    charts.map { item ->
                        DropdownOption(
                            value = item.id,
                            label = if (item.primaryChart) "${item.name} ★" else item.name,
                            subtitle = "${item.birthDate} · ${item.birthTime} (${item.placeLabel ?: item.timezoneId})",
                            testTag = "chart_chip_${item.id}",
                        )
                    }
                },
                onSelect = onSelectChart,
                anchorTestTag = "chart_selector_dropdown",
                leadingIcon = Icons.Outlined.Person,
                compact = true,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        IconButton(
            onClick = onEditCurrent,
            enabled = selectedChartId != null,
            modifier = Modifier.size(48.dp).testTag("edit_chart_button"),
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit active chart")
        }
        OutlinedButton(
            onClick = onCreateNew,
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.height(48.dp).testTag("add_chart_button"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartMetadataRibbon(
    chart: CalculatedChart,
    sensitivity: SensitivityReport?,
    onOpenTrustChain: () -> Unit,
    onEditBirthTime: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chart.input.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${chart.input.birthDate} · ${chart.input.birthTime} (${chart.input.timezoneId}) · ${chart.input.nodeMode.displayLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AssistChip(
                    onClick = onOpenTrustChain,
                    leadingIcon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Trust Chain") },
                    modifier = Modifier.testTag("trust_chain_chip"),
                )
            }

            if (chart.chinaDstAdvisory) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
                        .clickable { onEditBirthTime() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "China Daylight Saving (1986–1991, Apr–Sep) period detected — double-check clock vs standard time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (sensitivity != null && !sensitivity.stable) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "±${sensitivity.windowMinutes}m Sensitivity Alert: ${sensitivity.changedFields.joinToString()} shift across your time window. Review both scenarios in Lenses & Audit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickMechanicsCard(chart: CalculatedChart) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "CORE MECHANICS AT A GLANCE (${chart.zodiacFrame.shortLabel.uppercase()})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
            ) {
                MechanicTile("Type & Strategy", "${chart.type.name}\n${chart.type.strategyShort}", Modifier.weight(1f))
                MechanicTile("Inner Authority", "${chart.authority.name}\n${chart.definition.name}", Modifier.weight(1f))
                MechanicTile("Profile & Angle", "${chart.profile.code} ${chart.profile.name}\n${chart.profile.angle.displayName}", Modifier.weight(1f))
                MechanicTile("Signature / Not-Self", "${chart.type.signature}\nvs ${chart.type.notSelf}", Modifier.weight(1f))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Incarnation Cross (${chart.incarnationCross.quarterName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = chart.incarnationCross.formatted,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = chart.incarnationCross.quarterTheme,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AstrologyPlacementsSection(
    chart: CalculatedChart,
    onSelectActivation: (String, PlanetaryActivation) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showDesignSide by remember { mutableStateOf(false) }
    val activeList = if (showDesignSide) chart.designActivations else chart.personalityActivations
    val sideTitle = if (showDesignSide) "Design (-88° Red)" else "Personality (Birth Black)"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("toggle_astrology_placements_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Astrology Placement Details (${chart.zodiacFrame.shortLabel})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Signs, Elements, Modalities, Decans, Dignities & Gates for all 26 bodies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = if (expanded) "Hide" else "Show All",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (expanded) {
                GroupedDropdownSelector(
                    categoryLabel = "Activation Side",
                    selectedValue = showDesignSide,
                    options = remember {
                        listOf(
                            DropdownOption(false, "Personality (13)", "Conscious birth-time planetary placements", testTag = "astro_side_personality"),
                            DropdownOption(true, "Design -88° (13)", "Unconscious -88° solar arc placements", testTag = "astro_side_design"),
                        )
                    },
                    onSelect = { showDesignSide = it },
                    anchorTestTag = "astro_side_dropdown",
                    leadingIcon = Icons.Outlined.Layers,
                    compact = true,
                )
                activeList.forEach { act ->
                    val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                    val boolInfo = AstrologyTranslationEngine.booleanInfoForGate(act.gate)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSelectActivation(sideTitle, act) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${act.body.symbol} ${act.body.displayName}${if (act.retrograde) " ℞" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${astro.compactDegree} -> Gate ${act.gateLine} (C${act.color}.T${act.tone}.B${act.base})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "${astro.element} · ${astro.modality} · Decan ${astro.decan} · Ruler: ${astro.signRuler} · ${astro.dignity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${astro.signTheme} | Bin ${boolInfo.binaryBottomToTop} · Lo Shu ${boolInfo.lowerTrigram.loShuNumber}/${boolInfo.upperTrigram.loShuNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MechanicTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FirstThreeThingsSection(chart: CalculatedChart) {
    val things = remember(chart) { ReadingContentEngine.firstKnowThreeThings(chart) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "First Know These Three Things",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Whole-chart orientation before zooming into isolated gates — honoring your body mechanics in plain life terms.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        things.forEach { thing ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = thing.number,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = thing.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = thing.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = thing.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Observation Hook: ${thing.verificationHook}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DefinedChannelsSection(
    chart: CalculatedChart,
    onSelectChannel: (com.example.engine.DefinedChannel) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Defined Channels (${chart.definedChannels.size}/36)",
            style = MaterialTheme.typography.headlineSmall,
        )
        if (chart.definedChannels.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Text(
                    text = "0 Defined Channels (Reflector architecture in this layer). Intelligence reflects groups, environments, and long lunar timing rather than fixed internal motor-channel grooves.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            chart.definedChannels.forEach { ch ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                        .clickable { onSelectChannel(ch) }
                        .testTag("defined_channel_${ch.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${ch.id} — ${ch.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${ch.circuitGroup} · ${ch.subCircuit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = "${ch.centers.first.displayName} <-> ${ch.centers.second.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = ReadingContentEngine.CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        ReadingContentEngine.CHANNEL_MISUSES[ch.id]?.let { misuse ->
                            Text(
                                text = "Watch Misuse: $misuse",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircuitryAndHangingSection(
    chart: CalculatedChart,
    constants: com.example.engine.HdConstantsBundle,
) {
    val groups = remember(chart, constants) { ReadingContentEngine.hangingGateGroups(chart, constants) }
    val balance = chart.circuitryBalance

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Circuitry Balance & Hanging Gate Bridges",
                style = MaterialTheme.typography.titleLarge,
            )

            if (balance.totalDefinedChannels > 0) {
                listOf("individual" to "Individual (Empowerment & Mutative)", "tribal" to "Tribal (Support, Agreements & Craft)", "collective" to "Collective (Logic, Sensing & Sharing)")
                    .forEach { (key, label) ->
                        val share = balance.groups[key]
                        val pct = ((share?.ratio ?: 0.0) * 100).toInt()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                                Text("${share?.count ?: 0} ch ($pct%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { (share?.ratio ?: 0.0).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.extraSmall),
                            )
                        }
                    }
            }

            if (groups.crossIslandBridges.isNotEmpty()) {
                GateGroupBlock("Cross-Island Split Bridges (Strong Interpersonal Magnetism)", groups.crossIslandBridges)
            }
            if (groups.definedCenterHanging.isNotEmpty()) {
                GateGroupBlock("Defined-Center Hanging Gates", groups.definedCenterHanging)
            }
            if (groups.undefinedCenterDormant.isNotEmpty()) {
                GateGroupBlock("Undefined-Center Dormant Gates (Activated in Contact / Transits)", groups.undefinedCenterDormant)
            }
            if (groups.openCenterContracts.isNotEmpty()) {
                GateGroupBlock("Open-Center Conditioning Contracts", groups.openCenterContracts)
            }
        }
    }
}

@Composable
private fun GateGroupBlock(title: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        items.forEach { item ->
            Text(
                text = "• $item",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
