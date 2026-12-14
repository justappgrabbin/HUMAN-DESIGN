package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AspectConfig
import com.example.engine.AstrologyEngine
import com.example.engine.CalculatedChart
import com.example.engine.CyclesAndEphemerisEngine
import com.example.engine.EphemerisEngine
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HdAssetLoader
import com.example.engine.HouseSystem
import com.example.engine.LineMechanicsEngine
import com.example.engine.TransitOverlayResult
import com.example.ui.components.InteractiveAstrologyWheelCanvas
import com.example.ui.components.InteractiveRaveMandalaCanvas
import java.time.Instant

enum class MandalaAstroTab(val label: String) {
    RAVE_MANDALA("Rave Mandala"),
    ASTRO_WHEEL("Astrology & Houses"),
    RELOCATION_ACG("Relocation & ACG"),
    JYOTISH("Jyotish (Lahiri)"),
    EPHEMERIS_2027("Ephemeris & 2027"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MandalaAstrologySection(
    chart: CalculatedChart,
    transitOverlay: TransitOverlayResult?,
    transitInstant: Instant,
    returnsReferenceYear: Int,
    onInspectGate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }
    var tab by remember { mutableStateOf(MandalaAstroTab.RAVE_MANDALA) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MandalaAstroTab.entries) { entry ->
                FilterChip(
                    selected = tab == entry,
                    onClick = { tab = entry },
                    label = { Text(entry.label) },
                    modifier = Modifier.testTag("ma_tab_${entry.name.lowercase()}"),
                )
            }
        }

        when (tab) {
            MandalaAstroTab.RAVE_MANDALA -> {
                var showTransits by remember { mutableStateOf(true) }
                var showGodheads by remember { mutableStateOf(true) }
                var showSubLayers by remember { mutableStateOf(true) }
                var selectedGate by remember { mutableIntStateOf(chart.personalityActivations.firstOrNull()?.gate ?: 41) }
                var selectedLine by remember { mutableIntStateOf(chart.personalityActivations.firstOrNull()?.line ?: 1) }

                val gateInfo = remember(selectedGate, chart) {
                    LineMechanicsEngine.inspectGate(selectedGate, chart)
                }
                val resolvedLine = gateInfo.lines.firstOrNull { it.line == selectedLine } ?: gateInfo.lines.firstOrNull()

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Interactive Rave Mandala (360° Wheel)", style = MaterialTheme.typography.titleLarge)
                        Text("Tap any hexagram or line sector on the wheel to inspect its Godhead, Codon, and Line mechanics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = showTransits, onClick = { showTransits = !showTransits }, label = { Text("Transits") })
                            FilterChip(selected = showGodheads, onClick = { showGodheads = !showGodheads }, label = { Text("16 Godheads") })
                            FilterChip(selected = showSubLayers, onClick = { showSubLayers = !showSubLayers }, label = { Text("Codon & Fixing") })
                        }

                        InteractiveRaveMandalaCanvas(
                            chart = chart,
                            constants = constants,
                            transitOverlay = transitOverlay,
                            showTransits = showTransits,
                            showGodheads = showGodheads,
                            selectedGate = selectedGate,
                            onSelectSector = { g, l ->
                                selectedGate = g
                                selectedLine = l
                            },
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Gate ${gateInfo.gate}.$selectedLine — ${gateInfo.name}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                FilterChip(selected = false, onClick = { onInspectGate(gateInfo.gate) }, label = { Text("Full Gate") })
                            }
                            Text("Quarter of ${gateInfo.quarter} · Godhead: ${gateInfo.codonInfo.godheadName}", style = MaterialTheme.typography.labelMedium)
                            if (showSubLayers) {
                                Text("Codon ${gateInfo.codonInfo.codon} (${gateInfo.codonInfo.aminoAcid}) · ${gateInfo.codonInfo.codonRingName}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (resolvedLine != null) {
                                Text("Line $selectedLine: ${resolvedLine.title} [${resolvedLine.fixingState.symbol} ${resolvedLine.fixingState.label}]", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("▲ ${resolvedLine.exaltedPlanet.displayName}: ${resolvedLine.exaltedNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("▼ ${resolvedLine.detrimentPlanet.displayName}: ${resolvedLine.detrimentNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            MandalaAstroTab.ASTRO_WHEEL -> {
                var houseSystem by remember { mutableStateOf(HouseSystem.PLACIDUS) }
                var includeMinor by remember { mutableStateOf(false) }
                var orbScale by remember { mutableFloatStateOf(1.0f) }

                val wheel = remember(chart, houseSystem, includeMinor, orbScale) {
                    AstrologyEngine.buildWheelReport(
                        chart = chart,
                        houseSystem = houseSystem,
                        aspectConfig = AspectConfig(includeMinor = includeMinor, orbScale = orbScale.toDouble()),
                        context = context,
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Astrological Wheel & House Cusps (${chart.zodiacFrame.shortLabel})", style = MaterialTheme.typography.titleLarge)
                        Text("Location: ${wheel.placeLabel} (${"%.2f".format(wheel.latitudeDeg)}°, ${"%.2f".format(wheel.longitudeDeg)}°)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HouseSystem.entries) { hs ->
                                FilterChip(
                                    selected = houseSystem == hs,
                                    onClick = { houseSystem = hs },
                                    label = { Text(hs.displayName) },
                                    modifier = Modifier.testTag("house_sys_${hs.wireId}"),
                                )
                            }
                        }

                        wheel.polarFallbackAdvisory?.let { adv ->
                            Text(adv, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Include Minor Aspects (30/45/135/150°)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = includeMinor, onCheckedChange = { includeMinor = it })
                        }
                        Column {
                            Text("Aspect Orb Multiplier: ${"%.2f".format(orbScale)}x", style = MaterialTheme.typography.labelMedium)
                            Slider(value = orbScale, onValueChange = { orbScale = it }, valueRange = 0.5f..1.35f)
                        }

                        InteractiveAstrologyWheelCanvas(report = wheel)

                        Text(
                            "Angles: ASC ${EphemerisEngine.formatZodiacCompact(wheel.ascendantDeg)} · MC ${EphemerisEngine.formatZodiacCompact(wheel.midheavenDeg)} · POF ${EphemerisEngine.formatZodiacCompact(wheel.partOfFortuneDeg)} · Vertex ${EphemerisEngine.formatZodiacCompact(wheel.vertexDeg)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "Dignities & Canonical 13-Field Addresses (Planets, Chiron, Mean & True Lilith):",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        wheel.placements.forEach { pt ->
                            Text("• ${pt.canonical13.compact} [${pt.dignity}]${if (pt.retrograde) " ℞" else ""}", style = MaterialTheme.typography.bodySmall)
                        }

                        if (wheel.patterns.isNotEmpty()) {
                            Text("Aspect Patterns:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            wheel.patterns.forEach { pat ->
                                Text("• ${pat.name} (${pat.points.joinToString(", ")}): ${pat.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text("Active Aspects (${wheel.aspects.size}):", style = MaterialTheme.typography.titleSmall)
                        wheel.aspects.take(20).forEach { a ->
                            Text("• ${a.pointA} ${a.kind.symbol} ${a.pointB} (${a.kind.displayName}, orb ${"%.2f".format(a.orbDeg)}° ${if (a.applying) "applying" else "separating"})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            MandalaAstroTab.RELOCATION_ACG -> {
                var relocCity by remember { mutableStateOf(AstrologyEngine.CITY_PRESETS.first()) }
                val relocWheel = remember(chart, relocCity) {
                    AstrologyEngine.buildWheelReport(
                        chart = chart,
                        houseSystem = HouseSystem.PLACIDUS,
                        overrideLatDeg = relocCity.latitudeDeg,
                        overrideLonDeg = relocCity.longitudeDeg,
                        overridePlaceLabel = "${relocCity.name}, ${relocCity.country}",
                        context = context,
                    )
                }
                val acg = remember(chart) { AstrologyEngine.calculateAstrocartography(chart, context) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Relocation Chart & Astrocartography", style = MaterialTheme.typography.titleLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AstrologyEngine.CITY_PRESETS) { city ->
                                FilterChip(
                                    selected = relocCity.name == city.name,
                                    onClick = { relocCity = city },
                                    label = { Text(city.name) },
                                )
                            }
                        }
                        Text(
                            "Relocated to ${relocCity.name}: ASC ${EphemerisEngine.formatZodiacCompact(relocWheel.ascendantDeg)} · MC ${EphemerisEngine.formatZodiacCompact(relocWheel.midheavenDeg)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "Sun relocated to House ${relocWheel.placements.firstOrNull { it.id == "SUN" }?.house ?: "-"}, Moon to House ${relocWheel.placements.firstOrNull { it.id == "MOON" }?.house ?: "-"}.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text("Planetary ACG Meridian Loci (MC / IC Longitudes):", style = MaterialTheme.typography.titleSmall)
                        acg.planetaryLines.forEach { line ->
                            Text("• ${line.body.symbol} ${line.body.displayName}: MC ${"%.1f".format(line.mcLonDeg)}° / IC ${"%.1f".format(line.icLonDeg)}°", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Strongest City ACG Resonances (within 5° orb):", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        acg.cityResonances.filter { it.nearestLines.isNotEmpty() }.take(8).forEach { hit ->
                            Text("• ${hit.city.name}, ${hit.city.country}: ${hit.nearestLines.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            MandalaAstroTab.JYOTISH -> {
                val jyotish = remember(chart) { AstrologyEngine.calculateJyotishComparison(chart, context = context) }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Jyotish Lahiri Sidereal Comparison", style = MaterialTheme.typography.titleLarge)
                        Text(jyotish.nonEquivalenceNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        Text("Ayanamsa: ${"%.4f".format(jyotish.ayanamsaDeg)}° · Ascendant Nakshatra: ${jyotish.ascNakshatra} · Moon Nakshatra: ${jyotish.moonNakshatra} Pada ${jyotish.moonPada}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                        jyotish.placements.forEach { p ->
                            Text("• ${p.symbol} ${p.name}: ${p.rashiSign} (H${p.rashiHouse}) · ${p.nakshatra} Pada ${p.pada} (Lord ${p.nakshatraLord}) · D9 ${p.navamshaSign}", style = MaterialTheme.typography.bodySmall)
                        }

                        Text("Vimshottari Mahadasha Timeline:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        jyotish.dashaTimeline.forEach { d ->
                            val marker = if (d.isCurrent) " [CURRENT]" else ""
                            Text("• ${d.lord}: ${"%.1f".format(d.startYear)} – ${"%.1f".format(d.endYear)} (${"%.1f".format(d.yearsDuration)}y)$marker", style = MaterialTheme.typography.bodySmall, fontWeight = if (d.isCurrent) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            MandalaAstroTab.EPHEMERIS_2027 -> {
                val ext = remember(chart, returnsReferenceYear, transitInstant) {
                    CyclesAndEphemerisEngine.computeExtendedCycles(chart, returnsReferenceYear, transitInstant, context)
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Extended Returns, Eclipses & 2027 Cycle", style = MaterialTheme.typography.titleLarge)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("${ext.globalCycleContext.epochName} (${ext.globalCycleContext.yearRange})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Cross: ${ext.globalCycleContext.backgroundCross} · Key Gates: ${ext.globalCycleContext.keyGates.joinToString()}", style = MaterialTheme.typography.labelSmall)
                            Text(ext.globalCycleContext.description, style = MaterialTheme.typography.bodySmall)
                            Text(ext.globalCycleContext.shift2027Contrast, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        Text("Human Design New Year (${ext.hdNewYearYear} Sun at 302° Gate 41.1): ${ext.hdNewYearUtc}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        listOf(ext.lunarReturn, ext.jupiterReturn, ext.nodalReturn, ext.inverseNodalReturn).forEach { ret ->
                            Text("• ${ret.title}: ${ret.primaryPass?.exactTimeUtc ?: ret.status} (Sun ${ret.primaryPass?.sunGateLine ?: "-"})", style = MaterialTheme.typography.bodySmall)
                        }

                        Text("Upcoming Lunar Phases & Eclipse Windows:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        ext.lunarPhasesAndEclipses.take(6).forEach { ev ->
                            val ecTag = ev.eclipseKind?.let { " · $it" } ?: ""
                            Text("• ${ev.phaseName}$ecTag — ${ev.exactTimeUtc.take(16)}Z | Sun G${ev.sunGateLine}, Moon G${ev.moonGateLine}", style = MaterialTheme.typography.bodySmall)
                        }

                        Text("10-Day Ephemeris Gate Transitions:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        ext.ephemerisTransitions.take(18).forEach { tr ->
                            val bridge = tr.completesNatalChannel?.let { " -> BRIDGES $it" } ?: ""
                            Text("• ${tr.timeUtc.take(16)}Z: ${tr.body.symbol} ${tr.body.displayName} -> G${tr.toGate}.${tr.toLine} (${tr.signCompact})$bridge", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
