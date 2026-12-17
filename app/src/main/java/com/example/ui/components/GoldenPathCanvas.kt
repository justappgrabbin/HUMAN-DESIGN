package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.GoldenPathProfile
import com.example.engine.GoldenPathSequence
import com.example.engine.GoldenPathSphereId
import kotlin.math.hypot

enum class GoldenPathCanvasFilter(val label: String, val subtitle: String, val sequence: GoldenPathSequence?) {
    ALL("All 11 Spheres", "Full Hologenetic Profile across Activation, Venus & Pearl", null),
    ACTIVATION("Activation Sequence", "Life's Work · Evolution · Radiance · Purpose", GoldenPathSequence.ACTIVATION),
    VENUS("Venus Sequence", "Attraction · IQ · EQ · SQ · Core Wound", GoldenPathSequence.VENUS),
    PEARL("Pearl Sequence", "Vocation · Culture · Brand · Pearl", GoldenPathSequence.PEARL),
}

private val SPHERE_POSITIONS: Map<GoldenPathSphereId, Pair<Float, Float>> = mapOf(
    GoldenPathSphereId.LIFES_WORK to (0.33f to 0.16f),
    GoldenPathSphereId.PEARL to (0.69f to 0.16f),
    GoldenPathSphereId.CULTURE to (0.16f to 0.36f),
    GoldenPathSphereId.EVOLUTION to (0.84f to 0.36f),
    GoldenPathSphereId.SQ to (0.35f to 0.43f),
    GoldenPathSphereId.IQ to (0.61f to 0.39f),
    GoldenPathSphereId.CORE_VOCATION to (0.49f to 0.57f),
    GoldenPathSphereId.EQ to (0.67f to 0.56f),
    GoldenPathSphereId.RADIANCE to (0.20f to 0.70f),
    GoldenPathSphereId.ATTRACTION to (0.79f to 0.71f),
    GoldenPathSphereId.PURPOSE to (0.49f to 0.87f),
)

private val PATHWAY_EDGES: List<Triple<GoldenPathSphereId, GoldenPathSphereId, GoldenPathSequence>> = listOf(
    // Activation Sequence (Prime Genius)
    Triple(GoldenPathSphereId.LIFES_WORK, GoldenPathSphereId.EVOLUTION, GoldenPathSequence.ACTIVATION),
    Triple(GoldenPathSphereId.EVOLUTION, GoldenPathSphereId.RADIANCE, GoldenPathSequence.ACTIVATION),
    Triple(GoldenPathSphereId.RADIANCE, GoldenPathSphereId.PURPOSE, GoldenPathSequence.ACTIVATION),
    // Venus Sequence (Heart & Relationships)
    Triple(GoldenPathSphereId.PURPOSE, GoldenPathSphereId.ATTRACTION, GoldenPathSequence.VENUS),
    Triple(GoldenPathSphereId.ATTRACTION, GoldenPathSphereId.IQ, GoldenPathSequence.VENUS),
    Triple(GoldenPathSphereId.IQ, GoldenPathSphereId.EQ, GoldenPathSequence.VENUS),
    Triple(GoldenPathSphereId.EQ, GoldenPathSphereId.SQ, GoldenPathSequence.VENUS),
    Triple(GoldenPathSphereId.SQ, GoldenPathSphereId.CORE_VOCATION, GoldenPathSequence.VENUS),
    Triple(GoldenPathSphereId.CORE_VOCATION, GoldenPathSphereId.RADIANCE, GoldenPathSequence.VENUS),
    // Pearl Sequence (Prosperity & Service)
    Triple(GoldenPathSphereId.CORE_VOCATION, GoldenPathSphereId.CULTURE, GoldenPathSequence.PEARL),
    Triple(GoldenPathSphereId.CULTURE, GoldenPathSphereId.LIFES_WORK, GoldenPathSequence.PEARL),
    Triple(GoldenPathSphereId.LIFES_WORK, GoldenPathSphereId.PEARL, GoldenPathSequence.PEARL),
    Triple(GoldenPathSphereId.PEARL, GoldenPathSphereId.CULTURE, GoldenPathSequence.PEARL),
    Triple(GoldenPathSphereId.PEARL, GoldenPathSphereId.CORE_VOCATION, GoldenPathSequence.PEARL),
)

private fun shortSphereTag(id: GoldenPathSphereId): String = when (id) {
    GoldenPathSphereId.LIFES_WORK -> "Work"
    GoldenPathSphereId.EVOLUTION -> "Evol"
    GoldenPathSphereId.RADIANCE -> "Rad"
    GoldenPathSphereId.PURPOSE -> "Purp"
    GoldenPathSphereId.ATTRACTION -> "Attr"
    GoldenPathSphereId.IQ -> "IQ"
    GoldenPathSphereId.EQ -> "EQ"
    GoldenPathSphereId.SQ -> "SQ"
    GoldenPathSphereId.CORE_VOCATION -> "Core"
    GoldenPathSphereId.CULTURE -> "Cult"
    GoldenPathSphereId.PEARL -> "Pearl"
}

@Composable
fun GoldenPathCanvas(
    profile: GoldenPathProfile,
    selectedSphere: GoldenPathSphereId,
    filter: GoldenPathCanvasFilter,
    onSelectSphere: (GoldenPathSphereId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outlineVariant

    val highlightedSpheres: Set<GoldenPathSphereId> = when (filter.sequence) {
        null -> GoldenPathSphereId.entries.toSet()
        else -> profile.spheresForSequence(filter.sequence).map { it.sphere }.toSet()
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
            .testTag("golden_path_canvas")
            .pointerInput(profile, filter) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    var closest: GoldenPathSphereId? = null
                    var bestDist = Float.MAX_VALUE
                    SPHERE_POSITIONS.forEach { (id, norm) ->
                        val cx = norm.first * w
                        val cy = norm.second * h
                        val d = hypot(tapOffset.x - cx, tapOffset.y - cy)
                        if (d < bestDist) {
                            bestDist = d
                            closest = id
                        }
                    }
                    closest?.let { hit ->
                        if (bestDist <= 88f) onSelectSphere(hit)
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height

        fun posOf(id: GoldenPathSphereId): Offset {
            val p = SPHERE_POSITIONS.getValue(id)
            return Offset(p.first * w, p.second * h)
        }

        fun seqColor(seq: GoldenPathSequence): Color = when (seq) {
            GoldenPathSequence.ACTIVATION -> tertiary
            GoldenPathSequence.VENUS -> secondary
            GoldenPathSequence.PEARL -> primary
        }

        // Subtle sacred geometry halo behind Core
        val corePos = posOf(GoldenPathSphereId.CORE_VOCATION)
        drawCircle(
            color = outline.copy(alpha = 0.25f),
            radius = h * 0.34f,
            center = corePos,
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))),
        )

        // Draw Pathways
        PATHWAY_EDGES.forEach { (from, to, seq) ->
            val active = filter.sequence == null || filter.sequence == seq
            val edgeColor = seqColor(seq).copy(alpha = if (active) 0.72f else 0.16f)
            drawLine(
                color = edgeColor,
                start = posOf(from),
                end = posOf(to),
                strokeWidth = if (active) 4.2f else 1.8f,
            )
        }

        // Draw 11 Hologenetic Spheres
        val radius = 24.dp.toPx()
        profile.spheres.forEach { placement ->
            val id = placement.sphere
            val center = posOf(id)
            val isSelected = id == selectedSphere
            val inFilter = id in highlightedSpheres
            val accent = seqColor(id.sequence)

            if (isSelected) {
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = radius + 8.dp.toPx(),
                    center = center,
                )
            }

            drawCircle(
                color = if (isSelected) accent.copy(alpha = 0.25f) else surface,
                radius = radius,
                center = center,
            )
            drawCircle(
                color = if (inFilter) accent else outline.copy(alpha = 0.35f),
                radius = radius,
                center = center,
                style = Stroke(width = if (isSelected) 3.5.dp.toPx() else 2.dp.toPx()),
            )

            // Gate.Line inside circle
            val codeText = "${placement.keySpec.key}.${placement.activation.line}"
            val codeLayout = textMeasurer.measure(
                text = codeText,
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (inFilter) onSurface else onSurfaceVariant.copy(alpha = 0.45f),
                ),
            )
            drawText(
                textLayoutResult = codeLayout,
                topLeft = Offset(
                    center.x - codeLayout.size.width / 2f,
                    center.y - codeLayout.size.height / 2f - 4.dp.toPx(),
                ),
            )

            val shortNameLayout = textMeasurer.measure(
                text = shortSphereTag(id),
                style = TextStyle(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (inFilter) accent else onSurfaceVariant.copy(alpha = 0.45f),
                ),
            )
            drawText(
                textLayoutResult = shortNameLayout,
                topLeft = Offset(
                    center.x - shortNameLayout.size.width / 2f,
                    center.y + 4.dp.toPx(),
                ),
            )
        }
    }
}
