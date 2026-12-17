package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CalculatedChart
import com.example.engine.TaibuBaZiEngine
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import java.time.LocalDateTime

enum class TaibuSubMode(
    val label: String,
    val subtitle: String,
    val testTag: String,
) {
    BAZI("BaZi Four Pillars (八字)", "Heavenly Stems, Earthly Branches, Day Master & Wu Xing", "taibu_mode_bazi"),
    MEIHUA("Meihua Yishu (梅花易数)", "Plum Blossom numerology, Ti/Yong element verdict & transforms", "taibu_mode_meihua"),
    LIUREN_TAROT("Xiao Liuren & Arcana (小六壬)", "6-Palace timing oracle & 22 Major Arcana reflection", "taibu_mode_liuren"),
}

@Composable
fun TaibuBaZiSection(
    chart: CalculatedChart,
    onInspectGate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var modeName by rememberSaveable { mutableStateOf(TaibuSubMode.BAZI.name) }
    val mode = TaibuSubMode.entries.firstOrNull { it.name == modeName } ?: TaibuSubMode.BAZI

    val baZi = remember(chart) { TaibuBaZiEngine.calculateBaZiChart(chart) }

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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Taibu Eastern Divination & BaZi", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Solar Four Pillars (八字), Wu Xing elemental balance, Meihua Yishu Plum Blossom oracle, and Xiao Liuren timing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GroupedDropdownSelector(
                    categoryLabel = "Divination Instrument",
                    selectedValue = mode,
                    options = remember {
                        TaibuSubMode.entries.map { m ->
                            DropdownOption(
                                value = m,
                                label = m.label,
                                subtitle = m.subtitle,
                                testTag = m.testTag,
                            )
                        }
                    },
                    onSelect = { modeName = it.name },
                    anchorTestTag = "taibu_mode_dropdown",
                    leadingIcon = Icons.Outlined.AutoAwesome,
                    compact = true,
                )
            }
        }

        when (mode) {
            TaibuSubMode.BAZI -> {
                // 4 Pillar Showcase Grid
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Four Pillars Chart (Solar Year ${baZi.baZiSolarYear})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Zodiac: ${baZi.zodiacAnimal} · Day Master: ${baZi.dayMaster.hanzi} (${baZi.dayMaster.pinyin}, ${baZi.dayMaster.polarity} ${baZi.dayMaster.element})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            baZi.pillars.forEach { pillar ->
                                val isDay = pillar.pillarTitle == "Day"
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(
                                            if (isDay) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            width = if (isDay) 1.5.dp else 1.dp,
                                            color = if (isDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = MaterialTheme.shapes.medium,
                                        )
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (isDay) "DAY★" else pillar.pillarTitle.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = pillar.stem.hanzi,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${pillar.stem.pinyin} (${pillar.stem.element})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = pillar.branch.hanzi,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "${pillar.branch.pinyin} (${pillar.branch.zodiacAnimal})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Text(
                            text = baZi.elementalSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Wu Xing Five Elements Visual Bar Meter
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Wu Xing Five Elements Distribution (五行)", style = MaterialTheme.typography.titleMedium)
                        baZi.wuXingShares.forEach { share ->
                            val barColor = when (share.element) {
                                "Wood" -> MaterialTheme.colorScheme.tertiary
                                "Fire" -> MaterialTheme.colorScheme.error
                                "Earth" -> MaterialTheme.colorScheme.secondary
                                "Metal" -> MaterialTheme.colorScheme.outline
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${share.hanzi} ${share.element} (${share.strengthLabel})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${share.percentage}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (share.percentage / 100f).coerceIn(0.03f, 1f) },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(MaterialTheme.shapes.small),
                                )
                            }
                        }
                    }
                }
            }

            TaibuSubMode.MEIHUA -> {
                var seedA by rememberSaveable { mutableStateOf("5") }
                var seedB by rememberSaveable { mutableStateOf("8") }
                var seedHour by rememberSaveable { mutableStateOf("11") }
                var label by rememberSaveable { mutableStateOf("Seed (5, 8, 11)") }

                val report = remember(seedA, seedB, seedHour, label) {
                    val a = (seedA.toIntOrNull() ?: 5).coerceIn(1, 999)
                    val b = (seedB.toIntOrNull() ?: 8).coerceIn(1, 999)
                    val h = (seedHour.toIntOrNull() ?: 11).coerceIn(1, 999)
                    TaibuBaZiEngine.castMeihuaYishu(a, b, h, label)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Meihua Yishu (Plum Blossom Oracle)", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = seedA,
                                onValueChange = { seedA = it; label = "Custom Numbers" },
                                label = { Text("Upper #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("meihua_seed_a"),
                            )
                            OutlinedTextField(
                                value = seedB,
                                onValueChange = { seedB = it; label = "Custom Numbers" },
                                label = { Text("Lower #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("meihua_seed_b"),
                            )
                            OutlinedTextField(
                                value = seedHour,
                                onValueChange = { seedHour = it; label = "Custom Numbers" },
                                label = { Text("Hour #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("meihua_seed_hour"),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val now = LocalDateTime.now()
                                seedA = "${now.monthValue + now.dayOfMonth}"
                                seedB = "${now.minute.coerceAtLeast(1)}"
                                seedHour = "${((now.hour + 1) / 2) % 12 + 1}"
                                label = "Live Moment Cast (${now.toLocalTime().toString().take(5)})"
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("meihua_cast_now_btn"),
                        ) {
                            Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                            Text("Cast From Current Moment")
                        }

                        // Primary -> Mutual -> Transformed Visual Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MeihuaHexTile("PRIMARY (Ben)", report.primaryHexagram, Modifier.weight(1f))
                            MeihuaHexTile("NUCLEAR (Hu)", report.nuclearHexagram, Modifier.weight(1f))
                            MeihuaHexTile("RESULT (Bian)", report.transformedHexagram, Modifier.weight(1f))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Moving Line L${report.movingLine} · ${report.tiYongVerdict}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Ti (Self): ${report.tiTrigram.symbol} ${report.tiTrigram.pinyin} (${report.tiTrigram.wuXingElement}) · Yong (Matter): ${report.yongTrigram.symbol} ${report.yongTrigram.pinyin} (${report.yongTrigram.wuXingElement})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = report.tiYongExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onInspectGate(report.primaryHexagram.number) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("Inspect Primary #${report.primaryHexagram.number}")
                            }
                            OutlinedButton(
                                onClick = { onInspectGate(report.transformedHexagram.number) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("Inspect Result #${report.transformedHexagram.number}")
                            }
                        }
                    }
                }
            }

            TaibuSubMode.LIUREN_TAROT -> {
                var mNum by rememberSaveable { mutableStateOf("4") }
                var dNum by rememberSaveable { mutableStateOf("18") }
                var hNum by rememberSaveable { mutableStateOf("7") }
                var arcanaOffset by rememberSaveable { mutableIntStateOf(0) }

                val liuren = remember(mNum, dNum, hNum) {
                    TaibuBaZiEngine.castXiaoLiuren(
                        monthNum = mNum.toIntOrNull() ?: 4,
                        dayNum = dNum.toIntOrNull() ?: 18,
                        hourNum = hNum.toIntOrNull() ?: 7,
                    )
                }
                val arcanaCard = remember(chart, arcanaOffset) {
                    TaibuBaZiEngine.drawMajorArcana(chart, arcanaOffset)
                }

                // Xiao Liuren 6-Palace Finger Board
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Xiao Liuren 6-Palace Timing (小六壬)", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = mNum, onValueChange = { mNum = it }, label = { Text("Month #") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = dNum, onValueChange = { dNum = it }, label = { Text("Day #") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = hNum, onValueChange = { hNum = it }, label = { Text("Hour #") }, singleLine = true, modifier = Modifier.weight(1f))
                        }

                        // 2 rows x 3 palaces visual board
                        for (row in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (col in 0..2) {
                                    val idx = row * 3 + col
                                    val palace = liuren.allPalaces[idx]
                                    val isFinal = palace.index == liuren.finalPalace.index
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(
                                                if (isFinal) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .border(
                                                width = if (isFinal) 1.5.dp else 1.dp,
                                                color = if (isFinal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = MaterialTheme.shapes.medium,
                                            )
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = palace.hanzi,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFinal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(palace.englishTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        Text(palace.omenTier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Final Palace: ${liuren.finalPalace.hanzi} ${liuren.finalPalace.pinyin} (${liuren.finalPalace.englishTitle} · ${liuren.finalPalace.element}) — ${liuren.finalPalace.guidance}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                // 22 Major Arcana Reflection Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Major Arcana Archetype Draw", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${arcanaCard.romanNumeral} · ${arcanaCard.title} (${arcanaCard.correspondence})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedButton(
                                onClick = { arcanaOffset += 1 },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("taibu_arcana_draw_btn"),
                            ) {
                                Icon(Icons.Outlined.Casino, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                                Text("Draw")
                            }
                        }
                        Text(arcanaCard.uprightTheme, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Inquiry: ${arcanaCard.contemplativePrompt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeihuaHexTile(
    title: String,
    meta: com.example.engine.YiJingHexagramMeta,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        Text(meta.unicodeChar, fontSize = 32.sp, color = MaterialTheme.colorScheme.primary)
        Text("#${meta.number} ${meta.pinyin}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(meta.classicalTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
