package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.engine.BaseDimension
import com.example.engine.LetterDimension
import com.example.engine.LitWord
import com.example.engine.SwarmView
import com.example.engine.SwarmWord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Where there is no swarm to show. */
val NoSwarm: StateFlow<SwarmView?> = MutableStateFlow(null)

/** The swarm round the twin: the word it just made, what is growing, what it senses. The letters stay off unless asked for. */
@Composable
fun TwinSwarmPanel(view: SwarmView?, modifier: Modifier = Modifier) {
    var letters by rememberSaveable { mutableStateOf(false) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxWidth().testTag("twin_swarm_panel"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Text("Its swarm", style = MaterialTheme.typography.titleSmall)
        if (view == null) {
            Text("It moves while the twin is switched on.", style = MaterialTheme.typography.bodySmall, color = quiet)
            return@Column
        }

        val lead = view.leading
        Text(
            if (lead == null) "Waiting for the first capital here." else "${lead.dimension.dimension} leads: ${lead.letter.uppercase()} from ${lead.cameFrom}",
            style = MaterialTheme.typography.labelLarge,
            color = lead?.let { colorOf(it.dimension) } ?: quiet,
            modifier = Modifier.testTag("twin_swarm_leading"),
        )

        AnimatedContent(
            targetState = view.words.firstOrNull(),
            transitionSpec = { (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith fadeOut() },
            label = "word",
        ) { word ->
            if (word == null) {
                Text("Gathering letters.", style = MaterialTheme.typography.bodyMedium, color = quiet)
            } else {
                Column(Modifier.fillMaxWidth().testTag("twin_swarm_word")) {
                    Text(
                        word.sound,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = colorOf(LetterDimension.of(word.frame)),
                    )
                    Text(word.title.spoken, style = MaterialTheme.typography.titleMedium, color = colorOf(LetterDimension.of(word.frame)))
                    Text(
                        word.title.letters.toList().zip(word.gates).joinToString("  ") { (c, g) -> "${c.uppercase()} $g" },
                        style = MaterialTheme.typography.bodySmall,
                        color = quiet,
                        modifier = Modifier.testTag("twin_swarm_gates"),
                    )
                    Text(landed(word), style = MaterialTheme.typography.bodySmall, color = quiet)
                }
            }
        }

        if (view.lit.isNotEmpty()) {
            Text("Lit now", style = MaterialTheme.typography.labelLarge)
            // What opens a tool comes first; the rest are the freshest.
            view.lit.sortedByDescending { it.tools.isNotEmpty() }.take(8).forEach { LitRow(it, colorOf(LetterDimension.of(it.frame)), quiet) }
        }

        if (view.meetingNext.isNotEmpty()) {
            // Runs past once each time it changes.
            Text(
                "Coming in contact with: " + view.meetingNext.joinToString("  ·  "),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth().basicMarquee(iterations = 1).testTag("twin_swarm_ticker"),
            )
        }

        view.growing.forEach { g ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(g.piece, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colorOf(g.dimension), modifier = Modifier.weight(1f))
                Text(if (g.needs.isEmpty()) "toward ${g.toward}" else "toward ${g.toward}, needs ${g.needs.toSortedSet().joinToString(" ")}", style = MaterialTheme.typography.bodySmall, color = quiet, modifier = Modifier.weight(2f))
            }
        }

        Text("What it senses", style = MaterialTheme.typography.labelLarge)
        view.senses.forEach { s ->
            Row(Modifier.testTag("twin_sense_${s.sense}"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.sense, style = MaterialTheme.typography.bodySmall, color = colorOf(s.dimension), modifier = Modifier.width(64.dp))
                Text(s.of + (s.how?.let { ", ${it.name.lowercase()}" } ?: ""), style = MaterialTheme.typography.bodySmall)
            }
        }

        if (view.words.size > 1) {
            Text("Before that", style = MaterialTheme.typography.labelLarge)
            Text(
                buildAnnotatedString {
                    view.words.drop(1).take(6).forEachIndexed { i, w ->
                        if (i > 0) append("  ·  ")
                        withStyle(SpanStyle(color = colorOf(LetterDimension.of(w.frame)))) { append(w.title.spoken) }
                    }
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (view.walked.isNotEmpty()) {
            Text("Where it connected", style = MaterialTheme.typography.labelLarge)
            view.walked.take(4).forEach { w ->
                Text(
                    "${w.word} in ${w.place}, from ${w.cameFrom.distinct().joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("twin_swarm_walked"),
                )
            }
        }
        if (view.channels.isNotEmpty()) {
            Text("Became a channel", style = MaterialTheme.typography.labelLarge)
            view.channels.takeLast(4).forEach { Text("${it.a} → ${it.b}", style = MaterialTheme.typography.bodySmall) }
        }

        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show the letters", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(letters, { letters = it }, Modifier.testTag("twin_swarm_letters_switch"))
        }
        if (letters) {
            view.carried.forEach { (d, words) ->
                Text(
                    words.partition { it in view.active }.let { (on, off) ->
                        "${d.dimension}, ${on.size} of ${words.size} active: " + on.joinToString(", ") { it.title }.ifEmpty { "none" } +
                            (if (off.isEmpty()) "" else "\nAsleep: " + off.joinToString(", ") { it.title })
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colorOf(d),
                    modifier = Modifier.testTag("twin_swarm_carried_${d.dimension}"),
                )
            }
        }
        if (letters) {
            view.held.toSortedMap().forEach { (d, counts) ->
                Text(
                    "${d.field}: " + if (counts.isEmpty()) "none held" else counts.joinToString("  ") { "${it.letter}×${it.count}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colorOf(d),
                    modifier = Modifier.testTag("twin_swarm_letters_${d.dimension}"),
                )
            }
        }
    }
}

/** The word with the letters it has lost gone faint, what it opens, and how far that can be relied on. */
@Composable
private fun LitRow(w: LitWord, color: Color, quiet: Color) {
    Row(Modifier.fillMaxWidth().testTag("twin_lit_word"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            buildAnnotatedString {
                var i = 0
                w.title.spoken.forEach { c ->
                    val on = if (c.lowercaseChar() in 'a'..'z') w.lit[i++] else true
                    withStyle(SpanStyle(color = if (on) color else color.copy(alpha = 0.25f))) { append(c) }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Text(
            (w.tools.takeIf { it.isNotEmpty() }?.joinToString(", ", postfix = ": ") { it.label } ?: "Gate ${w.title.gates.joinToString("–")}: ") +
                if (w.isFull) "full" else "${(w.reliability * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodySmall,
            color = quiet,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun landed(word: SwarmWord): String {
    val gates = word.title.gates.joinToString("–") + (word.title.line?.let { ".$it" } ?: "")
    return "$gates in ${LetterDimension.of(word.frame).field}, led by ${word.leading.dimension}" + (word.channelFrom?.let { ", by the channel from $it" } ?: "")
}

/** Green for the Body, blue for the Mind, red for the Ego, yellow for Individuality. Space is all of them, so it takes the text's own. */
@Composable
private fun colorOf(d: BaseDimension): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (d) {
        BaseDimension.BEING -> if (dark) Color(0xFF7BD88F) else Color(0xFF1B7F3B)
        BaseDimension.EVOLUTION -> if (dark) Color(0xFF8AB4FF) else Color(0xFF1F5FBF)
        BaseDimension.DESIGN -> if (dark) Color(0xFFFF8A80) else Color(0xFFB3261E)
        BaseDimension.MOVEMENT -> if (dark) Color(0xFFFFD54F) else Color(0xFF8A6100)
        BaseDimension.SPACE -> MaterialTheme.colorScheme.onSurface
    }
}
