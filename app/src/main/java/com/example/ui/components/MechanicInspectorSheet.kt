package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.CalculatedChart
import com.example.engine.EphemerisEngine
import com.example.engine.GeneKeysEngine
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HdConstantsBundle
import com.example.engine.LineMechanicsEngine
import com.example.engine.PlanetBody
import com.example.engine.ReadingContentEngine
import com.example.engine.ResonanceEngine
import com.example.engine.VariablesEngine
import com.example.engine.YiJingEngine
import com.example.firebase.Resonance16Snapshot
import com.example.ui.theme.TerracottaDesign
import com.example.ui.viewmodel.InspectorTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MechanicInspectorSheet(
    target: InspectorTarget,
    chart: CalculatedChart,
    constants: HdConstantsBundle,
    r16State: Resonance16Snapshot? = null,
    onSaveNote: ((String, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (target) {
                is InspectorTarget.Center -> {
                    val isDefined = chart.definedCenters.contains(target.centerId)
                    val meta = constants.centersMeta[target.centerId]
                    val gatesInCenter = chart.activatedGates.filter { it.center == target.centerId }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isDefined) definedCenterColor(target.centerId) else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Column {
                            Text(
                                text = "${target.centerId.displayName} Center",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = if (isDefined) "Defined (Fixed internal processing)" else "Undefined / Open (High contextual perception)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDefined) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    InspectorCard(
                        label = if (isDefined) "Defined Mechanical Function" else "Open-Center Vulnerability & Wisdom",
                        body = if (isDefined) meta?.definedTheme.orEmpty() else meta?.undefinedTheme.orEmpty(),
                    )

                    InspectorCard(
                        label = "Your Active Gates Here (${gatesInCenter.size})",
                        body = if (gatesInCenter.isEmpty()) {
                            "0 active gates here in ${chart.zodiacFrame.label} — clean open receptor without fixed bias."
                        } else {
                            gatesInCenter.joinToString("\n") { g ->
                                "• Gate ${g.gate} ${g.name} [${g.owner.name.lowercase()}] — ${g.keyword}"
                            }
                        },
                    )

                    if (onSaveNote != null) {
                        val key = "center:${target.centerId.wireId}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }

                is InspectorTarget.Gate -> {
                    val gate = target.gate
                    val fullGate = remember(gate.gate, chart) { LineMechanicsEngine.inspectGate(gate.gate, chart, context) }
                    val highlight = ReadingContentEngine.GATE_TALENT_HIGHLIGHTS[gate.gate]
                    val connectedChannels = constants.channels.filter { it.gateA == gate.gate || it.gateB == gate.gate }

                    Text(
                        text = "Gate ${gate.gate} — ${gate.name}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${gate.center.displayName} • ${gate.hexagram} • ${if (gate.isHanging) "Hanging Gate" else "Defined Channel"} • ${chart.zodiacFrame.shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    InspectorCard(
                        label = "Astrology & Planetary Imprints (${chart.zodiacFrame.label})",
                        body = buildString {
                            if (gate.designBodies.isNotEmpty()) {
                                val acts = chart.designActivations.filter { it.gate == gate.gate }
                                appendLine("Design (Red): " + acts.joinToString { "${it.body.displayName} ${it.fullSubstructure} [${EphemerisEngine.formatZodiacCompact(it.lonDeg)}]" })
                            }
                            if (gate.personalityBodies.isNotEmpty()) {
                                val acts = chart.personalityActivations.filter { it.gate == gate.gate }
                                append("Personality (Black): " + acts.joinToString { "${it.body.displayName} ${it.fullSubstructure} [${EphemerisEngine.formatZodiacCompact(it.lonDeg)}]" })
                            }
                        }.trim(),
                    )

                    val geneKey = remember(gate.gate) { GeneKeysEngine.keyForGate(gate.gate) }
                    val yiJing = remember(gate.gate) { YiJingEngine.buildReport(gate.gate) }

                    InspectorCard(
                        label = "Gene Key Spectrum & YiJing Architecture (${yiJing.primary.unicodeChar} #${yiJing.primary.number} ${yiJing.primary.pinyin})",
                        body = "Shadow: ${geneKey.shadow} → Gift: ${geneKey.gift} → Siddhi: ${geneKey.siddhi} (Partner Key ${geneKey.programmingPartner})\n" +
                            "YiJing: ${yiJing.upperTrigram.symbol} ${yiJing.upperTrigram.natureImage} over ${yiJing.lowerTrigram.symbol} ${yiJing.lowerTrigram.natureImage} · Nuclear ${yiJing.nuclearHexagram.unicodeChar} #${yiJing.nuclearHexagram.number} (${yiJing.nuclearHexagram.pinyin}) · Opposite #${yiJing.oppositeHexagram.number} · Inverted #${yiJing.invertedHexagram.number}\n" +
                            "Codon: ${fullGate.codonInfo.codon} (${fullGate.codonInfo.aminoAcid}) · ${fullGate.codonInfo.codonRingName}\n" +
                            "Godhead: ${fullGate.codonInfo.godheadName} (Quarter of ${fullGate.codonInfo.godheadQuarter}) · Binary ${fullGate.booleanInfo.binaryBottomToTop}",
                    )

                    InspectorCard(
                        label = highlight?.first ?: "Core Keyword: ${fullGate.keyword}",
                        body = highlight?.second ?: "Carries sustained focus around '${gate.keyword}' anchored through ${gate.center.displayName}.",
                    )

                    if (highlight != null) {
                        InspectorCard(label = "Conditioning / Shadow Alert", body = highlight.third)
                    }

                    InspectorCard(
                        label = "All 6 Lines & Planetary Fixing (${fullGate.epistemicRecord.status.badge})",
                        body = fullGate.lines.joinToString("\n\n") { l ->
                            val chartMark = fullGate.activeChartLines.filter { it.second.line == l.line }
                                .joinToString(", ") { "${it.first} ${it.second.body.symbol}" }
                                .let { if (it.isBlank()) "" else " [YOU: $it]" }
                            "Line ${l.line}: ${l.title} ${l.fixingState.symbol} (${l.fixingState.label})$chartMark\n" +
                                "▲ Exalt (${l.exaltedPlanet.displayName}): ${l.exaltedNote}\n" +
                                "▼ Detriment (${l.detrimentPlanet.displayName}): ${l.detrimentNote}\n" +
                                "Fixing Basis: ${l.fixingReason}"
                        },
                    )

                    InspectorCard(
                        label = "Harmonic Channel Partners",
                        body = connectedChannels.joinToString("\n") { ch ->
                            val other = if (ch.gateA == gate.gate) ch.gateB else ch.gateA
                            val hasPartner = chart.allActivatedGateNumbers.contains(other)
                            "• ${ch.id} ${ch.name} (${if (hasPartner) "Defined in this layer" else "Seeks Gate $other in others/transits"})"
                        },
                    )

                    if (onSaveNote != null) {
                        val key = "gate:${gate.gate}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }

                is InspectorTarget.RawGate -> {
                    val fullGate = remember(target.gateNumber, chart) { LineMechanicsEngine.inspectGate(target.gateNumber, chart, context) }
                    val highlight = ReadingContentEngine.GATE_TALENT_HIGHLIGHTS[target.gateNumber]
                    val connectedChannels = constants.channels.filter { it.gateA == target.gateNumber || it.gateB == target.gateNumber }

                    Text(
                        text = "Gate ${fullGate.gate} — ${fullGate.name}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${fullGate.center.displayName} • ${fullGate.hexagram} • ${if (fullGate.isActivatedInChart) "Active in Chart" else "Dormant in Chart"} • ${fullGate.quarter}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val geneKey = remember(target.gateNumber) { GeneKeysEngine.keyForGate(target.gateNumber) }
                    val yiJing = remember(target.gateNumber) { YiJingEngine.buildReport(target.gateNumber) }

                    InspectorCard(
                        label = "Gene Key, YiJing (${yiJing.primary.unicodeChar} #${yiJing.primary.number} ${yiJing.primary.pinyin}) & Codon",
                        body = "Shadow: ${geneKey.shadow} → Gift: ${geneKey.gift} → Siddhi: ${geneKey.siddhi} (Partner Key ${geneKey.programmingPartner})\n" +
                            "Trigrams: ${yiJing.upperTrigram.symbol} ${yiJing.upperTrigram.natureImage} / ${yiJing.lowerTrigram.symbol} ${yiJing.lowerTrigram.natureImage} · Nuclear ${yiJing.nuclearHexagram.unicodeChar} #${yiJing.nuclearHexagram.number} · Opposite #${yiJing.oppositeHexagram.number} · Inverted #${yiJing.invertedHexagram.number}\n" +
                            "Codon: ${fullGate.codonInfo.codon} (${fullGate.codonInfo.aminoAcid}) · Godhead: ${fullGate.codonInfo.godheadName} (${fullGate.codonInfo.godheadQuarter})",
                    )
                    if (highlight != null) {
                        InspectorCard(label = highlight.first, body = highlight.second)
                    }
                    InspectorCard(
                        label = "All 6 Lines & Planetary Fixing (${fullGate.epistemicRecord.status.badge})",
                        body = fullGate.lines.joinToString("\n\n") { l ->
                            "Line ${l.line}: ${l.title} ${l.fixingState.symbol} (${l.fixingState.label})\n" +
                                "▲ Exalt (${l.exaltedPlanet.displayName}): ${l.exaltedNote}\n" +
                                "▼ Detriment (${l.detrimentPlanet.displayName}): ${l.detrimentNote}\n" +
                                "Fixing: ${l.fixingReason}"
                        },
                    )
                    if (connectedChannels.isNotEmpty()) {
                        InspectorCard(
                            label = "Channel Bridges",
                            body = connectedChannels.joinToString("\n") { "• ${it.id} ${it.name} (${it.circuitGroup})" },
                        )
                    }
                    if (onSaveNote != null) {
                        val key = "gate:${target.gateNumber}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }

                is InspectorTarget.Channel -> {
                    val ch = target.channel
                    Text(
                        text = "${ch.id} — ${ch.name}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${ch.centers.first.displayName} <-> ${ch.centers.second.displayName} • ${ch.circuitGroup} / ${ch.subCircuit}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectorCard(
                        label = "Embodied Flow",
                        body = ReadingContentEngine.CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                    )
                    ReadingContentEngine.CHANNEL_MISUSES[ch.id]?.let { misuse ->
                        InspectorCard(label = "Misuse & Exhaustion Trap", body = misuse)
                    }
                    ReadingContentEngine.CHANNEL_PRACTICES[ch.id]?.let { practice ->
                        InspectorCard(label = "Real-World Practice", body = practice)
                    }
                    if (onSaveNote != null) {
                        val key = "channel:${ch.id}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }

                is InspectorTarget.Activation -> {
                    val act = target.activation
                    val gateMeta = constants.gatesMeta[act.gate]
                    val boolInfo = AstrologyTranslationEngine.booleanInfoForGate(act.gate)
                    val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                    val fixing = remember(chart, act) { LineMechanicsEngine.resolveFixing(chart, act.gate, act.line, act.body, context) }
                    val codon = remember(act.gate) { GeneticCodonCatalog.forGate(act.gate) }
                    val isDesign = target.sideLabel.startsWith("Design")
                    val crossRole = when {
                        act.body == PlanetBody.SUN && !isDesign -> "Personality Sun — Conscious Life Purpose & Incarnation Cross Anchor (${chart.incarnationCross.name})"
                        act.body == PlanetBody.EARTH && !isDesign -> "Personality Earth — Conscious Grounding Pillar of ${chart.incarnationCross.name}"
                        act.body == PlanetBody.SUN && isDesign -> "Design Sun — Unconscious Form Vehicle & Cross Fuel (${chart.incarnationCross.quarterName} Quarter)"
                        act.body == PlanetBody.EARTH && isDesign -> "Design Earth — Somatic Stabilization & Cross Root"
                        else -> null
                    }
                    Text(
                        text = "${act.body.symbol} ${act.body.displayName} — ${target.sideLabel}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isDesign) TerracottaDesign else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${astro.formattedDegree} -> Gate ${act.gate}.${act.line} • C${act.color} T${act.tone} B${act.base}${if (act.retrograde) " • ℞" else ""} ${fixing.fixingState.symbol}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectorCard(
                        label = "Gate ${act.gate}.${act.line} — ${fixing.title} (${fixing.fixingState.label})",
                        body = "Gate ${act.gate}: ${gateMeta?.name.orEmpty()} (${gateMeta?.hexagram.orEmpty()}) • ${gateMeta?.keyword.orEmpty()}\n" +
                            "Line Resonance: ${ResonanceEngine.lineThemeFor(act.line)}\n" +
                            "Planetary Fixing: ${fixing.fixingReason}\n" +
                            "▲ ${fixing.exaltedPlanet.displayName}: ${fixing.exaltedNote}\n" +
                            "▼ ${fixing.detrimentPlanet.displayName}: ${fixing.detrimentNote}\n" +
                            "Substructure: Color ${act.color} · Tone ${act.tone} · Base ${act.base} · Codon ${codon.codon} (${codon.aminoAcid}) · Godhead ${codon.godheadName}" +
                            (crossRole?.let { "\nIncarnation Cross Role: $it" } ?: ""),
                    )
                    InspectorCard(
                        label = "Western Astrology Placement (${chart.zodiacFrame.shortLabel})",
                        body = "Sign: ${astro.signSymbol} ${astro.signName} (Decan ${astro.decan}) • ${astro.element} · ${astro.modality} · ${astro.polarity}\n" +
                            "Sign Ruler: ${astro.signRuler} • Planetary Dignity: ${astro.dignity}\n" +
                            "Principle: ${astro.signTheme}",
                    )
                    val geneKey = remember(act.gate) { GeneKeysEngine.keyForGate(act.gate) }
                    val yiJing = remember(act.gate) { YiJingEngine.buildReport(act.gate) }
                    InspectorCard(
                        label = "Gene Key & YiJing Hexagram (${yiJing.primary.unicodeChar} #${yiJing.primary.number} ${yiJing.primary.pinyin})",
                        body = "Gene Key ${act.gate}: Shadow ${geneKey.shadow} → Gift ${geneKey.gift} → Siddhi ${geneKey.siddhi} (Partner Key ${geneKey.programmingPartner})\n" +
                            "6-Bit Vector (L1..L6): ${boolInfo.binaryBottomToTop} · Nuclear ${yiJing.nuclearHexagram.unicodeChar} #${yiJing.nuclearHexagram.number} · Inverted #${yiJing.invertedHexagram.number}\n" +
                            "Lower ${yiJing.lowerTrigram.symbol} ${yiJing.lowerTrigram.natureImage} (Lo Shu ${boolInfo.lowerTrigram.loShuNumber}) · Upper ${yiJing.upperTrigram.symbol} ${yiJing.upperTrigram.natureImage} (Lo Shu ${boolInfo.upperTrigram.loShuNumber})",
                    )
                    if (onSaveNote != null) {
                        val key = "gate:${act.gate}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }

                is InspectorTarget.Variable -> {
                    val report = remember(chart) { VariablesEngine.buildReport(chart) }
                    val detail = when (target.shortCode.uppercase()) {
                        "D" -> report.determinationArrow
                        "E" -> report.environmentArrow
                        "P" -> report.perspectiveArrow
                        else -> report.motivationArrow
                    }
                    Text(
                        text = "${detail.label} (${detail.shortCode} ${detail.direction.name})",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${detail.sourcePlanet} • Gate ${detail.activation.gate}.${detail.activation.line} · C${detail.activation.color} T${detail.activation.tone} B${detail.activation.base} · Variable ${report.code}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectorCard(
                        label = "Orientation & Color/Tone Mechanics",
                        body = "${detail.directionMeaning}\nColor: ${detail.colorName}\nTone: ${detail.toneMeaning}\nBase ${detail.baseSpec.base} (${detail.baseSpec.name}): ${detail.baseSpec.establishedTeaching}\nCombined Summary: ${detail.combinedSummary}",
                    )
                    when (detail.shortCode.uppercase()) {
                        "D" -> InspectorCard(
                            label = "PHS Determination: ${report.determinationSpec.activeCondition}",
                            body = "Focus: ${report.determinationSpec.biochemicalFocus}\nPractice: ${report.determinationSpec.practicalGuidance}\nCognition (${report.designCognitionSpec.name}): ${report.designCognitionSpec.cognitiveProcess}",
                        )
                        "E" -> InspectorCard(
                            label = "PHS Environment: ${report.environmentSpec.activeOrientation}",
                            body = "Role: ${report.environmentSpec.energeticRole}\nExample: ${report.environmentSpec.practicalExample}",
                        )
                        "P" -> InspectorCard(
                            label = "Rave Perspective: ${report.perspectiveSpec.activeView} (Distraction: C${report.perspectiveSpec.distractionColor} ${report.perspectiveSpec.distractionName})",
                            body = "${report.perspectiveSpec.fieldOrientation}\n${report.perspectiveSpec.personalitySensoryNote}\nPractice: ${report.perspectiveSpec.practicalGuidance}",
                        )
                        else -> InspectorCard(
                            label = "Rave Motivation: ${report.motivationSpec.name} (Transference: C${report.motivationSpec.transferenceColor} ${report.motivationSpec.transferenceName})",
                            body = "Processing: ${report.motivationSpec.processingMode}\nShadow Trap: ${report.motivationSpec.shadowedPattern}\nPractice: ${report.motivationSpec.practicalGuidance}",
                        )
                    }
                    InspectorCard(
                        label = "16-Variable Combined Profile (${report.sixteenConfig.code})",
                        body = "${report.sixteenConfig.archetypeTitle} (${report.sixteenConfig.strategicVsReceptiveRatio})\n${report.sixteenConfig.combinedMechanics}",
                    )
                    if (detail.shortCode == "D" || detail.shortCode == "E") {
                        InspectorCard(label = "PHS Educational Framing Notice", body = report.medicalDisclaimer)
                    }
                    if (onSaveNote != null) {
                        val key = "variable:${detail.shortCode}"
                        PersonalNoteCard(key, r16State?.mechanicNotes?.get(key).orEmpty(), onSaveNote)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PersonalNoteCard(
    noteKey: String,
    existingNote: String,
    onSave: (String, String) -> Unit,
) {
    var draft by remember(noteKey, existingNote) { mutableStateOf(existingNote) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Personal Observation Note ($noteKey)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Lived evidence or experiment note") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("inspector_note_input"),
            )
            Button(
                onClick = { onSave(noteKey, draft) },
                modifier = Modifier.testTag("inspector_save_note_button"),
            ) {
                Text("Save Note")
            }
        }
    }
}

@Composable
private fun InspectorCard(label: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
