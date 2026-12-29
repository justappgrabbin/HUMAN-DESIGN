package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ZodiacFrame
import com.example.firebase.MyLifeVaultEntry
import com.example.ui.components.IndiversePanel
import com.example.ui.components.TwinAgentCard
import com.example.ui.components.TwinCharacterCard
import com.example.engine.SwarmView
import com.example.ui.components.NoSwarm
import com.example.ui.components.TwinSwarmPanel
import com.example.ui.components.TwinTraitsPanel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.example.ui.components.TwinTriggersPanel
import com.example.firebase.UiState
import com.example.ui.viewmodel.AtlasUiState
import com.example.ui.viewmodel.MainViewModel

private val VAULT_LAYERS = listOf(
    "philosophy" to "Personal Philosophy",
    "aspirations" to "Aspirations & Direction",
    "career_wealth" to "Career & Financial Goals",
    "relationships" to "Relationships & Boundaries",
    "conditioning" to "Conditioning & PHS Audit",
    "journal" to "Daily Check-In & Endeavors",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyLifeVaultSection(
    state: AtlasUiState,
    onSaveVaultEntry: (id: String?, layerKey: String, title: String, content: String, moodOrEnergy: String, tagsCsv: String) -> Unit,
    onDeleteVaultEntry: (entryId: String) -> Unit,
    onShareToCircle: (MyLifeVaultEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedLayer by rememberSaveable { mutableStateOf("philosophy") }
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf("Grounded · Sacral Yes") }
    var tagsCsv by rememberSaveable { mutableStateOf("experiment, milestone") }

    val filteredEntries = state.myLifeVaultEntries.filter {
        selectedLayer == "ALL" || it.layerKey == selectedLayer
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("My Life Private Personal Vault", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Strictly owner-only (/users/${state.currentUserId}/my_life). Entries never become public automatically—only deliberate opt-in items share to Circle Social.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Capture Personal Cultivation Entry", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VAULT_LAYERS.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedLayer == key,
                            onClick = { selectedLayer = key },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title / Milestone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vault_title_input"),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Reflections, Philosophy, PHS or Decision Audit Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("vault_content_input"),
                )
                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    label = { Text("Emotional Wave / Energy State") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tagsCsv,
                    onValueChange = { tagsCsv = it },
                    label = { Text("Tags (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            onSaveVaultEntry(null, selectedLayer.takeIf { it != "ALL" } ?: "journal", title, content, mood, tagsCsv)
                            title = ""
                            content = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("vault_save_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save to Private Vault")
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Text(
                    text = if (state.cloudSyncActive) {
                        "No private vault entries in this layer yet."
                    } else {
                        "Sign in with Google to persist your private encrypted personal vault across devices."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            filteredEntries.forEach { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${VAULT_LAYERS.firstOrNull { it.first == entry.layerKey }?.second ?: entry.layerKey} · ${entry.moodOrEnergy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = { onDeleteVaultEntry(entry.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete vault entry")
                            }
                        }
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(
                            onClick = { onShareToCircle(entry) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("vault_share_${entry.id}"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (entry.sharedToCircle) "Shared to Circle (Share Again)" else "Deliberately Share to Circle")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitalTwinArchitectureSection(
    state: AtlasUiState,
    onToggleTwin: (enabled: Boolean, name: String, frameFocus: ZodiacFrame) -> Unit,
    onDispatchSwarmProposal: (targetAddressUri: String, intent: String, requiresHumanApproval: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onTwinHears: (String) -> Unit = {},
    onTwinMeets: (String?) -> Unit = {},
    onTwinBack: () -> Unit = {},
    onTwinWear: (lookJson: String, pictureBase64: String) -> Unit = { _, _ -> },
    onTwinLookBack: () -> Unit = {},
    swarmView: StateFlow<SwarmView?> = NoSwarm,
) {
    val twin = state.digitalTwinAgent
    var twinName by rememberSaveable(twin.name) { mutableStateOf(twin.name) }
    var targetUri by rememberSaveable { mutableStateOf("onto://pod/co-research/swarm") }
    var intent by rememberSaveable { mutableStateOf("Seek complementary Gate 14 & DSP skills for Science Lab validation") }
    var requireApproval by rememberSaveable { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("digital_twin_section"),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Agentic Reality & Digital Twin Mirror", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Address: ${twin.address.uri}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Switch(
                    checked = twin.enabled,
                    onCheckedChange = { onToggleTwin(it, twinName, twin.activeFrameFocus) },
                    modifier = Modifier.testTag("toggle_digital_twin_chip"),
                )
            }

            Text(
                text = "Extensible Synthia Computer & morphing swarm interface (${if (twin.enabled) "Active" else "Paused"}). Strictly preserves private vault isolation and human approval boundaries rather than replacing reflection with a generic chatbot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TwinCharacterCard(
                character = twin.character,
                canGoBack = state.twinLookCanGoBack,
                onWear = onTwinWear,
                onBack = onTwinLookBack,
            )

            TwinAgentCard()

            twin.traits?.let {
                val charts = (state.chartsState as? UiState.Success)?.data.orEmpty()
                val ownId = MainViewModel.twinSourceChart(charts)?.id
                TwinTraitsPanel(
                    traits = it,
                    initialFrame = twin.activeFrameFocus,
                    triggers = twin.triggers,
                    others = charts.filter { c -> c.id != ownId }.map { c -> c.id to c.name },
                    withId = state.twinWithChartId,
                    onMeet = onTwinMeets,
                )
                val swarm by swarmView.collectAsStateWithLifecycle()
                TwinSwarmPanel(swarm)
                IndiversePanel(host = it, charts = charts)
                TwinTriggersPanel(
                    traits = it,
                    triggers = twin.triggers,
                    frame = twin.activeFrameFocus,
                    canGoBack = state.twinCanGoBack,
                    onSay = onTwinHears,
                    onBack = onTwinBack,
                )
            }

            OutlinedTextField(
                value = twinName,
                onValueChange = { twinName = it },
                label = { Text("Mirror Companion Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = targetUri,
                onValueChange = { targetUri = it },
                label = { Text("Target Ontological Address (onto://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = intent,
                onValueChange = { intent = it },
                label = { Text("Swarm Coordination Intent") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Require human confirmation before external dispatch", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(checked = requireApproval, onCheckedChange = { requireApproval = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onToggleTwin(twin.enabled, twinName, twin.activeFrameFocus) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Save Twin Config")
                }
                Button(
                    onClick = { onDispatchSwarmProposal(targetUri, intent, requireApproval) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dispatch_swarm_proposal_btn"),
                ) {
                    Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Queue Synthia Proposal")
                }
            }

            if (state.swarmProposalHistory.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Recent Swarm Handoffs", style = MaterialTheme.typography.labelLarge)
                    state.swarmProposalHistory.take(3).forEach { prop ->
                        Text(
                            text = "${prop.targetAddress.uri}: ${prop.protocolNote}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
