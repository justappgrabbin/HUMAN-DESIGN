package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.DefaultSynthiaSwarmBridge
import com.example.engine.DigitalTwinAgent
import com.example.engine.OntologicalAddress
import com.example.engine.PodGroupAnalyzer
import com.example.firebase.PodMemberRecord
import com.example.firebase.PodRecord
import com.example.firebase.ResidentProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PodAndDigitalTwinUnitTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun ontological_address_roundtrip_and_invalid_parsing() {
        val residentAddr = OntologicalAddress.forResidentTwin("uid_42")
        assertEquals("onto://resident/uid_42/twin", residentAddr.uri)
        val parsed = OntologicalAddress.parse(residentAddr.uri)
        assertNotNull(parsed)
        assertEquals("resident", parsed?.namespace)
        assertEquals("uid_42", parsed?.entityId)
        assertEquals("twin", parsed?.aspect)

        assertNull(OntologicalAddress.parse("invalid-no-scheme"))
        assertNull(OntologicalAddress.parse("onto://onlyone"))
    }

    @Test
    fun swarm_bridge_respects_enabled_flag_and_human_approval_boundary() {
        val bridge = DefaultSynthiaSwarmBridge()
        val target = OntologicalAddress.forPod("pod_alpha")

        val pausedTwin = DigitalTwinAgent(
            ownerUid = "user_a",
            name = "Silent Mirror",
            address = OntologicalAddress.forResidentTwin("user_a"),
            enabled = false,
        )
        val blocked = bridge.proposeHandoff(pausedTwin, target, "Share lab summary", requiresExplicitApproval = true)
        assertFalse(blocked.acceptedBySwarmBus)
        assertTrue(blocked.protocolNote.contains("paused", ignoreCase = true))

        val activeTwin = pausedTwin.copy(enabled = true)
        val queued = bridge.proposeHandoff(activeTwin, target, "Coordinate Pod check-in", requiresExplicitApproval = true)
        assertTrue(queued.acceptedBySwarmBus)
        assertTrue(queued.requiresExplicitHumanApproval)
        assertTrue(queued.protocolNote.contains("approval", ignoreCase = true))
    }

    @Test
    fun pod_group_analyzer_unifies_skills_and_penta_epistemic_summary() {
        val chartA = BodyGraphAnalyzer.calculateChart(
            BirthInput("Alice", "1990-06-15", "14:30", "America/New_York", -240),
            context,
        )
        val chartB = BodyGraphAnalyzer.calculateChart(
            BirthInput("Bob", "1988-10-09", "20:30", "Asia/Shanghai", 480),
            context,
        )

        val pod = PodRecord(
            id = "pod_1",
            ownerUid = "uid_alice",
            name = "Somatic Systems Lab",
            purpose = "Validate 72-hour decision telemetry",
            neededSkills = listOf("Kotlin", "Statistics", "Facilitation"),
            openPositions = listOf("Field Facilitator"),
            memberUids = listOf("uid_alice", "uid_bob"),
        )
        val members = listOf(
            PodMemberRecord(uid = "uid_alice", displayName = "Alice", role = "owner", skills = listOf("Kotlin"), activatedGates = chartA.allActivatedGateNumbers.toList()),
            PodMemberRecord(uid = "uid_bob", displayName = "Bob", role = "member", skills = listOf("Statistics"), activatedGates = chartB.allActivatedGateNumbers.toList()),
        )

        val report = PodGroupAnalyzer.analyzePodGroup(pod, members, listOf(chartA, chartB))
        assertEquals(67, report.skillCoveragePercent)
        assertEquals(listOf("Kotlin", "Statistics"), report.coveredSkills)
        assertEquals(listOf("Facilitation"), report.missingSkills)
        assertNotNull(report.pentaReport)
        assertTrue(report.epistemicSummary.contains("symbolic", ignoreCase = true))
    }

    @Test
    fun opportunity_ranking_connects_discoverable_residents_and_public_pods() {
        val chart = BodyGraphAnalyzer.calculateChart(
            BirthInput("Self", "1992-01-03", "06:15", "America/New_York", -300),
            context,
        )
        val residents = listOf(
            ResidentProfile(
                id = "peer_1",
                userId = "peer_1",
                displayName = "Elena",
                hdType = "Projector",
                profileCode = "4/6",
                skills = listOf("Biofeedback", "Systems Architecture"),
                energeticOffering = "Deep systems pattern recognition",
                seekingSupport = "Android prototyping",
                openForExchange = true,
            ),
        )
        val pods = listOf(
            PodRecord(
                id = "pod_open",
                ownerUid = "peer_1",
                name = "Proportion Collective",
                purpose = "Compare Tropical and Draconic experiment logs",
                neededSkills = listOf("Data Analysis"),
                openPositions = listOf("Experiment Coordinator"),
                memberUids = listOf("peer_1"),
            ),
        )

        val ranked = PodGroupAnalyzer.rankOpportunitiesWithNetwork(
            chart = chart,
            beacon = null,
            localMatches = emptyList(),
            discoverableResidents = residents,
            publicPods = pods,
        )
        assertTrue(ranked.any { it.id == "net_res_peer_1" })
        assertTrue(ranked.any { it.id == "net_pod_pod_open" })
    }
}
