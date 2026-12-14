package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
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

/**
 * Interactive Circular Rave Mandala (360° Zodiac, 12 Signs, 64 Hexagrams & 6 Lines,
 * 4 Quarters, 16 Godheads, Personality/Design/Transit activations).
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
) {
    val textMeasurer = rememberTextMeasurer()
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
                    if (r < maxR * 0.22f || r > maxR * 0.99f) return@detectTapGestures

                    // Screen angle: 0° at top (-90°), increasing clockwise or counterclockwise.
                    // We draw Gate 41.1 (lon 302°) starting at top-right and progressing counterclockwise (standard mandala):
                    // lonDeg = (302 - screenAngleCw + 360) % 360 OR simpler:
                    // Map screen angle atan2(dy, dx) -> lonDeg where 0° Ari is at 9 o'clock (180° screen) progressing CCW.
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
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy) * 0.96f

        val rOuter = maxR
        val rHexOuter = maxR * 0.87f
        val rHexInner = maxR * 0.67f
        val rZodiacInner = maxR * 0.55f
        val rGodheadInner = if (showGodheads) maxR * 0.43f else rZodiacInner
        val rCenter = maxR * 0.24f

        fun lonToScreenRad(lonDeg: Double): Double {
            // 0° Aries at 9 o'clock (pi rad), increasing counterclockwise => screenAngleDeg = 180 - lonDeg
            return ((180.0 - lonDeg) * PI / 180.0)
        }

        fun polar(r: Float, lonDeg: Double): Offset {
            val a = lonToScreenRad(lonDeg)
            return Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }

        // Background disk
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

            // Sector boundary tick
            drawLine(
                color = outlineColor.copy(alpha = 0.65f),
                start = polar(rHexInner, startLon),
                end = polar(rOuter, startLon),
                strokeWidth = if (idx % 4 == 0) 2.2f else 1f,
            )

            // 6 Line subdivisions inside outer ring
            for (ln in 1 until 6) {
                val subLon = startLon + ln * (gateStep / 6.0)
                drawLine(
                    color = outlineColor.copy(alpha = 0.28f),
                    start = polar(rHexOuter, subLon),
                    end = polar(rOuter, subLon),
                    strokeWidth = 0.7f,
                )
            }

            // Gate numeral
            val txtPos = polar((rHexOuter + rHexInner) * 0.5f, midLon)
            val lbl = textMeasurer.measure(
                text = gate.toString(),
                style = TextStyle(
                    color = if (isSelected) primaryColor else if (isActivated) inkColor else mutedColor,
                    fontSize = if (isSelected || isActivated) 8.5.sp else 7.2.sp,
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
                style = TextStyle(color = inkColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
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
                    text = god.name.take(4),
                    style = TextStyle(color = mutedColor, fontSize = 6.8.sp),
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
        listOf(rOuter, rHexOuter, rHexInner, rZodiacInner, rGodheadInner, rCenter).forEach { rad ->
            drawCircle(color = outlineColor, radius = rad, center = Offset(cx, cy), style = Stroke(1.5f))
        }

        // 4) Design (Terracotta), Personality (Ink) & Transit (Secondary) planet markers
        chart.designActivations.forEach { act ->
            val p = polar(rHexOuter - 5f, act.lonDeg)
            drawCircle(color = TerracottaDesign, radius = 4.2f, center = p)
        }
        chart.personalityActivations.forEach { act ->
            val p = polar(rOuter - 6f, act.lonDeg)
            drawCircle(color = PersonalityInk, radius = 4.5f, center = p)
            drawCircle(color = outlineColor, radius = 4.5f, center = p, style = Stroke(1f))
        }
        if (showTransits && transitOverlay != null) {
            transitOverlay.transitActivations.forEach { act ->
                val p = polar(rZodiacInner + 5f, act.lonDeg)
                drawCircle(color = secondaryColor, radius = 3.8f, center = p)
            }
        }

        // Center hub label
        drawCircle(color = surfaceVarColor, radius = rCenter - 2f, center = Offset(cx, cy))
        val centerTxt = selectedGate?.let { "Gate $it" } ?: "Mandala"
        val cLayout = textMeasurer.measure(
            text = centerTxt,
            style = TextStyle(color = primaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        )
        drawText(
            textLayoutResult = cLayout,
            topLeft = Offset(cx - cLayout.size.width / 2f, cy - cLayout.size.height / 2f),
        )
    }
}

/**
 * Interactive Western Astrology Chart Wheel Canvas showing Zodiac Signs, 12 House Cusps,
 * Asc/Desc & MC/IC axes, Planetary points, and interior Aspect Chords.
 */
@Composable
fun InteractiveAstrologyWheelCanvas(
    report: AstrologyWheelReport,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVarColor = MaterialTheme.colorScheme.surfaceVariant
    val inkColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("astrology_wheel_canvas"),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy) * 0.96f

        val rOuter = maxR
        val rSignInner = maxR * 0.83f
        val rPlanetRing = maxR * 0.68f
        val rHouseInner = maxR * 0.48f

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
                style = TextStyle(color = inkColor, fontSize = 8.sp, fontWeight = FontWeight.SemiBold),
            )
            drawText(g, topLeft = Offset(p.x - g.size.width / 2f, p.y - g.size.height / 2f))
        }

        // 12 House cusps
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
            val hp = polar(rHouseInner + 14f, midLon)
            val hLayout = textMeasurer.measure(
                text = "${idx + 1}",
                style = TextStyle(color = mutedColor, fontSize = 8.sp),
            )
            drawText(hLayout, topLeft = Offset(hp.x - hLayout.size.width / 2f, hp.y - hLayout.size.height / 2f))
        }

        // Interior Aspect Chords
        val pointMap = report.placements.associateBy { it.name }
        report.aspects.take(36).forEach { hit ->
            val pA = pointMap[hit.pointA] ?: return@forEach
            val pB = pointMap[hit.pointB] ?: return@forEach
            val lineColor = when (hit.kind.name) {
                "TRINE", "SEXTILE" -> tertiaryColor.copy(alpha = 0.6f)
                "SQUARE", "OPPOSITION" -> secondaryColor.copy(alpha = 0.65f)
                "CONJUNCTION" -> primaryColor.copy(alpha = 0.75f)
                else -> mutedColor.copy(alpha = 0.45f)
            }
            drawLine(
                color = lineColor,
                start = polar(rHouseInner - 3f, pA.lonDeg),
                end = polar(rHouseInner - 3f, pB.lonDeg),
                strokeWidth = if (hit.kind.isMajor) 1.5f else 1.0f,
                pathEffect = if (hit.kind.isMajor) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }

        // Ring circles
        listOf(rOuter, rSignInner, rHouseInner).forEach { rad ->
            drawCircle(color = outlineColor, radius = rad, center = Offset(cx, cy), style = Stroke(1.6f))
        }

        // Planetary markers on rPlanetRing
        report.placements.filter { it.id != "Ascendant" && it.id != "Midheaven" }.forEachIndexed { idx, pt ->
            val radialJitter = if (idx % 2 == 0) rPlanetRing else rPlanetRing - 16f
            val p = polar(radialJitter, pt.lonDeg)
            drawCircle(color = primaryColor.copy(alpha = 0.2f), radius = 10f, center = p)
            val lbl = textMeasurer.measure(
                text = pt.symbol,
                style = TextStyle(color = inkColor, fontSize = 10.sp, fontWeight = FontWeight.Bold),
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
            val p = polar(rSignInner - 10f, deg)
            val lbl = textMeasurer.measure(
                text = tag,
                style = TextStyle(color = primaryColor, fontSize = 8.sp, fontWeight = FontWeight.Bold),
            )
            drawText(lbl, topLeft = Offset(p.x - lbl.size.width / 2f, p.y - lbl.size.height / 2f))
        }
    }
}
