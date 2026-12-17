package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CalculatedChart
import com.example.engine.NeuroWeaverEngine
import com.example.engine.NeuroWeaverLens
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuroWeaverSection(
    chart: CalculatedChart,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var lensName by rememberSaveable { mutableStateOf(NeuroWeaverLens.PERCEPTION_FRAME.name) }
    val activeLens = NeuroWeaverLens.entries.firstOrNull { it.name == lensName } ?: NeuroWeaverLens.PERCEPTION_FRAME
    var inquiryText by rememberSaveable { mutableStateOf(NeuroWeaverEngine.DEFAULT_INQUIRIES.first()) }
    var submittedInquiry by rememberSaveable { mutableStateOf(NeuroWeaverEngine.DEFAULT_INQUIRIES.first()) }
    var depthLevel by rememberSaveable { mutableIntStateOf(4) }

    val analysis = remember(chart, activeLens, submittedInquiry, depthLevel) {
        NeuroWeaverEngine.weave(
            chart = chart,
            lens = activeLens,
            inquiry = submittedInquiry,
            depthLevel = depthLevel,
        )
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
                    Icon(Icons.Outlined.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = "NeuroWeaver Metacognitive Lab",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    text = "Meta-recursive experiential reflection matrix exploring Truth, Perception, Consciousness & Reality via a dual-layer Pre-Prompt + Chart Platforming protocol.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        // Lens Dropdown + Depth Selector + Custom Inquiry
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupedDropdownSelector(
                    categoryLabel = "Boundary Lens",
                    selectedValue = activeLens,
                    options = remember {
                        NeuroWeaverLens.entries.map { l ->
                            DropdownOption(
                                value = l,
                                label = l.label,
                                subtitle = l.subtitle,
                                testTag = "neuroweaver_lens_${l.name.lowercase()}",
                            )
                        }
                    },
                    onSelect = { lensName = it.name },
                    anchorTestTag = "neuroweaver_lens_dropdown",
                    leadingIcon = Icons.Outlined.Layers,
                    compact = true,
                )

                Text("Recursion Depth", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { d ->
                        FilterChip(
                            selected = depthLevel == d,
                            onClick = { depthLevel = d },
                            label = { Text("$d-Layer Loop") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("neuroweaver_depth_$d"),
                        )
                    }
                }

                Text("Quick Prompts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NeuroWeaverEngine.DEFAULT_INQUIRIES.forEachIndexed { idx, prompt ->
                        AssistChip(
                            onClick = {
                                inquiryText = prompt
                                submittedInquiry = prompt
                            },
                            label = { Text("Paradox ${idx + 1}") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = inquiryText,
                    onValueChange = { inquiryText = it },
                    label = { Text("Paradox, Cognitive Tension, or Decision Inquiry") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("neuroweaver_inquiry_input"),
                )
                Button(
                    onClick = { submittedInquiry = inquiryText },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("neuroweaver_weave_btn"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run Meta-Recursive Synthesis")
                }
            }
        }

        // 4-Boundary Coherence Canvas + Vector Breakdown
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
                    Text("Fourfold Perception Geometry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Coherence ${analysis.compositeCoherence}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeuroWeaverOrbitalCanvas(
                        scores = analysis.boundaryVectors.map { it.label to it.clarityScore },
                        modifier = Modifier.size(150.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        analysis.boundaryVectors.forEach { vec ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(vec.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("${vec.clarityScore}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { (vec.clarityScore / 100f).coerceIn(0.05f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small),
                                )
                                Text(vec.openCenterNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Recursive Loop Trace
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                .testTag("neuroweaver_loop_card"),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Meta-Recursive Loop (${analysis.depthLevel} Layers)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                analysis.recursiveLoop.forEach { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(step.layerName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(step.promptQuestion, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(step.synthesizedInsight, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Dual-Layer Protocol (Layer 1 Pre-Prompt + Layer 2 Platforming) + Share
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dual-Layer Protocol Scaffold", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(analysis.layer1PrePrompt, style = MaterialTheme.typography.bodySmall)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(analysis.layer2PlatformingPrompt, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = {
                        val payload = "${analysis.layer1PrePrompt}\n\n${analysis.layer2PlatformingPrompt}"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "NeuroWeaver 2-Layer Protocol (${chart.type.name})")
                            putExtra(Intent.EXTRA_TEXT, payload)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Export NeuroWeaver Protocol"))
                        }.onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "No share target available.")
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("neuroweaver_share_btn"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Dual-Layer Protocol")
                }
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun NeuroWeaverOrbitalCanvas(
    scores: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()

    Canvas(modifier = modifier.testTag("neuroweaver_orbital_canvas")) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.36f

        listOf(0.4f, 0.7f, 1.0f).forEach { frac ->
            drawCircle(
                color = ringColor,
                radius = maxR * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        val ordered = scores.take(4)
        if (ordered.size == 4) {
            val pts = listOf(
                Offset(cx, cy - maxR * (ordered[0].second / 100f)),
                Offset(cx + maxR * (ordered[1].second / 100f), cy),
                Offset(cx, cy + maxR * (ordered[2].second / 100f)),
                Offset(cx - maxR * (ordered[3].second / 100f), cy),
            )
            // Weave diagonal chords across opposing pairs for meta-recursive lattice visual
            drawLine(secondaryColor.copy(alpha = 0.45f), pts[0], pts[2], strokeWidth = 1.2.dp.toPx())
            drawLine(secondaryColor.copy(alpha = 0.45f), pts[1], pts[3], strokeWidth = 1.2.dp.toPx())

            val poly = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
                lineTo(pts[3].x, pts[3].y)
                close()
            }
            drawPath(poly, color = primaryColor.copy(alpha = 0.22f))
            drawPath(poly, color = primaryColor, style = Stroke(width = 2.dp.toPx()))
            pts.forEach { pt -> drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = pt) }

            val lblStyle = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = labelColor)
            val tags = listOf("TRUTH", "PERC", "CONSC", "REAL")
            val m0 = measurer.measure(tags[0], lblStyle)
            val m1 = measurer.measure(tags[1], lblStyle)
            val m2 = measurer.measure(tags[2], lblStyle)
            val m3 = measurer.measure(tags[3], lblStyle)
            drawText(m0, topLeft = Offset(cx - m0.size.width / 2f, (cy - maxR - m0.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
            drawText(m1, topLeft = Offset((cx + maxR + 2.dp.toPx()).coerceAtMost(size.width - m1.size.width), cy - m1.size.height / 2f))
            drawText(m2, topLeft = Offset(cx - m2.size.width / 2f, (cy + maxR + 2.dp.toPx()).coerceAtMost(size.height - m2.size.height)))
            drawText(m3, topLeft = Offset((cx - maxR - m3.size.width - 2.dp.toPx()).coerceAtLeast(0f), cy - m3.size.height / 2f))
        }
    }
}
