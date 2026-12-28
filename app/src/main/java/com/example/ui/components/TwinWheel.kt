package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.engine.EphemerisEngine
import com.example.engine.TwinFrameTraits
import com.example.engine.TwinTrait
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Gate 41 line 1 begins at 302°, and the wheel turns the same way as the app's own mandala. */
private const val WHEEL_START = 302.0
private const val GATE_SPAN = 360.0 / 64

/**
 * The twin's wheel. Outside, the 384 lines in the order of the Rave wheel, longer where they are held more. Then the 64
 * gates, the twin's own planets as dots, and the planets in the sky now as the hands of a clock.
 */
@Composable
fun TwinWheel(
    shown: TwinFrameTraits,
    frame: ZodiacFrame,
    triggers: TwinTriggerState,
    selectedGate: Int?,
    colorOf: (TwinTrait) -> Color,
    onGate: (Int) -> Unit,
) {
    val measurer = rememberTextMeasurer(cacheSize = 160)
    val track = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val pick = MaterialTheme.colorScheme.primary
    val hand = MaterialTheme.colorScheme.secondary
    val designInk = MaterialTheme.colorScheme.error
    val order = shown.traits.chunked(6).map { it.first().gate }
    val tapped by rememberUpdatedState(onGate)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f).testTag("twin_trait_wheel")
                .pointerInput(order) {
                    detectTapGestures { p ->
                        val dx = p.x - size.width / 2f
                        val dy = p.y - size.height / 2f
                        if (hypot(dx, dy) < min(size.width, size.height) * 0.2f) return@detectTapGestures
                        val lon = 180.0 - atan2(dy, dx) * 180.0 / PI
                        tapped(order[(EphemerisEngine.mod360(lon - WHEEL_START) / GATE_SPAN).toInt().coerceIn(0, 63)])
                    }
                },
        ) {
            val r = min(size.width, size.height) / 2f
            fun at(radius: Float, lon: Double): Offset {
                val a = (180.0 - lon) * PI / 180.0
                return center + Offset((radius * cos(a)).toFloat(), (radius * sin(a)).toFloat())
            }
            fun write(text: String, radius: Float, lon: Double, color: Color, scale: Float, bold: Boolean = false) {
                val t = measurer.measure(text, TextStyle(color = color, fontSize = (r * scale).toSp(), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))
                drawText(t, topLeft = at(radius, lon) - Offset(t.size.width / 2f, t.size.height / 2f))
            }

            shown.traits.forEachIndexed { i, t ->
                val lon = WHEEL_START + (i + 0.5) * GATE_SPAN / 6
                val inner = r * 0.74f
                val reach = inner + r * 0.26f * (0.08f + 0.92f * triggers.strengthOf(frame, t).toFloat())
                drawLine(if (t.now.total == 0) track else colorOf(t), at(inner, lon), at(reach, lon), strokeWidth = if (t.now.line) 5f else 2f)
            }
            order.forEachIndexed { i, gate ->
                val start = WHEEL_START + i * GATE_SPAN
                drawLine(track, at(r * 0.62f, start), at(r * 0.73f, start), strokeWidth = 1f)
                val own = shown.trait(gate, 1).own.gate
                write(gate.toString(), r * 0.675f, start + GATE_SPAN / 2, if (gate == selectedGate) pick else if (own) ink else muted, if (gate == selectedGate) 0.062f else 0.048f, own || gate == selectedGate)
            }
            drawCircle(track, r * 0.62f, style = Stroke(1.5f))

            shown.chart.designActivations.forEach { drawCircle(designInk, r * 0.013f, at(r * 0.56f, it.lonDeg)) }
            shown.chart.personalityActivations.forEach { drawCircle(ink, r * 0.013f, at(r * 0.595f, it.lonDeg)) }
            shown.company.forEach { drawCircle(pick, r * 0.011f, at(r * 0.525f, it.lonDeg)) }

            // Hands. Planets that stand close together step inward so each can be read.
            val placed = mutableListOf<Pair<Double, Int>>()
            shown.sky.sortedBy { it.lonDeg }.forEach { a ->
                val near = placed.filter { kotlin.math.abs(EphemerisEngine.signedAngleDiff(it.first, a.lonDeg)) < 11 }.map { it.second }.toSet()
                val step = (0..3).firstOrNull { it !in near } ?: 0
                placed += a.lonDeg to step
                val radius = r * (0.46f - 0.1f * step)
                drawLine(hand.copy(alpha = 0.6f), at(radius + r * 0.04f, a.lonDeg), at(r * 0.545f, a.lonDeg), strokeWidth = 2f)
                write(a.body.symbol, radius, a.lonDeg, hand, 0.075f, true)
            }
        }
    }
}
