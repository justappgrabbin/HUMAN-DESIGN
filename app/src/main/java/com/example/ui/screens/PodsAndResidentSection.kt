package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.CalculatedChart
import com.example.engine.PodGroupAnalyzer
import com.example.engine.ZodiacFrame
import com.example.firebase.FirestoreSocialAndPodsRepository
import com.example.firebase.MediaEncodingHelper
import com.example.firebase.PodMemberRecord
import com.example.firebase.PodRecord
import com.example.firebase.PodResourceKind
import com.example.firebase.PodResourceRecord
import com.example.firebase.PodRole
import com.example.firebase.ProvenanceEvidenceState
import com.example.firebase.ResidentProfile
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.viewmodel.AtlasUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResidentIdentitySection(
    chart: CalculatedChart,
    state: AtlasUiState,
    onSaveIdentity: (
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
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val own = state.ownResidentProfile
    val beacon = state.selfResonanceBeacon

    var displayName by rememberSaveable(own?.displayName, beacon?.displayName) {
        mutableStateOf(own?.displayName?.ifBlank { null } ?: beacon?.displayName ?: chart.input.name)
    }
    var locationCity by rememberSaveable(own?.locationCity, beacon?.locationCity) {
        mutableStateOf(own?.locationCity ?: beacon?.locationCity ?: chart.input.placeLabel.orEmpty())
    }
    var interestsCsv by rememberSaveable(own?.interests) {
        mutableStateOf(own?.interests?.joinToString(", ").orEmpty().ifBlank { "Human Design, Self-Experimentation, Systems Thinking" })
    }
    var skillsCsv by rememberSaveable(own?.skills) {
        mutableStateOf(own?.skills?.joinToString(", ").orEmpty().ifBlank { "Research, Facilitation, Engineering" })
    }
    var goalsAndDreams by rememberSaveable(own?.goalsAndDreams, beacon?.goalsAndDreams) {
        mutableStateOf(own?.goalsAndDreams?.ifBlank { null } ?: beacon?.goalsAndDreams.orEmpty())
    }
    var offering by rememberSaveable(own?.energeticOffering, beacon?.energeticOffering) {
        mutableStateOf(own?.energeticOffering?.ifBlank { null } ?: beacon?.energeticOffering.orEmpty())
    }
    var seeking by rememberSaveable(own?.seekingSupport, beacon?.seekingSupport) {
        mutableStateOf(own?.seekingSupport?.ifBlank { null } ?: beacon?.seekingSupport.orEmpty())
    }
    var endeavors by rememberSaveable(own?.endeavors) {
        mutableStateOf(own?.endeavors.orEmpty())
    }
    var discoverable by rememberSaveable(own?.discoverable) { mutableStateOf(own?.discoverable ?: true) }
    var shareLocation by rememberSaveable(own?.shareLocation) { mutableStateOf(own?.shareLocation ?: true) }
    var openForExchange by rememberSaveable(own?.openForExchange, beacon?.openForExchange) {
        mutableStateOf(own?.openForExchange ?: beacon?.openForExchange ?: true)
    }
    var digitalTwinEnabled by rememberSaveable(own?.digitalTwinEnabled) {
        mutableStateOf(own?.digitalTwinEnabled ?: state.digitalTwinAgent.enabled)
    }
    var digitalTwinName by rememberSaveable(own?.digitalTwinName) {
        mutableStateOf(own?.digitalTwinName ?: state.digitalTwinAgent.name)
    }
    var avatarBase64 by rememberSaveable(own?.avatarBase64) { mutableStateOf(own?.avatarBase64) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    MediaEncodingHelper.encodeImageUriToBoundedBase64(context, uri, maxDimensionPx = 420, maxBase64Chars = 180_000)
                }
                if (encoded != null) avatarBase64 = encoded
            }
        }
    }

    val avatarBitmap = remember(avatarBase64) {
        MediaEncodingHelper.decodeBase64ToBitmap(avatarBase64)?.asImageBitmap()
    }

    val dracMeanSun = state.allFrameCharts[ZodiacFrame.DRACONIC_MEAN]?.personalityActivations?.firstOrNull()?.gateLine ?: "—"
    val dracTrueSun = state.allFrameCharts[ZodiacFrame.DRACONIC_TRUE]?.personalityActivations?.firstOrNull()?.gateLine ?: "—"
    val faganSun = state.allFrameCharts[ZodiacFrame.SIDEREAL_FAGAN]?.personalityActivations?.firstOrNull()?.gateLine ?: "—"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = "Resident profile avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Outlined.Person, contentDescription = "Resident icon", modifier = Modifier.size(30.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Unified Resident Identity", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${chart.type.name} · ${chart.authority.name} · Profile ${chart.profile.code}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Tropical Sun primary · Drac. Mean $dracMeanSun · Drac. True $dracTrueSun · Fagan $faganSun",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("resident_pick_avatar_btn"),
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (avatarBase64 == null) "Choose Profile Photo" else "Update Profile Photo")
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
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Capabilities, Interests & Endeavors", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Resident Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("resident_name_input"),
                )
                OutlinedTextField(
                    value = locationCity,
                    onValueChange = { locationCity = it },
                    label = { Text("City / Region (Shared Only With Consent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = interestsCsv,
                    onValueChange = { interestsCsv = it },
                    label = { Text("Interests (comma-separated)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = skillsCsv,
                    onValueChange = { skillsCsv = it },
                    label = { Text("Skills & Abilities (comma-separated)") },
                    modifier = Modifier.fillMaxWidth().testTag("resident_skills_input"),
                )
                OutlinedTextField(
                    value = goalsAndDreams,
                    onValueChange = { goalsAndDreams = it },
                    label = { Text("Goals & Aspirations") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = offering,
                    onValueChange = { offering = it },
                    label = { Text("Resources & Offerings") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = seeking,
                    onValueChange = { seeking = it },
                    label = { Text("Support Needs") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endeavors,
                    onValueChange = { endeavors = it },
                    label = { Text("Active Personal Endeavors & Experiments") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Consent, Discovery & Digital Twin", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                ConsentSwitchRow("Discoverable on Resonance Network", discoverable) { discoverable = it }
                ConsentSwitchRow("Include city/timezone in matching", shareLocation) { shareLocation = it }
                ConsentSwitchRow("Open for peer exchanges & Pod invites", openForExchange) { openForExchange = it }
                ConsentSwitchRow("Enable Mirror Digital Twin (non-chatbot contract)", digitalTwinEnabled) { digitalTwinEnabled = it }
                if (digitalTwinEnabled) {
                    OutlinedTextField(
                        value = digitalTwinName,
                        onValueChange = { digitalTwinName = it },
                        label = { Text("Digital Twin Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Button(
                    onClick = {
                        onSaveIdentity(
                            displayName,
                            locationCity,
                            interestsCsv,
                            skillsCsv,
                            goalsAndDreams,
                            offering,
                            seeking,
                            endeavors,
                            discoverable,
                            shareLocation,
                            openForExchange,
                            avatarBase64,
                            digitalTwinEnabled,
                            digitalTwinName,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("resident_save_button"),
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.cloudSyncActive) "Save & Sync Resident Identity" else "Save Local Resident Identity")
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}

@Composable
private fun ConsentSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PodsCollaborationSection(
    chart: CalculatedChart,
    state: AtlasUiState,
    socialRepo: FirestoreSocialAndPodsRepository?,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val allPods = remember(state.myPods, state.publicPods) {
        (state.myPods + state.publicPods).distinctBy { it.id }
    }
    var selectedPodId by rememberSaveable { mutableStateOf<String?>(null) }
    val activePod = remember(allPods, selectedPodId) {
        allPods.firstOrNull { it.id == selectedPodId } ?: allPods.firstOrNull()
    }

    var showCreatePodDialog by rememberSaveable { mutableStateOf(false) }
    var podSubTab by rememberSaveable { mutableStateOf(0) } // 0=Overview/Analysis, 1=Group Chat, 2=Shared Artifacts, 3=Members/Invites

    val members by if (socialRepo != null && activePod != null) {
        socialRepo.observePodMembers(activePod.id).collectAsStateWithLifecycle(initialValue = emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }
    val podMessages by if (socialRepo != null && activePod != null) {
        socialRepo.observePodMessages(activePod.id).collectAsStateWithLifecycle(initialValue = emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }
    val podResources by if (socialRepo != null && activePod != null) {
        socialRepo.observePodResources(activePod.id).collectAsStateWithLifecycle(initialValue = emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }

    val ownerProfile = state.ownResidentProfile ?: ResidentProfile(
        userId = state.currentUserId,
        displayName = state.selfResonanceBeacon?.displayName ?: chart.input.name,
        hdType = chart.type.name,
        authority = chart.authority.name,
        profileCode = chart.profile.code,
        activatedGates = chart.allActivatedGateNumbers.toList(),
        skills = state.ownResidentProfile?.skills.orEmpty(),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Collaborative Pods", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Co-creation rooms uniting shared endeavors, experiments, open positions, practical skill complementarity, and trans-auric Penta/Wa geometry.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = { showCreatePodDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("create_pod_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Collaborative Pod")
                }
            }
        }

        if (allPods.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Text(
                    text = if (state.cloudSyncActive) {
                        "No collaborative Pods exist yet. Create the first Pod to organize experiments, skills, and group Penta analysis."
                    } else {
                        "Sign in with Google to create, discover, and collaborate inside live cloud Pods."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            GroupedDropdownSelector(
                categoryLabel = "Active Pod Workspace (${allPods.size})",
                selectedValue = activePod?.id.orEmpty(),
                options = remember(allPods) {
                    allPods.map { p ->
                        DropdownOption(
                            value = p.id,
                            label = p.name,
                            subtitle = "${p.focusDomain} · ${p.memberUids.size} member(s) · ${if (p.visibility == "invite_only") "Invite-Only" else "Public"}",
                        )
                    }
                },
                onSelect = { selectedPodId = it },
                anchorTestTag = "pod_selector_dropdown",
                leadingIcon = Icons.Outlined.Groups,
                compact = true,
            )

            activePod?.let { pod ->
                val isMember = state.currentUserId in pod.memberUids
                val isOwnerOrAdmin = pod.ownerUid == state.currentUserId ||
                    members.firstOrNull { it.uid == state.currentUserId }?.roleEnum in setOf(PodRole.OWNER, PodRole.ADMIN)

                val analysis = remember(pod, members, chart) {
                    PodGroupAnalyzer.analyzePodGroup(pod, members, listOf(chart))
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${pod.focusDomain} · ${if (pod.visibility == "invite_only") "Invite-Only" else "Public Pod"} · Skills ${analysis.skillCoveragePercent}% covered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (!isMember && pod.visibility == "public" && socialRepo != null) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            socialRepo.joinPublicPod(pod, ownerProfile)
                                                .onSuccess { onShowMessage("Joined ${pod.name}") }
                                                .onFailure { onShowMessage(it.message ?: "Unable to join Pod") }
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("join_pod_button"),
                                ) {
                                    Text("Join Pod")
                                }
                            }
                        }
                        Text(pod.purpose, style = MaterialTheme.typography.bodyMedium)

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Analysis", "Group Chat (${podMessages.size})", "Artifacts (${podResources.size})", "Members (${members.size})").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = podSubTab == idx,
                                    onClick = { podSubTab = idx },
                                    label = { Text(label) },
                                )
                            }
                        }

                        when (podSubTab) {
                            0 -> {
                                PodDetailCallout("Pod Resonance & Practical Fit", analysis.epistemicSummary)
                                if (pod.neededSkills.isNotEmpty()) {
                                    PodDetailCallout(
                                        "Skill Complementarity (${analysis.coveredSkills.size}/${pod.neededSkills.size})",
                                        "Covered: ${analysis.coveredSkills.joinToString().ifBlank { "None yet" }}\nNeeded: ${analysis.missingSkills.joinToString().ifBlank { "All filled!" }}",
                                    )
                                }
                                if (pod.openPositions.isNotEmpty()) {
                                    PodDetailCallout("Open Positions", pod.openPositions.joinToString("\n• ", prefix = "• "))
                                }
                            }

                            1 -> {
                                if (!isMember) {
                                    Text("Join this Pod to participate in real-time group messaging.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    var chatDraft by rememberSaveable(pod.id) { mutableStateOf("") }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (podMessages.isEmpty()) {
                                            Text("No Pod messages yet—start coordinating!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            podMessages.forEach { msg ->
                                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                        Text(msg.text, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(
                                                value = chatDraft,
                                                onValueChange = { chatDraft = it },
                                                label = { Text("Pod message") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Button(
                                                onClick = {
                                                    if (chatDraft.isNotBlank() && socialRepo != null) {
                                                        val text = chatDraft
                                                        chatDraft = ""
                                                        scope.launch {
                                                            socialRepo.sendPodMessage(pod.id, state.currentUserId, ownerProfile.displayName, text)
                                                                .onFailure { onShowMessage(it.message ?: "Send failed") }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send Pod message")
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                var artifactTitle by rememberSaveable(pod.id) { mutableStateOf("") }
                                var artifactSummary by rememberSaveable(pod.id) { mutableStateOf("") }
                                var artifactKind by rememberSaveable(pod.id) { mutableStateOf(PodResourceKind.EXPERIMENT.name) }
                                var provenance by rememberSaveable(pod.id) { mutableStateOf(ProvenanceEvidenceState.HYPOTHESIS.name) }

                                if (isMember && socialRepo != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text("Contribute Experiment, Finding or Open Position", style = MaterialTheme.typography.labelLarge)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PodResourceKind.entries.forEach { k ->
                                                FilterChip(
                                                    selected = artifactKind == k.name,
                                                    onClick = { artifactKind = k.name },
                                                    label = { Text(k.displayLabel) },
                                                )
                                            }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ProvenanceEvidenceState.entries.forEach { p ->
                                                FilterChip(
                                                    selected = provenance == p.name,
                                                    onClick = { provenance = p.name },
                                                    label = { Text(p.displayLabel) },
                                                )
                                            }
                                        }
                                        OutlinedTextField(value = artifactTitle, onValueChange = { artifactTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = artifactSummary, onValueChange = { artifactSummary = it }, label = { Text("Evidence / Protocol Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                        Button(
                                            onClick = {
                                                if (artifactTitle.isNotBlank() && artifactSummary.isNotBlank()) {
                                                    val k = PodResourceKind.valueOf(artifactKind)
                                                    val p = ProvenanceEvidenceState.valueOf(provenance)
                                                    val t = artifactTitle
                                                    val s = artifactSummary
                                                    artifactTitle = ""
                                                    artifactSummary = ""
                                                    scope.launch {
                                                        socialRepo.addPodResource(pod.id, state.currentUserId, ownerProfile.displayName, k, t, s, p)
                                                            .onSuccess { onShowMessage("Shared artifact with ${p.displayLabel} provenance.") }
                                                            .onFailure { onShowMessage(it.message ?: "Failed to add artifact") }
                                                    }
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text("Publish to Pod")
                                        }
                                    }
                                }
                                podResources.forEach { res: PodResourceRecord ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${res.kindEnum.displayLabel} · ${res.provenanceEnum.displayLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                Text(res.authorName, style = MaterialTheme.typography.labelSmall)
                                            }
                                            Text(res.title, style = MaterialTheme.typography.titleSmall)
                                            Text(res.summary, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            3 -> {
                                members.forEach { m: PodMemberRecord ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${m.displayName} (${m.roleEnum.displayLabel})", style = MaterialTheme.typography.titleSmall)
                                                Text("${m.hdType} · ${m.skills.joinToString().ifBlank { "General contributor" }}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (isOwnerOrAdmin && m.roleEnum != PodRole.OWNER && socialRepo != null) {
                                                val nextRole = if (m.roleEnum == PodRole.MEMBER) PodRole.ADMIN else PodRole.MEMBER
                                                TextButton(
                                                    onClick = {
                                                        scope.launch {
                                                            socialRepo.updatePodMemberRole(pod.id, m, nextRole)
                                                                .onSuccess { onShowMessage("Updated ${m.displayName} -> ${nextRole.displayLabel}") }
                                                        }
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                ) {
                                                    Text(if (nextRole == PodRole.ADMIN) "Promote" else "Demote")
                                                }
                                            }
                                        }
                                    }
                                }
                                if (isOwnerOrAdmin && state.discoverableResidents.isNotEmpty() && socialRepo != null) {
                                    Text("Invite Discoverable Residents", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    val candidates = state.discoverableResidents.filter { it.userId !in pod.memberUids }
                                    candidates.take(5).forEach { cand ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(cand.displayName, style = MaterialTheme.typography.bodyMedium)
                                                Text("${cand.hdType} · ${cand.skills.take(3).joinToString()}", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        socialRepo.inviteMemberToPod(pod, state.currentUserId, ownerProfile.displayName, cand)
                                                            .onSuccess { onShowMessage("Invited ${cand.displayName} to ${pod.name}") }
                                                            .onFailure { onShowMessage(it.message ?: "Invite failed") }
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Text("Invite")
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
        Spacer(Modifier.height(72.dp))
    }

    if (showCreatePodDialog) {
        var name by remember { mutableStateOf("") }
        var purpose by remember { mutableStateOf("") }
        var domain by remember { mutableStateOf("Science Lab") }
        var inviteOnly by remember { mutableStateOf(false) }
        var skillsCsv by remember { mutableStateOf("Field Observation, Data Synthesis") }
        var positionsCsv by remember { mutableStateOf("Experiment Coordinator") }

        AlertDialog(
            onDismissRequest = { showCreatePodDialog = false },
            title = { Text("Create Collaborative Pod") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pod Name") }, modifier = Modifier.fillMaxWidth().testTag("pod_name_input"))
                    OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Focus Domain") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Shared Endeavor / Purpose") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = skillsCsv, onValueChange = { skillsCsv = it }, label = { Text("Needed Skills (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = positionsCsv, onValueChange = { positionsCsv = it }, label = { Text("Open Positions (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Invite-Only Visibility", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = inviteOnly, onCheckedChange = { inviteOnly = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && purpose.isNotBlank() && socialRepo != null) {
                            scope.launch {
                                socialRepo.createPod(
                                    ownerProfile = ownerProfile,
                                    name = name,
                                    purpose = purpose,
                                    focusDomain = domain,
                                    visibility = if (inviteOnly) "invite_only" else "public",
                                    neededSkills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                    openPositions = positionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                ).onSuccess { newId ->
                                    selectedPodId = newId
                                    showCreatePodDialog = false
                                    onShowMessage("Created collaborative Pod: $name")
                                }.onFailure { err ->
                                    onShowMessage(err.message ?: "Unable to create Pod")
                                }
                            }
                        } else if (socialRepo == null) {
                            onShowMessage("Google Sign-In required for live cloud Pods.")
                            showCreatePodDialog = false
                        }
                    },
                    modifier = Modifier.testTag("pod_create_confirm"),
                ) {
                    Text("Create Pod")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePodDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PodDetailCallout(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(body, style = MaterialTheme.typography.bodySmall)
    }
}
