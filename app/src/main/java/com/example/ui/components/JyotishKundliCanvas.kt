package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AshtakavargaReport
import com.example.engine.JyotishComparisonReport
import kotlin.math.floor

private fun shortGrahaCode(name: String): String = when {
    name.startsWith("Sun") -> "Su"
    name.startsWith("Moon") -> "Mo"
    name.startsWith("Mars") -> "Ma"
    name.startsWith("Mercury") -> "Me"
    name.startsWith("Jupiter") -> "Ju"
    name.startsWith("Venus") -> "Ve"
    name.startsWith("Saturn") -> "Sa"
    name.startsWith("Rahu") -> "Ra"
    name.startsWith("Ketu") -> "Ke"
    else -> name.take(2)
}

/**
 * Classic North-Indian Diamond Rashi Kundli Chart (12 Houses fixed counter-clockwise from top Lagna diamond)
 * inspired by VedAstro's visual chart renderer.
 */
@Composable
fun JyotishKundliCanvas(
    jyotish: JyotishComparisonReport,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outline
    val accentColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()

    val ascSignIdx = floor(jyotish.siderealAscDeg / 30.0).toInt().coerceIn(0, 11)
    val planetsByHouse = remember(jyotish) {
        (1..12).associateWith { h ->
            jyotish.placements
                .filter { it.rashiHouse == h }
                .joinToString(" ") { shortGrahaCode(it.name) }
        }
    }

    // Center coordinates (normalized 0f..1f) for Houses 1..12 in North-Indian diamond geometry
    val houseCenters = remember {
        mapOf(
            1 to Offset(0.50f, 0.25f),
            2 to Offset(0.25f, 0.105f),
            3 to Offset(0.105f, 0.25f),
            4 to Offset(0.25f, 0.50f),
            5 to Offset(0.105f, 0.75f),
            6 to Offset(0.25f, 0.895f),
            7 to Offset(0.50f, 0.75f),
            8 to Offset(0.75f, 0.895f),
            9 to Offset(0.895f, 0.75f),
            10 to Offset(0.75f, 0.50f),
            11 to Offset(0.895f, 0.25f),
            12 to Offset(0.75f, 0.105f),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(bgColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "North-Indian Rashi Kundli (D1)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Lagna: Rashi #${ascSignIdx + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.12f)
                .testTag("jyotish_kundli_canvas"),
        ) {
            val pad = 10.dp.toPx()
            val w = size.width - pad * 2f
            val h = size.height - pad * 2f
            val left = pad
            val top = pad
            val right = left + w
            val bottom = top + h
            val midX = left + w * 0.5f
            val midY = top + h * 0.5f

            // Outer frame & diagonals
            drawRect(
                color = accentColor,
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawLine(lineColor, Offset(left, top), Offset(right, bottom), strokeWidth = 1.4.dp.toPx())
            drawLine(lineColor, Offset(right, top), Offset(left, bottom), strokeWidth = 1.4.dp.toPx())

            // Inner Lagna Diamond connecting midpoints
            drawLine(accentColor, Offset(midX, top), Offset(left, midY), strokeWidth = 1.8.dp.toPx())
            drawLine(accentColor, Offset(left, midY), Offset(midX, bottom), strokeWidth = 1.8.dp.toPx())
            drawLine(accentColor, Offset(midX, bottom), Offset(right, midY), strokeWidth = 1.8.dp.toPx())
            drawLine(accentColor, Offset(right, midY), Offset(midX, top), strokeWidth = 1.8.dp.toPx())

            val rashiStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = secondaryColor)
            val bodyStyle = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = labelColor)

            for (house in 1..12) {
                val centerFrac = houseCenters.getValue(house)
                val cx = left + w * centerFrac.x
                val cy = top + h * centerFrac.y
                val rashiNum = ((ascSignIdx + house - 1) % 12) + 1
                val rashiLabel = if (house == 1) "As $rashiNum" else "$rashiNum"
                val rashiMeasure = measurer.measure(rashiLabel, rashiStyle)
                val planetsStr = planetsByHouse[house].orEmpty()
                val bodyMeasure = if (planetsStr.isNotEmpty()) measurer.measure(planetsStr, bodyStyle) else null

                val totalH = rashiMeasure.size.height + (bodyMeasure?.size?.height ?: 0)
                val startY = cy - totalH / 2f
                drawText(
                    textLayoutResult = rashiMeasure,
                    topLeft = Offset(cx - rashiMeasure.size.width / 2f, startY),
                )
                if (bodyMeasure != null) {
                    drawText(
                        textLayoutResult = bodyMeasure,
                        topLeft = Offset(
                            cx - bodyMeasure.size.width / 2f,
                            startY + rashiMeasure.size.height + 1.dp.toPx(),
                        ),
                    )
                }
            }
        }
    }
}

/**
 * 12-Sign Sarva Ashtakavarga (SAV) Bindu strength bar chart with 28-Bindu auspicious baseline.
 */
@Composable
fun AshtakavargaBarCanvas(
    report: AshtakavargaReport,
    modifier: Modifier = Modifier,
) {
    val barStrong = MaterialTheme.colorScheme.primary
    val barNormal = MaterialTheme.colorScheme.secondary
    val barLight = MaterialTheme.colorScheme.tertiary
    val baselineColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Sarva Ashtakavarga (SAV · Total ${report.totalSavBindus} Bindus)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "28+ Avg Baseline",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .testTag("ashtakavarga_bar_canvas"),
        ) {
            val topPad = 18.dp.toPx()
            val bottomPad = 20.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(20f)
            val maxBindu = 45f

            // 28-Bindu dashed reference line
            val refY = topPad + chartH * (1f - 28f / maxBindu)
            drawLine(
                color = baselineColor,
                start = Offset(0f, refY),
                end = Offset(size.width, refY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )

            val slotW = size.width / 12f
            val barW = slotW * 0.62f
            val numStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = labelColor)
            val signStyle = TextStyle(fontSize = 8.5.sp, color = labelColor)

            report.entries.forEachIndexed { idx, entry ->
                val ratio = (entry.savBindus / maxBindu).coerceIn(0.05f, 1f)
                val barH = chartH * ratio
                val x = idx * slotW + (slotW - barW) / 2f
                val y = topPad + chartH - barH
                val color = when {
                    entry.savBindus >= 30 -> barStrong
                    entry.savBindus >= 25 -> barNormal
                    else -> barLight
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )

                val valRes = measurer.measure("${entry.savBindus}", numStyle)
                drawText(
                    valRes,
                    topLeft = Offset(idx * slotW + slotW / 2f - valRes.size.width / 2f, (y - valRes.size.height - 2.dp.toPx()).coerceAtLeast(0f)),
                )
                val signRes = measurer.measure(entry.rashiShort, signStyle)
                drawText(
                    signRes,
                    topLeft = Offset(idx * slotW + slotW / 2f - signRes.size.width / 2f, topPad + chartH + 4.dp.toPx()),
                )
            }
        }
    }
}
