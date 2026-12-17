package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AstrocartographyReport
import com.example.engine.AstrologyEngine
import com.example.engine.ExtraAcgLines
import kotlin.math.abs

enum class AcgPlanetFilter(val id: String, val label: String, val subtitle: String, val category: String) {
    PERSONAL("personal", "Personal (Sun–Mars)", "Sun, Moon, Mercury, Venus & Mars lines", "Groups"),
    OUTER("outer", "Social & Outer (Jupiter–Pluto)", "Jupiter, Saturn, Uranus, Neptune & Pluto", "Groups"),
    HEALING_NODES("healing_nodes", "Chiron & North Node", "Wounded Healer & Evolutionary North Node", "Groups"),
    ALL("all", "All 12 Planetary Lines", "Full global Astrocartography field", "Groups"),
    SUN("sun", "☉ Sun Only", "Vitality, leadership & recognition", "Single Planet"),
    MOON("moon", "☽ Moon Only", "Emotional belonging & home roots", "Single Planet"),
    VENUS("venus", "♀ Venus Only", "Harmony, love, art & prosperity", "Single Planet"),
    JUPITER("jupiter", "♃ Jupiter Only", "Expansion, luck & international reach", "Single Planet"),
    SATURN("saturn", "♄ Saturn Only", "Structure, realism & long-term mastery", "Single Planet"),
    CHIRON("chiron", "⚷ Chiron Only", "Healing, mentorship & sensitivity", "Single Planet"),
    NORTH_NODE("north_node", "☊ North Node Only", "Evolutionary destiny & unfamiliar growth", "Single Planet"),
}

private val CONTINENT_SILHOUETTES: List<List<Pair<Double, Double>>> = listOf(
    // North America
    listOf(-165.0 to 62.0, -140.0 to 68.0, -95.0 to 68.0, -60.0 to 52.0, -80.0 to 25.0, -98.0 to 18.0, -110.0 to 24.0, -125.0 to 46.0, -155.0 to 58.0),
    // South America
    listOf(-78.0 to 10.0, -52.0 to 5.0, -35.0 to -6.0, -40.0 to -22.0, -66.0 to -52.0, -75.0 to -45.0, -81.0 to -4.0),
    // Greenland
    listOf(-54.0 to 60.0, -22.0 to 68.0, -38.0 to 72.0, -56.0 to 66.0),
    // Europe
    listOf(-9.0 to 37.0, -5.0 to 48.0, 10.0 to 55.0, 28.0 to 66.0, 42.0 to 60.0, 38.0 to 44.0, 22.0 to 38.0, 5.0 to 43.0),
    // Africa
    listOf(-16.0 to 16.0, 10.0 to 36.0, 34.0 to 31.0, 50.0 to 12.0, 40.0 to -12.0, 28.0 to -33.0, 18.0 to -34.0, 10.0 to -10.0, -8.0 to 5.0),
    // Asia
    listOf(35.0 to 42.0, 65.0 to 66.0, 130.0 to 68.0, 168.0 to 64.0, 142.0 to 44.0, 122.0 to 32.0, 106.0 to 12.0, 80.0 to 8.0, 66.0 to 24.0, 50.0 to 28.0, 36.0 to 32.0),
    // Japan / Indonesia accent
    listOf(130.0 to 31.0, 142.0 to 43.0, 145.0 to 41.0, 136.0 to 33.0),
    // Australia
    listOf(114.0 to -22.0, 132.0 to -12.0, 152.0 to -26.0, 148.0 to -38.0, 128.0 to -33.0, 115.0 to -34.0),
)

@Composable
fun AstrocartographyWorldMapCanvas(
    report: AstrocartographyReport,
    filter: AcgPlanetFilter,
    selectedLatDeg: Double,
    selectedLonDeg: Double,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val landColor = MaterialTheme.colorScheme.surface
    val landBorder = MaterialTheme.colorScheme.outlineVariant
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val personalIds = setOf("sun", "moon", "mercury", "venus", "mars")
    val outerIds = setOf("jupiter", "saturn", "uranus", "neptune", "pluto")
    val nodeChironIds = setOf("chiron", "north_node")

    val unifiedLines: List<ExtraAcgLines> = report.planetaryLines.map { pl ->
        ExtraAcgLines(
            id = pl.body.key,
            displayName = pl.body.displayName,
            symbol = pl.body.symbol,
            mcLonDeg = pl.mcLonDeg,
            icLonDeg = pl.icLonDeg,
            ascCurve = pl.ascCurve,
            dscCurve = pl.dscCurve,
        )
    } + report.extraLines

    val visibleLines = unifiedLines.filter { line ->
        when (filter) {
            AcgPlanetFilter.PERSONAL -> line.id in personalIds
            AcgPlanetFilter.OUTER -> line.id in outerIds
            AcgPlanetFilter.HEALING_NODES -> line.id in nodeChironIds
            AcgPlanetFilter.ALL -> true
            AcgPlanetFilter.SUN -> line.id == "sun"
            AcgPlanetFilter.MOON -> line.id == "moon"
            AcgPlanetFilter.VENUS -> line.id == "venus"
            AcgPlanetFilter.JUPITER -> line.id == "jupiter"
            AcgPlanetFilter.SATURN -> line.id == "saturn"
            AcgPlanetFilter.CHIRON -> line.id == "chiron"
            AcgPlanetFilter.NORTH_NODE -> line.id == "north_node"
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, landBorder, MaterialTheme.shapes.medium)
            .testTag("acg_world_map_canvas"),
    ) {
        val w = size.width
        val h = size.height

        fun toOffset(lat: Double, lon: Double): Offset {
            val x = (((lon + 180.0) / 360.0) * w).toFloat()
            val y = (((72.0 - lat.coerceIn(-68.0, 72.0)) / 140.0) * h).toFloat()
            return Offset(x, y)
        }

        drawRect(color = bgColor)

        // Graticule lines (Equator & Prime Meridian)
        val eqY = toOffset(0.0, 0.0).y
        val pmX = toOffset(0.0, 0.0).x
        drawLine(landBorder.copy(alpha = 0.45f), Offset(0f, eqY), Offset(w, eqY), strokeWidth = 1.5f)
        drawLine(landBorder.copy(alpha = 0.45f), Offset(pmX, 0f), Offset(pmX, h), strokeWidth = 1.5f)

        // Stylized Continental Silhouettes
        CONTINENT_SILHOUETTES.forEach { poly ->
            val path = Path()
            poly.forEachIndexed { idx, (lon, lat) ->
                val pt = toOffset(lat, lon)
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            path.close()
            drawPath(path, color = landColor.copy(alpha = 0.85f))
            drawPath(path, color = landBorder.copy(alpha = 0.65f), style = Stroke(width = 1.2f))
        }

        fun colorForLine(id: String): Color = when (id) {
            "sun", "jupiter", "venus" -> primary
            "moon", "neptune", "north_node" -> tertiary
            else -> secondary
        }

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        visibleLines.forEach { line ->
            val col = colorForLine(line.id)

            // MC (solid vertical meridian)
            val mcX = toOffset(0.0, line.mcLonDeg).x
            drawLine(col.copy(alpha = 0.85f), Offset(mcX, 0f), Offset(mcX, h), strokeWidth = 2.4f)
            val mcLbl = textMeasurer.measure("${line.symbol}MC", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = col))
            drawText(mcLbl, topLeft = Offset((mcX - mcLbl.size.width / 2f).coerceIn(2f, w - mcLbl.size.width - 2f), 4f))

            // IC (dashed vertical meridian)
            val icX = toOffset(0.0, line.icLonDeg).x
            drawLine(col.copy(alpha = 0.55f), Offset(icX, 0f), Offset(icX, h), strokeWidth = 2.0f, pathEffect = dashEffect)
            val icLbl = textMeasurer.measure("${line.symbol}IC", style = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Medium, color = col.copy(alpha = 0.85f)))
            drawText(icLbl, topLeft = Offset((icX - icLbl.size.width / 2f).coerceIn(2f, w - icLbl.size.width - 2f), h - icLbl.size.height - 4f))

            // ASC curve (solid horizon curve)
            for (i in 0 until line.ascCurve.lastIndex) {
                val (lat1, lon1) = line.ascCurve[i]
                val (lat2, lon2) = line.ascCurve[i + 1]
                if (abs(lon2 - lon1) < 90.0) {
                    drawLine(col.copy(alpha = 0.72f), toOffset(lat1, lon1), toOffset(lat2, lon2), strokeWidth = 2.0f)
                }
            }
            // DSC curve (dashed horizon curve)
            for (i in 0 until line.dscCurve.lastIndex) {
                val (lat1, lon1) = line.dscCurve[i]
                val (lat2, lon2) = line.dscCurve[i + 1]
                if (abs(lon2 - lon1) < 90.0) {
                    drawLine(col.copy(alpha = 0.48f), toOffset(lat1, lon1), toOffset(lat2, lon2), strokeWidth = 1.6f, pathEffect = dashEffect)
                }
            }
        }

        // City presets
        AstrologyEngine.CITY_PRESETS.forEach { c ->
            val pos = toOffset(c.latitudeDeg, c.longitudeDeg)
            drawCircle(color = muted.copy(alpha = 0.7f), radius = 3.dp.toPx(), center = pos)
        }

        // Active selected relocation coordinate crosshair
        val pin = toOffset(selectedLatDeg, selectedLonDeg)
        drawCircle(color = primary.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = pin)
        drawCircle(color = onSurface, radius = 4.dp.toPx(), center = pin)
        drawCircle(color = primary, radius = 6.dp.toPx(), center = pin, style = Stroke(width = 2.dp.toPx()))
    }
}
