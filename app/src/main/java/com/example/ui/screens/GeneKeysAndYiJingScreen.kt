package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.CalculatedChart
import com.example.engine.GeneKeysEngine
import com.example.engine.GoldenPathSphereId
import com.example.engine.HdAssetLoader
import com.example.engine.LineMechanicsEngine
import com.example.engine.PlanetBody
import com.example.engine.YiJingEngine
import com.example.ui.components.DropdownOption
import com.example.ui.components.GoldenPathCanvas
import com.example.ui.components.GoldenPathCanvasFilter
import com.example.ui.components.GroupedDropdownSelector

@Composable
fun GeneKeysGoldenPathSection(
    chart: CalculatedChart,
    onInspectGate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = remember(chart) { GeneKeysEngine.buildGoldenPath(chart) }
    var filterName by rememberSaveable { mutableStateOf(GoldenPathCanvasFilter.ALL.name) }
    val activeFilter = GoldenPathCanvasFilter.entries.firstOrNull { it.name == filterName }
        ?: GoldenPathCanvasFilter.ALL

    var selectedSphereName by rememberSaveable { mutableStateOf(GoldenPathSphereId.LIFES_WORK.name) }
    val selectedSphereId = GoldenPathSphereId.entries.firstOrNull { it.name == selectedSphereName }
        ?: GoldenPathSphereId.LIFES_WORK
    val selectedPlacement = profile.bySphere(selectedSphereId)

    var codexGate by rememberSaveable { mutableIntStateOf(selectedPlacement.keySpec.key) }
    val codexKey = remember(codexGate) { GeneKeysEngine.keyForGate(codexGate) }

    val displayedSpheres = remember(profile, activeFilter) {
        activeFilter.sequence?.let { profile.spheresForSequence(it) } ?: profile.spheres
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Gene Keys & Golden Path (${chart.zodiacFrame.shortLabel})",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = profile.pathwaySummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                GroupedDropdownSelector(
                    categoryLabel = "Hologenetic Sequence",
                    selectedValue = activeFilter,
                    options = remember {
                        GoldenPathCanvasFilter.entries.map { f ->
                            DropdownOption(
                                value = f,
                                label = f.label,
                                subtitle = f.subtitle,
                                testTag = "gk_seq_${f.name.lowercase()}",
                            )
                        }
                    },
                    onSelect = {
                        filterName = it.name
                        val firstSphere = it.sequence?.let { s -> profile.spheresForSequence(s).firstOrNull()?.sphere }
                        if (firstSphere != null && firstSphere !in profile.spheresForSequence(it.sequence).map { p -> p.sphere }) {
                            selectedSphereName = firstSphere.name
                        } else if (it.sequence != null) {
                            val seqIds = profile.spheresForSequence(it.sequence).map { p -> p.sphere }
                            if (selectedSphereId !in seqIds) {
                                selectedSphereName = seqIds.first().name
                            }
                        }
                    },
                    anchorTestTag = "gk_sequence_dropdown",
                    leadingIcon = Icons.Outlined.AutoAwesome,
                    compact = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SequenceLegendBadge("Activation", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                    SequenceLegendBadge("Venus", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    SequenceLegendBadge("Pearl", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }

                GoldenPathCanvas(
                    profile = profile,
                    selectedSphere = selectedSphereId,
                    filter = activeFilter,
                    onSelectSphere = {
                        selectedSphereName = it.name
                        codexGate = profile.bySphere(it).keySpec.key
                    },
                )

                GroupedDropdownSelector(
                    categoryLabel = "Active Hologenetic Sphere",
                    selectedValue = selectedSphereId,
                    options = remember(profile) {
                        profile.spheres.map { p ->
                            DropdownOption(
                                value = p.sphere,
                                label = "${p.sphere.title}: Key ${p.keySpec.key}.${p.activation.line} (${p.keySpec.gift})",
                                subtitle = "${p.sphere.side} ${p.sphere.body.displayName} · Shadow: ${p.keySpec.shadow} → Siddhi: ${p.keySpec.siddhi}",
                                category = p.sphere.sequence.label,
                                testTag = "gk_sphere_${p.sphere.id}",
                            )
                        }
                    },
                    onSelect = {
                        selectedSphereName = it.name
                        codexGate = profile.bySphere(it).keySpec.key
                    },
                    anchorTestTag = "gk_sphere_dropdown",
                    leadingIcon = Icons.Outlined.Explore,
                    compact = true,
                )
            }
        }

        // Focused Sphere Contemplation Card
        val key = selectedPlacement.keySpec
        val act = selectedPlacement.activation
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
                .testTag("gk_selected_sphere_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedPlacement.sphere.title} — Gene Key ${key.key}.${act.line}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${selectedPlacement.sphere.sequence.label} · ${selectedPlacement.sphere.pathwayLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    OutlinedButton(
                        onClick = { onInspectGate(key.key) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("gk_inspect_gate_btn"),
                    ) {
                        Text("Gate ${key.key}")
                    }
                }

                // Spectrum of Consciousness Bar: Shadow -> Gift -> Siddhi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FrequencyPill(
                        band = "SHADOW",
                        title = key.shadow,
                        note = "${key.repressiveShadow} / ${key.reactiveShadow}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    FrequencyPill(
                        band = "GIFT",
                        title = key.gift,
                        note = key.dilemma,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    FrequencyPill(
                        band = "SIDDHI",
                        title = key.siddhi,
                        note = selectedPlacement.codonInfo.aminoAcid,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = "${selectedPlacement.lineRoleTitle}: ${selectedPlacement.lineFrequencyNote}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = selectedPlacement.sphere.roleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Codon ${selectedPlacement.codonInfo.codon} (${selectedPlacement.codonInfo.aminoAcid}) · ${selectedPlacement.codonInfo.codonRingName} · Programming Partner: Key ${key.programmingPartner} (${GeneKeysEngine.keyForGate(key.programmingPartner).gift})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "CONTEMPLATION INQUIRY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = key.contemplationPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // Sequence Spheres Breakdown
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${activeFilter.label} Breakdown (${displayedSpheres.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                displayedSpheres.forEach { sp ->
                    val isCurrent = sp.sphere == selectedSphereId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                selectedSphereName = sp.sphere.name
                                codexGate = sp.keySpec.key
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${sp.sphere.title} (${sp.sphere.side} ${sp.sphere.body.symbol})",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${sp.keySpec.shadow} → ${sp.keySpec.gift} → ${sp.keySpec.siddhi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${sp.keySpec.key}.${sp.activation.line}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // 64 Gene Keys Full Codex Lookup
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("64 Gene Keys Codex Explorer", style = MaterialTheme.typography.titleMedium)
                GroupedDropdownSelector(
                    categoryLabel = "Gene Key (1–64)",
                    selectedValue = codexGate,
                    options = remember(profile) {
                        val activeKeys = profile.spheres.map { it.keySpec.key }.toSet()
                        GeneKeysEngine.allKeys().map { k ->
                            DropdownOption(
                                value = k.key,
                                label = "Key ${k.key}: ${k.shadow} → ${k.gift} → ${k.siddhi}",
                                subtitle = "Partner Key ${k.programmingPartner} · ${k.dilemma}",
                                category = if (k.key in activeKeys) "In Your Golden Path" else "64-Key Codex",
                                testTag = "gk_codex_key_${k.key}",
                            )
                        }
                    },
                    onSelect = { codexGate = it },
                    anchorTestTag = "gk_codex_dropdown",
                    compact = true,
                )
                val partner = GeneKeysEngine.keyForGate(codexKey.programmingPartner)
                Text(
                    text = "Key ${codexKey.key} (${codexKey.dilemma}) · Shadow: ${codexKey.shadow} (${codexKey.repressiveShadow} / ${codexKey.reactiveShadow}) · Gift: ${codexKey.gift} · Siddhi: ${codexKey.siddhi}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = codexKey.contemplationPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { codexGate = partner.key },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("gk_jump_partner_btn"),
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Partner Key ${partner.key}")
                    }
                    Button(
                        onClick = { onInspectGate(codexKey.key) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("gk_codex_inspect_btn"),
                    ) {
                        Text("Inspect Gate ${codexKey.key}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SequenceLegendBadge(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(accent),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FrequencyPill(
    band: String,
    title: String,
    note: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = band,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.85f),
        )
    }
}

@Composable
fun YiJingHexagramLabSection(
    chart: CalculatedChart,
    onInspectGate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }
    val pSunGate = chart.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: 1

    var baseHexagram by rememberSaveable(pSunGate) { mutableIntStateOf(pSunGate) }
    var workingBits by rememberSaveable(baseHexagram) {
        mutableStateOf(YiJingEngine.binaryForHexagram(baseHexagram))
    }

    val baseBits = remember(baseHexagram) { YiJingEngine.binaryForHexagram(baseHexagram) }
    val report = remember(baseHexagram) { YiJingEngine.buildReport(baseHexagram) }
    val transformedMeta = remember(workingBits) { YiJingEngine.hexagramForBits(workingBits) }
    val hasChangedLines = workingBits != baseBits
    val delta = remember(baseHexagram, transformedMeta.number, chart.zodiacFrame) {
        AstrologyTranslationEngine.compareGatesBoolean(baseHexagram, transformedMeta.number, chart.zodiacFrame)
    }
    val lineMechanics = remember(baseHexagram, chart) {
        (1..6).associateWith { l -> LineMechanicsEngine.resolveFixing(chart, baseHexagram, l, context = context) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("YiJing (I Ching) 64-Hexagram Lab", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Interactive 6-line Yin/Yang workbench, Ba Gua Trigrams, Wu Xing Five Elements, and Nuclear / Opposite / Inverted transformations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                GroupedDropdownSelector(
                    categoryLabel = "Primary Hexagram (King Wen 1–64)",
                    selectedValue = baseHexagram,
                    options = remember(chart, constants) {
                        val activeSet = chart.allActivatedGateNumbers
                        val activeOpts = activeSet.sorted().map { g ->
                            val meta = YiJingEngine.metaForHexagram(g)
                            val gateName = constants.gatesMeta[g]?.name ?: "Gate $g"
                            DropdownOption(
                                value = g,
                                label = "${meta.unicodeChar} #${g} ${meta.pinyin} — ${meta.classicalTitle}",
                                subtitle = "HD Gate $g: $gateName · Bin ${YiJingEngine.binaryForHexagram(g)}",
                                category = "Active in Your Chart",
                                testTag = "yijing_active_hex_$g",
                            )
                        }
                        val allOpts = (1..64).map { g ->
                            val meta = YiJingEngine.metaForHexagram(g)
                            val gateName = constants.gatesMeta[g]?.name ?: "Gate $g"
                            DropdownOption(
                                value = g,
                                label = "${meta.unicodeChar} #${g} ${meta.pinyin} — ${meta.classicalTitle}",
                                subtitle = "Gate $g ($gateName) · Gene Key: ${GeneKeysEngine.keyForGate(g).gift}",
                                category = "King Wen Sequence (1–64)",
                                testTag = "yijing_hex_$g",
                            )
                        }
                        activeOpts + allOpts
                    },
                    onSelect = {
                        baseHexagram = it
                        workingBits = YiJingEngine.binaryForHexagram(it)
                    },
                    anchorTestTag = "yijing_hexagram_dropdown",
                    compact = true,
                )

                // Hero Header with large Unicode symbol + Classical Judgement
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = report.primary.unicodeChar,
                        fontSize = 44.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "#${report.primary.number} ${report.primary.pinyin} · ${report.primary.classicalTitle}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Binary (L1..L6): ${report.binaryBottomToTop} · Shao Yong #${report.shaoYongIndex} · Codon ${report.codonInfo.codon} (${report.codonInfo.aminoAcid})",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = report.primary.imageJudgement,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Interactive 6-Line Stacked Yin/Yang Flipper (Line 6 at Top -> Line 1 at Bottom)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Interactive 6-Line Builder (Tap any line to flip)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Traditional top-down view (Line 6 top · Line 1 bottom)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (hasChangedLines) {
                        OutlinedButton(
                            onClick = { workingBits = baseBits },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("yijing_reset_lines_btn"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }

                for (line in 6 downTo 1) {
                    val bit = workingBits[line - 1]
                    val origBit = baseBits[line - 1]
                    val isYang = bit == '1'
                    val isFlipped = bit != origBit
                    val lineInfo = lineMechanics[line]
                    val yangColor = if (isFlipped) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    val yinColor = if (isFlipped) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(
                                if (isFlipped) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                workingBits = YiJingEngine.toggleLineBit(workingBits, line)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("yijing_line_toggle_$line"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "L$line",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isFlipped) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Canvas(
                            modifier = Modifier
                                .width(104.dp)
                                .height(14.dp),
                        ) {
                            val h = size.height
                            val w = size.width
                            val barColor = if (isYang) yangColor else yinColor
                            if (isYang) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(0f, h * 0.15f),
                                    size = Size(w, h * 0.7f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            } else {
                                val segW = w * 0.41f
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(0f, h * 0.15f),
                                    size = Size(segW, h * 0.7f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(w - segW, h * 0.15f),
                                    size = Size(segW, h * 0.7f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = (if (isYang) "Yang (9)" else "Yin (6)") +
                                    (if (isFlipped) " · Changing → ${if (isYang) "Yin→Yang" else "Yang→Yin"}" else "") +
                                    " · ${lineInfo?.title.orEmpty()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (lineInfo != null) {
                                Text(
                                    text = "${lineInfo.fixingState.symbol} ${lineInfo.fixingState.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (hasChangedLines) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                            .testTag("yijing_transformed_card"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "TRANSFORMED HEXAGRAM (ZHI GUA 之卦): ${transformedMeta.unicodeChar} #${transformedMeta.number} ${transformedMeta.pinyin} — ${transformedMeta.classicalTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "XOR Mask ${delta.xorMask} · ${delta.hammingDistance}/6 Lines Changed (L${delta.flippedLines.joinToString(", L")}) · ${transformedMeta.imageJudgement}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    baseHexagram = transformedMeta.number
                                    workingBits = YiJingEngine.binaryForHexagram(transformedMeta.number)
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("yijing_load_transformed_btn"),
                            ) {
                                Text("Focus #${transformedMeta.number}")
                            }
                            OutlinedButton(
                                onClick = { onInspectGate(transformedMeta.number) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Inspect Gate ${transformedMeta.number}")
                            }
                        }
                    }
                }
            }
        }

        // Trigrams & Wu Xing Elements
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Ba Gua Trigrams & Wu Xing Five Elements", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TrigramTile("UPPER TRIGRAM (L4–L6)", report.upperTrigram, Modifier.weight(1f))
                    TrigramTile("LOWER TRIGRAM (L1–L3)", report.lowerTrigram, Modifier.weight(1f))
                }
                Text(
                    text = "Elemental Dynamics: ${report.wuXingInteraction}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Structural Relatives: Nuclear (Hu Gua), Opposite (Cuo Gua), Inverted (Zong Gua)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Structural Transformations (Tap to Switch)", style = MaterialTheme.typography.titleMedium)
                RelativeHexagramRow(
                    relationLabel = "Nuclear / Mutual (Hu Gua 互卦 · Lines 2-3-4 / 3-4-5)",
                    description = "Hidden internal engine beneath outer appearances.",
                    meta = report.nuclearHexagram,
                    testTag = "yijing_rel_nuclear",
                    onClick = {
                        baseHexagram = report.nuclearHexagram.number
                        workingBits = YiJingEngine.binaryForHexagram(report.nuclearHexagram.number)
                    },
                )
                RelativeHexagramRow(
                    relationLabel = "Opposite / Complement (Cuo Gua 錯卦 · All 6 Lines Flipped)",
                    description = "Exact Yin/Yang inverse & Gene Key Programming Partner (Key ${report.geneKey.programmingPartner}).",
                    meta = report.oppositeHexagram,
                    testTag = "yijing_rel_opposite",
                    onClick = {
                        baseHexagram = report.oppositeHexagram.number
                        workingBits = YiJingEngine.binaryForHexagram(report.oppositeHexagram.number)
                    },
                )
                RelativeHexagramRow(
                    relationLabel = if (report.isSelfInverted) "Inverted (Zong Gua 綜卦 · Self-Symmetric)" else "Inverted (Zong Gua 綜卦 · Reversed L6..L1)",
                    description = if (report.isSelfInverted) "Palindromic binary—looks identical viewed upside-down." else "Viewing the identical situation from the reversed counterpart angle.",
                    meta = report.invertedHexagram,
                    testTag = "yijing_rel_inverted",
                    onClick = {
                        baseHexagram = report.invertedHexagram.number
                        workingBits = YiJingEngine.binaryForHexagram(report.invertedHexagram.number)
                    },
                )
                Button(
                    onClick = { onInspectGate(report.primary.number) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("yijing_inspect_gate_btn"),
                ) {
                    Text("Open Full Gate ${report.primary.number} & 384-Line Inspector")
                }
            }
        }
    }
}

@Composable
private fun TrigramTile(
    header: String,
    trigram: com.example.engine.YiJingTrigram,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(header, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(modifier = Modifier.width(34.dp).height(26.dp)) {
                val strokeH = size.height * 0.2f
                for (i in 0..2) {
                    val lineIdx = 2 - i // top down: L3, L2, L1
                    val y = i * (size.height * 0.36f)
                    val isYang = trigram.bits[lineIdx] == '1'
                    if (isYang) {
                        drawRoundRect(lineColor, topLeft = Offset(0f, y), size = Size(size.width, strokeH), cornerRadius = CornerRadius(3f, 3f))
                    } else {
                        val seg = size.width * 0.4f
                        drawRoundRect(lineColor, topLeft = Offset(0f, y), size = Size(seg, strokeH), cornerRadius = CornerRadius(3f, 3f))
                        drawRoundRect(lineColor, topLeft = Offset(size.width - seg, y), size = Size(seg, strokeH), cornerRadius = CornerRadius(3f, 3f))
                    }
                }
            }
            Text(
                text = "${trigram.natureImage} (${trigram.pinyin})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "${trigram.wuXingElement} · ${trigram.familyRole} · ${trigram.bodyPart} · Lo Shu ${trigram.loShuNumber}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(trigram.quality, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RelativeHexagramRow(
    relationLabel: String,
    description: String,
    meta: com.example.engine.YiJingHexagramMeta,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = meta.unicodeChar,
            fontSize = 30.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = relationLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "#${meta.number} ${meta.pinyin} — ${meta.classicalTitle}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
