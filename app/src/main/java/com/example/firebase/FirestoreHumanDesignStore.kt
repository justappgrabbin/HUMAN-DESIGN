package com.example.firebase

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreHumanDesignStore(
    context: Context,
    private val db: FirebaseFirestore = FirestoreProvider.get(context),
) : HumanDesignStore {

    private val localBackup = LocalHumanDesignRepository(context)

    private fun userDoc(userId: String) = db.collection("users").document(userId)
    private fun chartsCol(userId: String) = userDoc(userId).collection("charts")
    private fun experimentsCol(userId: String) = userDoc(userId).collection("experiments")
    private fun consultationsCol(userId: String) = userDoc(userId).collection("consultations")
    private fun manualsCol(userId: String) = userDoc(userId).collection("manuals")

    suspend fun ensureUserRoot(userId: String, displayName: String, email: String?) {
        if (userId.isBlank()) return
        val path = "users/$userId"
        val payload = buildMap<String, Any> {
            put("displayName", displayName.trim().ifBlank { "Resident" }.take(120))
            email?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("email", it) }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        runCatching {
            userDoc(userId).set(payload).await()
        }.onFailure { e ->
            logFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun migrateLocalRecordsIfCloudEmpty(userId: String) {
        if (userId.isBlank()) return
        runCatching {
            val existingCharts = chartsCol(userId).limit(1).get().await()
            if (!existingCharts.isEmpty) return@runCatching

            val snapshotFile = java.io.File(
                userDoc(userId).firestore.app.applicationContext.filesDir,
                "local_human_design_store.json",
            )
            if (!snapshotFile.exists()) return@runCatching
            val root = org.json.JSONObject(snapshotFile.readText())
            val batch = db.batch()
            val chartIdMap = mutableMapOf<String, String>()

            val chartsArr = root.optJSONArray("charts") ?: org.json.JSONArray()
            for (i in 0 until chartsArr.length()) {
                val o = chartsArr.optJSONObject(i) ?: continue
                val oldId = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val newId = "mig_${oldId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)}"
                chartIdMap[oldId] = newId
                val map = buildMap<String, Any> {
                    put("userId", userId)
                    put("name", o.optString("name", "Chart").ifBlank { "Chart" }.take(100))
                    put("birthDate", o.optString("birthDate", "1990-06-15"))
                    put("birthTime", o.optString("birthTime", "14:30"))
                    put("timezoneId", o.optString("timezoneId", "America/New_York").ifBlank { "UTC" })
                    put("utcOffsetMinutes", o.optLong("utcOffsetMinutes", 0L).coerceIn(-840L, 840L))
                    put("uncertaintyMinutes", o.optLong("uncertaintyMinutes", 0L).coerceIn(0L, 1440L))
                    put("nodeMode", if (o.optString("nodeMode") == "mean") "mean" else "true")
                    o.optString("placeLabel").takeIf { it.isNotBlank() }?.take(160)?.let { put("placeLabel", it) }
                    if (o.has("latitudeDeg") && !o.isNull("latitudeDeg")) put("latitudeDeg", o.getDouble("latitudeDeg"))
                    if (o.has("longitudeDeg") && !o.isNull("longitudeDeg")) put("longitudeDeg", o.getDouble("longitudeDeg"))
                    put("primaryChart", o.optBoolean("primaryChart", i == 0))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(chartsCol(userId).document(newId), map)
            }

            val expArr = root.optJSONArray("experiments") ?: org.json.JSONArray()
            for (i in 0 until expArr.length()) {
                val o = expArr.optJSONObject(i) ?: continue
                val oldId = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val newId = "mig_${oldId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)}"
                val oldChartId = o.optString("chartId", "")
                val mappedChartId = chartIdMap[oldChartId] ?: oldChartId.ifBlank { "default" }
                val map = mapOf(
                    "userId" to userId,
                    "chartId" to mappedChartId,
                    "dayNumber" to o.optLong("dayNumber", 1L).coerceIn(1L, 3650L),
                    "hypothesis" to o.optString("hypothesis", "").take(600),
                    "context" to o.optString("context", "").take(800),
                    "somaticSignal" to o.optString("somaticSignal", "").take(600),
                    "actionTaken" to o.optString("actionTaken", "").take(800),
                    "outcome" to o.optString("outcome", "").take(800),
                    "verdict" to ExperimentVerdict.fromWire(o.optString("verdict", "observing")).wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(experimentsCol(userId).document(newId), map)
            }

            val manArr = root.optJSONArray("manuals") ?: org.json.JSONArray()
            for (i in 0 until manArr.length()) {
                val o = manArr.optJSONObject(i) ?: continue
                val oldId = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val newId = "mig_${oldId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)}"
                val oldChartId = o.optString("chartId", "")
                val mappedChartId = chartIdMap[oldChartId] ?: oldChartId.ifBlank { "default" }
                val map = mapOf(
                    "userId" to userId,
                    "chartId" to mappedChartId,
                    "version" to o.optLong("version", 1L).coerceAtLeast(1L),
                    "title" to o.optString("title", "Personal Self-Manual").ifBlank { "Personal Self-Manual" }.take(200),
                    "valueHierarchy" to o.optString("valueHierarchy", "").take(4000),
                    "decisionPrinciples" to o.optString("decisionPrinciples", "").take(4000),
                    "coreTension" to o.optString("coreTension", "").take(3000),
                    "operatingQuestions" to o.optString("operatingQuestions", "").take(3000),
                    "fullMarkdown" to o.optString("fullMarkdown", "").take(32000),
                    "consentedForChoiceSupport" to o.optBoolean("consentedForChoiceSupport", true),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(manualsCol(userId).document(newId), map)
            }

            batch.commit().await()
        }.onFailure { e ->
            logFirestoreError(e, OperationType.WRITE, "users/$userId/migration")
        }
    }

    override fun observeCharts(userId: String): Flow<List<SavedChart>> = callbackFlow {
        val path = "users/$userId/charts"
        val registration = chartsCol(userId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                logFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                runCatching { doc.toSavedChart() }.getOrNull()
            }.sortedWith(
                compareByDescending<SavedChart> { it.primaryChart }
                    .thenByDescending { it.updatedAt ?: it.createdAt ?: RecordTimestamp(0, 0) }
            )
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    override suspend fun createChart(
        userId: String,
        name: String,
        birthDate: String,
        birthTime: String,
        timezoneId: String,
        utcOffsetMinutes: Int,
        uncertaintyMinutes: Int,
        nodeMode: NodeCalculationMode,
        placeLabel: String?,
        primaryChart: Boolean,
        latitudeDeg: Double?,
        longitudeDeg: Double?,
    ): Result<String> {
        val id = newDocId()
        val path = "users/$userId/charts/$id"
        val payload = buildMap<String, Any> {
            put("userId", userId)
            put("name", name.trim().ifBlank { "Chart" }.take(100))
            put("birthDate", birthDate.take(20))
            put("birthTime", birthTime.take(20))
            put("timezoneId", timezoneId.trim().ifBlank { "UTC" }.take(100))
            put("utcOffsetMinutes", utcOffsetMinutes.toLong().coerceIn(-840L, 840L))
            put("uncertaintyMinutes", uncertaintyMinutes.toLong().coerceIn(0L, 1440L))
            put("nodeMode", nodeMode.wireValue)
            placeLabel?.trim()?.take(160)?.takeIf { it.isNotEmpty() }?.let { put("placeLabel", it) }
            if (latitudeDeg != null) put("latitudeDeg", latitudeDeg)
            if (longitudeDeg != null) put("longitudeDeg", longitudeDeg)
            put("primaryChart", primaryChart)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return runCatching {
            chartsCol(userId).document(id).set(payload).await()
            localBackup.createChart(
                userId, name, birthDate, birthTime, timezoneId,
                utcOffsetMinutes, uncertaintyMinutes, nodeMode,
                placeLabel, primaryChart, latitudeDeg, longitudeDeg,
            )
            id
        }.onFailure { e -> logFirestoreError(e, OperationType.CREATE, path) }
    }

    override suspend fun updateChart(
        userId: String,
        chartId: String,
        name: String,
        birthDate: String,
        birthTime: String,
        timezoneId: String,
        utcOffsetMinutes: Int,
        uncertaintyMinutes: Int,
        nodeMode: NodeCalculationMode,
        placeLabel: String?,
        primaryChart: Boolean,
        latitudeDeg: Double?,
        longitudeDeg: Double?,
    ): Result<Unit> {
        val path = "users/$userId/charts/$chartId"
        return runCatching {
            val docRef = chartsCol(userId).document(chartId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val createdValue: Any = existing?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
            val payload = buildMap<String, Any> {
                put("userId", userId)
                put("name", name.trim().ifBlank { "Chart" }.take(100))
                put("birthDate", birthDate.take(20))
                put("birthTime", birthTime.take(20))
                put("timezoneId", timezoneId.trim().ifBlank { "UTC" }.take(100))
                put("utcOffsetMinutes", utcOffsetMinutes.toLong().coerceIn(-840L, 840L))
                put("uncertaintyMinutes", uncertaintyMinutes.toLong().coerceIn(0L, 1440L))
                put("nodeMode", nodeMode.wireValue)
                placeLabel?.trim()?.take(160)?.takeIf { it.isNotEmpty() }?.let { put("placeLabel", it) }
                if (latitudeDeg != null) put("latitudeDeg", latitudeDeg)
                if (longitudeDeg != null) put("longitudeDeg", longitudeDeg)
                put("primaryChart", primaryChart)
                put("createdAt", createdValue)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.UPDATE, path) }
    }

    override suspend fun deleteChart(userId: String, chartId: String): Result<Unit> {
        val path = "users/$userId/charts/$chartId"
        return runCatching {
            chartsCol(userId).document(chartId).delete().await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.DELETE, path) }
    }

    override fun observeExperiments(userId: String, chartId: String): Flow<List<SelfExperimentEntry>> = callbackFlow {
        val path = "users/$userId/experiments"
        val registration = experimentsCol(userId)
            .whereEqualTo("chartId", chartId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { doc.toExperimentEntry() }.getOrNull()
                }.sortedWith(
                    compareBy<SelfExperimentEntry> { it.dayNumber }
                        .thenByDescending { it.updatedAt ?: it.createdAt ?: RecordTimestamp(0, 0) }
                )
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addExperiment(
        userId: String,
        chartId: String,
        dayNumber: Int,
        hypothesis: String,
        contextText: String,
        somaticSignal: String,
        actionTaken: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<String> {
        val id = newDocId()
        val path = "users/$userId/experiments/$id"
        val payload = mapOf(
            "userId" to userId,
            "chartId" to chartId,
            "dayNumber" to dayNumber.toLong().coerceIn(1L, 3650L),
            "hypothesis" to hypothesis.trim().take(600),
            "context" to contextText.trim().take(800),
            "somaticSignal" to somaticSignal.trim().take(600),
            "actionTaken" to actionTaken.trim().take(800),
            "outcome" to outcome.trim().take(800),
            "verdict" to verdict.wireValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return runCatching {
            experimentsCol(userId).document(id).set(payload).await()
            id
        }.onFailure { e -> logFirestoreError(e, OperationType.CREATE, path) }
    }

    override suspend fun updateExperimentOutcome(
        userId: String,
        experimentId: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<Unit> {
        val path = "users/$userId/experiments/$experimentId"
        return runCatching {
            experimentsCol(userId).document(experimentId).update(
                mapOf(
                    "outcome" to outcome.trim().take(800),
                    "verdict" to verdict.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.UPDATE, path) }
    }

    override suspend fun deleteExperiment(userId: String, experimentId: String): Result<Unit> {
        val path = "users/$userId/experiments/$experimentId"
        return runCatching {
            experimentsCol(userId).document(experimentId).delete().await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.DELETE, path) }
    }

    override fun observeConsultations(userId: String, chartId: String): Flow<List<ConsultationMessage>> = callbackFlow {
        val path = "users/$userId/consultations"
        val registration = consultationsCol(userId)
            .whereEqualTo("chartId", chartId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { doc.toConsultationMessage() }.getOrNull()
                }.sortedBy { it.createdAt ?: RecordTimestamp(0, 0) }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addConsultationMessage(
        userId: String,
        chartId: String,
        role: String,
        content: String,
        mapContext: String?,
    ): Result<String> {
        val id = newDocId()
        val path = "users/$userId/consultations/$id"
        val cleanRole = role.takeIf { it in setOf("user", "model", "assistant", "system") } ?: "user"
        val payload = buildMap<String, Any> {
            put("userId", userId)
            put("chartId", chartId)
            put("role", cleanRole)
            put("content", content.trim().ifBlank { "Reading entry" }.take(24000))
            mapContext?.trim()?.take(300)?.takeIf { it.isNotEmpty() }?.let { put("mapContext", it) }
            put("createdAt", FieldValue.serverTimestamp())
        }
        return runCatching {
            consultationsCol(userId).document(id).set(payload).await()
            id
        }.onFailure { e -> logFirestoreError(e, OperationType.CREATE, path) }
    }

    override suspend fun clearConsultations(userId: String, messageIds: List<String>): Result<Unit> {
        val path = "users/$userId/consultations"
        return runCatching {
            if (messageIds.isEmpty()) return@runCatching
            val batch = db.batch()
            messageIds.forEach { msgId ->
                batch.delete(consultationsCol(userId).document(msgId))
            }
            batch.commit().await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.DELETE, path) }
    }

    override fun observeSelfManuals(userId: String, chartId: String): Flow<List<SelfManualProfile>> = callbackFlow {
        val path = "users/$userId/manuals"
        val registration = manualsCol(userId)
            .whereEqualTo("chartId", chartId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { doc.toSelfManualProfile() }.getOrNull()
                }.sortedByDescending { it.version }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveSelfManual(
        userId: String,
        chartId: String,
        version: Int,
        title: String,
        valueHierarchy: String,
        decisionPrinciples: String,
        coreTension: String,
        operatingQuestions: String,
        fullMarkdown: String,
        consentedForChoiceSupport: Boolean,
    ): Result<String> {
        val id = newDocId()
        val path = "users/$userId/manuals/$id"
        val payload = mapOf(
            "userId" to userId,
            "chartId" to chartId,
            "version" to version.toLong().coerceAtLeast(1L),
            "title" to title.trim().ifEmpty { "Personal Self-Manual V$version" }.take(200),
            "valueHierarchy" to valueHierarchy.trim().ifEmpty { "Pending calibration" }.take(4000),
            "decisionPrinciples" to decisionPrinciples.trim().ifEmpty { "Follow Inner Authority" }.take(4000),
            "coreTension" to coreTension.trim().ifEmpty { "Autonomy vs Security" }.take(3000),
            "operatingQuestions" to operatingQuestions.trim().ifEmpty { "What am I protecting right now?" }.take(3000),
            "fullMarkdown" to fullMarkdown.trim().ifEmpty { title }.take(32000),
            "consentedForChoiceSupport" to consentedForChoiceSupport,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return runCatching {
            manualsCol(userId).document(id).set(payload).await()
            id
        }.onFailure { e -> logFirestoreError(e, OperationType.CREATE, path) }
    }

    override suspend fun deleteSelfManual(userId: String, manualId: String): Result<Unit> {
        val path = "users/$userId/manuals/$manualId"
        return runCatching {
            manualsCol(userId).document(manualId).delete().await()
            Unit
        }.onFailure { e -> logFirestoreError(e, OperationType.DELETE, path) }
    }

    private fun newDocId(): String = UUID.randomUUID().toString().replace("-", "").take(24)

    private fun DocumentSnapshot.toRecordTs(field: String): RecordTimestamp? {
        val ts: Timestamp? = getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ts?.let { RecordTimestamp(it.seconds, it.nanoseconds) }
    }

    private fun DocumentSnapshot.toSavedChart(): SavedChart = SavedChart(
        id = id,
        userId = getString("userId") ?: "",
        name = getString("name") ?: "Chart",
        birthDate = getString("birthDate") ?: "1990-06-15",
        birthTime = getString("birthTime") ?: "14:30",
        timezoneId = getString("timezoneId") ?: "UTC",
        utcOffsetMinutes = getLong("utcOffsetMinutes") ?: 0L,
        uncertaintyMinutes = getLong("uncertaintyMinutes") ?: 0L,
        nodeMode = getString("nodeMode") ?: "true",
        placeLabel = getString("placeLabel"),
        latitudeDeg = getDouble("latitudeDeg"),
        longitudeDeg = getDouble("longitudeDeg"),
        primaryChart = getBoolean("primaryChart") ?: false,
        createdAt = toRecordTs("createdAt"),
        updatedAt = toRecordTs("updatedAt"),
    )

    private fun DocumentSnapshot.toExperimentEntry(): SelfExperimentEntry = SelfExperimentEntry(
        id = id,
        userId = getString("userId") ?: "",
        chartId = getString("chartId") ?: "",
        dayNumber = getLong("dayNumber") ?: 1L,
        hypothesis = getString("hypothesis") ?: "",
        context = getString("context") ?: "",
        somaticSignal = getString("somaticSignal") ?: "",
        actionTaken = getString("actionTaken") ?: "",
        outcome = getString("outcome") ?: "",
        verdict = getString("verdict") ?: "observing",
        createdAt = toRecordTs("createdAt"),
        updatedAt = toRecordTs("updatedAt"),
    )

    private fun DocumentSnapshot.toConsultationMessage(): ConsultationMessage = ConsultationMessage(
        id = id,
        userId = getString("userId") ?: "",
        chartId = getString("chartId") ?: "",
        role = getString("role") ?: "user",
        content = getString("content") ?: "",
        mapContext = getString("mapContext"),
        createdAt = toRecordTs("createdAt"),
    )

    private fun DocumentSnapshot.toSelfManualProfile(): SelfManualProfile = SelfManualProfile(
        id = id,
        userId = getString("userId") ?: "",
        chartId = getString("chartId") ?: "",
        version = getLong("version") ?: 1L,
        title = getString("title") ?: "",
        valueHierarchy = getString("valueHierarchy") ?: "",
        decisionPrinciples = getString("decisionPrinciples") ?: "",
        coreTension = getString("coreTension") ?: "",
        operatingQuestions = getString("operatingQuestions") ?: "",
        fullMarkdown = getString("fullMarkdown") ?: "",
        consentedForChoiceSupport = getBoolean("consentedForChoiceSupport") ?: true,
        createdAt = toRecordTs("createdAt"),
        updatedAt = toRecordTs("updatedAt"),
    )
}
