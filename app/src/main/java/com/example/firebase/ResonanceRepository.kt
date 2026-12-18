package com.example.firebase

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LocalChartCircleMeta(
    val chartId: String,
    val locationCity: String = "",
    val goalsAndDreams: String = "",
    val energeticOffering: String = "",
    val seekingSupport: String = "",
    val openForExchange: Boolean = true,
)

class ResonanceRepository(
    context: Context,
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null,
) {
    private val appContext = context.applicationContext
    private val localFile = File(appContext.filesDir, "resonance_network_local.json")
    private val localLock = Any()
    private val localMetaState = MutableStateFlow(loadLocalMeta())

    val localCircleMetaFlow: Flow<Map<String, LocalChartCircleMeta>> = localMetaState

    fun saveLocalCircleMeta(meta: LocalChartCircleMeta) {
        synchronized(localLock) {
            val next = localMetaState.value.toMutableMap()
            next[meta.chartId] = meta
            localMetaState.value = next
            persistLocalMeta(next)
        }
    }

    fun getLocalCircleMetaSnapshot(): Map<String, LocalChartCircleMeta> = localMetaState.value

    fun observeOwnCloudBeacon(userId: String): Flow<ResonanceBeacon?> {
        val firestore = db ?: return flowOf(null)
        if (userId.isBlank() || userId.startsWith("local") || userId.startsWith("test_")) {
            return flowOf(null)
        }
        return callbackFlow {
            val path = "residents/$userId"
            val registration = firestore.collection("residents").document(userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        logFirestoreError(error, OperationType.GET, path)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val profile = snapshot?.takeIf { it.exists() }
                        ?.toObject(ResidentProfile::class.java)
                        ?.copy(id = snapshot.id, userId = snapshot.id)
                    trySend(profile?.toResonanceBeacon())
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeOpenCloudBeacons(userId: String): Flow<List<ResonanceBeacon>> {
        val firestore = db ?: return flowOf(emptyList())
        if (userId.isBlank() || userId.startsWith("local") || userId.startsWith("test_")) {
            return flowOf(emptyList())
        }
        return callbackFlow {
            val path = "residents"
            val registration = firestore.collection("residents")
                .whereEqualTo("discoverable", true)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        logFirestoreError(error, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents.orEmpty()
                        .mapNotNull { doc ->
                            runCatching {
                                doc.toObject(ResidentProfile::class.java)
                                    ?.copy(id = doc.id, userId = doc.id)
                                    ?.takeIf { it.userId != userId && it.openForExchange }
                                    ?.toResonanceBeacon()
                            }.getOrNull()
                        }
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeMyResonanceLinks(userId: String): Flow<List<ResonanceLink>> {
        val firestore = db ?: return flowOf(emptyList())
        if (userId.isBlank() || userId.startsWith("local") || userId.startsWith("test_")) {
            return flowOf(emptyList())
        }
        return callbackFlow {
            val path = "resonance_links"
            val registration = firestore.collection("resonance_links")
                .whereArrayContains("memberUids", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        logFirestoreError(error, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        runCatching { doc.toResonanceLink() }.getOrNull()
                    }.sortedByDescending { it.updatedAt ?: it.createdAt ?: RecordTimestamp(0, 0) }
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun upsertOwnCloudBeacon(beacon: ResonanceBeacon): Result<Unit> {
        val firestore = db
            ?: return Result.failure(IllegalStateException("Sign in with Google to publish your Cloud Beacon."))
        val uid = auth?.currentUser?.uid ?: beacon.userId
        if (uid.isBlank() || uid.startsWith("local")) {
            return Result.failure(IllegalStateException("Sign in with Google to publish your Cloud Beacon."))
        }
        val path = "residents/$uid"
        return runCatching {
            val docRef = firestore.collection("residents").document(uid)
            val existing = runCatching { docRef.get().await().toObject(ResidentProfile::class.java) }.getOrNull()
            val merged = (existing ?: ResidentProfile(userId = uid)).copy(
                id = uid,
                userId = uid,
                displayName = beacon.displayName.ifBlank { existing?.displayName ?: "Resident" },
                hdType = beacon.hdType,
                authority = beacon.authority,
                profileCode = beacon.profileCode,
                incarnationCross = beacon.incarnationCross,
                incarnationQuarter = beacon.incarnationQuarter,
                definedCenters = beacon.definedCenters,
                activatedGates = beacon.activatedGates,
                sunEarthGateLines = beacon.sunEarthGateLines,
                draconicMeanSunGate = beacon.draconicMeanSunGate,
                draconicTrueSunGate = beacon.draconicTrueSunGate,
                faganSunGate = beacon.faganSunGate,
                locationCity = beacon.locationCity,
                timezoneId = beacon.timezoneId,
                utcOffsetMinutes = beacon.utcOffsetMinutes,
                goalsAndDreams = beacon.goalsAndDreams,
                energeticOffering = beacon.energeticOffering,
                seekingSupport = beacon.seekingSupport,
                openForExchange = beacon.openForExchange,
                discoverable = true,
            )
            docRef.set(merged.toFirestoreMap(includeCreatedAt = existing == null)).await()
            Unit
        }.onFailure { e ->
            logFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun proposeResonanceLink(
        toBeacon: ResonanceBeacon,
        fromName: String,
        resonanceScore: Int,
        electromagneticChannels: List<String>,
        exchangeProposal: String,
        locationNote: String,
    ): Result<String> {
        val firestore = db
            ?: return Result.failure(IllegalStateException("Sign in with Google to send cloud exchange proposals."))
        val uid = auth?.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to send live exchange proposals."))
        if (toBeacon.userId == uid || toBeacon.userId.startsWith("saved_")) {
            return Result.failure(IllegalStateException("Select a discoverable network resident for live cloud exchange proposals."))
        }
        val linkId = "${uid}_${toBeacon.userId}_${UUID.randomUUID().toString().take(8)}"
        val path = "resonance_links/$linkId"
        val payload = mapOf(
            "fromUserId" to uid,
            "toUserId" to toBeacon.userId,
            "fromName" to fromName.trim().ifBlank { "Resident" }.take(120),
            "toName" to toBeacon.displayName.trim().ifBlank { "Resident" }.take(120),
            "memberUids" to listOf(uid, toBeacon.userId),
            "resonanceScore" to resonanceScore.coerceIn(0, 100),
            "electromagneticChannels" to electromagneticChannels.take(36),
            "exchangeProposal" to exchangeProposal.trim().ifBlank { "Resonance exploration" }.take(1200),
            "locationNote" to locationNote.trim().take(200),
            "status" to ResonanceLinkStatus.PROPOSED.wireValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return runCatching {
            firestore.collection("resonance_links").document(linkId).set(payload).await()
            runCatching {
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                firestore.collection("users").document(toBeacon.userId)
                    .collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "recipientUid" to toBeacon.userId,
                            "fromUid" to uid,
                            "fromName" to fromName.trim().ifBlank { "Resident" }.take(120),
                            "kind" to "resonance_proposal",
                            "title" to "New Resonance Proposal ($resonanceScore%)",
                            "body" to exchangeProposal.trim().take(400),
                            "targetId" to linkId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
            }
            linkId
        }.onFailure { e ->
            logFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun updateLinkStatus(linkId: String, nextStatus: ResonanceLinkStatus): Result<Unit> {
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud exchange updates require Firestore connection."))
        val path = "resonance_links/$linkId"
        return runCatching {
            firestore.collection("resonance_links").document(linkId).update(
                mapOf(
                    "status" to nextStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Unit
        }.onFailure { e ->
            logFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    private fun DocumentSnapshot.toResonanceLink(): ResonanceLink {
        val membersRaw = get("memberUids") as? List<*> ?: emptyList<Any>()
        val emRaw = get("electromagneticChannels") as? List<*> ?: emptyList<Any>()
        val created: Timestamp? = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updated: Timestamp? = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ResonanceLink(
            id = id,
            fromUserId = getString("fromUserId") ?: "",
            toUserId = getString("toUserId") ?: "",
            fromName = getString("fromName") ?: "",
            toName = getString("toName") ?: "",
            memberUids = membersRaw.mapNotNull { it as? String },
            resonanceScore = (getLong("resonanceScore") ?: 0L).toInt(),
            electromagneticChannels = emRaw.mapNotNull { it as? String },
            exchangeProposal = getString("exchangeProposal") ?: "",
            locationNote = getString("locationNote") ?: "",
            status = getString("status") ?: "proposed",
            createdAt = created?.let { RecordTimestamp(it.seconds, it.nanoseconds) },
            updatedAt = updated?.let { RecordTimestamp(it.seconds, it.nanoseconds) },
        )
    }

    private fun loadLocalMeta(): Map<String, LocalChartCircleMeta> = runCatching {
        if (!localFile.exists()) return emptyMap()
        val arr = JSONArray(localFile.readText())
        buildMap {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cid = o.optString("chartId").takeIf { it.isNotBlank() } ?: continue
                put(
                    cid,
                    LocalChartCircleMeta(
                        chartId = cid,
                        locationCity = o.optString("locationCity", ""),
                        goalsAndDreams = o.optString("goalsAndDreams", ""),
                        energeticOffering = o.optString("energeticOffering", ""),
                        seekingSupport = o.optString("seekingSupport", ""),
                        openForExchange = o.optBoolean("openForExchange", true),
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    private fun persistLocalMeta(map: Map<String, LocalChartCircleMeta>) {
        val arr = JSONArray()
        map.values.forEach { m ->
            arr.put(JSONObject().apply {
                put("chartId", m.chartId)
                put("locationCity", m.locationCity)
                put("goalsAndDreams", m.goalsAndDreams)
                put("energeticOffering", m.energeticOffering)
                put("seekingSupport", m.seekingSupport)
                put("openForExchange", m.openForExchange)
            })
        }
        localFile.writeText(arr.toString())
    }
}
