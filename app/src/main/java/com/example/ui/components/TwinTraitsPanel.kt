package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.LineFixingState
import com.example.engine.TraitLevel
import com.example.engine.TwinTrait
import com.example.engine.TwinTraits
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The twin's traits on the wheel, live under the current sky, one zodiac frame at a time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwinTraitsPanel(
    traits: TwinTraits,
    initialFrame: ZodiacFrame,
    triggers: TwinTriggerState = TwinTriggerState(),
    modifier: Modifier = Modifier,
) {
    var frame by rememberSaveable { mutableStateOf(initialFrame) }
    val shown = traits.frame(frame)
    val exalted = MaterialTheme.colorScheme.primary
    val detriment = MaterialTheme.colorScheme.error
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.outlineVariant

    fun colorOf(trait: TwinTrait): Color = when (trait.fixing) {
        LineFixingState.EXALTED -> exalted
        LineFixingState.DETRIMENT -> detriment
        else -> neutral
    }

    Column(modifier.fillMaxWidth().testTag("twin_traits_panel"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Traits from ${traits.sourceInput.name}", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZodiacFrame.entries.forEach { f ->
                FilterChip(
                    selected = f == frame,
                    onClick = { frame = f },
                    label = { Text(f.shortLabel) },
                    modifier = Modifier.testTag("twin_frame_${f.id}"),
                )
            }
        }
        Text(
            "${shown.chart.type.name} · ${shown.chart.authority.name} · ${shown.chart.profile.code}",
            style = MaterialTheme.typography.bodyMedium,
        )

        // 384 lines in wheel order. Longer tick = held at more levels of the chart.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f).testTag("twin_trait_wheel")) {
                val outer = min(size.width, size.height) / 2f
                val inner = outer * 0.62f
                shown.traits.forEachIndexed { i, t ->
                    val a = 2.0 * PI * i / shown.traits.size - PI / 2
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    val reach = inner + (outer - inner) * (0.08f + 0.92f * triggers.strengthOf(frame, t).toFloat())
                    drawLine(
                        color = if (t.now.total == 0) track else colorOf(t),
                        start = center + dir * inner,
                        end = center + dir * reach,
                        strokeWidth = if (t.now.line) 5f else 2f,
                    )
                }
            }
            Text(
                "${shown.centers.count { it.givesAlone }} centers give\n" +
                    "${shown.centers.count { it.givesNow && !it.givesAlone }} more under today's sky",
                style = MaterialTheme.typography.labelSmall,
                color = neutral,
            )
        }

        Text("Its own", style = MaterialTheme.typography.labelLarge)
        shown.carried.forEach { TraitSlider(it, triggers.strengthOf(frame, it), colorOf(it), track) }
        if (shown.visiting.isNotEmpty()) {
            Text("Woken by today's sky", style = MaterialTheme.typography.labelLarge)
            shown.visiting.forEach { TraitSlider(it, triggers.strengthOf(frame, it), colorOf(it), track) }
        }
    }
}

/** Middle is neutral, right is the exalted pole, left the detriment pole. A line fixed by neither or both fills both ways. */
@Composable
private fun TraitSlider(trait: TwinTrait, strength: Double, color: Color, track: Color) {
    Row(
        Modifier.fillMaxWidth().testTag("twin_trait_${trait.gateLine}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(trait.gateLine, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(36.dp))
        Text(
            trait.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Canvas(Modifier.width(84.dp).height(8.dp).background(track, MaterialTheme.shapes.small)) {
            val half = size.width / 2f
            val reach = half * strength.toFloat()
            val left = if (trait.lean > 0) half else half - reach
            val right = if (trait.lean < 0) half else half + reach
            drawRect(color, Offset(left, 0f), Size(right - left, size.height))
        }
        Text(
            "${trait.now.total}/${TraitLevel.MAX}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 2.dp),
        )
    }
}
