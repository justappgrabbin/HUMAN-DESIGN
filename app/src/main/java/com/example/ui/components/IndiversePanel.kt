package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.BirthInput
import com.example.engine.IndiverseDimension
import com.example.engine.IndiverseView
import com.example.engine.IndiverseVisit
import com.example.engine.Mesh
import com.example.engine.PieceRelation
import com.example.engine.SeenDimension
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTraits
import com.example.firebase.NodeCalculationMode
import com.example.firebase.SavedChart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Walking into another person's Indiverse house. The house is shown as the visitor finds it, and beside it the map of the
 * visitor's own pieces onto the host's. Both come from the same mesh of lines, so they cannot disagree.
 */
@Composable
fun IndiversePanel(host: TwinTraits, charts: List<SavedChart>, modifier: Modifier = Modifier) {
    val others = charts.filter { it.birthDate.isNotBlank() }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current.applicationContext
    val visit by produceState<IndiverseVisit?>(null, host, chosen, others) {
        value = null
        val c = others.firstOrNull { it.id == chosen } ?: return@produceState
        value = withContext(Dispatchers.Default) { IndiverseView.visitFromBirth(host, c.asBirthInput(), context) }
    }
    Column(modifier.fillMaxWidth().testTag("indiverse_panel"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Visit someone's Indiverse", style = MaterialTheme.typography.titleSmall)
        if (others.isEmpty()) {
            Text("Add another chart to visit it.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("indiverse_none"))
        }
        others.forEach { c ->
            OutlinedButton(
                onClick = { chosen = c.id },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("indiverse_visit_${c.id}"),
            ) { Text(if (chosen == c.id) "In ${c.name.ifBlank { "chart" }}'s house" else "Visit ${c.name.ifBlank { "chart" }}") }
        }
        visit?.let { v ->
            v.dimensions.forEach { d -> DimensionHouse(d) }
        }
    }
}

@Composable
private fun DimensionHouse(d: SeenDimension) {
    Column(Modifier.fillMaxWidth().testTag("indiverse_${d.dimension.name.lowercase()}"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            "${d.dimension.title}: their gate ${d.hostGate}, yours ${d.visitorGate}, ${kindWords(d.mesh)}",
            style = MaterialTheme.typography.labelLarge,
        )
        // The house as it stands, roof at the top: what you find at each place.
        Text(
            (6 downTo 1).joinToString("\n") { place ->
                val found = d.pieces.firstOrNull { it.foundAt == place }
                "$place  " + (found?.let { "piece ${it.line}" + if (it.line != place) " (built at ${it.builtAt})" else "" } ?: "not found")
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("indiverse_house_${d.dimension.name.lowercase()}"),
        )
        // The map: where each of your own pieces is in theirs.
        Text(
            d.pieces.joinToString("  ") { p ->
                "${p.line}" + when (p.relation) {
                    PieceRelation.SAME_PLACE -> "=${p.foundAt}"
                    PieceRelation.OPPOSITE_SIDE -> "→${p.foundAt}"
                    PieceRelation.NOT_FOUND -> "?"
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("indiverse_map_${d.dimension.name.lowercase()}"),
        )
    }
}

private fun kindWords(m: Mesh.Quality) = when {
    !m.meshes -> "nothing meshes"
    m.kind == Mesh.Kind.RESONANCE -> "resonance ${"%d".format((m.strength * 100).toInt())}%"
    else -> "harmony ${"%d".format((m.strength * 100).toInt())}%"
}

private fun SavedChart.asBirthInput(): BirthInput = BirthInput(
    name = name.ifBlank { "Chart" },
    birthDate = birthDate,
    birthTime = birthTime,
    timezoneId = timezoneId,
    utcOffsetMinutes = utcOffsetMinutes.toInt(),
    uncertaintyMinutes = uncertaintyMinutes.toInt(),
    nodeMode = NodeCalculationMode.fromWire(nodeMode),
    placeLabel = placeLabel,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
)
