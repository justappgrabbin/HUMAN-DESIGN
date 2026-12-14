package com.example.firebase

import android.content.Context
import com.example.engine.CultivationLayer
import com.example.engine.EvidenceProgressionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class EmotionalWaveLogEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val waveLevel: Int, // -3 (low) .. +3 (high)
    val note: String,
    val contextTag: String,
)

data class ConditioningAuditEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val centerName: String,
    val triggerNote: String,
    val bodyResponse: String,
    val boundaryShift: String,
)

data class PhsExperimentEntry(
    val id: String,
    val chartId: String,
    val timestampMs: Long,
    val focusDomain: String, // "Determination" | "Environment" | "Cognition" | "Motivation"
    val protocolNote: String,
    val observedDigestiveOrFocusResponse: String,
)

data class DecisionDeliberationRecord(
    val id: String,
    val chartId: String,
    val createdAtMs: Long,
    val issueTitle: String,
    val optionA: String,
    val optionB: String,
    val chosenDirection: String,
    val reversibilityNote: String,
    val outcomeStatus: String, // "Pending Review" | "Confirmed Helpful" | "Mixed" | "Regret / Reversed"
    val outcomeNotes: String,
)

data class CultivationProfile(
    val northStar: String = "",
    val quarterGoal: String = "",
    val currentPattern: String = "",
    val riskSignal: String = "",
    val soundingBoard: String = "",
)

data class CultivationTrialEntry(
    val id: String,
    val layer: CultivationLayer,
    val optionA: String,
    val optionB: String,
    val outcomeNote: String,
    val createdAtMs: Long,
)

data class StellarFindingEntry(
    val id: String,
    val systemId: String,
    val statement: String,
    val evidenceState: EvidenceProgressionState,
    val verificationNote: String,
    val updatedAtMs: Long,
)

data class Resonance16Snapshot(
    val mechanicNotes: Map<String, String> = emptyMap(), // key e.g. "gate:41", "channel:1-8", "variable:D"
    val emotionalWaveLogs: List<EmotionalWaveLogEntry> = emptyList(),
    val conditioningAudits: List<ConditioningAuditEntry> = emptyList(),
    val phsLogs: List<PhsExperimentEntry> = emptyList(),
    val deliberations: List<DecisionDeliberationRecord> = emptyList(),
    val cultivationProfile: CultivationProfile = CultivationProfile(),
    val cultivationTrials: List<CultivationTrialEntry> = emptyList(),
    val stellarFindings: List<StellarFindingEntry> = emptyList(),
)

/**
 * Local JSON persistence store for all advanced HD self-exploration logs, per-mechanic notes,
 * Decision Cabinet deliberations, MyLife 6-Layer OS Cultivation, and Stellar Lab provenance entries.
 */
class Resonance16Store(context: Context) {
    private val file = File(context.applicationContext.filesDir, "resonance16_store.json")
    private val lock = Any()
    private val _state = MutableStateFlow(load())
    val stateFlow: StateFlow<Resonance16Snapshot> = _state.asStateFlow()

    fun saveMechanicNote(key: String, note: String) {
        mutate { snap ->
            val updated = snap.mechanicNotes.toMutableMap()
            val trimmed = note.trim().take(2000)
            if (trimmed.isEmpty()) updated.remove(key) else updated[key] = trimmed
            snap.copy(mechanicNotes = updated)
        }
    }

    fun addEmotionalWaveLog(chartId: String, waveLevel: Int, note: String, contextTag: String) {
        val entry = EmotionalWaveLogEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            waveLevel = waveLevel.coerceIn(-3, 3),
            note = note.trim().take(500),
            contextTag = contextTag.trim().take(80),
        )
        mutate { it.copy(emotionalWaveLogs = listOf(entry) + it.emotionalWaveLogs) }
    }

    fun deleteEmotionalWaveLog(id: String) {
        mutate { it.copy(emotionalWaveLogs = it.emotionalWaveLogs.filterNot { e -> e.id == id }) }
    }

    fun addConditioningAudit(chartId: String, centerName: String, triggerNote: String, bodyResponse: String, boundaryShift: String) {
        val entry = ConditioningAuditEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            centerName = centerName.trim().take(60),
            triggerNote = triggerNote.trim().take(400),
            bodyResponse = bodyResponse.trim().take(400),
            boundaryShift = boundaryShift.trim().take(400),
        )
        mutate { it.copy(conditioningAudits = listOf(entry) + it.conditioningAudits) }
    }

    fun deleteConditioningAudit(id: String) {
        mutate { it.copy(conditioningAudits = it.conditioningAudits.filterNot { e -> e.id == id }) }
    }

    fun addPhsLog(chartId: String, focusDomain: String, protocolNote: String, responseNote: String) {
        val entry = PhsExperimentEntry(
            id = newId(),
            chartId = chartId,
            timestampMs = System.currentTimeMillis(),
            focusDomain = focusDomain.trim().take(40),
            protocolNote = protocolNote.trim().take(400),
            observedDigestiveOrFocusResponse = responseNote.trim().take(500),
        )
        mutate { it.copy(phsLogs = listOf(entry) + it.phsLogs) }
    }

    fun saveDecisionDeliberation(
        chartId: String,
        issueTitle: String,
        optionA: String,
        optionB: String,
        chosenDirection: String,
        reversibilityNote: String,
    ) {
        val entry = DecisionDeliberationRecord(
            id = newId(),
            chartId = chartId,
            createdAtMs = System.currentTimeMillis(),
            issueTitle = issueTitle.trim().take(200),
            optionA = optionA.trim().take(300),
            optionB = optionB.trim().take(300),
            chosenDirection = chosenDirection.trim().take(200),
            reversibilityNote = reversibilityNote.trim().take(300),
            outcomeStatus = "Pending Review",
            outcomeNotes = "",
        )
        mutate { it.copy(deliberations = listOf(entry) + it.deliberations) }
    }

    fun updateDeliberationOutcome(id: String, status: String, notes: String) {
        mutate { snap ->
            snap.copy(
                deliberations = snap.deliberations.map { d ->
                    if (d.id != id) d else d.copy(outcomeStatus = status, outcomeNotes = notes.trim().take(600))
                }
            )
        }
    }

    fun saveCultivationProfile(profile: CultivationProfile) {
        mutate { it.copy(cultivationProfile = profile) }
    }

    fun addCultivationTrial(layer: CultivationLayer, optionA: String, optionB: String, outcomeNote: String) {
        val entry = CultivationTrialEntry(
            id = newId(),
            layer = layer,
            optionA = optionA.trim().take(300),
            optionB = optionB.trim().take(300),
            outcomeNote = outcomeNote.trim().take(400),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(cultivationTrials = listOf(entry) + it.cultivationTrials) }
    }

    fun addStellarFinding(systemId: String, statement: String, verificationNote: String) {
        val entry = StellarFindingEntry(
            id = newId(),
            systemId = systemId,
            statement = statement.trim().take(400),
            evidenceState = EvidenceProgressionState.PREDICTED,
            verificationNote = verificationNote.trim().take(400),
            updatedAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(stellarFindings = listOf(entry) + it.stellarFindings) }
    }

    fun advanceStellarFindingState(id: String) {
        mutate { snap ->
            snap.copy(
                stellarFindings = snap.stellarFindings.map { f ->
                    if (f.id != id) f else f.copy(evidenceState = f.evidenceState.next(), updatedAtMs = System.currentTimeMillis())
                }
            )
        }
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)

    private fun mutate(transform: (Resonance16Snapshot) -> Resonance16Snapshot) {
        synchronized(lock) {
            val next = transform(_state.value)
            _state.value = next
            save(next)
        }
    }

    private fun load(): Resonance16Snapshot = runCatching {
        if (!file.exists()) return Resonance16Snapshot()
        val root = JSONObject(file.readText())
        val notesObj = root.optJSONObject("mechanicNotes") ?: JSONObject()
        val notes = buildMap<String, String> {
            val keys = notesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, notesObj.getString(k))
            }
        }
        val waveArr = root.optJSONArray("emotionalWaveLogs") ?: JSONArray()
        val waves = (0 until waveArr.length()).map { i ->
            val o = waveArr.getJSONObject(i)
            EmotionalWaveLogEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                waveLevel = o.optInt("waveLevel", 0),
                note = o.optString("note", ""),
                contextTag = o.optString("contextTag", ""),
            )
        }
        val condArr = root.optJSONArray("conditioningAudits") ?: JSONArray()
        val conds = (0 until condArr.length()).map { i ->
            val o = condArr.getJSONObject(i)
            ConditioningAuditEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                centerName = o.optString("centerName", ""),
                triggerNote = o.optString("triggerNote", ""),
                bodyResponse = o.optString("bodyResponse", ""),
                boundaryShift = o.optString("boundaryShift", ""),
            )
        }
        val phsArr = root.optJSONArray("phsLogs") ?: JSONArray()
        val phs = (0 until phsArr.length()).map { i ->
            val o = phsArr.getJSONObject(i)
            PhsExperimentEntry(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                timestampMs = o.optLong("timestampMs", 0L),
                focusDomain = o.optString("focusDomain", "Determination"),
                protocolNote = o.optString("protocolNote", ""),
                observedDigestiveOrFocusResponse = o.optString("observedDigestiveOrFocusResponse", ""),
            )
        }
        val delArr = root.optJSONArray("deliberations") ?: JSONArray()
        val dels = (0 until delArr.length()).map { i ->
            val o = delArr.getJSONObject(i)
            DecisionDeliberationRecord(
                id = o.getString("id"),
                chartId = o.optString("chartId", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
                issueTitle = o.optString("issueTitle", ""),
                optionA = o.optString("optionA", ""),
                optionB = o.optString("optionB", ""),
                chosenDirection = o.optString("chosenDirection", ""),
                reversibilityNote = o.optString("reversibilityNote", ""),
                outcomeStatus = o.optString("outcomeStatus", "Pending Review"),
                outcomeNotes = o.optString("outcomeNotes", ""),
            )
        }
        val cpObj = root.optJSONObject("cultivationProfile")
        val cp = if (cpObj != null) CultivationProfile(
            northStar = cpObj.optString("northStar", ""),
            quarterGoal = cpObj.optString("quarterGoal", ""),
            currentPattern = cpObj.optString("currentPattern", ""),
            riskSignal = cpObj.optString("riskSignal", ""),
            soundingBoard = cpObj.optString("soundingBoard", ""),
        ) else CultivationProfile()

        val ctArr = root.optJSONArray("cultivationTrials") ?: JSONArray()
        val cts = (0 until ctArr.length()).map { i ->
            val o = ctArr.getJSONObject(i)
            CultivationTrialEntry(
                id = o.getString("id"),
                layer = runCatching { CultivationLayer.valueOf(o.optString("layer", "BODY_OS")) }.getOrDefault(CultivationLayer.BODY_OS),
                optionA = o.optString("optionA", ""),
                optionB = o.optString("optionB", ""),
                outcomeNote = o.optString("outcomeNote", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
            )
        }
        val sfArr = root.optJSONArray("stellarFindings") ?: JSONArray()
        val sfs = (0 until sfArr.length()).map { i ->
            val o = sfArr.getJSONObject(i)
            StellarFindingEntry(
                id = o.getString("id"),
                systemId = o.optString("systemId", "stellar_proximology"),
                statement = o.optString("statement", ""),
                evidenceState = runCatching { EvidenceProgressionState.valueOf(o.optString("evidenceState", "PREDICTED")) }.getOrDefault(EvidenceProgressionState.PREDICTED),
                verificationNote = o.optString("verificationNote", ""),
                updatedAtMs = o.optLong("updatedAtMs", 0L),
            )
        }
        Resonance16Snapshot(notes, waves, conds, phs, dels, cp, cts, sfs)
    }.getOrDefault(Resonance16Snapshot())

    private fun save(snap: Resonance16Snapshot) {
        val root = JSONObject()
        root.put("mechanicNotes", JSONObject().apply {
            snap.mechanicNotes.forEach { (k, v) -> put(k, v) }
        })
        root.put("emotionalWaveLogs", JSONArray().apply {
            snap.emotionalWaveLogs.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("waveLevel", e.waveLevel); put("note", e.note); put("contextTag", e.contextTag)
                })
            }
        })
        root.put("conditioningAudits", JSONArray().apply {
            snap.conditioningAudits.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("centerName", e.centerName); put("triggerNote", e.triggerNote)
                    put("bodyResponse", e.bodyResponse); put("boundaryShift", e.boundaryShift)
                })
            }
        })
        root.put("phsLogs", JSONArray().apply {
            snap.phsLogs.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("chartId", e.chartId); put("timestampMs", e.timestampMs)
                    put("focusDomain", e.focusDomain); put("protocolNote", e.protocolNote)
                    put("observedDigestiveOrFocusResponse", e.observedDigestiveOrFocusResponse)
                })
            }
        })
        root.put("deliberations", JSONArray().apply {
            snap.deliberations.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("chartId", d.chartId); put("createdAtMs", d.createdAtMs)
                    put("issueTitle", d.issueTitle); put("optionA", d.optionA); put("optionB", d.optionB)
                    put("chosenDirection", d.chosenDirection); put("reversibilityNote", d.reversibilityNote)
                    put("outcomeStatus", d.outcomeStatus); put("outcomeNotes", d.outcomeNotes)
                })
            }
        })
        root.put("cultivationProfile", JSONObject().apply {
            put("northStar", snap.cultivationProfile.northStar)
            put("quarterGoal", snap.cultivationProfile.quarterGoal)
            put("currentPattern", snap.cultivationProfile.currentPattern)
            put("riskSignal", snap.cultivationProfile.riskSignal)
            put("soundingBoard", snap.cultivationProfile.soundingBoard)
        })
        root.put("cultivationTrials", JSONArray().apply {
            snap.cultivationTrials.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("layer", t.layer.name); put("optionA", t.optionA)
                    put("optionB", t.optionB); put("outcomeNote", t.outcomeNote); put("createdAtMs", t.createdAtMs)
                })
            }
        })
        root.put("stellarFindings", JSONArray().apply {
            snap.stellarFindings.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("systemId", f.systemId); put("statement", f.statement)
                    put("evidenceState", f.evidenceState.name); put("verificationNote", f.verificationNote)
                    put("updatedAtMs", f.updatedAtMs)
                })
            }
        })
        file.writeText(root.toString())
    }
}
