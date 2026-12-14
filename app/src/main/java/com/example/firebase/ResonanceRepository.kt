package com.example.firebase

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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

    fun observeOwnCloudBeacon(userId: String): Flow<ResonanceBeacon?> = flowOf(null)

    fun observeOpenCloudBeacons(userId: String): Flow<List<ResonanceBeacon>> = flowOf(emptyList())

    fun observeMyResonanceLinks(userId: String): Flow<List<ResonanceLink>> = flowOf(emptyList())

    suspend fun upsertOwnCloudBeacon(beacon: ResonanceBeacon): Result<Unit> =
        Result.failure(IllegalStateException("Cloud Resonance Network requires Firebase setup. Your profile is saved locally for Saved Circle matching."))

    suspend fun proposeResonanceLink(
        toBeacon: ResonanceBeacon,
        fromName: String,
        resonanceScore: Int,
        electromagneticChannels: List<String>,
        exchangeProposal: String,
        locationNote: String,
    ): Result<String> =
        Result.failure(IllegalStateException("Live cloud exchange proposals require Firebase setup."))

    suspend fun updateLinkStatus(linkId: String, nextStatus: ResonanceLinkStatus): Result<Unit> =
        Result.failure(IllegalStateException("Live cloud exchange updates require Firebase setup."))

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
