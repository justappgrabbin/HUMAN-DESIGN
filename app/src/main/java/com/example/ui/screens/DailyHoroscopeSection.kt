package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CalculatedChart
import com.example.engine.DailyHoroscopeEngine
import com.example.engine.DailyHoroscopeReport
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
fun DailyHoroscopeSection(
    chart: CalculatedChart,
    transitInstant: Instant,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var report by remember { mutableStateOf<DailyHoroscopeReport?>(null) }
    var selectedSignIdx by rememberSaveable { mutableIntStateOf(-1) }

    LaunchedEffect(chart, transitInstant) {
        val computed = withContext(Dispatchers.Default) {
            DailyHoroscopeEngine.buildDailyHoroscope(chart, transitInstant, context)
        }
        report = computed
        if (selectedSignIdx < 0) {
            val sunTitle = computed.sunSign.substringAfter(" ")
            selectedSignIdx = computed.signPulses.indexOfFirst { it.signName == sunTitle }.coerceAtLeast(0)
        }
    }

    val active = report
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (active == null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            // Hero Cosmic Vibe Snapshot Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("horoscope_hero_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Daily Sky Horoscope · ${active.dateLabel}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Sun ${active.sunSign} · Moon ${active.moonSign} · Rising ${active.risingSign}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${active.overallVibeScore}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Text(
                        text = active.rulingTransitHeadline,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = active.dailyGuidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HoroscopeBadge("Power Hour", active.powerHourNote.substringBefore(" ("), Modifier.weight(1f))
                        HoroscopeBadge("Lucky Aura", active.luckyColor, Modifier.weight(1f))
                        HoroscopeBadge("Focus #", "${active.luckyNumber}", Modifier.weight(0.7f))
                    }
                }
            }

            // 4 Quantitative Cosmic Rating Meters
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live Transit Vibe Meters", style = MaterialTheme.typography.titleMedium)
                    active.cosmicMeters.forEach { meter ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(meter.category, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text("${meter.score}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (meter.score / 100f).coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Text(
                                text = meter.statusNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // All 12 Zodiac Signs Daily Sky Pulse
            val activePulse = active.signPulses.getOrElse(selectedSignIdx) { active.signPulses.first() }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("All 12 Zodiac Signs Daily Pulse", style = MaterialTheme.typography.titleMedium)
                    GroupedDropdownSelector(
                        categoryLabel = "Zodiac Sign Forecast",
                        selectedValue = activePulse.signIndex,
                        options = remember(active) {
                            active.signPulses.map { pulse ->
                                DropdownOption(
                                    value = pulse.signIndex,
                                    label = "${pulse.signSymbol} ${pulse.signName} (${pulse.overallScore}%)",
                                    subtitle = "${pulse.element} · ${pulse.modality} · Ruler ${pulse.rulingPlanet}",
                                    testTag = "horoscope_sign_${pulse.signName.lowercase()}",
                                )
                            }
                        },
                        onSelect = { selectedSignIdx = it },
                        anchorTestTag = "horoscope_sign_dropdown",
                        leadingIcon = Icons.Outlined.AutoAwesome,
                        compact = true,
                    )
                    Text(
                        text = activePulse.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(activePulse.dailyInsight, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HoroscopeBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}
