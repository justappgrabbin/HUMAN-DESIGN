package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.engine.AstroPointPlacement
import com.example.engine.AstrologyWheelReport
import com.example.engine.CalculatedChart
import com.example.engine.EphemerisEngine
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HdConstantsBundle
import com.example.engine.TransitOverlayResult
import com.example.ui.theme.PersonalityInk
import com.example.ui.theme.TerracottaDesign
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val ZODIAC_GLYPHS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
private val ZODIAC_SHORT = listOf("Ari", "Tau", "Gem", "Can", "Leo", "Vir", "Lib", "Sco", "Sag", "Cap", "Aqu", "Pis")
private val AMINO_BAND_COLORS = listOf(
    Color(0xFF0EA5E9),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEF4444),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
)

/**
 * Interactive Circular Rave Mandala (360° Zodiac, 12 Signs, 64 Hexagrams & 6 Lines,
 * 4 Quarters, 16 Godheads, Personality/Design/Transit activations, optional Codon/Amino-Acid band).
 * Gate 41.1 begins at 302°00'00" ecliptic longitude, advancing counterclockwise.
 */
@Composable
fun InteractiveRaveMandalaCanvas(
    chart: CalculatedChart,
    constants: HdConstantsBundle,
    transitOverlay: TransitOverlayResult?,
    showTransits: Boolean,
    showGodheads: Boolean,
    selectedGate: Int?,
    onSelectSector: (gate: Int, line: Int) -> Unit,
    modifier: Modifier = Modifier,
    showSubLayers: Boolean = true,
    selectedLine: Int? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 128)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVarColor = MaterialTheme.colorScheme.surfaceVariant
    val inkColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val activatedGates = chart.allActivatedGateNumbers
    val transitGates = if (showTransits) transitOverlay?.transitGates?.toSet().orEmpty() else emptySet()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(chart, constants) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val r = hypot(dx, dy)
                    val maxR = min(cx, cy)
                    if (maxR <= 1f || r < maxR * 0.20f || r > maxR * 0.99f) return@detectTapGestures

                    val screenDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                    val lonDeg = EphemerisEngine.mod360(180.0 - screenDeg)
                    val shifted = EphemerisEngine.mod360(lonDeg - 302.0)
                    val gateIdx = (floor(shifted / 5.625).toInt()).coerceIn(0, 63)
                    val rem = shifted - gateIdx * 5.625
                    val line = (floor(rem / (5.625 / 6.0)).toInt() + 1).coerceIn(1, 6)
                    val gate = constants.raveMandalaOrder[gateIdx]
                    onSelectSector(gate, line)
                }
            }
            .testTag("rave_mandala_canvas"),
    ) {
        if (size.width <= 24f || size.height <= 24f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy) * 0.96f
        if (maxR <= 12f) return@Canvas

        val rOuter = maxR
        val rCodonRim = if (showSubLayers) maxR * 0.94f else rOuter
        val rHexOuter = if (showSubLayers) maxR * 0.85f else maxR * 0.87f
        val rHexInner = maxR * 0.67f
        val rZodiacInner = maxR * 0.55f
        val rGodheadInner = if (showGodheads) maxR * 0.42f else rZodiacInner
        val rCenter = maxR * 0.24f

        val gateFontSize = with(density) { (maxR * 0.050f).coerceAtLeast(8f).toSp() }
        val gateSelectedFontSize = with(density) { (maxR * 0.058f).coerceAtLeast(9f).toSp() }
        val signFontSize = with(density) { (maxR * 0.072f).coerceAtLeast(11f).toSp() }
        val godheadFontSize = with(density) { (maxR * 0.042f).coerceAtLeast(7f).toSp() }
        val centerFontSize = with(density) { (maxR * 0.085f).coerceAtLeast(12f).toSp() }

        fun lonToScreenRad(lonDeg: Double): Double = ((180.0 - lonDeg) * PI / 180.0)

        fun polar(r: Float, lonDeg: Double): Offset {
            val a = lonToScreenRad(lonDeg)
            return Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }

        // Background disks
        drawCircle(color = surfaceColor, radius = rOuter, center = Offset(cx, cy))
        drawCircle(color = surfaceVarColor, radius = rHexOuter, center = Offset(cx, cy))
        drawCircle(color = surfaceColor, radius = rZodiacInner, center = Offset(cx, cy))

        // 1) 64 Gate wedges (5.625° each starting at 302° CCW)
        val gateStep = 360.0 / 64.0
        for (idx in 0 until 64) {
            val gate = constants.raveMandalaOrder[idx]
            val startLon = EphemerisEngine.mod360(302.0 + idx * gateStep)
            val midLon = EphemerisEngine.mod360(startLon + gateStep * 0.5)
            val isSelected = selectedGate == gate
            val isActivated = activatedGates.contains(gate)
            val isTransit = transitGates.contains(gate)

            val startAngleScreen = (180.0 - (startLon + gateStep)).toFloat()
            if (isSelected || isActivated || isTransit) {
                val fill = when {
                    isSelected -> primaryColor.copy(alpha = 0.42f)
                    isActivated -> tertiaryColor.copy(alpha = 0.25f)
                    else -> secondaryColor.copy(alpha = 0.18f)
                }
                drawArc(
                    color = fill,
                    startAngle = startAngleScreen,
                    sweepAngle = gateStep.toFloat(),
                    useCenter = true,
                    topLeft = Offset(cx - rOuter, cy - rOuter),
                    size = Size(rOuter * 2f, rOuter * 2f),
                )
            }

            // Optional outer Amino-Acid / Codon-Ring micro-arc layer
            if (showSubLayers) {
                val aminoIdx = (GeneticCodonCatalog.forGate(gate).aminoAcid.hashCode() and 0x7fffffff) % AMINO_BAND_COLORS.size
                drawArc(
                    color = AMINO_BAND_COLORS[aminoIdx].copy(alpha = if (isSelected || isActivated) 0.85f else 0.38f),
                    startAngle = startAngleScreen,
                    sweepAngle = gateStep.toFloat(),
                    useCenter = false,
                    topLeft = Offset(cx - (rOuter + rCodonRim) / 2f, cy - (rOuter + rCodonRim) / 2f),
                    size = Size(rOuter + rCodonRim, rOuter + rCodonRim),
                    style = Stroke(width = (rOuter - rCodonRim).coerceAtLeast(3f)),
                )
            }

            // Sector boundary tick
            drawLine(
                color = outlineColor.copy(alpha = 0.65f),
                start = polar(rHexInner, startLon),
                end = polar(rOuter, startLon),
                strokeWidth = if (idx % 4 == 0) 2.2f else 1f,
            )

            // 6 Line subdivisions inside outer ring (+ selected line highlight)
            val lineSpan = gateStep / 6.0
            for (ln in 0 until 6) {
                val subLon = startLon + ln * lineSpan
                if (ln > 0) {
                    drawLine(
                        color = outlineColor.copy(alpha = 0.28f),
                        start = polar(rHexOuter, subLon),
                        end = polar(rCodonRim, subLon),
                        strokeWidth = 0.8f,
                    )
                }
                if (isSelected && selectedLine == ln + 1) {
                    val lineStartScreen = (180.0 - (subLon + lineSpan)).toFloat()
                    drawArc(
                        color = primaryColor.copy(alpha = 0.72f),
                        startAngle = lineStartScreen,
                        sweepAngle = lineSpan.toFloat(),
                        useCenter = false,
                        topLeft = Offset(cx - (rCodonRim + rHexOuter) / 2f, cy - (rCodonRim + rHexOuter) / 2f),
                        size = Size(rCodonRim + rHexOuter, rCodonRim + rHexOuter),
                        style = Stroke(width = (rCodonRim - rHexOuter).coerceAtLeast(4f)),
                    )
                }
            }

            // Gate numeral
            val txtPos = polar((rHexOuter + rHexInner) * 0.5f, midLon)
            val lbl = textMeasurer.measure(
                text = gate.toString(),
                style = TextStyle(
                    color = if (isSelected) primaryColor else if (isActivated) inkColor else mutedColor,
                    fontSize = if (isSelected || isActivated) gateSelectedFontSize else gateFontSize,
                    fontWeight = if (isSelected || isActivated) FontWeight.Bold else FontWeight.Normal,
                ),
            )
            drawText(
                textLayoutResult = lbl,
                topLeft = Offset(txtPos.x - lbl.size.width / 2f, txtPos.y - lbl.size.height / 2f),
            )
        }

        // 2) 12 Zodiac Sign sectors (0°, 30°, ...)
        for (s in 0 until 12) {
            val sLon = s * 30.0
            drawLine(
                color = outlineColor,
                start = polar(rZodiacInner, sLon),
                end = polar(rHexInner, sLon),
                strokeWidth = 1.6f,
            )
            val pos = polar((rZodiacInner + rHexInner) * 0.5f, sLon + 15.0)
            val signLayout = textMeasurer.measure(
                text = ZODIAC_GLYPHS[s],
                style = TextStyle(color = inkColor, fontSize = signFontSize, fontWeight = FontWeight.SemiBold),
            )
            drawText(
                textLayoutResult = signLayout,
                topLeft = Offset(pos.x - signLayout.size.width / 2f, pos.y - signLayout.size.height / 2f),
            )
        }

        // 3) 4 Quarters + Optional 16 Godhead divisions
        val quarterOffsets = listOf(313.25 to "Init.", 43.25 to "Civil.", 133.25 to "Dual.", 223.25 to "Mut.")
        if (showGodheads) {
            for (idx in 0 until 16) {
                val startLon = EphemerisEngine.mod360(313.25 + idx * 22.5)
                drawLine(
                    color = primaryColor.copy(alpha = 0.45f),
                    start = polar(rGodheadInner, startLon),
                    end = polar(rZodiacInner, startLon),
                    strokeWidth = if (idx % 4 == 0) 2.6f else 1.1f,
                )
                val mid = startLon + 11.25
                val god = GeneticCodonCatalog.GODHEADS[idx]
                val p = polar((rGodheadInner + rZodiacInner) * 0.5f, mid)
                val layout = textMeasurer.measure(
                    text = god.name.take(3),
                    style = TextStyle(color = mutedColor, fontSize = godheadFontSize, fontWeight = FontWeight.Medium),
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f),
                )
            }
        } else {
            quarterOffsets.forEach { (qLon, _) ->
                drawLine(
                    color = primaryColor.copy(alpha = 0.5f),
                    start = polar(rCenter, qLon),
                    end = polar(rZodiacInner, qLon),
                    strokeWidth = 2f,
                )
            }
        }

        // Ring borders
        listOf(rOuter, rCodonRim, rHexOuter, rHexInner, rZodiacInner, rGodheadInner, rCenter).distinct().forEach { rad ->
            drawCircle(color = outlineColor, radius = rad, center = Offset(cx, cy), style = Stroke(1.5f))
        }

        // 4) Design (Terracotta), Personality (Ink) & Transit (Secondary) planet markers
        val markerR = (maxR * 0.015f).coerceAtLeast(3.5f)
        chart.designActivations.forEach { act ->
            val p = polar(rHexOuter - markerR * 1.4f, act.lonDeg)
            drawCircle(color = TerracottaDesign, radius = markerR, center = p)
        }
        chart.personalityActivations.forEach { act ->
            val p = polar(rCodonRim - markerR * 1.6f, act.lonDeg)
            drawCircle(color = PersonalityInk, radius = markerR * 1.05f, center = p)
            drawCircle(color = outlineColor, radius = markerR * 1.05f, center = p, style = Stroke(1f))
        }
        if (showTransits && transitOverlay != null) {
            transitOverlay.transitActivations.forEach { act ->
                val p = polar(rZodiacInner + markerR * 1.5f, act.lonDeg)
                drawCircle(color = secondaryColor, radius = markerR * 0.9f, center = p)
            }
        }

        // Center hub label
        drawCircle(color = surfaceVarColor, radius = (rCenter - 2f).coerceAtLeast(1f), center = Offset(cx, cy))
        val centerTxt = selectedGate?.let { g ->
            if (selectedLine != null) "$g.$selectedLine" else "Gate $g"
        } ?: "Mandala"
        val cLayout = textMeasurer.measure(
            text = centerTxt,
            style = TextStyle(color = primaryColor, fontSize = centerFontSize, fontWeight = FontWeight.Bold),
        )
        drawText(
            textLayoutResult = cLayout,
            topLeft = Offset(cx - cLayout.size.width / 2f, cy - cLayout.size.height / 2f),
        )
    }
}

/**
 * Interactive Western Astrology Chart Wheel Canvas showing Zodiac Signs, 12 House Cusps,
 * Asc/Desc & MC/IC axes, Planetary points, interior Aspect Chords, and tap-to-inspect points.
 */
@Composable
fun InteractiveAstrologyWheelCanvas(
    report: AstrologyWheelReport,
    modifier: Modifier = Modifier,
    selectedPointId: String? = null,
    onSelectPoint: (AstroPointPlacement) -> Unit = {},
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVarColor = MaterialTheme.colorScheme.surfaceVariant
    val inkColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val placementsForMarkers = remember(report) {
        report.placements.filter { it.id != "Ascendant" && it.id != "Midheaven" }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(report) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = min(cx, cy) * 0.96f
                    if (maxR <= 12f) return@detectTapGestures

                    val rPlanetRing = maxR * 0.68f
                    val ascRef = report.ascendantDeg
                    fun polarPoint(r: Float, lonDeg: Double): Offset {
                        val rel = EphemerisEngine.mod360(lonDeg - ascRef)
                        val a = (180.0 - rel) * PI / 180.0
                        return Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
                    }

                    val candidates = mutableListOf<Pair<AstroPointPlacement, Offset>>()
                    placementsForMarkers.forEachIndexed { idx, pt ->
                        val radialJitter = if (idx % 2 == 0) rPlanetRing else rPlanetRing - maxR * 0.08f
                        candidates += pt to polarPoint(radialJitter, pt.lonDeg)
                    }
                    report.placements.filter { it.id == "Ascendant" || it.id == "Midheaven" }.forEach { anglePt ->
                        candidates += anglePt to polarPoint(maxR * 0.80f, anglePt.lonDeg)
                    }

                    val tapRadius = maxR * 0.14f
                    val hit = candidates
                        .minByOrNull { (_, p) -> hypot(offset.x - p.x, offset.y - p.y) }
                    if (hit != null && hypot(offset.x - hit.second.x, offset.y - hit.second.y) <= tapRadius) {
                        onSelectPoint(hit.first)
                    }
                }
            }
            .testTag("astrology_wheel_canvas"),
    ) {
        if (size.width <= 24f || size.height <= 24f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy) * 0.96f
        if (maxR <= 12f) return@Canvas

        val rOuter = maxR
        val rSignInner = maxR * 0.83f
        val rPlanetRing = maxR * 0.68f
        val rHouseInner = maxR * 0.46f

        val signFontSize = with(density) { (maxR * 0.056f).coerceAtLeast(8f).toSp() }
        val houseFontSize = with(density) { (maxR * 0.052f).coerceAtLeast(8f).toSp() }
        val planetFontSize = with(density) { (maxR * 0.072f).coerceAtLeast(10f).toSp() }
        val angleFontSize = with(density) { (maxR * 0.052f).coerceAtLeast(8f).toSp() }

        // Rotate wheel so Ascendant always sits horizontally at 9 o'clock (180° screen)
        val ascRef = report.ascendantDeg
        fun lonToScreenRad(lonDeg: Double): Double {
            val rel = EphemerisEngine.mod360(lonDeg - ascRef)
            return (180.0 - rel) * PI / 180.0
        }

        fun polar(r: Float, lonDeg: Double): Offset {
            val a = lonToScreenRad(lonDeg)
            return Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }

        drawCircle(color = surfaceColor, radius = rOuter, center = Offset(cx, cy))
        drawCircle(color = surfaceVarColor, radius = rSignInner, center = Offset(cx, cy))
        drawCircle(color = surfaceColor, radius = rHouseInner, center = Offset(cx, cy))

        // Zodiac sign spokes
        for (s in 0 until 12) {
            val sLon = s * 30.0
            drawLine(color = outlineColor, start = polar(rSignInner, sLon), end = polar(rOuter, sLon), strokeWidth = 1.5f)
            val p = polar((rSignInner + rOuter) * 0.5f, sLon + 15.0)
            val g = textMeasurer.measure(
                text = "${ZODIAC_GLYPHS[s]} ${ZODIAC_SHORT[s]}",
                style = TextStyle(color = inkColor, fontSize = signFontSize, fontWeight = FontWeight.SemiBold),
            )
            drawText(g, topLeft = Offset(p.x - g.size.width / 2f, p.y - g.size.height / 2f))
        }

        // 12 House cusps
        if (report.houseCuspsDeg.size >= 12) {
            report.houseCuspsDeg.forEachIndexed { idx, cuspLon ->
                val isAngle = idx == 0 || idx == 3 || idx == 6 || idx == 9
                drawLine(
                    color = if (isAngle) primaryColor else outlineColor.copy(alpha = 0.6f),
                    start = polar(rHouseInner, cuspLon),
                    end = polar(rSignInner, cuspLon),
                    strokeWidth = if (isAngle) 2.5f else 1.2f,
                )
                val nextCusp = report.houseCuspsDeg[(idx + 1) % 12]
                val span = EphemerisEngine.mod360(nextCusp - cuspLon)
                val midLon = EphemerisEngine.mod360(cuspLon + span / 2.0)
                val hp = polar(rHouseInner + maxR * 0.055f, midLon)
                val hLayout = textMeasurer.measure(
                    text = "${idx + 1}",
                    style = TextStyle(color = mutedColor, fontSize = houseFontSize),
                )
                drawText(hLayout, topLeft = Offset(hp.x - hLayout.size.width / 2f, hp.y - hLayout.size.height / 2f))
            }
        }

        // Interior Aspect Chords
        val pointMap = report.placements.associateBy { it.name }
        report.aspects.take(36).forEach { hit ->
            val pA = pointMap[hit.pointA] ?: return@forEach
            val pB = pointMap[hit.pointB] ?: return@forEach
            val involvesSelected = selectedPointId != null && (pA.id == selectedPointId || pB.id == selectedPointId)
            val lineColor = when (hit.kind.name) {
                "TRINE", "SEXTILE" -> tertiaryColor.copy(alpha = if (involvesSelected) 0.95f else 0.55f)
                "SQUARE", "OPPOSITION" -> secondaryColor.copy(alpha = if (involvesSelected) 0.95f else 0.60f)
                "CONJUNCTION" -> primaryColor.copy(alpha = if (involvesSelected) 0.95f else 0.70f)
                else -> mutedColor.copy(alpha = if (involvesSelected) 0.85f else 0.40f)
            }
            drawLine(
                color = lineColor,
                start = polar(rHouseInner - 3f, pA.lonDeg),
                end = polar(rHouseInner - 3f, pB.lonDeg),
                strokeWidth = if (involvesSelected) 2.6f else if (hit.kind.isMajor) 1.5f else 1.0f,
                pathEffect = if (hit.kind.isMajor) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }

        // Ring circles
        listOf(rOuter, rSignInner, rHouseInner).forEach { rad ->
            drawCircle(color = outlineColor, radius = rad, center = Offset(cx, cy), style = Stroke(1.6f))
        }

        // Planetary markers on rPlanetRing
        val markerR = (maxR * 0.056f).coerceAtLeast(10f)
        placementsForMarkers.forEachIndexed { idx, pt ->
            val radialJitter = if (idx % 2 == 0) rPlanetRing else rPlanetRing - maxR * 0.08f
            val p = polar(radialJitter, pt.lonDeg)
            val isSel = pt.id == selectedPointId
            drawCircle(
                color = if (isSel) primaryColor.copy(alpha = 0.35f) else primaryColor.copy(alpha = 0.16f),
                radius = markerR,
                center = p,
            )
            if (isSel) {
                drawCircle(color = primaryColor, radius = markerR, center = p, style = Stroke(2.2f))
            }
            val lbl = textMeasurer.measure(
                text = pt.symbol,
                style = TextStyle(
                    color = if (isSel) primaryColor else inkColor,
                    fontSize = planetFontSize,
                    fontWeight = FontWeight.Bold,
                ),
            )
            drawText(lbl, topLeft = Offset(p.x - lbl.size.width / 2f, p.y - lbl.size.height / 2f))
        }

        // Ascendant & MC tags
        listOf(
            "ASC" to report.ascendantDeg,
            "DSC" to report.descendantDeg,
            "MC" to report.midheavenDeg,
            "IC" to report.imumCoeliDeg,
        ).forEach { (tag, deg) ->
            val p = polar(rSignInner - maxR * 0.045f, deg)
            val isSel = (tag == "ASC" && selectedPointId == "Ascendant") || (tag == "MC" && selectedPointId == "Midheaven")
            val lbl = textMeasurer.measure(
                text = tag,
                style = TextStyle(
                    color = if (isSel) secondaryColor else primaryColor,
                    fontSize = angleFontSize,
                    fontWeight = FontWeight.Bold,
                ),
            )
            drawText(lbl, topLeft = Offset(p.x - lbl.size.width / 2f, p.y - lbl.size.height / 2f))
        }
    }
}
