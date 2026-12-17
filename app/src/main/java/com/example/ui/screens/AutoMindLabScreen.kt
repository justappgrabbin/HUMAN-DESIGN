package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyEngine
import com.example.engine.AutoMindSearchEngine
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.CalculatedChart
import com.example.engine.CultivationLayer
import com.example.engine.CyclesAndEphemerisEngine
import com.example.engine.DecisionAndCultivationEngine
import com.example.engine.DreamRaveEngine
import com.example.engine.MatterSimParams
import com.example.engine.MatterSimulationResult
import com.example.engine.PdfReportExporter
import com.example.engine.ProgrammableMatterEngine
import com.example.engine.SourceCitationEngine
import com.example.engine.VariablesEngine
import com.example.firebase.CultivationProfile
import com.example.firebase.NodeCalculationMode
import com.example.firebase.Resonance16Snapshot
import com.example.firebase.Resonance16Store
import com.example.firebase.SavedChart
import com.example.firebase.StudyReferenceDoc
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.components.GroupedMultiDropdownSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

enum class WorkbenchMode(val label: String) {
    TRACKERS_PDF("Trackers, Compare & PDF"),
    MATTER_LAB("Programmable Matter 24×24"),
    AUTOMIND_SEARCH("BM25 Papers & 6D Search"),
    DECISION_CABINET("Decision Cabinet"),
    CULTIVATION_STELLAR("MyLife 6-Layer & Stellar"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoMindWorkbenchSection(
    chart: CalculatedChart,
    chartId: String,
    savedCharts: List<SavedChart>,
    studyDocs: List<StudyReferenceDoc>,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onSelectChart: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(WorkbenchMode.TRACKERS_PDF) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GroupedDropdownSelector(
            categoryLabel = "Science & 1.6 Workbench",
            selectedValue = mode,
            options = remember {
                listOf(
                    DropdownOption(WorkbenchMode.TRACKERS_PDF, WorkbenchMode.TRACKERS_PDF.label, "28.5-Day Lunar, Wave, PHS & PDF Export", "Self-Science & Logs", "wb_tab_trackers_pdf"),
                    DropdownOption(WorkbenchMode.MATTER_LAB, WorkbenchMode.MATTER_LAB.label, "576-Particle Langevin 24×24 Simulation & Search", "AutoMind 1.6 Engines", "wb_tab_matter_lab"),
                    DropdownOption(WorkbenchMode.AUTOMIND_SEARCH, WorkbenchMode.AUTOMIND_SEARCH.label, "338 Papers + 150 Techniques BM25 & 6D Search", "AutoMind 1.6 Engines", "wb_tab_automind_search"),
                    DropdownOption(WorkbenchMode.DECISION_CABINET, WorkbenchMode.DECISION_CABINET.label, "Multi-Advisor Deliberation & Outcome Audit", "AutoMind 1.6 Engines", "wb_tab_decision_cabinet"),
                    DropdownOption(WorkbenchMode.CULTIVATION_STELLAR, WorkbenchMode.CULTIVATION_STELLAR.label, "6-Layer MyLife OS & 7-System Stellar Provenance", "AutoMind 1.6 Engines", "wb_tab_cultivation_stellar"),
                )
            },
            onSelect = { mode = it },
            anchorTestTag = "wb_mode_dropdown",
            leadingIcon = Icons.Outlined.Science,
        )

        when (mode) {
            WorkbenchMode.TRACKERS_PDF -> TrackersCompareAndPdfContent(
                chart = chart,
                chartId = chartId,
                savedCharts = savedCharts,
                r16State = r16State,
                r16Store = r16Store,
                onSelectChart = onSelectChart,
                onShowMessage = onShowMessage,
            )
            WorkbenchMode.MATTER_LAB -> ProgrammableMatterLabContent()
            WorkbenchMode.AUTOMIND_SEARCH -> AutoMindBm25AndSearchContent(
                chart = chart,
                studyDocs = studyDocs,
            )
            WorkbenchMode.DECISION_CABINET -> DecisionCabinetContent(
                chart = chart,
                chartId = chartId,
                r16State = r16State,
                r16Store = r16Store,
            )
            WorkbenchMode.CULTIVATION_STELLAR -> CultivationAndStellarContent(
                chart = chart,
                r16State = r16State,
                r16Store = r16Store,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackersCompareAndPdfContent(
    chart: CalculatedChart,
    chartId: String,
    savedCharts: List<SavedChart>,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onSelectChart: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val astro = AstrologyEngine.buildWheelReport(chart, context = context)
                        val vars = VariablesEngine.buildReport(chart)
                        val dr = DreamRaveEngine.analyzeChart(chart, context = context)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PdfReportExporter.writeChartPdf(chart, astro, vars, dr, context, out)
                        } ?: error("Unable to open destination file.")
                    }
                }
                res.onSuccess {
                    onShowMessage("Printable PDF Report saved.")
                }.onFailure { err ->
                    onShowMessage(err.localizedMessage ?: "PDF export failed.")
                }
            }
        }
    }

    // 1) PDF & Searchable Chart Library + Side-by-Side Comparison
    var libQuery by remember { mutableStateOf("") }
    var compareId by remember(savedCharts) { mutableStateOf(savedCharts.firstOrNull { it.id != chartId }?.id) }
    val filteredCharts = remember(savedCharts, libQuery) {
        val q = libQuery.trim().lowercase()
        if (q.isEmpty()) savedCharts else savedCharts.filter {
            it.name.lowercase().contains(q) || (it.placeLabel ?: "").lowercase().contains(q)
        }
    }
    var compareChart by remember { mutableStateOf<CalculatedChart?>(null) }
    LaunchedEffect(compareId, savedCharts) {
        val target = savedCharts.firstOrNull { it.id == compareId }
        compareChart = if (target == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching {
                    BodyGraphAnalyzer.calculateChart(
                        BirthInput(
                            name = target.name,
                            birthDate = target.birthDate,
                            birthTime = target.birthTime,
                            timezoneId = target.timezoneId,
                            utcOffsetMinutes = target.utcOffsetMinutes.toInt(),
                            uncertaintyMinutes = target.uncertaintyMinutes.toInt(),
                            nodeMode = NodeCalculationMode.fromWire(target.nodeMode),
                            placeLabel = target.placeLabel,
                            latitudeDeg = target.latitudeDeg,
                            longitudeDeg = target.longitudeDeg,
                        ),
                        context,
                    )
                }.getOrNull()
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Printable PDF Report & Chart Library", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        runCatching {
                            pdfLauncher.launch("${chart.input.name.replace(' ', '_')}_HD_Report.pdf")
                        }.onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "No file picker available for PDF.")
                        }
                    },
                    modifier = Modifier.testTag("export_pdf_button"),
                ) {
                    Text("Save PDF")
                }
            }
            OutlinedTextField(
                value = libQuery,
                onValueChange = { libQuery = it },
                label = { Text("Filter Saved Charts by name or city") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("chart_library_search"),
            )
            if (filteredCharts.isNotEmpty()) {
                val selectedChartValue = if (filteredCharts.any { it.id == chartId }) chartId else filteredCharts.first().id
                GroupedDropdownSelector(
                    categoryLabel = "Active Chart (${filteredCharts.size} matching)",
                    selectedValue = selectedChartValue,
                    options = remember(filteredCharts) {
                        filteredCharts.map { sc ->
                            DropdownOption(
                                value = sc.id,
                                label = sc.name,
                                subtitle = "${sc.birthDate} · ${sc.placeLabel ?: sc.timezoneId}",
                            )
                        }
                    },
                    onSelect = onSelectChart,
                    anchorTestTag = "library_chart_dropdown",
                    leadingIcon = Icons.Outlined.Person,
                    compact = true,
                )
            }

            val otherCharts = remember(savedCharts, chartId) { savedCharts.filter { it.id != chartId } }
            if (otherCharts.isNotEmpty()) {
                val selectedCompare = if (otherCharts.any { it.id == compareId }) compareId!! else otherCharts.first().id
                GroupedDropdownSelector(
                    categoryLabel = "Side-by-Side Comparison Partner",
                    selectedValue = selectedCompare,
                    options = remember(otherCharts) {
                        otherCharts.map { sc ->
                            DropdownOption(
                                value = sc.id,
                                label = sc.name,
                                subtitle = "${sc.birthDate} · ${sc.placeLabel ?: sc.timezoneId}",
                            )
                        }
                    },
                    onSelect = { compareId = it },
                    anchorTestTag = "compare_partner_dropdown",
                    leadingIcon = Icons.AutoMirrored.Outlined.CompareArrows,
                    compact = true,
                )
                compareChart?.let { other ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small).padding(10.dp)) {
                            Text(chart.input.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text("${chart.type.name} · ${chart.authority.name}", style = MaterialTheme.typography.bodySmall)
                            Text("Profile ${chart.profile.code} · Var ${chart.variables.code}", style = MaterialTheme.typography.labelSmall)
                            Text("Defined: ${chart.definedChannels.size} ch", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small).padding(10.dp)) {
                            Text(other.input.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                            Text("${other.type.name} · ${other.authority.name}", style = MaterialTheme.typography.bodySmall)
                            Text("Profile ${other.profile.code} · Var ${other.variables.code}", style = MaterialTheme.typography.labelSmall)
                            Text("Defined: ${other.definedChannels.size} ch", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    // 2) Reflector 28.5-Day Lunar Tracker
    var lunarReport by remember { mutableStateOf<com.example.engine.ReflectorLunarCycleReport?>(null) }
    LaunchedEffect(chart) {
        lunarReport = withContext(Dispatchers.Default) {
            runCatching { CyclesAndEphemerisEngine.buildReflectorLunarCycle(chart, context = context) }.getOrNull()
        }
    }
    var showAll29 by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("28.5-Day Reflector & Lunar Rhythm Tracker", style = MaterialTheme.typography.titleLarge)
            val rep = lunarReport
            if (rep == null) {
                Text("Calculating 29-day Moon ephemeris...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(rep.summaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val shown = if (showAll29) rep.days else rep.days.take(7)
                shown.forEach { d ->
                    Text("• Day ${d.dayIndex} (${d.dateUtc}): Moon G${d.moonGate}.${d.moonLine} (${d.moonSign}) — ${d.note}", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { showAll29 = !showAll29 }) {
                    Text(if (showAll29) "Show First 7 Days" else "Expand All 29 Days")
                }
            }
        }
    }

    // 3) Emotional Wave Logger
    var waveLevel by remember { mutableIntStateOf(0) }
    var waveNote by remember { mutableStateOf("") }
    var waveTag by remember { mutableStateOf("Decision / Social") }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Emotional Wave & Clarity Logger", style = MaterialTheme.typography.titleLarge)
            GroupedDropdownSelector(
                categoryLabel = "Emotional Wave Level (-3 to +3)",
                selectedValue = waveLevel,
                options = remember {
                    (-3..3).map { lvl ->
                        val desc = when {
                            lvl <= -2 -> "Deep Low / Melancholy"
                            lvl == -1 -> "Mild Downswing"
                            lvl == 0 -> "Calm Neutral Baseline"
                            lvl == 1 -> "Mild Uplift"
                            else -> "High Wave / Enthusiasm"
                        }
                        DropdownOption(
                            value = lvl,
                            label = if (lvl > 0) "+$lvl — $desc" else "$lvl — $desc",
                            testTag = "wave_level_$lvl",
                        )
                    }
                },
                onSelect = { waveLevel = it },
                anchorTestTag = "wave_level_dropdown",
                leadingIcon = Icons.Outlined.Tune,
                compact = true,
            )
            OutlinedTextField(value = waveTag, onValueChange = { waveTag = it }, label = { Text("Context Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = waveNote, onValueChange = { waveNote = it }, label = { Text("Observation / Body Sensation") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (waveNote.isNotBlank()) {
                        r16Store.addEmotionalWaveLog(chartId, waveLevel, waveNote, waveTag)
                        waveNote = ""
                    }
                },
                modifier = Modifier.testTag("save_wave_log_button"),
            ) { Text("Log Wave Point") }

            r16State.emotionalWaveLogs.filter { it.chartId == chartId }.take(5).forEach { w ->
                Text("• Wave ${if (w.waveLevel > 0) "+${w.waveLevel}" else w.waveLevel} [${w.contextTag}]: ${w.note}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    // 4) Conditioning / Not-Self & PHS Experiment Logger
    var auditCenter by remember { mutableStateOf(chart.undefinedCenters.firstOrNull()?.displayName ?: "Open Center") }
    var auditTrigger by remember { mutableStateOf("") }
    var auditBody by remember { mutableStateOf("") }
    var phsFocus by remember { mutableStateOf("Determination") }
    var phsProtocol by remember { mutableStateOf("") }
    var phsResponse by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Conditioning / Not-Self & PHS Logs", style = MaterialTheme.typography.titleLarge)
            Text(VariablesEngine.PHS_NON_MEDICAL_DISCLAIMER, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)

            OutlinedTextField(value = auditCenter, onValueChange = { auditCenter = it }, label = { Text("Open Center Triggered") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = auditTrigger, onValueChange = { auditTrigger = it }, label = { Text("Conditioning Pressure / Thought") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = auditBody, onValueChange = { auditBody = it }, label = { Text("Deconditioning Shift") }, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = {
                    if (auditTrigger.isNotBlank()) {
                        r16Store.addConditioningAudit(chartId, auditCenter, auditTrigger, auditBody, "Observer distance")
                        auditTrigger = ""; auditBody = ""
                    }
                },
            ) { Text("Save Conditioning Audit") }
            r16State.conditioningAudits.filter { it.chartId == chartId }.take(4).forEach { c ->
                Text("• ${c.centerName}: ${c.triggerNote} -> ${c.bodyResponse}", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))
            GroupedDropdownSelector(
                categoryLabel = "PHS Focus Domain",
                selectedValue = phsFocus,
                options = remember {
                    listOf("Determination", "Environment", "Cognition", "Motivation").map { d ->
                        DropdownOption(value = d, label = d)
                    }
                },
                onSelect = { phsFocus = it },
                anchorTestTag = "phs_focus_dropdown",
                leadingIcon = Icons.Outlined.Science,
                compact = true,
            )
            OutlinedTextField(value = phsProtocol, onValueChange = { phsProtocol = it }, label = { Text("PHS Protocol Tested") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phsResponse, onValueChange = { phsResponse = it }, label = { Text("Observed Clarity / Ease") }, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = {
                    if (phsProtocol.isNotBlank()) {
                        r16Store.addPhsLog(chartId, phsFocus, phsProtocol, phsResponse)
                        phsProtocol = ""; phsResponse = ""
                    }
                },
            ) { Text("Log PHS Observation") }
            r16State.phsLogs.filter { it.chartId == chartId }.take(4).forEach { p ->
                Text("• ${p.focusDomain}: ${p.protocolNote} -> ${p.observedDigestiveOrFocusResponse}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgrammableMatterLabContent() {
    val scope = rememberCoroutineScope()
    var kT by remember { mutableFloatStateOf(0.08f) }
    var lam by remember { mutableFloatStateOf(1.6f) }
    var kappa by remember { mutableFloatStateOf(0.25f) }
    var fieldStr by remember { mutableFloatStateOf(0.35f) }
    var targetWell by remember { mutableIntStateOf(1) }
    var selectedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var issueQuery by remember { mutableStateOf("checkerboard alternating domain stability") }
    var isSearching by remember { mutableStateOf(false) }

    var simResult by remember {
        mutableStateOf<MatterSimulationResult?>(null)
    }
    LaunchedEffect(kT, lam, kappa, fieldStr, targetWell) {
        val params = MatterSimParams(
            kT = kT.toDouble(),
            lam = lam.toDouble(),
            kappa = kappa.toDouble(),
            fieldStrength = fieldStr.toDouble(),
            fieldTargetWell = targetWell,
            steps = 75,
        )
        simResult = withContext(Dispatchers.Default) {
            runCatching { ProgrammableMatterEngine.simulate(params) }.getOrNull()
        }
    }

    var searchResult by remember { mutableStateOf<com.example.engine.MatterSearchResult?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Programmable Matter (Hanakata 24×24 Sheet)", style = MaterialTheme.typography.titleLarge)
            Text("576 particles · 144 pucker centers (12×12) across 13 icosahedral pucker states. Tap any cell to inspect.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val activeRegime = when {
                kT < 0.05f && fieldStr >= 0.7f -> "aligned"
                kappa >= 0.45f && fieldStr < 0.25f -> "checker"
                kT >= 0.28f -> "melt"
                targetWell == 0 && fieldStr >= 0.4f -> "flat"
                else -> "custom"
            }
            GroupedDropdownSelector(
                categoryLabel = "Physics Regime Preset",
                selectedValue = activeRegime,
                options = remember {
                    listOf(
                        DropdownOption("aligned", "Field Aligned", "Low kT (0.03), high polarizing field to Arm Well 3", "Ordered", "matter_regime_aligned"),
                        DropdownOption("checker", "Checkerboard Domain", "Strong alternating coupling κ=0.55, low field", "Patterned", "matter_regime_checker"),
                        DropdownOption("melt", "Critical Melt", "High thermal fluctuations kT=0.34", "Disordered", "matter_regime_melt"),
                        DropdownOption("flat", "Flat Reference", "Strong field polarizing lattice to Center Well 0", "Ordered", "matter_regime_flat"),
                        DropdownOption("custom", "Custom Sliders", "Manual kT, Field & Arm parameters below", "Manual", "matter_regime_custom"),
                    )
                },
                onSelect = { key ->
                    when (key) {
                        "aligned" -> { kT = 0.03f; lam = 1.6f; kappa = 0.25f; fieldStr = 0.85f; targetWell = 3 }
                        "checker" -> { kT = 0.06f; lam = 2.0f; kappa = 0.55f; fieldStr = 0.10f; targetWell = 1 }
                        "melt" -> { kT = 0.34f; lam = 1.4f; kappa = 0.15f; fieldStr = 0.05f; targetWell = 0 }
                        "flat" -> { kT = 0.05f; lam = 1.8f; kappa = 0.20f; fieldStr = 0.75f; targetWell = 0 }
                    }
                },
                anchorTestTag = "matter_regime_dropdown",
                leadingIcon = Icons.Outlined.Tune,
                compact = true,
            )

            // 12x12 live pucker well grid Canvas
            val wellColors = remember {
                listOf(
                    Color(0xFF475569), // 0 center
                    Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFF34D399), Color(0xFF4ADE80),
                    Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFF87171), Color(0xFFF472B6),
                    Color(0xFFC084FC), Color(0xFFA78BFA), Color(0xFF818CF8), Color(0xFF60A5FA),
                )
            }
            val activeGrid = simResult?.puckerGrid12x12
            val highlightStroke = MaterialTheme.colorScheme.onSurface
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.4f)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (size.width <= 40 || size.height <= 40) return@detectTapGestures
                            val rx = ((offset.x / size.width) * 12f).toInt().coerceIn(0, 11)
                            val ry = ((offset.y / size.height) * 12f).toInt().coerceIn(0, 11)
                            selectedCell = rx to ry
                        }
                    }
                    .testTag("matter_lattice_canvas"),
            ) {
                if (size.width <= 40f || size.height <= 40f || activeGrid == null || activeGrid.size < 144) {
                    return@Canvas
                }
                val cellW = size.width / 12f
                val cellH = size.height / 12f
                val drawW = (cellW - 3f).coerceAtLeast(1f)
                val drawH = (cellH - 3f).coerceAtLeast(1f)
                for (ry in 0 until 12) {
                    for (rx in 0 until 12) {
                        val wIdx = activeGrid[ry * 12 + rx].coerceIn(0, 12)
                        val left = rx * cellW + 1.5f
                        val top = ry * cellH + 1.5f
                        drawRect(
                            color = wellColors[wIdx],
                            topLeft = Offset(left, top),
                            size = Size(drawW, drawH),
                        )
                        if (selectedCell == (rx to ry)) {
                            drawRect(
                                color = highlightStroke,
                                topLeft = Offset(left, top),
                                size = Size(drawW, drawH),
                                style = Stroke(width = 3.5f),
                            )
                        }
                    }
                }
            }

            selectedCell?.let { (rx, ry) ->
                val grid = simResult?.puckerGrid12x12
                val wVal = if (grid != null && grid.size >= 144) grid[ry * 12 + rx] else 0
                val pStateLabel = if (wVal == 0) "Center Equilibrium (Flat State 0)" else "Icosahedral Arm Well $wVal (${wVal * 30}°)"
                Text(
                    text = "Cell ($rx, $ry) · 2×2 Particles (${rx * 2}..${rx * 2 + 1}, ${ry * 2}..${ry * 2 + 1}): $pStateLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            simResult?.let { sim ->
                Text(
                    "E/N=${"%.3f".format(sim.energyPerParticle)} · Checker=${"%.2f".format(sim.checkerOrder)} · Diversity=${"%.2f".format(sim.directionDiversity)} · Dominant=${"%.2f".format(sim.dominantFraction)} · Center=${"%.2f".format(sim.centreFraction)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } ?: Text(
                "Simulating 576-particle Langevin lattice...",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Temperature kT=${"%.2f".format(kT)} · Field=${"%.2f".format(fieldStr)} (Well $targetWell)", style = MaterialTheme.typography.labelSmall)
            Slider(value = kT, onValueChange = { kT = it }, valueRange = 0.01f..0.40f)
            Slider(value = fieldStr, onValueChange = { fieldStr = it }, valueRange = 0.0f..1.2f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { targetWell = 0 }) { Text("Flat Well 0") }
                OutlinedButton(onClick = { targetWell = (targetWell % 12) + 1 }) { Text("Cycle Arm (${targetWell}/12)") }
            }

            OutlinedTextField(
                value = issueQuery,
                onValueChange = { issueQuery = it },
                label = { Text("Issue-to-Sheet MatterSearch Query") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("matter_search_input"),
            )
            Button(
                enabled = !isSearching,
                onClick = {
                    isSearching = true
                    scope.launch {
                        val res = withContext(Dispatchers.Default) {
                            runCatching { ProgrammableMatterEngine.searchSheetForIssue(issueQuery) }.getOrNull()
                        }
                        isSearching = false
                        if (res != null) {
                            searchResult = res
                            kT = res.bestTrial.params.kT.toFloat()
                            lam = res.bestTrial.params.lam.toFloat()
                            kappa = res.bestTrial.params.kappa.toFloat()
                            fieldStr = res.bestTrial.params.fieldStrength.toFloat()
                            targetWell = res.bestTrial.params.fieldTargetWell
                        }
                    }
                },
                modifier = Modifier.testTag("matter_search_button"),
            ) {
                Text(if (isSearching) "Searching Regimes..." else "Run Draft → Improve → HPO Sheet Search")
            }

            searchResult?.let { sr ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("Target Regime: ${sr.objective.targetName}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(sr.objective.rationale, style = MaterialTheme.typography.bodySmall)
                    Text("Winner: [${sr.bestTrial.stage}] ${sr.bestTrial.label} (Loss=${"%.3f".format(sr.bestTrial.lossScore)})", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun AutoMindBm25AndSearchContent(
    chart: CalculatedChart,
    studyDocs: List<StudyReferenceDoc>,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("graph representation attention forecasting") }
    var isRunning by remember { mutableStateOf(false) }
    var searchReport by remember { mutableStateOf<com.example.engine.AdaptiveSearchReport?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AutoMind BM25 & 6-Dim Adaptive Search", style = MaterialTheme.typography.titleLarge)
            Text("Deterministic BM25 retrieval across 338 papers, 150 Kaggle techniques & Study Library docs with exact verbatim excerpts + 6D A/B hypothesis search.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Research Query / Hypothesis") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("automind_bm25_input"),
            )
            Button(
                enabled = !isRunning,
                onClick = {
                    isRunning = true
                    scope.launch {
                        searchReport = withContext(Dispatchers.Default) {
                            runCatching { AutoMindSearchEngine.runAdaptiveSearch(query, chart, studyDocs) }.getOrNull()
                        }
                        isRunning = false
                    }
                },
                modifier = Modifier.testTag("automind_bm25_button"),
            ) {
                Text(if (isRunning) "Searching Corpus..." else "Search Corpus & Run 6D Tree")
            }

            searchReport?.let { rep ->
                Text("Corpus Indexed: ${rep.corpusStats}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Top Verbatim Quotes:", style = MaterialTheme.typography.titleSmall)
                rep.topQuotes.take(4).forEach { qm ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(8.dp),
                    ) {
                        Text("[${qm.kind}] ${qm.title} (BM25=${"%.2f".format(qm.bm25Score)})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("\"${qm.verbatimExcerpt}\"", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Winning A/B Hypothesis (${rep.winningCandidate.stage} · ${rep.winningCandidate.evaluation.overallScore}/100):", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary)
                val ev = rep.winningCandidate.evaluation
                Text("${rep.winningCandidate.optionA}\n${rep.winningCandidate.optionB}\nCriterion: ${rep.winningCandidate.observableCriterion}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "6D Scores: Struct ${ev.structuralValidity} · Exec ${ev.executability} · Neutral ${ev.neutrality} · Trace ${ev.traceability} · Rel ${ev.residentRelevance} · Useful ${ev.functionalUsefulness}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionCabinetContent(
    chart: CalculatedChart,
    chartId: String,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
) {
    var issueTitle by remember { mutableStateOf("") }
    var contextSummary by remember { mutableStateOf("") }
    var optionA by remember { mutableStateOf("") }
    var optionB by remember { mutableStateOf("") }
    var selectedAdvisors by remember { mutableStateOf(setOf("analyst", "munger", "jung", "hd_strategist")) }
    var mapReport by remember { mutableStateOf<com.example.engine.DecisionMapReport?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Decision Cabinet & Outcome Review", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = issueTitle, onValueChange = { issueTitle = it }, label = { Text("Decision Issue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = contextSummary, onValueChange = { contextSummary = it }, label = { Text("Context & Stakes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = optionA, onValueChange = { optionA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = optionB, onValueChange = { optionB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            GroupedMultiDropdownSelector(
                categoryLabel = "Deliberation Cabinet Advisors",
                summaryLabel = "${selectedAdvisors.size} advisor lens(es) active",
                selectedValues = selectedAdvisors,
                options = remember {
                    DecisionAndCultivationEngine.ADVISORS.map { adv ->
                        DropdownOption(
                            value = adv.id,
                            label = adv.name,
                            subtitle = "${adv.domain}: ${adv.critiqueLens}",
                        )
                    }
                },
                onToggle = { id ->
                    val on = id in selectedAdvisors
                    selectedAdvisors = if (on && selectedAdvisors.size > 1) selectedAdvisors - id else selectedAdvisors + id
                },
                anchorTestTag = "cabinet_advisors_dropdown",
                leadingIcon = Icons.Outlined.Groups,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        mapReport = DecisionAndCultivationEngine.buildDecisionMap(issueTitle, contextSummary, optionA, optionB, selectedAdvisors, chart)
                    },
                    modifier = Modifier.testTag("build_decision_map_button"),
                ) { Text("Build Decision Map") }
                if (mapReport != null) {
                    OutlinedButton(onClick = {
                        val r = mapReport ?: return@OutlinedButton
                        r16Store.saveDecisionDeliberation(chartId, r.issueTitle, r.optionA, r.optionB, "Testing A/B", r.reversibilityAssessment)
                    }) { Text("Save for Review") }
                }
            }

            mapReport?.let { r ->
                Column(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(r.bodyGraphAuthorityCheck, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(r.reversibilityAssessment, style = MaterialTheme.typography.bodySmall)
                    r.advisorNotes.forEach { n ->
                        Text("• ${n.advisor.name}: ${n.observation} (Blind spot: ${n.tensionOrBlindSpot})", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Next Neutral Experiment: ${r.neutralNextExperiment}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
            }

            if (r16State.deliberations.isNotEmpty()) {
                Text("Saved Deliberations & Post-Decision Review:", style = MaterialTheme.typography.titleSmall)
                r16State.deliberations.take(4).forEach { del ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${del.issueTitle} [${del.outcomeStatus}]", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        FilterChip(
                            selected = del.outcomeStatus == "Confirmed Helpful",
                            onClick = { r16Store.updateDeliberationOutcome(del.id, "Confirmed Helpful", "Verified against real outcome.") },
                            label = { Text("Confirm") },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CultivationAndStellarContent(
    chart: CalculatedChart,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
) {
    val context = LocalContext.current
    var activeLayer by remember { mutableStateOf(CultivationLayer.BODY_OS) }
    var northStar by remember(r16State.cultivationProfile) { mutableStateOf(r16State.cultivationProfile.northStar) }
    var quarterGoal by remember(r16State.cultivationProfile) { mutableStateOf(r16State.cultivationProfile.quarterGoal) }
    var currentPattern by remember(r16State.cultivationProfile) { mutableStateOf(r16State.cultivationProfile.currentPattern) }
    var riskSignal by remember(r16State.cultivationProfile) { mutableStateOf(r16State.cultivationProfile.riskSignal) }
    var soundingBoard by remember(r16State.cultivationProfile) { mutableStateOf(r16State.cultivationProfile.soundingBoard) }
    var briefText by remember { mutableStateOf("") }

    var stellarSystemId by remember { mutableStateOf(DecisionAndCultivationEngine.STELLAR_SYSTEMS.first().id) }
    var findingStatement by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MyLife 6-Layer OS Cultivation", style = MaterialTheme.typography.titleLarge)
                GroupedDropdownSelector(
                    categoryLabel = "MyLife OS Cultivation Layer",
                    selectedValue = activeLayer,
                    options = remember {
                        CultivationLayer.entries.map { layer ->
                            DropdownOption(
                                value = layer,
                                label = layer.title,
                                subtitle = layer.domainFocus,
                            )
                        }
                    },
                    onSelect = { activeLayer = it },
                    anchorTestTag = "cultivation_layer_dropdown",
                    leadingIcon = Icons.Outlined.Layers,
                    compact = true,
                )
                OutlinedTextField(value = northStar, onValueChange = { northStar = it }, label = { Text("North Star Direction") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = quarterGoal, onValueChange = { quarterGoal = it }, label = { Text("90-Day Experiment Focus") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = currentPattern, onValueChange = { currentPattern = it }, label = { Text("Observed Current Pattern") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = riskSignal, onValueChange = { riskSignal = it }, label = { Text("Not-Self Risk Signal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = soundingBoard, onValueChange = { soundingBoard = it }, label = { Text("Sounding Board Question") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        r16Store.saveCultivationProfile(CultivationProfile(northStar, quarterGoal, currentPattern, riskSignal, soundingBoard))
                        briefText = DecisionAndCultivationEngine.buildCultivationAssistanceBrief(northStar, quarterGoal, currentPattern, riskSignal, soundingBoard, chart, activeLayer)
                    }) { Text("Save & Generate Brief") }
                    if (briefText.isNotBlank()) {
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, briefText)
                                }, "Share Assistance Brief"))
                            }
                        }) { Text("Share Brief") }
                    }
                }
                if (briefText.isNotBlank()) {
                    Text(briefText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small).padding(10.dp))
                }
            }
        }

        // Stellar Lab 7-System & 5-State Provenance
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stellar Lab 5-State Provenance & Epistemic Registry", style = MaterialTheme.typography.titleLarge)
                GroupedDropdownSelector(
                    categoryLabel = "Stellar System / Framework",
                    selectedValue = stellarSystemId,
                    options = remember {
                        DecisionAndCultivationEngine.STELLAR_SYSTEMS.map { sys ->
                            DropdownOption(
                                value = sys.id,
                                label = sys.name,
                                subtitle = sys.coreQuestions,
                            )
                        }
                    },
                    onSelect = { stellarSystemId = it },
                    anchorTestTag = "stellar_system_dropdown",
                    leadingIcon = Icons.Outlined.Psychology,
                    compact = true,
                )
                OutlinedTextField(value = findingStatement, onValueChange = { findingStatement = it }, label = { Text("Log Cross-System Observation") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (findingStatement.isNotBlank()) {
                        r16Store.addStellarFinding(stellarSystemId, findingStatement, "Initial chart prediction")
                        findingStatement = ""
                    }
                }) { Text("Add Predicted Finding") }

                r16State.stellarFindings.take(5).forEach { f ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("• [${f.evidenceState.label}] ${f.statement}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        FilterChip(selected = false, onClick = { r16Store.advanceStellarFindingState(f.id) }, label = { Text("Advance") })
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Epistemic Source Boundary Registry:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                SourceCitationEngine.REGISTRY.forEach { src ->
                    Text("• [${src.status.badge}] ${src.domain}: ${src.boundaryNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
