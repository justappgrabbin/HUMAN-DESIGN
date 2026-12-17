package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ArrowDirection
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.CalculatedChart
import com.example.engine.CenterId
import com.example.engine.DesignOfFormSpecies
import com.example.engine.DreamRaveDomain
import com.example.engine.DreamRaveEngine
import com.example.engine.GroupAndFormsEngine
import com.example.engine.HdAssetLoader
import com.example.engine.LineMechanicsEngine
import com.example.engine.VariablesEngine
import com.example.firebase.NodeCalculationMode
import com.example.firebase.SavedChart
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.components.GroupedMultiDropdownSelector
import java.time.Instant

enum class VariablesFormsTab(val label: String) {
    VARIABLES_PHS("Variables & PHS"),
    RAVE_PSYCH("Rave Psychology"),
    LINES_384("384 Lines & Codons"),
    DREAMRAVE("DreamRave (5-Ctr)"),
    PENTA_WA_FORMS("Penta, Wa & Forms"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariablesAndFormsSection(
    chart: CalculatedChart,
    savedCharts: List<SavedChart>,
    initialTab: VariablesFormsTab = VariablesFormsTab.VARIABLES_PHS,
    transitInstant: Instant = Instant.now(),
    showTabSelector: Boolean = true,
    onInspectGateNumber: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }
    var tab by remember(initialTab) { mutableStateOf(initialTab) }

    val varReport = remember(chart) { VariablesEngine.buildReport(chart) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTabSelector) {
            GroupedDropdownSelector(
                categoryLabel = "Variables & Forms View",
                selectedValue = tab,
                options = remember {
                    listOf(
                        DropdownOption(VariablesFormsTab.VARIABLES_PHS, VariablesFormsTab.VARIABLES_PHS.label, "4 Transformation Arrows & PHS Determination", "Cognition & PHS", "vf_tab_variables_phs"),
                        DropdownOption(VariablesFormsTab.RAVE_PSYCH, VariablesFormsTab.RAVE_PSYCH.label, "Motivation, Transference, Perspective & Base", "Cognition & PHS", "vf_tab_rave_psych"),
                        DropdownOption(VariablesFormsTab.LINES_384, VariablesFormsTab.LINES_384.label, "64 Gates, 384 Lines, Codons & Amino Acids", "Hexagram Matrix", "vf_tab_lines_384"),
                        DropdownOption(VariablesFormsTab.DREAMRAVE, VariablesFormsTab.DREAMRAVE.label, "Nocturnal 5-Center Sleeping Matrix", "Forms & Auras", "vf_tab_dreamrave"),
                        DropdownOption(VariablesFormsTab.PENTA_WA_FORMS, VariablesFormsTab.PENTA_WA_FORMS.label, "Penta, Wa & Design of Forms", "Forms & Auras", "vf_tab_penta_wa_forms"),
                    )
                },
                onSelect = { tab = it },
                anchorTestTag = "vf_tab_dropdown",
                leadingIcon = Icons.Outlined.AutoAwesome,
            )
        }

        when (tab) {
            VariablesFormsTab.VARIABLES_PHS -> {
                PhsAndVariablesContent(chart = chart, report = varReport)
            }
            VariablesFormsTab.RAVE_PSYCH -> {
                RavePsychologyContent(report = varReport)
            }
            VariablesFormsTab.LINES_384 -> {
                LinesAndCodonsBrowser(
                    chart = chart,
                    constants = constants,
                    onOpenGateInspector = onInspectGateNumber,
                )
            }
            VariablesFormsTab.DREAMRAVE -> {
                DreamRaveSectionContent(chart = chart, transitInstant = transitInstant)
            }
            VariablesFormsTab.PENTA_WA_FORMS -> {
                PentaWaAndFormsContent(chart = chart, savedCharts = savedCharts)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhsAndVariablesContent(
    chart: CalculatedChart,
    report: com.example.engine.CompleteVariablesReport,
) {
    val all16 = remember { VariablesEngine.all16Profiles() }
    var selectedConfigCode by remember(report.code) { mutableStateOf(report.code) }
    val inspectedConfig = all16.firstOrNull { it.code == selectedConfigCode } ?: report.sixteenConfig

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Non-medical educational disclaimer banner
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = report.medicalDisclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(12.dp),
            )
        }

        // 4 Transformation Arrows
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Four Transformations (${report.code})", style = MaterialTheme.typography.titleLarge)
                listOf(
                    report.determinationArrow,
                    report.environmentArrow,
                    report.perspectiveArrow,
                    report.motivationArrow,
                ).forEach { arrow ->
                    val glyph = if (arrow.direction == ArrowDirection.L) "←" else "→"
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${arrow.shortCode}: ${arrow.label} [$glyph ${arrow.direction.name}]", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text("G${arrow.activation.gate}.${arrow.activation.line} · C${arrow.activation.color}.T${arrow.activation.tone}.B${arrow.activation.base}", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${arrow.sourcePlanet} · Color: ${arrow.colorName} · ${arrow.toneMeaning}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(arrow.directionMeaning, style = MaterialTheme.typography.bodySmall)
                        Text(arrow.combinedSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Primary Health System (Determination, Cognition, Environment)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Primary Health System (PHS) · Form Synthesis", style = MaterialTheme.typography.titleLarge)
                Text(report.phsFormSynthesis, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Active Determination (Color ${report.determinationSpec.color}): ${report.determinationSpec.activeCondition}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Left (${report.determinationSpec.conditionLeft}) vs Right (${report.determinationSpec.conditionRight})", style = MaterialTheme.typography.bodySmall)
                Text("Guidance: ${report.determinationSpec.practicalGuidance}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text(
                    "Design Cognition (Tone ${report.designCognitionSpec.tone}): ${report.designCognitionSpec.name} (${report.designCognitionSpec.senseCategory})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("${report.designCognitionSpec.cognitiveProcess} ${report.designCognitionSpec.practicalExample}", style = MaterialTheme.typography.bodySmall)

                Text(
                    "Active Environment (Color ${report.environmentSpec.color}): ${report.environmentSpec.activeOrientation}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Left (${report.environmentSpec.orientationLeft}) vs Right (${report.environmentSpec.orientationRight})", style = MaterialTheme.typography.bodySmall)
                Text("Example: ${report.environmentSpec.practicalExample}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // All 16 Variable Configurations Browser
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("All 16 Variable Configurations", style = MaterialTheme.typography.titleLarge)
                Text("Select any configuration from the dropdown to compare its combined 4-arrow mechanics against your ${report.code}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GroupedDropdownSelector(
                    categoryLabel = "Compare 16 Variable Configurations",
                    selectedValue = selectedConfigCode,
                    options = remember(all16, report.code) {
                        all16.map { cfg ->
                            val isYours = cfg.code == report.code
                            DropdownOption(
                                value = cfg.code,
                                label = if (isYours) "${cfg.code} ★ (Yours) — ${cfg.archetypeTitle}" else "${cfg.code} — ${cfg.archetypeTitle}",
                                subtitle = cfg.strategicVsReceptiveRatio,
                                category = cfg.strategicVsReceptiveRatio,
                                testTag = "var16_${cfg.code}",
                            )
                        }
                    },
                    onSelect = { selectedConfigCode = it },
                    anchorTestTag = "var16_dropdown",
                    leadingIcon = Icons.Outlined.Explore,
                    compact = true,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("${inspectedConfig.code} — ${inspectedConfig.archetypeTitle} (${inspectedConfig.strategicVsReceptiveRatio})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(inspectedConfig.orientationTuple, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(inspectedConfig.combinedMechanics, style = MaterialTheme.typography.bodyMedium)
                    inspectedConfig.practicalExamples.forEach { ex ->
                        Text("• $ex", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Complete Reference Catalogs for all 6 Determinations, 6 Cognitions, 6 Environments
        Reference6SystemCard()
    }
}

@Composable
private fun Reference6SystemCard() {
    var expanded by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Complete 6×12 PHS Reference Atlas", style = MaterialTheme.typography.titleMedium)
                Text(if (expanded) "Hide" else "Expand", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) {
                Text("6 Determinations (12 Conditions):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                (1..6).forEach { c ->
                    val d = VariablesEngine.determinationFor(c, 1)
                    Text("• C$c ${d.name}: L = ${d.conditionLeft} | R = ${d.conditionRight}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text("6 Cognitions (Tones 1–6):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                (1..6).forEach { t ->
                    val cg = VariablesEngine.cognitionFor(t)
                    Text("• T$t ${cg.name} (${cg.senseCategory}): ${cg.cognitiveProcess}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text("6 Environments (12 Orientations):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                (1..6).forEach { c ->
                    val e = VariablesEngine.environmentFor(c, 1)
                    Text("• C$c ${e.name}: L = ${e.orientationLeft} | R = ${e.orientationRight}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun RavePsychologyContent(report: com.example.engine.CompleteVariablesReport) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rave Psychology · Trajectory & Sensory Mechanics", style = MaterialTheme.typography.titleLarge)
                Text(report.ravePsychTrajectorySynthesis, style = MaterialTheme.typography.bodyMedium)

                Text(
                    "Motivation (P Sun C${report.motivationSpec.color}): ${report.motivationSpec.name} ↔ Transference ${report.motivationSpec.transferenceName} (C${report.motivationSpec.transferenceColor})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Processing: ${report.motivationSpec.processingMode}", style = MaterialTheme.typography.labelMedium)
                Text("True Purpose: ${report.motivationSpec.activeRole}", style = MaterialTheme.typography.bodySmall)
                Text("Watch Transference: ${report.motivationSpec.shadowedPattern}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

                Text(
                    "Perspective (P Nodes C${report.perspectiveSpec.color}): ${report.perspectiveSpec.name} ↔ Distraction ${report.perspectiveSpec.distractionName} (C${report.perspectiveSpec.distractionColor})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("${report.perspectiveSpec.fieldOrientation} · ${report.perspectiveSpec.personalitySensoryNote}", style = MaterialTheme.typography.labelMedium)
                Text("${report.perspectiveSpec.activeView}. ${report.perspectiveSpec.practicalGuidance}", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Base Orientation & Strict Source Guardrail
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Base Orientation (1–5 Crystal Bridge)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                listOf(report.determinationArrow, report.motivationArrow).forEach { arrow ->
                    val b = arrow.baseSpec
                    Text("• ${arrow.sourcePlanet} -> ${b.name} (${b.crystalFrequency}): ${b.establishedTeaching}", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Source Boundary: ${report.motivationArrow.baseSpec.unresolvedNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // All 6 Motivations & Perspectives Table
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Complete Motivation ↔ Transference & Perspective ↔ Distraction Pairs", style = MaterialTheme.typography.titleMedium)
                (1..6).forEach { c ->
                    val m = VariablesEngine.motivationFor(c, 1)
                    val p = VariablesEngine.perspectiveFor(c, 1)
                    Text("• C$c: Motivation ${m.name} (Transf. -> C${m.transferenceColor} ${m.transferenceName}) | View ${p.name} (Distr. -> C${p.distractionColor} ${p.distractionName})", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun LinesAndCodonsBrowser(
    chart: CalculatedChart,
    constants: com.example.engine.HdConstantsBundle,
    onOpenGateInspector: (Int) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedGate by remember { mutableIntStateOf(chart.personalityActivations.firstOrNull()?.gate ?: 41) }
    var onlyChartGates by remember { mutableStateOf(false) }

    val matchingGates = remember(search, onlyChartGates, chart) {
        val base = if (onlyChartGates) chart.allActivatedGateNumbers.toList().sorted() else (1..64).toList()
        val q = search.trim().lowercase()
        if (q.isEmpty()) base else base.filter { g ->
            val meta = constants.gatesMeta[g]
            g.toString() == q ||
                (meta?.name?.lowercase()?.contains(q) == true) ||
                (meta?.keyword?.lowercase()?.contains(q) == true) ||
                LineMechanicsEngine.allLinesForGate(g).any { it.title.lowercase().contains(q) }
        }
    }

    val inspection = remember(selectedGate, chart) {
        LineMechanicsEngine.inspectGate(selectedGate, chart)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search 64 Gates & 384 Lines (number, name, or keyword)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("line_browser_search"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Filter to my chart's active gates (${chart.allActivatedGateNumbers.size})", style = MaterialTheme.typography.bodySmall)
            Switch(checked = onlyChartGates, onCheckedChange = { onlyChartGates = it })
        }

        val dropdownGateValue = if (selectedGate in matchingGates) selectedGate else (matchingGates.firstOrNull() ?: selectedGate)
        GroupedDropdownSelector(
            categoryLabel = "Browse Gate & 6 Lines (${matchingGates.size} matching)",
            selectedValue = dropdownGateValue,
            options = remember(matchingGates, chart, constants) {
                matchingGates.map { g ->
                    val active = chart.allActivatedGateNumbers.contains(g)
                    val meta = constants.gatesMeta[g]
                    DropdownOption(
                        value = g,
                        label = "Gate $g${if (active) " ★" else ""} — ${meta?.name ?: "Hexagram $g"}",
                        subtitle = meta?.keyword,
                        category = if (active) "Active in Your Chart" else "All 64 Gates",
                        testTag = "gate_chip_$g",
                    )
                }
            },
            onSelect = { selectedGate = it },
            anchorTestTag = "gate_select_dropdown",
            leadingIcon = Icons.AutoMirrored.Outlined.MenuBook,
            compact = true,
        )

        // Complete inspected gate + 6 lines + codon + fixing states
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gate ${inspection.gate} — ${inspection.name}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${inspection.center.displayName} · ${inspection.hexagram} · Quarter of ${inspection.quarter} · [${inspection.epistemicRecord.status.badge}]",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { onOpenGateInspector(inspection.gate) },
                        label = { Text("Inspect + Note") },
                        modifier = Modifier.testTag("open_gate_note_button"),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "Codon ${inspection.codonInfo.codon} · Amino Acid: ${inspection.codonInfo.aminoAcid}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "${inspection.codonInfo.codonRingName} · Godhead: ${inspection.codonInfo.godheadName} (${inspection.codonInfo.godheadQuarter})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "6-Bit Vector (L1..L6): ${inspection.booleanInfo.binaryBottomToTop} · Harmonic Partners: ${inspection.harmonicPartnerGates.joinToString { "G$it" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (inspection.activeChartLines.isNotEmpty()) {
                    Text(
                        "Chart Activations in Gate ${inspection.gate}: " +
                            inspection.activeChartLines.joinToString { (side, a) -> "${a.body.symbol} $side ${a.gateLine}" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }

                inspection.lines.forEach { ln ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Line ${ln.line}: ${ln.title}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                "${ln.fixingState.symbol} ${ln.fixingState.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text("▲ Exaltation (${ln.exaltedPlanet.displayName}): ${ln.exaltedNote}", style = MaterialTheme.typography.bodySmall)
                        Text("▼ Detriment (${ln.detrimentPlanet.displayName}): ${ln.detrimentNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Fixing Basis: ${ln.fixingReason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DreamRaveSectionContent(
    chart: CalculatedChart,
    transitInstant: Instant,
) {
    var includeTransits by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val report = remember(chart, includeTransits, transitInstant) {
        DreamRaveEngine.analyzeChart(
            chart = chart,
            transitInstant = if (includeTransits) transitInstant else null,
            context = context,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DreamRave Sleeping Matrix", style = MaterialTheme.typography.titleLarge)
                        Text("5 Centers · 15 Gates · 6 Channels (Head/Ajna/Heart/SP offline)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Transits", style = MaterialTheme.typography.labelSmall)
                        Switch(checked = includeTransits, onCheckedChange = { includeTransits = it }, modifier = Modifier.testTag("dreamrave_transits_switch"))
                    }
                }

                DreamRaveCanvas(
                    activeCenters = report.activeCenters.toSet(),
                    activeChannels = report.activeChannels.map { it.id }.toSet(),
                    activeGates = report.activeGates.toSet(),
                )

                Text(report.sleepingType.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(report.sleepingType.note, style = MaterialTheme.typography.bodySmall)
                Text(report.wakingVsSleepingComparison, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (report.transitBridgedNotice.isNotBlank()) {
                    Text("Nocturnal Transit Conditioning: ${report.transitBridgedNotice}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // 3 Domains breakdown
        DreamRaveDomain.entries.forEach { domain ->
            val hits = report.domainBreakdown[domain].orEmpty()
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${domain.displayName} (${hits.size}/5 active)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Domain Gates: ${domain.gates.joinToString()} | Your Gates: ${hits.joinToString().ifBlank { "Open receptor" }}", style = MaterialTheme.typography.labelMedium)
                    Text(domain.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("DreamRave Portals & Conditioning Points", style = MaterialTheme.typography.titleSmall)
                report.weakPointsOrConditioning.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun DreamRaveCanvas(
    activeCenters: Set<CenterId>,
    activeChannels: Set<String>,
    activeGates: Set<Int>,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 32)
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val ink = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.35f)
            .testTag("dreamrave_canvas"),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 24f || h <= 24f) return@Canvas
        val coords = mapOf(
            CenterId.THROAT to Offset(w * 0.50f, h * 0.16f),
            CenterId.G to Offset(w * 0.50f, h * 0.44f),
            CenterId.SPLEEN to Offset(w * 0.22f, h * 0.62f),
            CenterId.SACRAL to Offset(w * 0.50f, h * 0.69f),
            CenterId.ROOT to Offset(w * 0.50f, h * 0.89f),
        )

        val pairs = listOf(
            Triple("1-8", CenterId.G, CenterId.THROAT),
            Triple("20-57", CenterId.SPLEEN, CenterId.THROAT),
            Triple("5-15", CenterId.SACRAL, CenterId.G),
            Triple("27-50", CenterId.SPLEEN, CenterId.SACRAL),
            Triple("28-38", CenterId.SPLEEN, CenterId.ROOT),
            Triple("42-53", CenterId.SACRAL, CenterId.ROOT),
        )
        pairs.forEach { (id, a, b) ->
            val p1 = coords.getValue(a)
            val p2 = coords.getValue(b)
            val isOn = activeChannels.contains(id)
            drawLine(
                color = if (isOn) primaryColor else outlineColor.copy(alpha = 0.45f),
                start = p1,
                end = p2,
                strokeWidth = if (isOn) 8f else 3.5f,
            )
            val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            val lbl = textMeasurer.measure(
                id,
                style = TextStyle(color = if (isOn) primaryColor else ink.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold),
            )
            drawText(lbl, topLeft = Offset(mid.x - lbl.size.width / 2f, mid.y - lbl.size.height / 2f))
        }

        coords.forEach { (cid, pos) ->
            val defined = activeCenters.contains(cid)
            val boxW = (w * 0.24f).coerceAtLeast(64f)
            val boxH = (h * 0.14f).coerceAtLeast(38f)
            drawRoundRect(
                color = if (defined) tertiaryColor.copy(alpha = 0.85f) else surfaceVar,
                topLeft = Offset(pos.x - boxW / 2f, pos.y - boxH / 2f),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10f, 10f),
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(pos.x - boxW / 2f, pos.y - boxH / 2f),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(2f),
            )
            val lbl = textMeasurer.measure(
                cid.displayName,
                style = TextStyle(color = ink, fontSize = 9.sp, fontWeight = FontWeight.Bold),
            )
            drawText(lbl, topLeft = Offset(pos.x - lbl.size.width / 2f, pos.y - lbl.size.height / 2f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PentaWaAndFormsContent(
    chart: CalculatedChart,
    savedCharts: List<SavedChart>,
) {
    val context = LocalContext.current
    var isBusinessBg5 by remember { mutableStateOf(true) }
    var selectedSpecies by remember { mutableStateOf(DesignOfFormSpecies.MAMMAL) }
    var selectedMemberIds by remember(savedCharts) {
        mutableStateOf(savedCharts.take(4).map { it.id }.toSet())
    }

    var participantCharts by remember { mutableStateOf(listOf(chart)) }
    LaunchedEffect(savedCharts, selectedMemberIds, chart) {
        participantCharts = withContext(Dispatchers.Default) {
            val chosen = savedCharts.filter { it.id in selectedMemberIds }
            if (chosen.isEmpty()) listOf(chart) else chosen.mapNotNull { sc ->
                runCatching {
                    BodyGraphAnalyzer.calculateChart(
                        com.example.engine.BirthInput(
                            name = sc.name,
                            birthDate = sc.birthDate,
                            birthTime = sc.birthTime,
                            timezoneId = sc.timezoneId,
                            utcOffsetMinutes = sc.utcOffsetMinutes.toInt(),
                            uncertaintyMinutes = sc.uncertaintyMinutes.toInt(),
                            nodeMode = NodeCalculationMode.fromWire(sc.nodeMode),
                            placeLabel = sc.placeLabel,
                            latitudeDeg = sc.latitudeDeg,
                            longitudeDeg = sc.longitudeDeg,
                        ),
                        context,
                    )
                }.getOrNull()
            }.ifEmpty { listOf(chart) }
        }
    }

    var pentaReport by remember { mutableStateOf(GroupAndFormsEngine.analyzePenta(listOf(chart), isBusinessBg5)) }
    var waReport by remember { mutableStateOf(GroupAndFormsEngine.analyzeWa(listOf(chart), isBusinessBg5)) }
    var formReport by remember { mutableStateOf(GroupAndFormsEngine.analyzeForm(chart, selectedSpecies, context)) }
    LaunchedEffect(participantCharts, isBusinessBg5, chart, selectedSpecies) {
        val (p, w, f) = withContext(Dispatchers.Default) {
            Triple(
                GroupAndFormsEngine.analyzePenta(participantCharts, isBusinessBg5),
                GroupAndFormsEngine.analyzeWa(participantCharts, isBusinessBg5),
                GroupAndFormsEngine.analyzeForm(chart, selectedSpecies, context),
            )
        }
        pentaReport = p
        waReport = w
        formReport = f
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Penta & Wa Live Member Simulator
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${pentaReport.modeLabel} (${pentaReport.participantCount} auras)", style = MaterialTheme.typography.titleLarge)
                GroupedDropdownSelector(
                    categoryLabel = "Penta & Wa Context",
                    selectedValue = isBusinessBg5,
                    options = remember {
                        listOf(
                            DropdownOption(false, "Family Penta", "Domestic & generational conditioning dynamics", testTag = "penta_mode_family"),
                            DropdownOption(true, "BG5 Business Penta", "Small-team 3–5 aura functional skill gaps", testTag = "penta_mode_bg5"),
                        )
                    },
                    onSelect = { isBusinessBg5 = it },
                    anchorTestTag = "penta_mode_dropdown",
                    leadingIcon = Icons.Outlined.Groups,
                    compact = true,
                )
                Text("Select participants to watch trans-auric functional strength, skills, shadows & gaps shift:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GroupedMultiDropdownSelector(
                    categoryLabel = "Penta Participants",
                    summaryLabel = "${selectedMemberIds.size} of ${savedCharts.size} chart(s) active",
                    selectedValues = selectedMemberIds,
                    options = remember(savedCharts) {
                        savedCharts.map { sc ->
                            DropdownOption(
                                value = sc.id,
                                label = sc.name,
                                subtitle = "${sc.birthDate} · ${sc.placeLabel ?: sc.timezoneId}",
                                testTag = "penta_member_${sc.id}",
                            )
                        }
                    },
                    onToggle = { id ->
                        val active = id in selectedMemberIds
                        selectedMemberIds = if (active && selectedMemberIds.size > 1) selectedMemberIds - id else selectedMemberIds + id
                    },
                    anchorTestTag = "penta_members_dropdown",
                    leadingIcon = Icons.Outlined.Groups,
                )

                Text(
                    "Functional Strength: ${pentaReport.functionalStrengthPercent}% (${pentaReport.activeSkillsCount}/6 complete channels · ${pentaReport.gapsCount} gaps)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(pentaReport.compositeContrastNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                pentaReport.slots.forEach { slot ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val roleTitle = if (isBusinessBg5) slot.businessRole else slot.familyRole
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${slot.channelId} · $roleTitle", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(slot.status.label.substringBefore('('), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("G${slot.upperGate}: ${slot.upperContributors.joinToString().ifBlank { "Gap" }} | G${slot.lowerGate}: ${slot.lowerContributors.joinToString().ifBlank { "Gap" }}", style = MaterialTheme.typography.labelSmall)
                        Text(slot.coachingNote, style = MaterialTheme.typography.bodySmall)
                    }
                }

                pentaReport.conditioningNotes.forEach { n ->
                    Text("• $n", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("Wa Macro-Aura Dynamics (${waReport.groupScaleNote} · Alpha Direction ${waReport.alphaDirectionScorePct}%)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    waReport.collectiveDynamics.forEach { d ->
                        Text("• $d", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Design of Forms
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Design of Forms (Non-Human & Human Vehicles)", style = MaterialTheme.typography.titleLarge)
                GroupedDropdownSelector(
                    categoryLabel = "Vehicle / Form Species",
                    selectedValue = selectedSpecies,
                    options = remember {
                        DesignOfFormSpecies.entries.map { sp ->
                            DropdownOption(
                                value = sp,
                                label = sp.label,
                                subtitle = sp.centerStructure,
                                testTag = "form_species_${sp.name.lowercase()}",
                            )
                        }
                    },
                    onSelect = { selectedSpecies = it },
                    anchorTestTag = "form_species_dropdown",
                    leadingIcon = Icons.Outlined.Pets,
                    compact = true,
                )
                Text("Structure: ${selectedSpecies.centerStructure}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(selectedSpecies.mechanicsSummary, style = MaterialTheme.typography.bodyMedium)
                Text(formReport.diagnosticNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (formReport.definedChannelsInForm.isNotEmpty()) {
                    Text(
                        "Form-Valid Channels: ${formReport.definedChannelsInForm.joinToString { "${it.id} ${it.name}" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}
