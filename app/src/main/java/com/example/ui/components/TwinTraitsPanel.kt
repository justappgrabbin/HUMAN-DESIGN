package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import com.example.engine.BelowLine
import com.example.engine.CenterId
import com.example.engine.HexagramFrom
import com.example.engine.PlanetBody
import com.example.engine.TwinApproach
import com.example.engine.TwinCenter
import com.example.engine.TwinTriggerEngine
import kotlin.math.roundToInt

/** The twin's traits on the wheel, live under the current sky, one zodiac frame at a time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwinTraitsPanel(
    traits: TwinTraits,
    initialFrame: ZodiacFrame,
    triggers: TwinTriggerState = TwinTriggerState(),
    others: List<Pair<String, String>> = emptyList(),
    withId: String? = null,
    onMeet: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var frame by rememberSaveable { mutableStateOf(initialFrame) }
    var gate by rememberSaveable { mutableStateOf<Int?>(null) }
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

        TwinWheel(shown, frame, triggers, selectedGate = gate, colorOf = ::colorOf, onGate = { gate = if (gate == it) null else it })

        gate?.let { g ->
            val sun = shown.chart.personalityActivations.first { it.body == PlanetBody.SUN }.gate
            val from = HexagramFrom(sun, g)
            Column(Modifier.testTag("twin_gate_detail"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Gate $g · ${shown.trait(g, 1).center.displayName} · ${TwinTriggerEngine.codonFor(g)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    if (g == sun) "This is where it stands: its Sun."
                    else "From where it stands, gate $sun: count ${from.count}, ${if (from.changing.size == 1) "line" else "lines"} ${from.changing.sorted().joinToString()} differ",
                    style = MaterialTheme.typography.bodySmall,
                    color = neutral,
                )
                (6 downTo 1).forEach { l -> shown.trait(g, l).let { TraitSlider(it, triggers.strengthOf(frame, it), colorOf(it), track) } }
            }
        }

        CenterLine(shown.centers, exalted, track)

        if (others.isNotEmpty()) {
            Text("Who it is with", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(withId == null, { onMeet(null) }, { Text("Nobody") }, Modifier.testTag("twin_meet_nobody"))
                others.forEach { (id, name) ->
                    FilterChip(withId == id, { onMeet(id) }, { Text(name) }, Modifier.testTag("twin_meet_$id"))
                }
            }
            traits.companyName?.let { name ->
                val waits = traits.waitDays(frame)
                Column(Modifier.testTag("twin_company")) {
                    Text("With $name", style = MaterialTheme.typography.bodyMedium)
                    listOf("If it starts things" to TwinApproach.SELF_STARTED, "If it is asked" to TwinApproach.ASKED, "If it is invited" to TwinApproach.INVITED)
                        .forEach { (label, how) ->
                            Text("$label: ${traits.standing(how, waits, frame).feelsLike}", style = MaterialTheme.typography.bodySmall, color = neutral)
                        }
                    if (waits > 0) {
                        val n = waits.roundToInt()
                        Text("It has to carry it $n ${if (n == 1) "day" else "days"} first.", style = MaterialTheme.typography.bodySmall, color = neutral)
                    }
                    if (shown.bridgedChannelIds.isNotEmpty()) {
                        Text("Channels made now: ${shown.bridgedChannelIds.joinToString()}", style = MaterialTheme.typography.bodySmall, color = neutral)
                    }
                }
            }
        }

        Text("Its own", style = MaterialTheme.typography.labelLarge)
        shown.carried.forEach {
            Column {
                TraitSlider(it, triggers.strengthOf(frame, it), colorOf(it), track)
                it.below.forEach { b -> BelowLineRow(b, neutral) }
                if (it.visitors.isNotEmpty()) {
                    val down = listOf("line", "color", "tone")[it.sharedDepth]
                    Text(
                        "Met now, the same down to the $down${if (it.sharesBase) ", and the same base" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = exalted,
                        modifier = Modifier.padding(start = 44.dp),
                    )
                }
            }
        }
        if (shown.visiting.isNotEmpty()) {
            Text(traits.companyName?.let { "Woken by $it and today's sky" } ?: "Woken by today's sky", style = MaterialTheme.typography.labelLarge)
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

/** Color with the end it leans to, the sense of its tone, and the dimension of its base. */
@Composable
private fun BelowLineRow(b: BelowLine, color: Color) {
    val a = b.activation
    Text(
        "${a.body.symbol} ${if (b.conscious) "Personality" else "Design"} · ${b.response}: ${b.mode} · ${b.sense} · ${b.base.dimension}, ${b.base.question}",
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier.padding(start = 44.dp).testTag("twin_below_line"),
    )
}

/** The centers from −4 to +5, the Throat at 0. Filled gives by itself, outlined gives only now, faint takes in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CenterLine(centers: List<TwinCenter>, on: Color, off: Color) {
    val bySlot = centers.associateBy { it.slot }
    Column(Modifier.fillMaxWidth().testTag("twin_center_line"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Its centers, −4 to +5", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth()) {
            (-4..5).forEach { slot ->
                val c = bySlot[slot]
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (slot < 0) "−${-slot}" else if (slot > 0) "+$slot" else "0", style = MaterialTheme.typography.labelSmall)
                    Canvas(Modifier.size(18.dp)) {
                        val r = size.minDimension / 2 - 2f
                        when {
                            c == null -> drawCircle(off, r / 3)
                            c.givesAlone -> drawCircle(on, r)
                            c.givesNow -> drawCircle(on, r, style = Stroke(3f))
                            else -> drawCircle(off, r, style = Stroke(3f))
                        }
                    }
                    Text(
                        c?.let { SHORT.getValue(it.center) } ?: "Crystals",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, letterSpacing = 0.sp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Text("Filled gives by itself, ringed bright only gives now, faint takes in.", style = MaterialTheme.typography.labelSmall)
    }
}

private val SHORT = mapOf(
    CenterId.SOLAR_PLEXUS to "Solar", CenterId.HEAD to "Head", CenterId.ROOT to "Root", CenterId.SPLEEN to "Spleen",
    CenterId.THROAT to "Throat", CenterId.SACRAL to "Sacral", CenterId.HEART to "Heart", CenterId.AJNA to "Ajna", CenterId.G to "G",
)
