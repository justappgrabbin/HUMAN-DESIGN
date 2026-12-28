package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.HexagramJoin
import com.example.engine.TriggeredHexagram
import com.example.engine.TwinTraits
import com.example.engine.TwinTriggerEngine
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import java.util.Locale
import kotlin.math.abs

/** What has reached the twin: the hexagrams its letters made, the chains they joined into, and the traits they moved. */
@Composable
fun TwinTriggersPanel(
    traits: TwinTraits,
    triggers: TwinTriggerState,
    frame: ZodiacFrame,
    canGoBack: Boolean,
    onSay: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var words by rememberSaveable { mutableStateOf("") }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxWidth().testTag("twin_triggers_panel"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Text("What reaches it", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = words,
            onValueChange = { words = it },
            label = { Text("Say something to it") },
            modifier = Modifier.fillMaxWidth().testTag("twin_say_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSay(words); words = "" },
                enabled = words.any { it.isLetter() },
                modifier = Modifier.heightIn(min = 48.dp).testTag("twin_say_button"),
            ) { Text("Say it") }
            OutlinedButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.heightIn(min = 48.dp).testTag("twin_back_button")) {
                Text("Take the last one back")
            }
        }
        val most = triggers.counts.entries.sortedByDescending { it.value }.take(6)
        if (most.isNotEmpty()) {
            Text(
                most.joinToString("   ") { "${TriggeredHexagram(gate = it.key).glyph} ${it.key} ×${it.value}" },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("twin_hexagram_counts"),
            )
        }
        Text(
            if (triggers.openChain.isEmpty()) "Words waiting to make a hexagram: ${triggers.waiting.size} of 3"
            else "Open now: ${chainText(triggers.openChain)}",
            style = MaterialTheme.typography.bodySmall,
            color = quiet,
        )
        triggers.day[frame]?.let { (gate, line) ->
            Text(
                "Under the day's mesh in ${frame.shortLabel}: ${gate}.${line}",
                style = MaterialTheme.typography.bodySmall,
                color = quiet,
                modifier = Modifier.testTag("twin_day_mesh"),
            )
        }
        triggers.situations.take(3).forEach { s ->
            val stands = TwinTriggerEngine.standing(s, traits, System.currentTimeMillis(), frame)
            Column(Modifier.testTag("twin_situation"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(chainText(s.chain), style = MaterialTheme.typography.titleMedium)
                Text(
                    s.chain.map { it.gate }.distinct().joinToString(" · ") { traits.frame(frame).trait(it, 1).title.substringBefore(" - ") },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    if (stands.isCorrect) "It can act on this. ${stands.feelsLike}."
                    else "Not time yet. Acting on it now would bring ${stands.feelsLike.lowercase(Locale.US)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = quiet,
                )
            }
        }
        val moved = triggers.nudges.entries.filter { it.key.frame == frame }.sortedByDescending { abs(it.value) }.take(5)
        if (moved.isNotEmpty()) {
            Text("Moved most in ${frame.shortLabel}", style = MaterialTheme.typography.labelLarge)
            moved.forEach { (k, by) ->
                Text(
                    "${k.gate}.${k.line}  ${traits.frame(frame).trait(k.gate, k.line).title}  ${String.format(Locale.US, "%+.2f%%", by * 100)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Joined by the same amino acid (=) or by a channel (–). */
private fun chainText(chain: List<TriggeredHexagram>) = chain.joinToString("") {
    (when (it.joinedBy) { HexagramJoin.RESONANCE -> " = "; HexagramJoin.HARMONY -> " – "; null -> "" }) + "${it.glyph} ${it.gate}"
}
