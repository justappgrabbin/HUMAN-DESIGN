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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AspectHit
import com.example.engine.AspectKind
import com.example.engine.AstroPointPlacement

/**
 * Classic triangular astrological Aspect Grid Matrix (matching astromansion / astrology-engine / Astro.com):
 * Diagonal cells display planet/angle glyphs; lower-triangle cells plot active aspects (☌, ⚹, □, △, ☍...).
 */
@Composable
fun AspectGridCanvas(
    placements: List<AstroPointPlacement>,
    aspects: List<AspectHit>,
    modifier: Modifier = Modifier,
) {
    val gridPoints = placements.filter {
        it.id in setOf("sun", "moon", "mercury", "venus", "mars", "jupiter", "saturn", "uranus", "neptune", "pluto", "asc", "mc")
    }.take(12)
    if (gridPoints.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val cellBg = MaterialTheme.colorScheme.surface
    val diagBg = MaterialTheme.colorScheme.primaryContainer
    val onDiag = MaterialTheme.colorScheme.onPrimaryContainer
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val aspectLookup: Map<Pair<String, String>, AspectHit> = buildMap {
        aspects.forEach { hit ->
            put(hit.pointA to hit.pointB, hit)
            put(hit.pointB to hit.pointA, hit)
        }
    }

    fun aspectColor(kind: AspectKind): Color = when (kind) {
        AspectKind.TRINE, AspectKind.SEXTILE -> tertiary
        AspectKind.SQUARE, AspectKind.OPPOSITION, AspectKind.SEMISQUARE, AspectKind.SESQUIQUADRATE -> secondary
        else -> primary
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, borderColor, MaterialTheme.shapes.medium)
            .testTag("astro_aspect_grid_canvas"),
    ) {
        val n = gridPoints.size
        val cellW = size.width / n.toFloat()
        val cellH = size.height / n.toFloat()

        drawRect(color = bgColor)

        for (row in 0 until n) {
            for (col in 0..row) {
                val left = col * cellW
                val top = row * cellH
                val ptRow = gridPoints[row]
                val ptCol = gridPoints[col]

                if (row == col) {
                    drawRect(
                        color = diagBg,
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                    )
                    val sym = textMeasurer.measure(
                        ptRow.symbol,
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = onDiag),
                    )
                    drawText(
                        sym,
                        topLeft = Offset(left + (cellW - sym.size.width) / 2f, top + (cellH - sym.size.height) / 2f),
                    )
                } else {
                    drawRect(
                        color = cellBg,
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                    )
                    val hit = aspectLookup[ptRow.name to ptCol.name]
                    if (hit != null) {
                        val sym = textMeasurer.measure(
                            hit.kind.symbol,
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = aspectColor(hit.kind),
                            ),
                        )
                        drawText(
                            sym,
                            topLeft = Offset(left + (cellW - sym.size.width) / 2f, top + (cellH - sym.size.height) / 2f),
                        )
                    }
                }
                drawRect(
                    color = borderColor.copy(alpha = 0.65f),
                    topLeft = Offset(left, top),
                    size = Size(cellW, cellH),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f),
                )
            }
        }
    }
}
