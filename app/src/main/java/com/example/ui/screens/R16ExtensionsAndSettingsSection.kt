package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.engine.DueAssessmentStatus
import com.example.engine.R16WorkflowsEngine
import com.example.firebase.Resonance16Snapshot
import com.example.firebase.Resonance16Store
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun ResidentExtensionsSection(
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onOpenBuiltInStellarLab: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var extName by remember { mutableStateOf("") }
    var extKind by rememberSaveable { mutableStateOf("app") }
    var extUrl by remember { mutableStateOf("") }
    var extDesc by remember { mutableStateOf("") }
    var extPrompt by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Apps, Games & Native Activities", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Register a working web app or game by https:// URL, or add a native assessed activity. Every extension can be toggled off and scheduled for a daily timed reflection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = extName,
                    onValueChange = { extName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ext_name_input"),
                )
                GroupedDropdownSelector(
                    categoryLabel = "Extension Kind",
                    selectedValue = extKind,
                    options = remember {
                        listOf(
                            DropdownOption("app", "App", "External web application launcher", testTag = "ext_kind_app"),
                            DropdownOption("game", "Game", "External interactive game launcher", testTag = "ext_kind_game"),
                            DropdownOption("functionality", "Functionality", "Utility or workflow tool"),
                            DropdownOption("activity", "Native Assessed Activity", "Local tracked habit or reflection", testTag = "ext_kind_activity"),
                        )
                    },
                    onSelect = { extKind = it },
                    anchorTestTag = "ext_kind_dropdown",
                    leadingIcon = Icons.Outlined.Apps,
                    compact = true,
                )
                OutlinedTextField(
                    value = extUrl,
                    onValueChange = { extUrl = it; urlError = null },
                    label = { Text("Working Web URL (optional for native activity)") },
                    placeholder = { Text("https://example.org") },
                    singleLine = true,
                    isError = urlError != null,
                    modifier = Modifier.fillMaxWidth().testTag("ext_url_input"),
                )
                urlError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = extDesc,
                    onValueChange = { extDesc = it },
                    label = { Text("What is it for?") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = extPrompt,
                    onValueChange = { extPrompt = it },
                    label = { Text("Daily Assessment Prompt") },
                    placeholder = { Text("What did you notice, build, or practice?") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        r16Store.addResidentExtension(extName, extKind, extDesc, extUrl, extPrompt)
                            .onSuccess { added ->
                                extName = ""; extUrl = ""; extDesc = ""; extPrompt = ""; urlError = null
                                onShowMessage("Added '${added.name}' to your Apps library.")
                            }
                            .onFailure { err ->
                                urlError = err.localizedMessage
                                onShowMessage(err.localizedMessage ?: "Invalid extension input.")
                            }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_extension_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add to My Apps & Activities")
                }
            }
        }

        r16State.extensions.forEach { ext ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${ext.name} [${ext.kind.uppercase()}]",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(ext.description.ifBlank { ext.assessmentPrompt }, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!ext.builtin) {
                            Switch(
                                checked = ext.enabled,
                                onCheckedChange = { r16Store.setExtensionEnabled(ext.id, it) },
                                modifier = Modifier.testTag("ext_toggle_${ext.id}"),
                            )
                        }
                    }
                    if (ext.builtin) {
                        OutlinedButton(
                            onClick = onOpenBuiltInStellarLab,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_builtin_stellar_btn"),
                        ) {
                            Text("Open Built-In Stellar Lab")
                        }
                    } else if (ext.launchUrl.isNotBlank() && ext.enabled) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, ext.launchUrl.toUri()))
                                }.onFailure {
                                    onShowMessage("No external browser available to open ${ext.launchUrl}")
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open URL")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimedAssessmentSettingsSection(
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onShowMessage: (String) -> Unit,
) {
    val settings = r16State.assessmentSettings
    val enabledExtensions = remember(r16State.extensions) { r16State.extensions.filter { it.enabled } }

    var assessmentEnabled by remember(settings.enabled) { mutableStateOf(settings.enabled) }
    var selectedExtId by remember(settings.extensionId, enabledExtensions) {
        mutableStateOf(
            if (enabledExtensions.any { it.id == settings.extensionId }) settings.extensionId
            else enabledExtensions.firstOrNull()?.id ?: "stellar-lab"
        )
    }
    var localTimeInput by remember(settings.assessmentTimeHhMm) { mutableStateOf(settings.assessmentTimeHhMm) }
    var dueStatus by remember { mutableStateOf<DueAssessmentStatus?>(null) }
    var assessmentResponse by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Daily Local-Time Timed Assessment", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Choose any enabled app, game, lab, or activity and a 24-hour local check-in time. Checked against your device clock while the app is open; stored records remain intact when switched off.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Assessment reminders on", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = assessmentEnabled,
                        onCheckedChange = { assessmentEnabled = it },
                        modifier = Modifier.testTag("assessment_enabled_switch"),
                    )
                }

                if (enabledExtensions.isNotEmpty()) {
                    GroupedDropdownSelector(
                        categoryLabel = "Selected App, Game, Lab or Activity",
                        selectedValue = selectedExtId,
                        options = remember(enabledExtensions) {
                            enabledExtensions.map { ext ->
                                DropdownOption(
                                    value = ext.id,
                                    label = ext.name,
                                    subtitle = ext.assessmentPrompt,
                                )
                            }
                        },
                        onSelect = { selectedExtId = it },
                        anchorTestTag = "assessment_app_dropdown",
                        leadingIcon = Icons.Outlined.Alarm,
                        compact = true,
                    )
                }

                OutlinedTextField(
                    value = localTimeInput,
                    onValueChange = { localTimeInput = it },
                    label = { Text("Local Check Time (24h HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("assessment_time_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            r16Store.saveAssessmentSettings(assessmentEnabled, localTimeInput, selectedExtId)
                                .onSuccess { saved ->
                                    val today = LocalDate.now().toString()
                                    val nowHm = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                                    val ext = r16State.extensions.firstOrNull { it.id == saved.extensionId }
                                    dueStatus = R16WorkflowsEngine.checkAssessmentDue(saved, ext, r16State.assessmentRecords, today, nowHm)
                                    onShowMessage("Timed assessment settings saved.")
                                }
                                .onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "Invalid assessment settings.")
                                }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("save_assessment_settings_btn"),
                    ) { Text("Save Settings") }

                    OutlinedButton(
                        onClick = {
                            val today = LocalDate.now().toString()
                            val nowHm = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                            val ext = r16State.extensions.firstOrNull { it.id == r16State.assessmentSettings.extensionId }
                            dueStatus = R16WorkflowsEngine.checkAssessmentDue(
                                r16State.assessmentSettings,
                                ext,
                                r16State.assessmentRecords,
                                today,
                                nowHm,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("check_assessment_due_btn"),
                    ) { Text("Check Due Now") }
                }

                dueStatus?.let { status ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            if (status.due) "Assessment Due Now (${status.scheduledDate})" else "Assessment Status",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(status.reason, style = MaterialTheme.typography.bodySmall)
                        if (status.due && status.extension != null) {
                            Text(status.prompt, style = MaterialTheme.typography.labelLarge)
                            OutlinedTextField(
                                value = assessmentResponse,
                                onValueChange = { assessmentResponse = it },
                                label = { Text("Your independent observation") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("assessment_response_input"),
                            )
                            Button(
                                onClick = {
                                    r16Store.recordAssessmentResponse(
                                        extensionId = status.extension.id,
                                        scheduledDate = status.scheduledDate,
                                        responseText = assessmentResponse,
                                    ).onSuccess {
                                        assessmentResponse = ""
                                        dueStatus = status.copy(due = false, reason = "Recorded for ${status.scheduledDate}.")
                                        onShowMessage("Assessment response stored.")
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Failed to record.")
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("store_assessment_btn"),
                            ) { Text("Store Assessment") }
                        }
                    }
                }

                if (r16State.assessmentRecords.isNotEmpty()) {
                    Text("Assessment History (${r16State.assessmentRecords.size}):", style = MaterialTheme.typography.titleSmall)
                    r16State.assessmentRecords.take(6).forEach { rec ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                .padding(10.dp),
                        ) {
                            Text(
                                "${rec.scheduledDate} · ${rec.extensionName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(rec.response, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 7 Inspected Development Resources Read-Only Inventory
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Development Resources Inventory (r1.6)", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Read-only provenance inventory of inspected ecosystem references; presence here does not claim runtime integration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                R16WorkflowsEngine.DEVELOPMENT_RESOURCES.forEach { res ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text("${res.name} [${res.status}]", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("README SHA ${res.readmeSha.take(12)} · ${res.nativeRole}", style = MaterialTheme.typography.bodySmall)
                        Text("Boundary: ${res.resonanceBoundary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}
