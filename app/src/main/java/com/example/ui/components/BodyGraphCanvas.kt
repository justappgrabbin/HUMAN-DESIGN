package com.example.ui.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ActivationOwner
import com.example.engine.ActivatedGateSummary
import com.example.engine.ArrowDirection
import com.example.engine.CalculatedChart
import com.example.engine.CenterId
import com.example.engine.DefinedChannel
import com.example.engine.HdAssetLoader
import com.example.engine.HumanDesignVariables
import com.example.engine.PlanetaryActivation
import com.example.ui.theme.ActiveGateBadgeFill
import com.example.ui.theme.CenterAjnaFill
import com.example.ui.theme.CenterEgoFill
import com.example.ui.theme.CenterGFill
import com.example.ui.theme.CenterHeadFill
import com.example.ui.theme.CenterRootFill
import com.example.ui.theme.CenterSacralFill
import com.example.ui.theme.CenterSolarPlexusFill
import com.example.ui.theme.CenterSpleenFill
import com.example.ui.theme.CenterThroatFill
import com.example.ui.theme.PersonalityInk
import com.example.ui.theme.TerracottaDesign
import com.example.ui.viewmodel.InspectorTarget
import kotlin.math.hypot

private data class ParsedBodyGraphGeometry(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val gateSpanPath: Path,
    val gatePaths: Map<String, Path>,
    val centerPaths: Map<CenterId, Path>,
    val centerBounds: Map<CenterId, RectF>,
    val gateBadges: Map<Int, Offset>,
)

enum class BodyGraphLayerFilter(val label: String) {
    ALL("All Layers"),
    PERSONALITY("Personality Only"),
    DESIGN("Design Only"),
    INDIVIDUAL("Individual"),
    TRIBAL("Tribal"),
    COLLECTIVE("Collective"),
}

@Composable
fun RaveBodyGraphSection(
    chart: CalculatedChart,
    selectedInspector: InspectorTarget?,
    onSelectInspector: (InspectorTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val geometry = remember(context) {
        val raw = HdAssetLoader.bodyGraphTemplate(context)
        val parser = PathParser()
        val parsedGatePaths = raw.gatePaths.mapValues { (_, d) ->
            runCatching { parser.parsePathString(d).toPath() }.getOrElse { Path() }
        }
        val parsedCenterPaths = CenterId.entries.associateWith { cid ->
            val d = raw.centerPaths[cid.svgKey].orEmpty()
            runCatching { parser.parsePathString(d).toPath() }.getOrElse { Path() }
        }
        val centerBounds = parsedCenterPaths.mapValues { (_, path) ->
            val rect = RectF()
            @Suppress("DEPRECATION")
            path.asAndroidPath().computeBounds(rect, true)
            rect
        }
        ParsedBodyGraphGeometry(
            viewBoxWidth = raw.viewBoxWidth,
            viewBoxHeight = raw.viewBoxHeight,
            gateSpanPath = runCatching { parser.parsePathString(raw.gateSpanPath).toPath() }.getOrElse { Path() },
            gatePaths = parsedGatePaths,
            centerPaths = parsedCenterPaths,
            centerBounds = centerBounds,
            gateBadges = raw.gateBadges.mapValues { (_, b) -> Offset(b.cx, b.cy) },
        )
    }

    var showSubstructure by remember { mutableStateOf(false) }
    var layerFilter by remember { mutableStateOf(BodyGraphLayerFilter.ALL) }

    val highlightedGates = remember(chart, layerFilter) {
        when (layerFilter) {
            BodyGraphLayerFilter.ALL -> chart.allActivatedGateNumbers
            BodyGraphLayerFilter.PERSONALITY -> chart.personalityActivations.map { it.gate }.toSet()
            BodyGraphLayerFilter.DESIGN -> chart.designActivations.map { it.gate }.toSet()
            BodyGraphLayerFilter.INDIVIDUAL -> chart.definedChannels
                .filter { it.circuitGroup.equals("Individual", ignoreCase = true) }
                .flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
            BodyGraphLayerFilter.TRIBAL -> chart.definedChannels
                .filter { it.circuitGroup.equals("Tribal", ignoreCase = true) }
                .flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
            BodyGraphLayerFilter.COLLECTIVE -> chart.definedChannels
                .filter { it.circuitGroup.equals("Collective", ignoreCase = true) }
                .flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GroupedDropdownSelector(
            categoryLabel = "Circuit & Layer Filter",
            selectedValue = layerFilter,
            options = remember {
                BodyGraphLayerFilter.entries.map { filter ->
                    val group = when (filter) {
                        BodyGraphLayerFilter.ALL,
                        BodyGraphLayerFilter.PERSONALITY,
                        BodyGraphLayerFilter.DESIGN -> "Definition Source"
                        BodyGraphLayerFilter.INDIVIDUAL,
                        BodyGraphLayerFilter.TRIBAL,
                        BodyGraphLayerFilter.COLLECTIVE -> "Circuitry Group"
                    }
                    DropdownOption(
                        value = filter,
                        label = filter.label,
                        category = group,
                        testTag = "bg_layer_filter_${filter.name.lowercase()}",
                    )
                }
            },
            onSelect = { layerFilter = it },
            anchorTestTag = "bg_layer_filter_dropdown",
            leadingIcon = Icons.Outlined.FilterList,
            compact = true,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VariablesCrownFrame(
                    variables = chart.variables,
                    showSubstructure = showSubstructure,
                    onToggleSubstructure = { showSubstructure = !showSubstructure },
                    onTapArrow = { code -> onSelectInspector(InspectorTarget.Variable(code)) },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Left column: Unconscious Design (Red)
                    PlanetaryColumn(
                        title = "DESIGN",
                        headerColor = TerracottaDesign,
                        activations = chart.designActivations,
                        isDesign = true,
                        showSubstructure = showSubstructure,
                        onTapActivation = { act ->
                            onSelectInspector(InspectorTarget.Activation("Design (Red)", act))
                        },
                        modifier = Modifier.weight(0.23f),
                    )

                    // Centerpiece: Authentic SVG Rave BodyGraph Canvas
                    BodyGraphCanvas(
                        geometry = geometry,
                        chart = chart,
                        layerFilter = layerFilter,
                        highlightedGates = highlightedGates,
                        selectedInspector = selectedInspector,
                        onSelectInspector = onSelectInspector,
                        modifier = Modifier
                            .weight(0.54f)
                            .padding(horizontal = 2.dp),
                    )

                    // Right column: Conscious Personality (Black)
                    PlanetaryColumn(
                        title = "PERSONALITY",
                        headerColor = MaterialTheme.colorScheme.onSurface,
                        activations = chart.personalityActivations,
                        isDesign = false,
                        showSubstructure = showSubstructure,
                        onTapActivation = { act ->
                            onSelectInspector(InspectorTarget.Activation("Personality (Black)", act))
                        },
                        modifier = Modifier.weight(0.23f),
                    )
                }

                // Legend + interactive hint
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendChip(color = TerracottaDesign, label = "Design")
                        LegendChip(color = MaterialTheme.colorScheme.onSurface, label = "Personality")
                        LegendChip(color = TerracottaDesign, secondaryColor = MaterialTheme.colorScheme.onSurface, label = "Dual")
                    }
                    Text(
                        text = "Tap arrow, center, gate, or planet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    secondaryColor: Color? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (secondaryColor == null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        } else {
            Row(modifier = Modifier.size(10.dp, 8.dp).clip(CircleShape)) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(color))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(secondaryColor))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VariablesCrownFrame(
    variables: HumanDesignVariables,
    showSubstructure: Boolean,
    onToggleSubstructure: () -> Unit,
    onTapArrow: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Traditional Left Crown: Unconscious Design (D top, E bottom)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VariableArrowPill(
                    shortCode = "D",
                    glyph = variables.determination.direction.arrowGlyph(),
                    subtitle = "Brain · C${variables.determination.color}.T${variables.determination.tone}",
                    isDesign = true,
                    onClick = { onTapArrow("D") },
                    modifier = Modifier.fillMaxWidth(),
                )
                VariableArrowPill(
                    shortCode = "E",
                    glyph = variables.environment.direction.arrowGlyph(),
                    subtitle = "Env · C${variables.environment.color}.T${variables.environment.tone}",
                    isDesign = true,
                    onClick = { onTapArrow("E") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Central Crown Hub: 4-Arrow code + C·T·B toggle
            Column(
                modifier = Modifier.weight(0.95f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "VARIABLES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = variables.code,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.small)
                        .clickable { onToggleSubstructure() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("variables_banner_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (showSubstructure) "Hide C·T·B" else "Show C·T·B",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            // Traditional Right Crown: Conscious Personality (P top, M bottom)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VariableArrowPill(
                    shortCode = "P",
                    glyph = variables.perspective.direction.arrowGlyph(),
                    subtitle = "View · C${variables.perspective.color}.T${variables.perspective.tone}",
                    isDesign = false,
                    onClick = { onTapArrow("P") },
                    modifier = Modifier.fillMaxWidth(),
                )
                VariableArrowPill(
                    shortCode = "M",
                    glyph = variables.motivation.direction.arrowGlyph(),
                    subtitle = "Mind · C${variables.motivation.color}.T${variables.motivation.tone}",
                    isDesign = false,
                    onClick = { onTapArrow("M") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun VariableArrowPill(
    shortCode: String,
    glyph: String,
    subtitle: String,
    isDesign: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, if (isDesign) TerracottaDesign.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("variable_arrow_$shortCode"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "$shortCode $glyph",
                style = MaterialTheme.typography.titleSmall,
                color = if (isDesign) TerracottaDesign else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun ArrowDirection.arrowGlyph(): String = if (this == ArrowDirection.L) "\u2190" else "\u2192"

@Composable
private fun PlanetaryColumn(
    title: String,
    headerColor: Color,
    activations: List<PlanetaryActivation>,
    isDesign: Boolean,
    showSubstructure: Boolean,
    onTapActivation: (PlanetaryActivation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = headerColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        )
        activations.forEach { act ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable { onTapActivation(act) }
                    .padding(horizontal = 3.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isDesign) Arrangement.Start else Arrangement.End,
            ) {
                if (isDesign) {
                    Text(
                        text = act.body.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = TerracottaDesign,
                        modifier = Modifier.width(14.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildString {
                                append(act.gateLine)
                                if (act.retrograde) append("℞")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = TerracottaDesign,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (showSubstructure) {
                            Text(
                                text = "C${act.color}·T${act.tone}·B${act.base}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = TerracottaDesign.copy(alpha = 0.8f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Text(
                            text = buildString {
                                append(act.gateLine)
                                if (act.retrograde) append("℞")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (showSubstructure) {
                            Text(
                                text = "C${act.color}·T${act.tone}·B${act.base}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = act.body.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyGraphCanvas(
    geometry: ParsedBodyGraphGeometry,
    chart: CalculatedChart,
    layerFilter: BodyGraphLayerFilter,
    highlightedGates: Set<Int>,
    selectedInspector: InspectorTarget?,
    onSelectInspector: (InspectorTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val activeBadgeFontSize = remember(density) { with(density) { 20.5f.toSp() } }
    val inactiveBadgeFontSize = remember(density) { with(density) { 16.5f.toSp() } }
    val textMeasurer = rememberTextMeasurer(cacheSize = 128)
    val strokeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val undefinedStrokeColor = MaterialTheme.colorScheme.outline
    val undefinedFillColor = MaterialTheme.colorScheme.surfaceVariant
    val inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val activeBadgeFillColor = MaterialTheme.colorScheme.background
    val channelBadgeFillColor = MaterialTheme.colorScheme.surface
    val inactiveBadgeFillColor = MaterialTheme.colorScheme.surfaceVariant
    val activeNumeralColor = MaterialTheme.colorScheme.onSurface
    val inactiveNumeralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val personalityColor = MaterialTheme.colorScheme.onSurface
    val selectedOutlineColor = MaterialTheme.colorScheme.primary
    val gateMap = remember(chart) { chart.gateMap }
    val definedCenterSet = remember(chart) { chart.definedCenters.toSet() }
    val definedChannelSet = remember(chart) { chart.definedChannels }
    val activeBadgeKeys = remember(highlightedGates) { highlightedGates }
    val activeChannelGates = remember(chart, layerFilter) {
        chart.definedChannels
            .filter { ch ->
                when (layerFilter) {
                    BodyGraphLayerFilter.INDIVIDUAL -> ch.circuitGroup.equals("Individual", ignoreCase = true)
                    BodyGraphLayerFilter.TRIBAL -> ch.circuitGroup.equals("Tribal", ignoreCase = true)
                    BodyGraphLayerFilter.COLLECTIVE -> ch.circuitGroup.equals("Collective", ignoreCase = true)
                    else -> true
                }
            }
            .flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
    }

    val aspect = geometry.viewBoxWidth / geometry.viewBoxHeight

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .pointerInput(chart, geometry) {
                detectTapGestures { offset ->
                    if (geometry.viewBoxWidth <= 0f || geometry.viewBoxHeight <= 0f || size.width <= 0 || size.height <= 0) {
                        return@detectTapGestures
                    }
                    val scaleX = size.width / geometry.viewBoxWidth
                    val scaleY = size.height / geometry.viewBoxHeight
                    val scale = minOf(scaleX, scaleY)
                    if (scale <= 0f || !scale.isFinite()) return@detectTapGestures
                    val dx = (size.width - geometry.viewBoxWidth * scale) / 2f
                    val dy = (size.height - geometry.viewBoxHeight * scale) / 2f
                    val vx = (offset.x - dx) / scale
                    val vy = (offset.y - dy) / scale

                    // 1) Check nearest activated or any gate badge within generous tap radius
                    val nearestBadge = geometry.gateBadges.entries
                        .minByOrNull { (_, pos) -> hypot(vx - pos.x, vy - pos.y) }
                    if (nearestBadge != null && hypot(vx - nearestBadge.value.x, vy - nearestBadge.value.y) <= 28f) {
                        val summary = gateMap[nearestBadge.key]
                        if (summary != null) {
                            onSelectInspector(InspectorTarget.Gate(summary))
                        } else {
                            onSelectInspector(InspectorTarget.RawGate(nearestBadge.key))
                        }
                        return@detectTapGestures
                    }

                    // 2) Check Center bounds
                    val tappedCenter = geometry.centerBounds.entries
                        .firstOrNull { (_, rect) -> rect.contains(vx, vy) }
                        ?.key
                    if (tappedCenter != null) {
                        onSelectInspector(InspectorTarget.Center(tappedCenter))
                        return@detectTapGestures
                    }

                    // 3) Fallback: nearest defined channel midpoint
                    val nearestChannel = definedChannelSet.minByOrNull { ch ->
                        val p1 = geometry.gateBadges[ch.gates.first]
                        val p2 = geometry.gateBadges[ch.gates.second]
                        if (p1 == null || p2 == null) Float.MAX_VALUE
                        else hypot(vx - (p1.x + p2.x) / 2f, vy - (p1.y + p2.y) / 2f)
                    }
                    if (nearestChannel != null) {
                        val p1 = geometry.gateBadges[nearestChannel.gates.first]
                        val p2 = geometry.gateBadges[nearestChannel.gates.second]
                        if (p1 != null && p2 != null && hypot(vx - (p1.x + p2.x) / 2f, vy - (p1.y + p2.y) / 2f) <= 75f) {
                            onSelectInspector(InspectorTarget.Channel(nearestChannel))
                        }
                    }
                }
            }
            .testTag("bodygraph_canvas"),
    ) {
        if (size.width <= 1f || size.height <= 1f || geometry.viewBoxWidth <= 0f || geometry.viewBoxHeight <= 0f) {
            return@Canvas
        }
        val scaleX = size.width / geometry.viewBoxWidth
        val scaleY = size.height / geometry.viewBoxHeight
        val scale = minOf(scaleX, scaleY)
        if (scale <= 0f || !scale.isFinite()) return@Canvas
        val dx = (size.width - geometry.viewBoxWidth * scale) / 2f
        val dy = (size.height - geometry.viewBoxHeight * scale) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // Layer 1: All inactive gate tracks
            drawPath(path = geometry.gateSpanPath, color = inactiveTrackColor)
            geometry.gatePaths.values.forEach { path ->
                drawPath(path = path, color = inactiveTrackColor)
            }

            // Layer 2: Special 10-20-34-57 Integration bridge connectors
            if (layerFilter == BodyGraphLayerFilter.ALL || layerFilter == BodyGraphLayerFilter.INDIVIDUAL) {
                drawIntegrationConnectors(geometry, gateMap, personalityColor)
            }

            // Layer 3: Activated gate tracks filtered by layer/circuit
            gateMap.forEach { (gateNum, summary) ->
                if (!highlightedGates.contains(gateNum)) return@forEach
                val path = geometry.gatePaths["Gate$gateNum"] ?: return@forEach
                val effectiveOwner = when (layerFilter) {
                    BodyGraphLayerFilter.PERSONALITY -> ActivationOwner.PERSONALITY
                    BodyGraphLayerFilter.DESIGN -> ActivationOwner.DESIGN
                    else -> summary.owner
                }
                drawActivatedGatePath(path = path, owner = effectiveOwner, personalityColor = personalityColor)
            }

            // Highlight selected channel gates
            if (selectedInspector is InspectorTarget.Channel) {
                listOf(selectedInspector.channel.gates.first, selectedInspector.channel.gates.second).forEach { g ->
                    geometry.gatePaths["Gate$g"]?.let { path ->
                        drawPath(path = path, color = selectedOutlineColor, style = Stroke(width = 6f))
                    }
                }
            }

            // Layer 4: 9 Centers
            CenterId.entries.forEach { centerId ->
                val path = geometry.centerPaths[centerId] ?: return@forEach
                val isDefined = definedCenterSet.contains(centerId)
                val fill = if (isDefined) definedCenterColor(centerId) else undefinedFillColor
                drawPath(path = path, color = fill)
                val isSelected = selectedInspector is InspectorTarget.Center && selectedInspector.centerId == centerId
                drawPath(
                    path = path,
                    color = when {
                        isSelected -> selectedOutlineColor
                        isDefined -> strokeColor
                        else -> undefinedStrokeColor
                    },
                    style = Stroke(width = if (isSelected) 7f else if (isDefined) 3.2f else 2.2f),
                )
            }

            // Layer 5: 64 Gate Badges & Crisp Numerals
            drawGateBadges(
                geometry = geometry,
                gateMap = gateMap,
                activeBadgeKeys = activeBadgeKeys,
                activeChannelGates = activeChannelGates,
                selectedInspector = selectedInspector,
                textMeasurer = textMeasurer,
                activeFontSize = activeBadgeFontSize,
                inactiveFontSize = inactiveBadgeFontSize,
                highlightColor = selectedOutlineColor,
                personalityColor = personalityColor,
                activeBadgeFillColor = activeBadgeFillColor,
                channelBadgeFillColor = channelBadgeFillColor,
                inactiveBadgeFillColor = inactiveBadgeFillColor,
                activeNumeralColor = activeNumeralColor,
                inactiveNumeralColor = inactiveNumeralColor,
            )
        }
    }
}

private fun DrawScope.drawIntegrationConnectors(
    geometry: ParsedBodyGraphGeometry,
    gateMap: Map<Int, ActivatedGateSummary>,
    personalityColor: Color,
) {
    // GateSpan joins 10/20/34/57 fork
    val spanOwners = listOfNotNull(gateMap[20]?.owner, gateMap[57]?.owner, gateMap[34]?.owner, gateMap[10]?.owner)
    if (gateMap.containsKey(20) && gateMap.containsKey(57)) {
        val owner = combineOwners(gateMap.getValue(20).owner, gateMap.getValue(57).owner)
        drawActivatedGatePath(geometry.gateSpanPath, owner, personalityColor)
    }
    if (gateMap.containsKey(10)) {
        geometry.gatePaths["GateConnect10"]?.let { p ->
            drawActivatedGatePath(p, gateMap.getValue(10).owner, personalityColor)
        }
    }
    if (gateMap.containsKey(34) && (gateMap.containsKey(57) || gateMap.containsKey(20) || gateMap.containsKey(10))) {
        geometry.gatePaths["GateConnect34"]?.let { p ->
            drawActivatedGatePath(p, gateMap.getValue(34).owner, personalityColor)
        }
    }
    if (spanOwners.size >= 2 && (gateMap.containsKey(10) || gateMap.containsKey(34)) && gateMap.containsKey(57)) {
        val lead = gateMap[10]?.owner ?: gateMap[34]?.owner ?: spanOwners.first()
        drawActivatedGatePath(geometry.gateSpanPath, lead, personalityColor)
    }
}

private fun combineOwners(a: ActivationOwner, b: ActivationOwner): ActivationOwner =
    if (a == b) a else ActivationOwner.BOTH

private fun DrawScope.drawActivatedGatePath(path: Path, owner: ActivationOwner, personalityColor: Color) {
    when (owner) {
        ActivationOwner.PERSONALITY -> drawPath(path = path, color = personalityColor)
        ActivationOwner.DESIGN -> drawPath(path = path, color = TerracottaDesign)
        ActivationOwner.BOTH -> {
            val bounds = RectF()
            @Suppress("DEPRECATION")
            path.asAndroidPath().computeBounds(bounds, true)
            if (bounds.isEmpty || bounds.width() <= 0f || bounds.height() <= 0f) {
                drawPath(path = path, color = TerracottaDesign)
                return
            }
            clipPath(path) {
                drawRect(color = TerracottaDesign)
                val step = 18f
                val safeSpan = (bounds.height() + bounds.width() + 80f).coerceIn(1f, 4000f)
                var offset = -safeSpan
                while (offset < safeSpan) {
                    drawLine(
                        color = personalityColor,
                        start = Offset(bounds.left + offset, bounds.top - 20f),
                        end = Offset(bounds.left + offset - bounds.height() - 40f, bounds.bottom + 20f),
                        strokeWidth = 9f,
                    )
                    offset += step
                }
            }
        }
    }
}

private fun DrawScope.drawGateBadges(
    geometry: ParsedBodyGraphGeometry,
    gateMap: Map<Int, ActivatedGateSummary>,
    activeBadgeKeys: Set<Int>,
    activeChannelGates: Set<Int>,
    selectedInspector: InspectorTarget?,
    textMeasurer: TextMeasurer,
    activeFontSize: TextUnit,
    inactiveFontSize: TextUnit,
    highlightColor: Color,
    personalityColor: Color,
    activeBadgeFillColor: Color,
    channelBadgeFillColor: Color,
    inactiveBadgeFillColor: Color,
    activeNumeralColor: Color,
    inactiveNumeralColor: Color,
) {
    val activeStyle = TextStyle(
        color = activeNumeralColor,
        fontSize = activeFontSize,
        fontWeight = FontWeight.Bold,
    )
    val inactiveStyle = TextStyle(
        color = inactiveNumeralColor,
        fontSize = inactiveFontSize,
        fontWeight = FontWeight.Medium,
    )

    geometry.gateBadges.forEach { (gateNum, pos) ->
        val summary = gateMap[gateNum]
        val isActivated = activeBadgeKeys.contains(gateNum)
        val isInChannel = activeChannelGates.contains(gateNum)
        val isSelected = selectedInspector is InspectorTarget.Gate && selectedInspector.gate.gate == gateNum

        if (isActivated) {
            drawCircle(
                color = if (isInChannel) channelBadgeFillColor else activeBadgeFillColor,
                radius = 16.5f,
                center = pos,
            )
            val ringColor = when {
                isSelected -> highlightColor
                summary?.owner == ActivationOwner.DESIGN -> TerracottaDesign
                summary?.owner == ActivationOwner.PERSONALITY -> personalityColor
                else -> TerracottaDesign
            }
            drawCircle(
                color = ringColor,
                radius = 16.5f,
                center = pos,
                style = Stroke(width = if (isSelected) 4.5f else 2.8f),
            )
            if (summary?.owner == ActivationOwner.BOTH && !isSelected) {
                drawArc(
                    color = personalityColor,
                    startAngle = -45f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(pos.x - 16.5f, pos.y - 16.5f),
                    size = androidx.compose.ui.geometry.Size(33f, 33f),
                    style = Stroke(width = 2.8f),
                )
            }
        } else {
            drawCircle(
                color = inactiveBadgeFillColor.copy(alpha = 0.9f),
                radius = 13.5f,
                center = pos,
            )
        }

        val layout = textMeasurer.measure(
            text = gateNum.toString(),
            style = if (isActivated) activeStyle else inactiveStyle,
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                pos.x - layout.size.width / 2f,
                pos.y - layout.size.height / 2f,
            ),
        )
    }
}

fun definedCenterColor(centerId: CenterId): Color = when (centerId) {
    CenterId.HEAD -> CenterHeadFill
    CenterId.AJNA -> CenterAjnaFill
    CenterId.THROAT -> CenterThroatFill
    CenterId.G -> CenterGFill
    CenterId.HEART -> CenterEgoFill
    CenterId.SPLEEN -> CenterSpleenFill
    CenterId.SOLAR_PLEXUS -> CenterSolarPlexusFill
    CenterId.SACRAL -> CenterSacralFill
    CenterId.ROOT -> CenterRootFill
}
