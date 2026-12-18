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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.CalculatedChart
import com.example.engine.OpportunityEngine
import com.example.engine.PodGroupAnalyzer
import com.example.engine.ResonanceMatchResult
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.OpportunityItem
import com.example.firebase.OpportunityStage
import com.example.firebase.OutreachChannel
import com.example.firebase.PodRecord
import com.example.firebase.ResonanceBeacon
import com.example.firebase.ResidentProfile
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpportunityEngineSection(
    chart: CalculatedChart,
    selfBeacon: ResonanceBeacon?,
    matches: List<ResonanceMatchResult>,
    store: OpportunityAndSocialStore,
    onShowMessage: (String) -> Unit,
    discoverableResidents: List<ResidentProfile> = emptyList(),
    publicPods: List<PodRecord> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snap by store.stateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(chart.input.birthDate, selfBeacon?.goalsAndDreams, discoverableResidents.size, publicPods.size) {
        if (snap.opportunities.isEmpty()) {
            val initial = PodGroupAnalyzer.rankOpportunitiesWithNetwork(
                chart = chart,
                beacon = selfBeacon,
                localMatches = matches,
                discoverableResidents = discoverableResidents,
                publicPods = publicPods,
            )
            store.seedOpportunitiesIfEmpty(initial)
        }
    }

    var stageFilter by rememberSaveable { mutableStateOf("ALL") }
    var showCreateForm by rememberSaveable { mutableStateOf(false) }

    var newTitle by rememberSaveable { mutableStateOf("") }
    var newCategory by rememberSaveable { mutableStateOf(OpportunityEngine.CATEGORIES.first()) }
    var newTarget by rememberSaveable { mutableStateOf("") }
    var newSignal by rememberSaveable { mutableStateOf("") }
    var newGap by rememberSaveable { mutableStateOf("") }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeChannelName by rememberSaveable { mutableStateOf(OutreachChannel.EMAIL.name) }
    val activeChannel = OutreachChannel.entries.firstOrNull { it.name == activeChannelName } ?: OutreachChannel.EMAIL

    val filtered = remember(snap.opportunities, stageFilter) {
        if (stageFilter == "ALL") snap.opportunities.sortedByDescending { it.compositeScore }
        else snap.opportunities.filter { it.stage.name == stageFilter }.sortedByDescending { it.compositeScore }
    }
    val focused = remember(filtered, selectedId) {
        filtered.firstOrNull { it.id == selectedId } ?: filtered.firstOrNull()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header & Discovery Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = "Enkronos Opportunity Engine",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    text = "Discover high-leverage wedges aligned with ${chart.type.name} (${chart.profile.code}), score Leverage · Access · Alignment · Optionality, craft positioning, and track outreach.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            val fresh = PodGroupAnalyzer.rankOpportunitiesWithNetwork(
                                chart = chart,
                                beacon = selfBeacon,
                                localMatches = matches,
                                discoverableResidents = discoverableResidents,
                                publicPods = publicPods,
                            )
                            fresh.forEach { store.addOrUpdateOpportunity(it) }
                            selectedId = fresh.firstOrNull()?.id
                            onShowMessage("Generated ${fresh.size} chart & live-network opportunities.")
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("opp_discover_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Discover Signals")
                    }
                    OutlinedButton(
                        onClick = { showCreateForm = !showCreateForm },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("opp_toggle_create_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showCreateForm) "Close Composer" else "Add Opportunity")
                    }
                }
            }
        }

        // Custom Opportunity Composer
        if (showCreateForm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Score & Position New Opportunity", style = MaterialTheme.typography.titleMedium)
                    GroupedDropdownSelector(
                        categoryLabel = "Opportunity Category",
                        selectedValue = newCategory,
                        options = remember {
                            OpportunityEngine.CATEGORIES.map { cat ->
                                DropdownOption(cat, cat, testTag = "opp_cat_${cat.lowercase().replace(" ", "_").replace("/", "_")}")
                            }
                        },
                        onSelect = { newCategory = it },
                        anchorTestTag = "opp_category_dropdown",
                        compact = true,
                    )
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Opportunity Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("opp_title_input"),
                    )
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { newTarget = it },
                        label = { Text("Target Partner / Studio / Market") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("opp_target_input"),
                    )
                    OutlinedTextField(
                        value = newSignal,
                        onValueChange = { newSignal = it },
                        label = { Text("Entry Signal (e.g. hiring shift, shared transit, gap spotted)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newGap,
                        onValueChange = { newGap = it },
                        label = { Text("Problem / Bottleneck to Solve") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("opp_gap_input"),
                    )
                    Button(
                        onClick = {
                            if (newTitle.isNotBlank()) {
                                val created = OpportunityEngine.evaluateAndCraft(
                                    chart = chart,
                                    beacon = selfBeacon,
                                    title = newTitle,
                                    category = newCategory,
                                    targetEntity = newTarget,
                                    signalSummary = newSignal,
                                    problemGap = newGap,
                                )
                                store.addOrUpdateOpportunity(created)
                                selectedId = created.id
                                newTitle = ""
                                newTarget = ""
                                newSignal = ""
                                newGap = ""
                                showCreateForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("opp_save_button"),
                    ) {
                        Text("Evaluate 4-Axis Score & Generate Outreach")
                    }
                }
            }
        }

        // Pipeline Filter
        GroupedDropdownSelector(
            categoryLabel = "Pipeline Stage (${filtered.size})",
            selectedValue = stageFilter,
            options = remember(snap.opportunities) {
                listOf(
                    DropdownOption("ALL", "All Pipeline (${snap.opportunities.size})", "Ranked by composite leverage score", testTag = "opp_filter_all")
                ) + OpportunityStage.entries.map { st ->
                    DropdownOption(
                        st.name,
                        "${st.label} (${snap.opportunities.count { it.stage == st }})",
                        testTag = "opp_filter_${st.name.lowercase()}",
                    )
                }
            },
            onSelect = { stageFilter = it },
            anchorTestTag = "opp_stage_filter_dropdown",
            leadingIcon = Icons.Outlined.FilterList,
            compact = true,
        )

        // Focused Opportunity Workbench with 4-Axis Diamond Radar + Positioning + Outreach Copy
        if (focused != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
                    .testTag("opp_focused_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(focused.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${focused.category} · Target: ${focused.targetEntity}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${focused.compositeScore}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Text(
                        text = "${focused.tierLabel} · Signal: ${focused.signalSummary}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OpportunityRadarCanvas(
                            leverage = focused.leverageScore,
                            access = focused.accessScore,
                            alignment = focused.alignmentScore,
                            optionality = focused.optionalityScore,
                            modifier = Modifier.size(136.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AxisMeter("Leverage", focused.leverageScore)
                            AxisMeter("Access", focused.accessScore)
                            AxisMeter("Alignment", focused.alignmentScore)
                            AxisMeter("Optionality", focused.optionalityScore)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("TAILORED POSITIONING STATEMENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        Text(focused.positioningStatement, style = MaterialTheme.typography.bodySmall)
                    }

                    GroupedDropdownSelector(
                        categoryLabel = "Outreach Channel Copy",
                        selectedValue = activeChannel,
                        options = remember {
                            OutreachChannel.entries.map { ch ->
                                DropdownOption(ch, ch.label, testTag = "opp_outreach_${ch.name.lowercase()}")
                            }
                        },
                        onSelect = { activeChannelName = it.name },
                        anchorTestTag = "opp_outreach_dropdown",
                        leadingIcon = Icons.AutoMirrored.Outlined.Send,
                        compact = true,
                    )

                    val draftText = when (activeChannel) {
                        OutreachChannel.EMAIL -> focused.emailDraft
                        OutreachChannel.LINKEDIN_DM -> focused.dmDraft
                        OutreachChannel.WARM_INTRO -> focused.introDraft
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(draftText, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GroupedDropdownSelector(
                            categoryLabel = "Pipeline Stage",
                            selectedValue = focused.stage,
                            options = remember {
                                OpportunityStage.entries.map { st ->
                                    DropdownOption(st, st.label, testTag = "opp_move_stage_${st.name.lowercase()}")
                                }
                            },
                            onSelect = { store.updateOpportunityStage(focused.id, it) },
                            anchorTestTag = "opp_stage_move_dropdown",
                            compact = true,
                            modifier = Modifier.weight(1f),
                        )
                        var pendingExternalSend by remember { mutableStateOf<Pair<String, String>?>(null) }
                        OutlinedButton(
                            onClick = {
                                pendingExternalSend = "${focused.title} (${activeChannel.label})" to
                                    "$draftText\n\n---\n${focused.positioningStatement}"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("opp_share_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                        pendingExternalSend?.let { (subject, body) ->
                            AlertDialog(
                                onDismissRequest = { pendingExternalSend = null },
                                title = { Text("Confirm External Outreach") },
                                text = {
                                    Text(
                                        text = "Review before opening your device share sheet for ${focused.targetEntity} via ${activeChannel.label}:\n\n${body.take(260)}...",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            pendingExternalSend = null
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, subject)
                                                putExtra(Intent.EXTRA_TEXT, body)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(sendIntent, "Share Opportunity Outreach"))
                                                store.updateOpportunityStage(focused.id, OpportunityStage.OUTREACH_SENT)
                                            }.onFailure { err ->
                                                onShowMessage(err.localizedMessage ?: "No share app available.")
                                            }
                                        },
                                        modifier = Modifier.testTag("opp_confirm_outreach_send"),
                                    ) {
                                        Text("Approve & Send")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { pendingExternalSend = null }) { Text("Cancel") }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Ranked Pipeline Queue
        filtered.forEach { item ->
            val isCurrent = item.id == focused?.id
            Card(
                onClick = { selectedId = item.id },
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    .testTag("opp_row_${item.id}"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${item.stage.label} · ${item.targetEntity} · L${item.leverageScore} Ac${item.accessScore} Al${item.alignmentScore} Op${item.optionalityScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${item.compositeScore}/100",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(onClick = { store.deleteOpportunity(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete opportunity", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun AxisMeter(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Text("$score%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0.05f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small),
        )
    }
}

@Composable
private fun OpportunityRadarCanvas(
    leverage: Int,
    access: Int,
    alignment: Int,
    optionality: Int,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()

    Canvas(modifier = modifier.testTag("opp_radar_canvas")) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.34f

        // Concentric diamonds (50%, 100%)
        listOf(0.5f, 1f).forEach { ring ->
            val r = maxR * ring
            val p = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(p, color = gridColor, style = Stroke(width = 1.dp.toPx()))
        }
        drawLine(gridColor, Offset(cx, cy - maxR), Offset(cx, cy + maxR), strokeWidth = 1.dp.toPx())
        drawLine(gridColor, Offset(cx - maxR, cy), Offset(cx + maxR, cy), strokeWidth = 1.dp.toPx())

        // Value polygon: Top=Lev, Right=Acc, Bottom=Align, Left=Opt
        val lPt = Offset(cx, cy - maxR * (leverage / 100f))
        val acPt = Offset(cx + maxR * (access / 100f), cy)
        val alPt = Offset(cx, cy + maxR * (alignment / 100f))
        val opPt = Offset(cx - maxR * (optionality / 100f), cy)

        val poly = Path().apply {
            moveTo(lPt.x, lPt.y)
            lineTo(acPt.x, acPt.y)
            lineTo(alPt.x, alPt.y)
            lineTo(opPt.x, opPt.y)
            close()
        }
        drawPath(poly, color = primaryColor.copy(alpha = 0.25f))
        drawPath(poly, color = primaryColor, style = Stroke(width = 2.dp.toPx()))
        listOf(lPt, acPt, alPt, opPt).forEach { pt ->
            drawCircle(primaryColor, radius = 3.5.dp.toPx(), center = pt)
        }

        val lblStyle = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = labelColor)
        val levM = measurer.measure("LEV", lblStyle)
        val accM = measurer.measure("ACC", lblStyle)
        val alnM = measurer.measure("ALN", lblStyle)
        val optM = measurer.measure("OPT", lblStyle)
        drawText(levM, topLeft = Offset(cx - levM.size.width / 2f, (cy - maxR - levM.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
        drawText(accM, topLeft = Offset((cx + maxR + 3.dp.toPx()).coerceAtMost(size.width - accM.size.width), cy - accM.size.height / 2f))
        drawText(alnM, topLeft = Offset(cx - alnM.size.width / 2f, (cy + maxR + 2.dp.toPx()).coerceAtMost(size.height - alnM.size.height)))
        drawText(optM, topLeft = Offset((cx - maxR - optM.size.width - 3.dp.toPx()).coerceAtLeast(0f), cy - optM.size.height / 2f))
    }
}
