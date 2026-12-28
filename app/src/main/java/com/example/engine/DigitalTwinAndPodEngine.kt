package com.example.engine

import com.example.firebase.OpportunityItem
import com.example.firebase.OpportunityStage
import com.example.firebase.PodMemberRecord
import com.example.firebase.PodRecord
import com.example.firebase.ResonanceBeacon
import com.example.firebase.ResidentProfile
import kotlin.math.roundToInt

/**
 * Ontological addressing primitive preserving future integration with Synthia Computer,
 * ontological address routing, morphing swarms, and multi-resident coordination.
 */
data class OntologicalAddress(
    val scheme: String = "onto",
    val namespace: String,
    val entityId: String,
    val aspect: String = "twin",
) {
    val uri: String get() = "$scheme://$namespace/$entityId/$aspect"

    companion object {
        fun forResidentTwin(uid: String, aspect: String = "twin"): OntologicalAddress =
            OntologicalAddress(namespace = "resident", entityId = uid.ifBlank { "local" }, aspect = aspect)

        fun forPod(podId: String, aspect: String = "swarm"): OntologicalAddress =
            OntologicalAddress(namespace = "pod", entityId = podId.ifBlank { "draft" }, aspect = aspect)

        fun parse(raw: String): OntologicalAddress? {
            val clean = raw.trim()
            val idx = clean.indexOf("://")
            if (idx <= 0) return null
            val scheme = clean.substring(0, idx)
            val rest = clean.substring(idx + 3).split('/').filter { it.isNotEmpty() }
            if (rest.size < 2) return null
            val ns = rest[0]
            val id = rest[1]
            val aspect = rest.drop(2).joinToString("/").ifBlank { "twin" }
            return OntologicalAddress(scheme = scheme, namespace = ns, entityId = id, aspect = aspect)
        }
    }
}

/**
 * Extensible mirror companion agent owned by a resident. Explicitly scoped as an
 * architectural contract rather than a generic chatbot.
 */
data class DigitalTwinAgent(
    val ownerUid: String,
    val name: String,
    val address: OntologicalAddress,
    val enabled: Boolean,
    val memoryReadOnlyFromPrivateVault: Boolean = true,
    val canPublishToCircleWithoutApproval: Boolean = false,
    val developmentalNotes: List<String> = emptyList(),
    val activeFrameFocus: ZodiacFrame = ZodiacFrame.TROPICAL,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    /** Human Design traits from the owner's chart. Null only until that chart has been calculated. */
    val traits: TwinTraits? = null,
    /** What letters have done to it so far. The traits themselves are never changed by this. */
    val triggers: TwinTriggerState = TwinTriggerState(),
    /** How it looks. Null until a character is made for it. */
    val character: TwinCharacter? = null,
)

data class TwinSwarmProposal(
    val proposalId: String,
    val sourceTwin: OntologicalAddress,
    val targetAddress: OntologicalAddress,
    val intentSummary: String,
    val requiresExplicitHumanApproval: Boolean,
    val acceptedBySwarmBus: Boolean,
    val protocolNote: String,
)

interface SwarmCoordinatorContract {
    fun resolveAddress(uri: String): OntologicalAddress?
    fun proposeHandoff(
        twin: DigitalTwinAgent,
        targetAddress: OntologicalAddress,
        intent: String,
        requiresExplicitApproval: Boolean = true,
    ): TwinSwarmProposal
}

class DefaultSynthiaSwarmBridge : SwarmCoordinatorContract {
    override fun resolveAddress(uri: String): OntologicalAddress? = OntologicalAddress.parse(uri)

    override fun proposeHandoff(
        twin: DigitalTwinAgent,
        targetAddress: OntologicalAddress,
        intent: String,
        requiresExplicitApproval: Boolean,
    ): TwinSwarmProposal {
        val cleanIntent = intent.trim().ifBlank { "Observe structural affinity" }
        val active = twin.enabled
        val note = if (!active) {
            "Mirror agent '${twin.name}' is currently paused; enable Twin consent to dispatch Synthia swarm proposals."
        } else if (requiresExplicitApproval) {
            "Queued with explicit resident approval gate at ${targetAddress.uri}. Private vault memory remains non-exportable."
        } else {
            "Routed along ontological address ${twin.address.uri} -> ${targetAddress.uri}."
        }
        return TwinSwarmProposal(
            proposalId = "syn_${twin.ownerUid.take(8)}_${targetAddress.entityId.take(8)}",
            sourceTwin = twin.address,
            targetAddress = targetAddress,
            intentSummary = cleanIntent,
            requiresExplicitHumanApproval = requiresExplicitApproval,
            acceptedBySwarmBus = active,
            protocolNote = note,
        )
    }
}

data class PodGroupAnalysisReport(
    val podId: String,
    val podName: String,
    val participantCount: Int,
    val pentaReport: PentaAnalysisReport?,
    val skillCoveragePercent: Int,
    val coveredSkills: List<String>,
    val missingSkills: List<String>,
    val filledPositions: List<String>,
    val openPositions: List<String>,
    val epistemicSummary: String,
)

/**
 * Unifies Pod trans-auric Penta/Wa geometry with practical non-astrological
 * skill complementarity and live network Opportunity ranking.
 */
object PodGroupAnalyzer {

    fun analyzePodGroup(
        pod: PodRecord,
        members: List<PodMemberRecord>,
        participantCharts: List<CalculatedChart> = emptyList(),
    ): PodGroupAnalysisReport {
        val needed = pod.neededSkills.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val memberSkillsLower = members.flatMap { it.skills }.map { it.trim().lowercase() }.toSet()
        val covered = needed.filter { need ->
            val nLow = need.lowercase()
            memberSkillsLower.any { ms -> ms.contains(nLow) || nLow.contains(ms) }
        }
        val missing = needed.filterNot { it in covered }
        val skillPct = if (needed.isEmpty()) 100 else ((covered.size * 100.0) / needed.size.toDouble()).roundToInt().coerceIn(0, 100)

        val pentaReport = if (participantCharts.isNotEmpty()) {
            GroupAndFormsEngine.analyzePenta(participantCharts, isBusinessBg5 = true)
        } else {
            null
        }

        val memberGates = members.flatMap { it.activatedGates }.toSet() + pod.pentaGatesCovered.toSet()
        val gateNote = if (memberGates.isNotEmpty()) {
            "${memberGates.size} distinct gates represented across ${members.size.coerceAtLeast(pod.memberUids.size)} member(s)"
        } else {
            "Members collaborate by practical skills and experimental inquiry"
        }

        val epistemicSummary = buildString {
            append("Pod combines practical skill coverage ($skillPct% of ${needed.size} needed skill(s)) ")
            append("with symbolic Penta observation ($gateNote). ")
            append("Group fit is exploratory rather than deterministic: verify teamwork through direct shared artifacts.")
        }

        return PodGroupAnalysisReport(
            podId = pod.id,
            podName = pod.name,
            participantCount = members.size.coerceAtLeast(pod.memberUids.size),
            pentaReport = pentaReport,
            skillCoveragePercent = skillPct,
            coveredSkills = covered,
            missingSkills = missing,
            filledPositions = members.map { "${it.displayName} (${it.roleEnum.displayLabel})" },
            openPositions = pod.openPositions,
            epistemicSummary = epistemicSummary,
        )
    }

    fun rankOpportunitiesWithNetwork(
        chart: CalculatedChart,
        beacon: ResonanceBeacon?,
        localMatches: List<ResonanceMatchResult>,
        discoverableResidents: List<ResidentProfile>,
        publicPods: List<PodRecord>,
    ): List<OpportunityItem> {
        val base = OpportunityEngine.discoverChartOpportunities(chart, beacon, localMatches).toMutableList()

        // Connect discoverable cloud residents with complementary offerings / skills
        discoverableResidents
            .filter { it.openForExchange && it.userId != beacon?.userId }
            .take(3)
            .forEach { resident ->
                val resBeacon = resident.toResonanceBeacon()
                val title = if (resident.skills.isNotEmpty()) {
                    "Resident Collaboration: ${resident.displayName} (${resident.skills.take(2).joinToString(" & ")})"
                } else {
                    "Resident Exchange: ${resident.displayName}"
                }
                val signal = buildString {
                    append("${resident.hdType} ${resident.profileCode}")
                    if (resident.energeticOffering.isNotBlank()) append(" · Offers: ${resident.energeticOffering.take(80)}")
                }
                val gap = resident.seekingSupport.ifBlank {
                    "Shared project experiment in ${resident.endeavors.ifBlank { "Proportion of Perspective" }}"
                }
                base += OpportunityEngine.evaluateAndCraft(
                    chart = chart,
                    beacon = resBeacon,
                    title = title,
                    category = "Saved Circle Exchange",
                    targetEntity = resident.displayName.ifBlank { "Resident" },
                    signalSummary = signal,
                    problemGap = gap,
                    id = "net_res_${resident.userId}",
                    stage = OpportunityStage.DISCOVERED,
                )
            }

        // Connect Pod open positions matching user's focus
        publicPods
            .filter { it.openPositions.isNotEmpty() || it.neededSkills.isNotEmpty() }
            .take(3)
            .forEach { pod ->
                val position = pod.openPositions.firstOrNull() ?: pod.neededSkills.firstOrNull() ?: "Research Contributor"
                base += OpportunityEngine.evaluateAndCraft(
                    chart = chart,
                    beacon = beacon,
                    title = "Pod Role: $position in ${pod.name}",
                    category = "Gap / Venture Entry",
                    targetEntity = pod.name,
                    signalSummary = "${pod.focusDomain} · ${pod.memberUids.size} active member(s) · Needs ${pod.neededSkills.take(3).joinToString()}",
                    problemGap = pod.purpose.take(140),
                    id = "net_pod_${pod.id}",
                    stage = OpportunityStage.DISCOVERED,
                )
            }

        return base.distinctBy { it.id }.sortedByDescending { it.compositeScore }
    }
}
