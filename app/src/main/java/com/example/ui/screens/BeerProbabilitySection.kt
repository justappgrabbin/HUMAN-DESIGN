package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BeerProbabilityEngine
import com.example.engine.BeerProblemId
import com.example.engine.BeerSectionKind
import com.example.engine.CalculatedChart
import com.example.engine.MonteCarloResult
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeerProbabilitySection(
    chart: CalculatedChart,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var sectionName by rememberSaveable { mutableStateOf(BeerSectionKind.ALL.name) }
    val activeSection = BeerSectionKind.entries.firstOrNull { it.name == sectionName } ?: BeerSectionKind.ALL

    val filteredProblems = remember(activeSection) {
        if (activeSection == BeerSectionKind.ALL) BeerProbabilityEngine.PROBLEMS
        else BeerProbabilityEngine.PROBLEMS.filter { it.section == activeSection }
    }

    var selectedProblemName by rememberSaveable { mutableStateOf(BeerProblemId.SECRETARY_STOPPING.name) }
    val activeProblem = filteredProblems.firstOrNull { it.id.name == selectedProblemName } ?: filteredProblems.first()

    var chosenOptionIdx by rememberSaveable(activeProblem.id.name) { mutableIntStateOf(-1) }
    var simSeed by rememberSaveable { mutableIntStateOf(2026) }
    var simResult by remember(activeProblem.id) {
        mutableStateOf(BeerProbabilityEngine.simulate(activeProblem.id, trials = 1200, seed = simSeed))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = "Beer Probability & Statistics Lab",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    text = "Challenging Probability & Statistics paradoxes across Mystery, Fifty & Miscellaneous with live Kotlin Monte Carlo convergence plots.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        // Collection Filter + Problem Selector Dropdowns
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupedDropdownSelector(
                    categoryLabel = "Beer Collection",
                    selectedValue = activeSection,
                    options = remember {
                        BeerSectionKind.entries.map { sec ->
                            DropdownOption(sec, sec.label, sec.tagline, testTag = "beer_section_${sec.name.lowercase()}")
                        }
                    },
                    onSelect = { sectionName = it.name },
                    anchorTestTag = "beer_section_dropdown",
                    leadingIcon = Icons.Outlined.FilterList,
                    compact = true,
                )

                GroupedDropdownSelector(
                    categoryLabel = "Challenge Problem (${filteredProblems.size})",
                    selectedValue = activeProblem.id,
                    options = remember(filteredProblems) {
                        filteredProblems.map { p ->
                            DropdownOption(
                                value = p.id,
                                label = p.title,
                                subtitle = p.section.label,
                                category = p.section.label,
                                testTag = "beer_prob_${p.id.name.lowercase()}",
                            )
                        }
                    },
                    onSelect = {
                        selectedProblemName = it.name
                        simResult = BeerProbabilityEngine.simulate(it, trials = 1200, seed = simSeed)
                    },
                    anchorTestTag = "beer_problem_dropdown",
                    leadingIcon = Icons.Outlined.QuestionMark,
                    compact = true,
                )
            }
        }

        // Problem Statement & Interactive Intuition Check
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
                .testTag("beer_problem_card"),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(activeProblem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        text = activeProblem.section.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(activeProblem.prompt, style = MaterialTheme.typography.bodyMedium)

                Text("Test Your Intuition First", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeProblem.intuitionOptions.forEachIndexed { idx, optLabel ->
                        FilterChip(
                            selected = chosenOptionIdx == idx,
                            onClick = { chosenOptionIdx = idx },
                            label = { Text(optLabel) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("beer_option_$idx"),
                        )
                    }
                }

                if (chosenOptionIdx >= 0) {
                    val isRight = chosenOptionIdx == activeProblem.correctOptionIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (isRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isRight) "Exact Intuition! ${activeProblem.analyticalLabel}" else "Counter-Intuitive Reveal: ${activeProblem.analyticalLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(activeProblem.derivationSummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Chart Decision Parallel: ${activeProblem.chartParallelBuilder(chart)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Live Monte Carlo Simulator + Convergence Plot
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
                        Text("Monte Carlo Convergence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatMonteCarloHeadline(simResult),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("beer_sim_result_label"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val nextSeed = simSeed + 37
                                simSeed = nextSeed
                                scope.launch {
                                    val updated = withContext(Dispatchers.Default) {
                                        BeerProbabilityEngine.simulate(activeProblem.id, trials = 2500, seed = nextSeed)
                                    }
                                    simResult = updated
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("beer_run_sim_btn"),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Re-Simulate")
                        }
                    }
                }

                BeerConvergenceCanvas(
                    result = simResult,
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                )

                Text(
                    text = "Dashed baseline = analytical solution (${activeProblem.analyticalLabel}). Solid curve = live cumulative empirical convergence across ${simResult.trialsRun} trials.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (chosenOptionIdx < 0) {
                    Button(
                        onClick = { chosenOptionIdx = activeProblem.correctOptionIndex },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("beer_reveal_proof_btn"),
                    ) {
                        Text("Reveal Proof & Chart Parallel")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }
}

private fun formatMonteCarloHeadline(res: MonteCarloResult): String {
    return if (res.metricUnit == "draws") {
        String.format(Locale.US, "Empirical %.1f draws vs Exact %.1f draws (%d runs)", res.empiricalValue, res.analyticalValue, res.trialsRun)
    } else {
        String.format(Locale.US, "Empirical %.2f%% vs Exact %.2f%% (%d runs)", res.empiricalValue * 100.0, res.analyticalValue * 100.0, res.trialsRun)
    }
}

@Composable
private fun BeerConvergenceCanvas(
    result: MonteCarloResult,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val exactColor = MaterialTheme.colorScheme.secondary
    val curveColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

    Canvas(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(bgColor)
            .padding(12.dp)
            .testTag("beer_convergence_canvas"),
    ) {
        val pts = result.convergenceTrace
        if (pts.isEmpty()) return@Canvas

        val allValues = pts + result.analyticalValue.toFloat()
        val rawMin = allValues.minOrNull() ?: 0f
        val rawMax = allValues.maxOrNull() ?: 1f
        val pad = ((rawMax - rawMin) * 0.25f).coerceAtLeast(if (result.metricUnit == "draws") 15f else 0.08f)
        val yMin = (rawMin - pad).let { if (result.metricUnit == "prob") it.coerceAtLeast(0f) else it }
        val yMax = (rawMax + pad).let { if (result.metricUnit == "prob") it.coerceAtMost(1.05f) else it }
        val span = (yMax - yMin).coerceAtLeast(0.01f)

        fun yFor(v: Float): Float = size.height * (1f - ((v - yMin) / span).coerceIn(0f, 1f))

        // Horizontal gridlines
        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            val y = size.height * f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        // Exact analytical baseline (dashed)
        val exactY = yFor(result.analyticalValue.toFloat())
        drawLine(
            color = exactColor,
            start = Offset(0f, exactY),
            end = Offset(size.width, exactY),
            strokeWidth = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
        )

        // Simulation path
        val path = Path()
        val denom = (pts.size - 1).coerceAtLeast(1)
        pts.forEachIndexed { idx, value ->
            val x = (idx.toFloat() / denom) * size.width
            val y = yFor(value)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(curveColor, radius = 2.5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path, color = curveColor, style = Stroke(width = 2.4.dp.toPx()))
    }
}
