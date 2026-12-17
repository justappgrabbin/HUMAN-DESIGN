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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import com.example.engine.AcgAngleType
import com.example.engine.AspectConfig
import com.example.engine.AstroMansionTimingEngine
import com.example.engine.AstroPointPlacement
import com.example.engine.AstrocartographyReport
import com.example.engine.AstrologyEngine
import com.example.engine.AstrologyWheelReport
import com.example.engine.CalculatedChart
import com.example.engine.CyclesAndEphemerisEngine
import com.example.engine.EphemerisEngine
import com.example.engine.ExtendedCyclesReport
import com.example.engine.HdAssetLoader
import com.example.engine.HellenisticAndAcgReferenceEngine
import com.example.engine.HouseSystem
import com.example.engine.JyotishComparisonReport
import com.example.engine.LineMechanicsEngine
import com.example.engine.PlanetBody
import com.example.engine.AshtakavargaReport
import com.example.engine.PanchangaReport
import com.example.engine.TransitOverlayResult
import com.example.engine.VedAstroExtensionsEngine
import com.example.ui.components.AcgPlanetFilter
import com.example.ui.components.AshtakavargaBarCanvas
import com.example.ui.components.AspectGridCanvas
import com.example.ui.components.AstrocartographyWorldMapCanvas
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import com.example.ui.components.GroupedMultiDropdownSelector
import com.example.ui.components.InteractiveAstrologyWheelCanvas
import com.example.ui.components.InteractiveRaveMandalaCanvas
import com.example.ui.components.JyotishKundliCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.temporal.ChronoUnit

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
        GroupedDropdownSelector(
            categoryLabel = "Mandala & Astrology Module",
            selectedValue = tab,
            options = remember {
                listOf(
                    DropdownOption(MandalaAstroTab.RAVE_MANDALA, MandalaAstroTab.RAVE_MANDALA.label, "360° Hexagram Wheel, Codons & Amino Ring", "Wheels & Charts", "ma_tab_rave_mandala"),
                    DropdownOption(MandalaAstroTab.ASTRO_WHEEL, MandalaAstroTab.ASTRO_WHEEL.label, "12-House Wheel, Aspects & Canonical 13-Field", "Wheels & Charts", "ma_tab_astro_wheel"),
                    DropdownOption(MandalaAstroTab.RELOCATION_ACG, MandalaAstroTab.RELOCATION_ACG.label, "City Relocation & Meridian ACG Lines", "Location & Traditions", "ma_tab_relocation_acg"),
                    DropdownOption(MandalaAstroTab.JYOTISH, MandalaAstroTab.JYOTISH.label, "Lahiri Sidereal, Nakshatras & Vimshottari Dasha", "Location & Traditions", "ma_tab_jyotish"),
                    DropdownOption(MandalaAstroTab.EPHEMERIS_2027, MandalaAstroTab.EPHEMERIS_2027.label, "Extended Cycles, Transitions & 2027 Neutrino Shift", "Cycles & Ephemeris", "ma_tab_ephemeris_2027"),
                )
            },
            onSelect = { tab = it },
            anchorTestTag = "mandala_astro_dropdown",
            leadingIcon = Icons.Outlined.Explore,
        )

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
                val matchingActivations = remember(chart, transitOverlay, selectedGate, showTransits) {
                    buildList {
                        chart.personalityActivations.filter { it.gate == selectedGate }.forEach {
                            add("Personality ${it.body.symbol} ${it.body.displayName} ${it.gateLine} (C${it.color}·T${it.tone}·B${it.base})")
                        }
                        chart.designActivations.filter { it.gate == selectedGate }.forEach {
                            add("Design ${it.body.symbol} ${it.body.displayName} ${it.gateLine} (C${it.color}·T${it.tone}·B${it.base})")
                        }
                        if (showTransits) {
                            transitOverlay?.transitActivations?.filter { it.gate == selectedGate }?.forEach {
                                add("Transit ${it.body.symbol} ${it.body.displayName} ${it.gateLine} (C${it.color}·T${it.tone}·B${it.base})")
                            }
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Interactive Rave Mandala (360° Wheel)", style = MaterialTheme.typography.titleLarge)
                        Text("Tap any hexagram or line sector on the wheel to inspect its Godhead, Codon ring, Amino Acid, and Color·Tone·Base.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        val activeLayers = remember(showTransits, showGodheads, showSubLayers) {
                            buildSet {
                                if (showTransits) add("transits")
                                if (showGodheads) add("godheads")
                                if (showSubLayers) add("sublayers")
                            }
                        }
                        GroupedMultiDropdownSelector(
                            categoryLabel = "Mandala Display Rings",
                            summaryLabel = "${activeLayers.size} overlay ring(s) active",
                            selectedValues = activeLayers,
                            options = remember {
                                listOf(
                                    DropdownOption("transits", "Transits", "Overlay active transit planet markers", "Wheel Rings", "mandala_layer_transits"),
                                    DropdownOption("godheads", "16 Godheads", "Show 16 archetypal Godhead sectors", "Wheel Rings", "mandala_layer_godheads"),
                                    DropdownOption("sublayers", "Codon & Amino Ring", "Show outer DNA codon & amino acid sectors", "Wheel Rings", "mandala_layer_sublayers"),
                                )
                            },
                            onToggle = { key ->
                                when (key) {
                                    "transits" -> showTransits = !showTransits
                                    "godheads" -> showGodheads = !showGodheads
                                    "sublayers" -> showSubLayers = !showSubLayers
                                }
                            },
                            anchorTestTag = "mandala_layers_dropdown",
                            leadingIcon = Icons.Outlined.Layers,
                        )

                        InteractiveRaveMandalaCanvas(
                            chart = chart,
                            constants = constants,
                            transitOverlay = transitOverlay,
                            showTransits = showTransits,
                            showGodheads = showGodheads,
                            showSubLayers = showSubLayers,
                            selectedGate = selectedGate,
                            selectedLine = selectedLine,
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
                            if (matchingActivations.isNotEmpty()) {
                                Text("Active Placements Here:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                matchingActivations.forEach { hit ->
                                    Text("• $hit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                }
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
                var selectedPoint by remember { mutableStateOf<AstroPointPlacement?>(null) }

                var wheel by remember { mutableStateOf<AstrologyWheelReport?>(null) }
                var isLoadingWheel by remember { mutableStateOf(true) }
                LaunchedEffect(chart, houseSystem, includeMinor, orbScale) {
                    isLoadingWheel = true
                    wheel = withContext(Dispatchers.Default) {
                        AstrologyEngine.buildWheelReport(
                            chart = chart,
                            houseSystem = houseSystem,
                            aspectConfig = AspectConfig(includeMinor = includeMinor, orbScale = orbScale.toDouble()),
                            context = context,
                        )
                    }
                    selectedPoint = selectedPoint?.let { prev -> wheel?.placements?.firstOrNull { it.id == prev.id } }
                    isLoadingWheel = false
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
                        if (isLoadingWheel && wheel == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        val activeWheel = wheel
                        if (activeWheel != null) {
                            Text("Location: ${activeWheel.placeLabel} (${"%.2f".format(activeWheel.latitudeDeg)}°, ${"%.2f".format(activeWheel.longitudeDeg)}°)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            GroupedDropdownSelector(
                                categoryLabel = "House System",
                                selectedValue = houseSystem,
                                options = remember {
                                    HouseSystem.entries.map { hs ->
                                        DropdownOption(
                                            value = hs,
                                            label = hs.displayName,
                                            testTag = "house_sys_${hs.wireId}",
                                        )
                                    }
                                },
                                onSelect = { houseSystem = it },
                                anchorTestTag = "house_system_dropdown",
                                leadingIcon = Icons.Outlined.Home,
                                compact = true,
                            )

                            activeWheel.polarFallbackAdvisory?.let { adv ->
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

                            InteractiveAstrologyWheelCanvas(
                                report = activeWheel,
                                selectedPointId = selectedPoint?.id,
                                onSelectPoint = { pt -> selectedPoint = pt },
                            )
                            Text("Tap any planet or angle (ASC/MC) on the wheel to inspect dignity & HD coordinates.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            selectedPoint?.let { pt ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${pt.symbol} ${pt.name} · ${pt.signSymbol} ${pt.formattedDegree}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        FilterChip(
                                            selected = false,
                                            onClick = { onInspectGate(pt.gateSubstructure.gate) },
                                            label = { Text("Inspect G${pt.gateSubstructure.gate}") },
                                        )
                                    }
                                    Text("House ${pt.house} · Dignity: ${pt.dignity}${if (pt.retrograde) " · Retrograde ℞" else " · Direct"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    val sub = pt.gateSubstructure
                                    Text("HD Substructure: Gate ${sub.gate}.${sub.line} · Color ${sub.color} · Tone ${sub.tone} · Base ${sub.base}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }

                            Text(
                                "Angles: ASC ${EphemerisEngine.formatZodiacCompact(activeWheel.ascendantDeg)} · MC ${EphemerisEngine.formatZodiacCompact(activeWheel.midheavenDeg)} · POF ${EphemerisEngine.formatZodiacCompact(activeWheel.partOfFortuneDeg)} · Vertex ${EphemerisEngine.formatZodiacCompact(activeWheel.vertexDeg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "Dignities & Canonical 13-Field Addresses (Planets, Chiron, Mean & True Lilith):",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            activeWheel.placements.forEach { pt ->
                                Text("• ${pt.canonical13.compact} [${pt.dignity}]${if (pt.retrograde) " ℞" else ""}", style = MaterialTheme.typography.bodySmall)
                            }

                            if (activeWheel.patterns.isNotEmpty()) {
                                Text("Aspect Patterns:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                activeWheel.patterns.forEach { pat ->
                                    Text("• ${pat.name} (${pat.points.joinToString(", ")}): ${pat.description}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text("Planetary Aspect Matrix:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            AspectGridCanvas(
                                placements = activeWheel.placements,
                                aspects = activeWheel.aspects,
                            )
                            Text("Active Aspects (${activeWheel.aspects.size}):", style = MaterialTheme.typography.titleSmall)
                            activeWheel.aspects.take(20).forEach { a ->
                                Text("• ${a.pointA} ${a.kind.symbol} ${a.pointB} (${a.kind.displayName}, orb ${"%.2f".format(a.orbDeg)}° ${if (a.applying) "applying" else "separating"})", style = MaterialTheme.typography.bodySmall)
                            }

                            val hellenistic = remember(chart, activeWheel) {
                                HellenisticAndAcgReferenceEngine.buildHellenisticReport(chart, activeWheel, context)
                            }
                            val mansionTiming = remember(chart, activeWheel, hellenistic, returnsReferenceYear) {
                                AstroMansionTimingEngine.buildReport(chart, activeWheel, hellenistic, returnsReferenceYear, context)
                            }
                            var hellenisticTab by remember { mutableStateOf("lots") }
                            Text(
                                "Hellenistic, AstroMansion Timing & Mythic Layers:",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "${hellenistic.sectLabel} · ${hellenistic.planetaryHour.summary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            GroupedDropdownSelector(
                                categoryLabel = "Hellenistic, Timing & Mythic Layer",
                                selectedValue = hellenisticTab,
                                options = remember {
                                    listOf(
                                        DropdownOption("lots", "7 Hermetic Arabic Lots", "Fortune, Spirit, Eros, Necessity, Victory, Courage & Nemesis", "Hellenistic", "hellenistic_tab_lots"),
                                        DropdownOption("dignities", "Essential Dignities Scoreboard", "Domicile (+5), Exaltation (+4), Triplicity (+3), Sect", "Hellenistic", "hellenistic_tab_dignities"),
                                        DropdownOption("profections_zr", "Profections & Zodiacal Releasing", "Annual Profection House/Lord & Valens Spirit/Fortune periods", "AstroMansion Timing", "hellenistic_tab_profections"),
                                        DropdownOption("solar_arcs", "Solar Arc Directions", "~1°/yr Solar Arc planetary directions & natal aspects", "AstroMansion Timing", "hellenistic_tab_solar_arcs"),
                                        DropdownOption("fixed_stars", "Fixed Stars Conjunctions", "Precessed Royal Stars, Sirius, Spica, Vega & Algol (1.5° orb)", "AstroMansion Timing", "hellenistic_tab_fixed_stars"),
                                        DropdownOption("antiscia", "Antiscia & Contra-Antiscia", "Solstice mirror reflections & tight conjunctions", "Hellenistic", "hellenistic_tab_antiscia"),
                                        DropdownOption("runes", "Elder Futhark Rune Overlay", "24 Runes across 15° ecliptic sectors (Norse overlay)", "Mythic Overlays", "hellenistic_tab_runes"),
                                    )
                                },
                                onSelect = { hellenisticTab = it },
                                anchorTestTag = "astro_hellenistic_dropdown",
                                leadingIcon = Icons.Outlined.Layers,
                                compact = true,
                            )
                            when (hellenisticTab) {
                                "lots" -> hellenistic.lots.forEach { lot ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                            .clickable { onInspectGate(lot.gate) }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${lot.name} (${lot.formula})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            Text("${lot.formattedDegree} · House ${lot.house} · Gate ${lot.gate}.${lot.line} (${lot.gift})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                            Text(lot.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                "dignities" -> hellenistic.dignityScores.forEach { d ->
                                    Text(
                                        "• ${d.planet} in ${d.signName}: ${if (d.score >= 0) "+" else ""}${d.score} [${d.badges.joinToString()}] · ${d.sectStatus}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                "profections_zr" -> {
                                    val pr = mansionTiming.annualProfection
                                    Text(
                                        "Annual Profection (${mansionTiming.referenceYear}, Age ${pr.ageYears}): House ${pr.profectedHouse} (${pr.signSymbol} ${pr.profectedSign}) · Lord of the Year: ${pr.lordOfYear} (Natal House ${pr.lordNatalHouse}, ${pr.lordNatalSign})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(pr.topicSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("Zodiacal Releasing from Lot of Spirit (Valens L1 Chapters):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    mansionTiming.zodiacalReleasingSpirit.take(8).forEach { zr ->
                                        val tags = buildList {
                                            if (zr.isCurrent) add("ACTIVE")
                                            if (zr.isPeakPeriod) add("PEAK")
                                            if (zr.isLoosingOfBond) add("LB")
                                        }.joinToString(" · ")
                                        val tagStr = if (tags.isNotEmpty()) " [$tags]" else ""
                                        Text(
                                            "• ${zr.signSymbol} ${zr.signName} (${zr.ruler}, ${zr.durationYears}y): Ages ${zr.startAge.toInt()}–${zr.endAge.toInt()}$tagStr",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (zr.isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                                "solar_arcs" -> {
                                    Text(
                                        "Solar Arc Offset (${mansionTiming.referenceYear}): +${"%.2f".format(mansionTiming.solarArcOffsetDeg)}°",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    mansionTiming.solarArcDirections.forEach { sa ->
                                        val asp = if (sa.directedAspectsToNatal.isNotEmpty()) " | ${sa.directedAspectsToNatal.joinToString()}" else ""
                                        Text(
                                            "• SA ${sa.symbol} ${sa.bodyName}: ${sa.solarArcFormatted} -> Gate ${sa.directedGate}.${sa.directedLine}$asp",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                "fixed_stars" -> {
                                    if (mansionTiming.fixedStarHits.isEmpty()) {
                                        Text("No major fixed star conjunctions within 1.5° orb for natal planets/angles.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        mansionTiming.fixedStarHits.forEach { st ->
                                            Text(
                                                "• ${st.starName} (${st.constellation}, mag ${st.magnitude}) at ${st.formattedDegree} ☌ ${st.conjunctBody} (orb ${"%.2f".format(st.orbDeg)}°): ${st.archetype}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                                "antiscia" -> hellenistic.antiscia.forEach { a ->
                                    val hitSuffix = if (a.natalHits.isNotEmpty()) " | HITS: ${a.natalHits.joinToString()}" else ""
                                    Text(
                                        "• ${a.sourcePoint} -> Antiscion ${a.formattedAntiscion} / Contra ${a.formattedContra}$hitSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                else -> hellenistic.runeOverlays.forEach { r ->
                                    Text(
                                        "• ${r.bodyLabel}: ${r.runeSymbol} ${r.runeName} (${r.degreeRange}) — ${r.meaning}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MandalaAstroTab.RELOCATION_ACG -> {
                var relocLabel by remember { mutableStateOf("${AstrologyEngine.CITY_PRESETS.first().name}, ${AstrologyEngine.CITY_PRESETS.first().country}") }
                var latText by remember { mutableStateOf("${AstrologyEngine.CITY_PRESETS.first().latitudeDeg}") }
                var lonText by remember { mutableStateOf("${AstrologyEngine.CITY_PRESETS.first().longitudeDeg}") }
                var appliedLat by remember { mutableStateOf(AstrologyEngine.CITY_PRESETS.first().latitudeDeg) }
                var appliedLon by remember { mutableStateOf(AstrologyEngine.CITY_PRESETS.first().longitudeDeg) }
                var coordError by remember { mutableStateOf<String?>(null) }

                var relocWheel by remember { mutableStateOf<AstrologyWheelReport?>(null) }
                var acg by remember { mutableStateOf<AstrocartographyReport?>(null) }
                LaunchedEffect(chart, appliedLat, appliedLon, relocLabel) {
                    val (w, a) = withContext(Dispatchers.Default) {
                        val rw = AstrologyEngine.buildWheelReport(
                            chart = chart,
                            houseSystem = HouseSystem.PLACIDUS,
                            overrideLatDeg = appliedLat,
                            overrideLonDeg = appliedLon,
                            overridePlaceLabel = relocLabel,
                            context = context,
                        )
                        val acgRep = AstrologyEngine.calculateAstrocartography(chart, context)
                        rw to acgRep
                    }
                    relocWheel = w
                    acg = a
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Relocation Chart & Astrocartography", style = MaterialTheme.typography.titleLarge)
                        val selectedCity = AstrologyEngine.CITY_PRESETS.firstOrNull { "${it.name}, ${it.country}" == relocLabel }
                            ?: AstrologyEngine.CITY_PRESETS.first()
                        GroupedDropdownSelector(
                            categoryLabel = "Quick City Presets",
                            selectedValue = selectedCity,
                            options = remember {
                                AstrologyEngine.CITY_PRESETS.map { city ->
                                    DropdownOption(
                                        value = city,
                                        label = "${city.name}, ${city.country}",
                                        subtitle = "Lat ${"%.2f".format(city.latitudeDeg)}°, Lon ${"%.2f".format(city.longitudeDeg)}°",
                                        testTag = "reloc_city_${city.name.lowercase().replace(" ", "_")}",
                                    )
                                }
                            },
                            onSelect = { city ->
                                relocLabel = "${city.name}, ${city.country}"
                                latText = "${city.latitudeDeg}"
                                lonText = "${city.longitudeDeg}"
                                appliedLat = city.latitudeDeg
                                appliedLon = city.longitudeDeg
                                coordError = null
                            },
                            anchorTestTag = "reloc_city_dropdown",
                            leadingIcon = Icons.Outlined.Public,
                            compact = true,
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = latText,
                                onValueChange = { latText = it },
                                label = { Text("Lat (-90..90)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("reloc_lat_input"),
                            )
                            OutlinedTextField(
                                value = lonText,
                                onValueChange = { lonText = it },
                                label = { Text("Lon (-180..180)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("reloc_lon_input"),
                            )
                        }
                        Button(
                            onClick = {
                                val parsedLat = latText.trim().toDoubleOrNull()
                                val parsedLon = lonText.trim().toDoubleOrNull()
                                if (parsedLat == null || parsedLon == null || parsedLat !in -89.9..89.9 || parsedLon !in -180.0..180.0) {
                                    coordError = "Enter valid coordinates (Lat -89.9..89.9, Lon -180..180)."
                                } else {
                                    coordError = null
                                    appliedLat = parsedLat
                                    appliedLon = parsedLon
                                    relocLabel = "Custom (${"%.2f".format(parsedLat)}°, ${"%.2f".format(parsedLon)}°)"
                                }
                            },
                            modifier = Modifier.testTag("apply_reloc_coords_button"),
                        ) {
                            Text("Relocate to Coordinates")
                        }
                        coordError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        val activeReloc = relocWheel
                        val activeAcg = acg
                        if (activeReloc == null || activeAcg == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            var acgFilter by remember { mutableStateOf(AcgPlanetFilter.PERSONAL) }
                            var refBodyId by remember { mutableStateOf("sun") }

                            GroupedDropdownSelector(
                                categoryLabel = "Astrocartography Map Lines",
                                selectedValue = acgFilter,
                                options = remember {
                                    AcgPlanetFilter.entries.map { f ->
                                        DropdownOption(
                                            value = f,
                                            label = f.label,
                                            subtitle = f.subtitle,
                                            category = f.category,
                                            testTag = "acg_filter_${f.id}",
                                        )
                                    }
                                },
                                onSelect = { acgFilter = it },
                                anchorTestTag = "acg_planet_filter_dropdown",
                                leadingIcon = Icons.Outlined.Public,
                                compact = true,
                            )

                            AstrocartographyWorldMapCanvas(
                                report = activeAcg,
                                filter = acgFilter,
                                selectedLatDeg = appliedLat,
                                selectedLonDeg = appliedLon,
                            )
                            Text(
                                text = "Solid = MC (vertical) & ASC (curved rising) · Dashed = IC (vertical) & DSC (curved setting) · Pin = Selected coordinates.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Text(
                                "Relocated to ${activeReloc.placeLabel}: ASC ${EphemerisEngine.formatZodiacCompact(activeReloc.ascendantDeg)} · MC ${EphemerisEngine.formatZodiacCompact(activeReloc.midheavenDeg)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "Sun relocated to House ${activeReloc.placements.firstOrNull { it.id == "sun" }?.house ?: "-"}, Moon to House ${activeReloc.placements.firstOrNull { it.id == "moon" }?.house ?: "-"}.",
                                style = MaterialTheme.typography.bodySmall,
                            )

                            Text("Planetary Lines Reference Guide (MC · IC · ASC · DSC):", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            GroupedDropdownSelector(
                                categoryLabel = "Planetary Line Interpretation",
                                selectedValue = refBodyId,
                                options = remember {
                                    HellenisticAndAcgReferenceEngine.ACG_REFERENCE.map { entry ->
                                        DropdownOption(
                                            value = entry.bodyId,
                                            label = "${entry.symbol} ${entry.displayName}",
                                            subtitle = entry.coreTheme,
                                            testTag = "acg_ref_${entry.bodyId}",
                                        )
                                    }
                                },
                                onSelect = { refBodyId = it },
                                anchorTestTag = "acg_line_ref_dropdown",
                                compact = true,
                            )
                            val refSpec = HellenisticAndAcgReferenceEngine.acgReferenceFor(refBodyId)
                            val matchedStd = activeAcg.planetaryLines.firstOrNull { it.body.key == refBodyId }
                            val matchedExtra = activeAcg.extraLines.firstOrNull { it.id == refBodyId }
                            val mcStr = matchedStd?.mcLonDeg ?: matchedExtra?.mcLonDeg
                            val icStr = matchedStd?.icLonDeg ?: matchedExtra?.icLonDeg
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${refSpec.symbol} ${refSpec.displayName} — ${refSpec.coreTheme}" +
                                        (if (mcStr != null && icStr != null) " (Your MC ${"%.1f".format(mcStr)}° / IC ${"%.1f".format(icStr)}°)" else ""),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                AcgAngleType.entries.forEach { angle ->
                                    Text(
                                        text = "• ${angle.code} (${angle.fullName}): ${refSpec.angleMeanings[angle].orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }

                            Text("Strongest City ACG Resonances (within 5° orb):", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            activeAcg.cityResonances.filter { it.nearestLines.isNotEmpty() }.take(8).forEach { hit ->
                                Text("• ${hit.city.name}, ${hit.city.country}: ${hit.nearestLines.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            MandalaAstroTab.JYOTISH -> {
                var jyotishBundle by remember {
                    mutableStateOf<Triple<JyotishComparisonReport, PanchangaReport, AshtakavargaReport>?>(null)
                }
                var jyotishSubMode by remember { mutableStateOf("kundli") }
                LaunchedEffect(chart) {
                    jyotishBundle = withContext(Dispatchers.Default) {
                        val j = AstrologyEngine.calculateJyotishComparison(chart, context = context)
                        val p = VedAstroExtensionsEngine.calculatePanchanga(j, chart.birthJdUt, chart.input.utcOffsetMinutes)
                        val sav = VedAstroExtensionsEngine.calculateAshtakavarga(j)
                        Triple(j, p, sav)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Vedic Jyotish & VedAstro Suite", style = MaterialTheme.typography.titleLarge)
                        val activeBundle = jyotishBundle
                        if (activeBundle == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            val (activeJyotish, panchanga, savReport) = activeBundle
                            Text(activeJyotish.nonEquivalenceNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "Ayanamsa: ${"%.4f".format(activeJyotish.ayanamsaDeg)}° · Lagna: ${activeJyotish.ascNakshatra} · Janma Nakshatra: ${activeJyotish.moonNakshatra} Pada ${activeJyotish.moonPada}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            GroupedDropdownSelector(
                                categoryLabel = "Vedic Instrument",
                                selectedValue = jyotishSubMode,
                                options = remember {
                                    listOf(
                                        DropdownOption("kundli", "D1 Kundli Chart & Grahas", "North-Indian diamond Rashi chart, Nakshatras & D9", "Vedic Charts", "jyotish_mode_kundli"),
                                        DropdownOption("panchanga", "Panchanga & Muhurtha", "Vara, Tithi, Nakshatra, Yoga, Karana & Rahu Kaal", "Almanac & Timing", "jyotish_mode_panchanga"),
                                        DropdownOption("ashtakavarga", "Sarva Ashtakavarga (337 Bindus)", "12-sign Bindu strength bar chart & Bhinna breakdown", "Strength Analysis", "jyotish_mode_ashtakavarga"),
                                        DropdownOption("dasha", "Vimshottari Mahadasha", "120-year Moon Nakshatra planetary dasha timeline", "Timing Cycles", "jyotish_mode_dasha"),
                                    )
                                },
                                onSelect = { jyotishSubMode = it },
                                anchorTestTag = "jyotish_view_dropdown",
                                leadingIcon = Icons.Outlined.Public,
                                compact = true,
                            )

                            when (jyotishSubMode) {
                                "kundli" -> {
                                    JyotishKundliCanvas(jyotish = activeJyotish)
                                    activeJyotish.placements.forEach { p ->
                                        Text(
                                            text = "• ${p.symbol} ${p.name}: ${p.rashiSign} (H${p.rashiHouse}) · ${p.nakshatra} P${p.pada} (${p.nakshatraLord}) · D9 ${p.navamshaSign}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                "panchanga" -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text("5-Limb Birth Panchanga", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("1. Vara (Day): ${panchanga.varaName} · Lord ${panchanga.varaLord}", style = MaterialTheme.typography.bodySmall)
                                        Text("2. Tithi: #${panchanga.tithiNumber} ${panchanga.tithiName} (${panchanga.paksha}) · ${panchanga.tithiClass}", style = MaterialTheme.typography.bodySmall)
                                        Text("3. Nakshatra: ${panchanga.nakshatraName} Pada ${panchanga.nakshatraPada} (Lord ${panchanga.nakshatraLord})", style = MaterialTheme.typography.bodySmall)
                                        Text("4. Nitya Yoga: ${panchanga.yogaName} — ${panchanga.yogaQuality}", style = MaterialTheme.typography.bodySmall)
                                        Text("5. Karana: ${panchanga.karanaName}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Muhurtha Daily Windows:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    panchanga.muhurthaWindows.forEach { mw ->
                                        Text("• ${mw.name} (${mw.timeWindow}) · ${mw.quality}: ${mw.guidance}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                "ashtakavarga" -> {
                                    AshtakavargaBarCanvas(report = savReport)
                                    Text(
                                        text = "Peak House/Sign: ${savReport.strongestRashi.rashiName} (${savReport.strongestRashi.savBindus} Bindus) · Lightest: ${savReport.lightestRashi.rashiName} (${savReport.lightestRashi.savBindus} Bindus)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    savReport.entries.forEach { entry ->
                                        val bhinnaStr = entry.bhinnaBreakdown.entries.joinToString(" ") { "${it.key.take(2)}:${it.value}" }
                                        Text("• ${entry.rashiShort} (${entry.savBindus}, ${entry.strengthLabel}): $bhinnaStr", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                else -> {
                                    Text("Vimshottari Mahadasha Timeline (120y Cycle):", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    activeJyotish.dashaTimeline.forEach { d ->
                                        val marker = if (d.isCurrent) " [CURRENT]" else ""
                                        Text(
                                            text = "• ${d.lord}: ${"%.1f".format(d.startYear)} – ${"%.1f".format(d.endYear)} (${"%.1f".format(d.yearsDuration)}y)$marker",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (d.isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MandalaAstroTab.EPHEMERIS_2027 -> {
                var ephemInstant by remember(transitInstant) { mutableStateOf(transitInstant) }
                var transitionFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Channel Bridges, 2 = Sun & Moon
                var extReport by remember { mutableStateOf<ExtendedCyclesReport?>(null) }
                var isLoadingExt by remember { mutableStateOf(true) }

                LaunchedEffect(chart, returnsReferenceYear, ephemInstant) {
                    isLoadingExt = true
                    extReport = withContext(Dispatchers.Default) {
                        CyclesAndEphemerisEngine.computeExtendedCycles(
                            natalChart = chart,
                            referenceYear = returnsReferenceYear,
                            referenceInstant = ephemInstant,
                            context = context,
                            transitionDays = 30,
                        )
                    }
                    isLoadingExt = false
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
                        Text("Anchor Date: ${ephemInstant.toString().take(16)}Z", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { ephemInstant = ephemInstant.minus(7, ChronoUnit.DAYS) }, modifier = Modifier.testTag("ephem_step_m7d")) { Text("-7d") }
                            OutlinedButton(onClick = { ephemInstant = ephemInstant.minus(1, ChronoUnit.DAYS) }) { Text("-1d") }
                            OutlinedButton(onClick = { ephemInstant = Instant.now() }) { Text("Today") }
                            OutlinedButton(onClick = { ephemInstant = ephemInstant.plus(1, ChronoUnit.DAYS) }) { Text("+1d") }
                            OutlinedButton(onClick = { ephemInstant = ephemInstant.plus(7, ChronoUnit.DAYS) }, modifier = Modifier.testTag("ephem_step_p7d")) { Text("+7d") }
                        }

                        if (isLoadingExt && extReport == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        val ext = extReport
                        if (ext != null) {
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

                            Text("30-Day Ephemeris Gate Transitions:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "All (${ext.ephemerisTransitions.size})", 1 to "Channel Bridges", 2 to "Sun & Moon").forEach { (idx, label) ->
                                    FilterChip(
                                        selected = transitionFilter == idx,
                                        onClick = { transitionFilter = idx },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            val shownTransitions = when (transitionFilter) {
                                1 -> ext.ephemerisTransitions.filter { it.completesNatalChannel != null }
                                2 -> ext.ephemerisTransitions.filter { it.body == PlanetBody.SUN || it.body == PlanetBody.MOON }
                                else -> ext.ephemerisTransitions
                            }
                            if (shownTransitions.isEmpty()) {
                                Text("No matching transitions in this 30-day window.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                shownTransitions.take(24).forEach { tr ->
                                    val bridge = tr.completesNatalChannel?.let { " -> BRIDGES $it" } ?: ""
                                    Text("• ${tr.timeUtc.take(16)}Z: ${tr.body.symbol} ${tr.body.displayName} -> G${tr.toGate}.${tr.toLine} C${tr.toColor}.T${tr.toTone} (${tr.signCompact})$bridge", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

