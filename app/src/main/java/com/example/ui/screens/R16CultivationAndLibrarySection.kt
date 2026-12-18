package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CalculatedChart
import com.example.engine.KnowledgeQuoteResult
import com.example.engine.R16WorkflowsEngine
import com.example.firebase.PlayableExperimentEntry
import com.example.firebase.Resonance16Snapshot
import com.example.firebase.Resonance16Store
import com.example.firebase.StudyReferenceDoc
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInAndAssistanceSection(
    chart: CalculatedChart,
    chartId: String,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    studyDocs: List<StudyReferenceDoc>,
    onShowMessage: (String) -> Unit,
) {
    val today = remember { LocalDate.now().toString() }
    var logDate by rememberSaveable { mutableStateOf(today) }
    var resonanceScore by remember { mutableIntStateOf(2) }
    var moodScore by remember { mutableIntStateOf(2) }
    var noteText by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(setOf("Authority Wait")) }

    var endTitle by remember { mutableStateOf("") }
    var endDomain by remember { mutableStateOf("project") }
    var endPurpose by remember { mutableStateOf("") }
    var endNextAction by remember { mutableStateOf("") }
    var endMilestone by remember { mutableStateOf("") }
    var assistanceBrief by remember { mutableStateOf("") }

    val availableTags = remember {
        listOf("Authority Wait", "Sacral Response", "Emotional Wave", "Clear Focus", "Open-Center Pressure", "Physical Rest")
    }
    val chartLogs = remember(r16State.dailyCheckIns, chartId) {
        r16State.dailyCheckIns.filter { it.chartId == chartId }
    }
    val chartEndeavors = remember(r16State.endeavors, chartId) {
        r16State.endeavors.filter { it.chartId == chartId }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1) Daily Check-In Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Daily Record & Evidence Check-In", style = MaterialTheme.typography.titleLarge)
                Text(
                    "One resident observation per date feeds directly into Evidence Memory without inflating scores as scientific proof.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = logDate,
                    onValueChange = { logDate = it },
                    label = { Text("Check-In Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("daily_date_input"),
                )
                Text("Resonance Clarity (0–4): $resonanceScore · Mood Balance (0–4): $moodScore", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..4).forEach { s ->
                        FilterChip(
                            selected = resonanceScore == s,
                            onClick = { resonanceScore = s },
                            label = { Text("Res $s") },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..4).forEach { m ->
                        FilterChip(
                            selected = moodScore == m,
                            onClick = { moodScore = m },
                            label = { Text("Mood $m") },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableTags.forEach { tag ->
                        FilterChip(
                            selected = tag in selectedTags,
                            onClick = {
                                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag) },
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("What actually happened today?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("daily_note_input"),
                )
                Button(
                    onClick = {
                        if (noteText.isBlank()) {
                            onShowMessage("Write a short observation note first.")
                        } else {
                            r16Store.saveDailyCheckIn(
                                chartId = chartId,
                                logDate = logDate,
                                resonanceScore = resonanceScore,
                                moodScore = moodScore,
                                note = noteText,
                                tags = selectedTags.toList(),
                            )
                            noteText = ""
                            onShowMessage("Daily check-in stored for $logDate.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_daily_checkin_button"),
                ) {
                    Text("Save Daily Record")
                }

                if (chartLogs.isNotEmpty()) {
                    Text("Stored Daily Records (${chartLogs.size}):", style = MaterialTheme.typography.titleSmall)
                    chartLogs.take(5).forEach { d ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                .padding(10.dp),
                        ) {
                            Text(
                                "${d.logDate} · Resonance ${d.resonanceScore}/4 · Mood ${d.moodScore}/4",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (d.selectedTags.isNotEmpty()) {
                                Text(d.selectedTags.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text(d.note, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 2) Endeavors & Practical Assistance Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Endeavors & Practical Assistance", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Connect concrete real-world endeavors with your daily records, MyLife profile, and quoted Knowledge Library passages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = endTitle,
                    onValueChange = { endTitle = it },
                    label = { Text("Endeavor Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("endeavor_title_input"),
                )
                GroupedDropdownSelector(
                    categoryLabel = "Endeavor Domain",
                    selectedValue = endDomain,
                    options = remember {
                        listOf("project", "career", "relationship", "learning", "contribution", "health practice").map {
                            DropdownOption(value = it, label = it.replaceFirstChar(Char::uppercase))
                        }
                    },
                    onSelect = { endDomain = it },
                    anchorTestTag = "endeavor_domain_dropdown",
                    compact = true,
                )
                OutlinedTextField(value = endPurpose, onValueChange = { endPurpose = it }, label = { Text("Purpose") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = endNextAction, onValueChange = { endNextAction = it }, label = { Text("Next Concrete Step") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = endMilestone, onValueChange = { endMilestone = it }, label = { Text("Milestone") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (endTitle.isNotBlank()) {
                                r16Store.addEndeavor(chartId, endTitle, endDomain, endPurpose, endNextAction, endMilestone, today)
                                endTitle = ""; endPurpose = ""; endNextAction = ""; endMilestone = ""
                                onShowMessage("Endeavor recorded.")
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("create_endeavor_button"),
                    ) { Text("Create Endeavor") }
                    OutlinedButton(
                        onClick = {
                            assistanceBrief = R16WorkflowsEngine.buildPracticalAssistanceBrief(
                                residentName = chart.input.name,
                                chart = chart,
                                profile = r16State.cultivationProfile,
                                endeavors = chartEndeavors,
                                dailyLogs = chartLogs,
                                studyDocs = studyDocs,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("assemble_assistance_button"),
                    ) { Text("Assemble Context") }
                }

                chartEndeavors.take(5).forEach { e ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = e.completed,
                            onCheckedChange = { r16Store.toggleEndeavorCompleted(e.id) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${e.title} [${e.domain}]", style = MaterialTheme.typography.titleSmall)
                            if (e.nextAction.isNotBlank()) {
                                Text("Next: ${e.nextAction}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (assistanceBrief.isNotBlank()) {
                    Text(
                        text = assistanceBrief,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(12.dp)
                            .testTag("assistance_brief_output"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KnowledgeLibrarySection(
    studyDocs: List<StudyReferenceDoc>,
    onImportStudyUri: (Uri) -> Unit,
    onAddStudyNote: (String, String) -> Unit,
    onToggleStudyDoc: (String, Boolean) -> Unit,
    onDeleteStudyDoc: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var quoteResults by remember { mutableStateOf<List<KnowledgeQuoteResult>>(emptyList()) }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        uris.forEach(onImportStudyUri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Knowledge Library (Ingest + Extract + Quote)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Bring text, Markdown, CSV, JSON, HTML, or PDF sources into persistent local records. Extraction is deterministic and retrieval returns exact quoted passages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = {
                        runCatching {
                            fileLauncher.launch(arrayOf("text/*", "application/pdf", "application/json", "text/csv"))
                        }.onFailure {
                            onShowMessage("No document picker available on this device.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("library_upload_file_button"),
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Upload File (TXT / MD / CSV / JSON / HTML / PDF)")
                }

                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Source Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("library_note_title_input"),
                )
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("Paste material to extract & index") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("library_note_body_input"),
                )
                Button(
                    onClick = {
                        if (noteBody.isBlank()) {
                            onShowMessage("Paste some source text first.")
                        } else {
                            onAddStudyNote(noteTitle.ifBlank { "Knowledge Excerpt" }, noteBody)
                            noteTitle = ""; noteBody = ""
                            onShowMessage("Knowledge document ingested & summarized.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("library_ingest_text_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ingest Text & Extract Summary")
                }
            }
        }

        // Quote Search Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Search Exact Verbatim Quotes", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search keywords or exact phrase") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("library_search_input"),
                    )
                    Button(
                        onClick = {
                            quoteResults = R16WorkflowsEngine.searchKnowledgeExactQuotes(studyDocs, searchQuery)
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("library_search_button"),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search knowledge quotes")
                    }
                }
                if (quoteResults.isNotEmpty()) {
                    quoteResults.forEach { q ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                .padding(10.dp),
                        ) {
                            Text(
                                "${q.docTitle} · Chunk ${q.chunkSequence} (Score ${"%.2f".format(q.score)}${if (q.exactPhraseMatch) " · EXACT" else ""})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text("\"${q.quote}\"", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Document List + Extractive Summaries
        studyDocs.forEach { doc ->
            val report = remember(doc.id, doc.textContent) {
                if (doc.textContent.isNotBlank()) R16WorkflowsEngine.extractSummaryAndKeywords(doc.textContent) else null
            }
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
                        FilterChip(
                            selected = doc.enabled,
                            onClick = { onToggleStudyDoc(doc.id, !doc.enabled) },
                            label = { Text(doc.title.take(28)) },
                        )
                        IconButton(onClick = { onDeleteStudyDoc(doc.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete document")
                        }
                    }
                    if (report != null) {
                        Text(
                            "SHA-256 ${report.sha256.take(12)} · ${report.chunkCount} chunk(s) · ${report.sentenceCount} sentences",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(report.extractiveSummary, style = MaterialTheme.typography.bodySmall)
                        if (report.topKeywords.isNotEmpty()) {
                            Text(
                                "Keywords: ${report.topKeywords.take(8).joinToString { "${it.first}(${it.second})" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        Text("Binary PDF attached (${doc.byteSize} bytes). Used for study grounding.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun PlayableExperiencesSection(
    chartId: String,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onShowMessage: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var rounds by remember { mutableIntStateOf(3) }
    var activePlaySession by remember { mutableStateOf<PlayableExperimentEntry?>(null) }

    val experiments = remember(r16State.playableExperiments, chartId) {
        r16State.playableExperiments.filter { it.chartId == chartId || it.chartId == "default" }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Play / Observe / Compare (Sealed Predictions)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Record multi-round choices against an immutable pre-registered prediction. Completion calculates Supported, Contradicted, or Inconclusive without hindsight editing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Experiment / Hypothesis Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("play_new_title_input"),
                )
                OutlinedTextField(
                    value = optA,
                    onValueChange = { optA = it },
                    label = { Text("Target Option A (expected focus)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("play_opt_a_input"),
                )
                OutlinedTextField(
                    value = optB,
                    onValueChange = { optB = it },
                    label = { Text("Alternative Option B") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("play_opt_b_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5).forEach { r ->
                        FilterChip(
                            selected = rounds == r,
                            onClick = { rounds = r },
                            label = { Text("$r Rounds") },
                        )
                    }
                }
                Button(
                    onClick = {
                        if (title.isBlank() || optA.isBlank() || optB.isBlank()) {
                            onShowMessage("Enter title, Option A, and Option B.")
                        } else {
                            val created = r16Store.sealPlayableExperiment(
                                chartId = chartId,
                                title = title,
                                source = "Manual",
                                predictionStatement = "Across $rounds rounds, resident selects '$optA' at least 2/3 of turns.",
                                optionA = optA,
                                optionB = optB,
                                targetOption = optA,
                                prompts = List(rounds) { i -> "Round ${i + 1}: Choose the response that actually held up for '$title'." },
                                rounds = rounds,
                            )
                            title = ""; optA = ""; optB = ""
                            activePlaySession = created
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("seal_playable_button"),
                ) {
                    Text("Seal Prediction & Start Play Session")
                }
            }
        }

        experiments.forEach { exp ->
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
                        Text(
                            "[${exp.status}] ${exp.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(exp.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(exp.predictionStatement, style = MaterialTheme.typography.bodySmall)
                    if (exp.status == "Sealed") {
                        Button(
                            onClick = { activePlaySession = exp },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("play_session_btn_${exp.id}"),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play ${exp.rounds} Rounds")
                        }
                    } else {
                        Text(
                            exp.outcomeSummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }

    activePlaySession?.let { session ->
        PlaySessionDialog(
            experiment = session,
            onDismiss = { activePlaySession = null },
            onComplete = { choices ->
                val done = r16Store.completePlayableExperiment(session.id, choices)
                activePlaySession = null
                if (done != null) {
                    onShowMessage("Session completed: ${done.status} (${done.outcomeSummary})")
                }
            },
        )
    }
}

@Composable
fun PlaySessionDialog(
    experiment: PlayableExperimentEntry,
    onDismiss: () -> Unit,
    onComplete: (List<String>) -> Unit,
) {
    val recorded = remember(experiment.id) { mutableStateListOf<String>() }
    val roundIdx = recorded.size
    val total = experiment.rounds.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${experiment.title} · Round ${(roundIdx + 1).coerceAtMost(total)}/$total") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Sealed Prediction: ${experiment.predictionStatement}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (roundIdx < total) {
                    val prompt = experiment.prompts.getOrElse(roundIdx) {
                        "Round ${roundIdx + 1}: Record your real choice."
                    }
                    Text(prompt, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { recorded.add(experiment.optionA) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("play_choose_a"),
                    ) { Text(experiment.optionA) }
                    OutlinedButton(
                        onClick = { recorded.add(experiment.optionB) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("play_choose_b"),
                    ) { Text(experiment.optionB) }
                } else {
                    Text(
                        "All $total rounds recorded: ${recorded.joinToString(" -> ")}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            if (recorded.size >= total) {
                Button(
                    onClick = { onComplete(recorded.toList()) },
                    modifier = Modifier.testTag("play_complete_btn"),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Complete & Evaluate")
                }
            } else if (recorded.isNotEmpty()) {
                TextButton(onClick = { onComplete(recorded.toList()) }) {
                    Text("Stop Early (Inconclusive)")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun SageCoachWorkflowsSection(
    chartId: String,
    r16State: Resonance16Snapshot,
    r16Store: Resonance16Store,
    onShowMessage: (String) -> Unit,
) {
    var selectedSkillId by rememberSaveable { mutableStateOf(R16WorkflowsEngine.SAGE_WORKFLOWS.first().skillId) }
    val activeSpec = R16WorkflowsEngine.SAGE_WORKFLOWS.firstOrNull { it.skillId == selectedSkillId }
        ?: R16WorkflowsEngine.SAGE_WORKFLOWS.first()

    var ans1 by remember(selectedSkillId) { mutableStateOf("") }
    var ans2 by remember(selectedSkillId) { mutableStateOf("") }
    var ans3 by remember(selectedSkillId) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sage Coach · Optional Specialized Workflows", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Open a structured reflection workflow only when useful. Nothing here governs your workspace or overrides your Inner Authority.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GroupedDropdownSelector(
                    categoryLabel = "Specialized Workflow",
                    selectedValue = selectedSkillId,
                    options = remember {
                        R16WorkflowsEngine.SAGE_WORKFLOWS.map { wf ->
                            DropdownOption(
                                value = wf.skillId,
                                label = wf.title,
                                subtitle = wf.englishGuide,
                                testTag = "coach_wf_${wf.skillId}",
                            )
                        }
                    },
                    onSelect = { selectedSkillId = it },
                    anchorTestTag = "sage_workflow_dropdown",
                    leadingIcon = Icons.Outlined.Psychology,
                    compact = true,
                )

                Text(
                    text = activeSpec.englishGuide,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .padding(10.dp),
                )

                OutlinedTextField(
                    value = ans1,
                    onValueChange = { ans1 = it },
                    label = { Text(activeSpec.reflectionPrompts[0]) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("coach_ans1_input"),
                )
                OutlinedTextField(
                    value = ans2,
                    onValueChange = { ans2 = it },
                    label = { Text(activeSpec.reflectionPrompts[1]) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ans3,
                    onValueChange = { ans3 = it },
                    label = { Text(activeSpec.reflectionPrompts[2]) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        val filled = listOf(ans1, ans2, ans3).filter { it.isNotBlank() }
                        if (filled.isEmpty()) {
                            onShowMessage("Write at least one workflow reflection first.")
                        } else {
                            r16Store.saveCoachSession(chartId, activeSpec.skillId, activeSpec.title, listOf(ans1, ans2, ans3))
                            ans1 = ""; ans2 = ""; ans3 = ""
                            onShowMessage("Coaching reflection stored to resident session log.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_coach_session_btn"),
                ) {
                    Text("Save Workflow Session")
                }

                val sessions = r16State.coachSessions.filter { it.chartId == chartId }
                if (sessions.isNotEmpty()) {
                    Text("Saved Coaching Sessions (${sessions.size}):", style = MaterialTheme.typography.titleSmall)
                    sessions.take(4).forEach { s ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                .padding(10.dp),
                        ) {
                            Text(s.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            s.answers.filter { it.isNotBlank() }.forEach { a ->
                                Text("• $a", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
