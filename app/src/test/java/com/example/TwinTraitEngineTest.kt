package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.HumanDesignTypeId
import com.example.engine.InnerAuthorityId
import com.example.engine.LineFixingState
import com.example.engine.LineMechanicsEngine
import com.example.engine.TwinApproach
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTraits
import com.example.engine.ZodiacFrame
import com.example.firebase.RecordTimestamp
import com.example.firebase.SavedChart
import com.example.ui.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwinTraitEngineTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private fun birth(name: String, date: String, time: String, zone: String = "America/New_York", offset: Int = -240) =
        TwinTraitEngine.fromBirth(BirthInput(name, date, time, zone, offset), ctx)

    private val alice by lazy { birth("Alice", "1990-06-15", "14:30") }
    private val bob by lazy { birth("Bob", "1988-10-09", "20:30", "Asia/Shanghai", 480) }

    @Test
    fun everyAgentHasAll384TraitsInEveryFrame() {
        listOf(alice, bob).forEach { twin ->
            assertEquals(ZodiacFrame.entries.toSet(), twin.frames.keys)
            twin.frames.values.forEach { f ->
                assertEquals(384, f.traits.map { it.gate to it.line }.toSet().size)
                assertTrue(f.traits.all { it.title.isNotBlank() })
                assertEquals(9, f.centers.size)
                assertTrue(f.traits.none { it.isWoken })
            }
        }
    }

    @Test
    fun levelsAgreeWithTheChartTheyComeFrom() {
        (alice.frames.values + bob.frames.values).forEach { f ->
            val c = f.chart
            val acts = c.personalityActivations + c.designActivations
            val channelGates = c.definedChannels.flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
            assertEquals(c.definedCenters.toSet(), f.centers.filter { it.givesAlone }.map { it.center }.toSet())
            f.traits.forEach { t ->
                assertEquals(t.center in c.definedCenters, t.own.center)
                assertEquals(t.gate in c.allActivatedGateNumbers, t.own.gate)
                assertEquals(t.gate in channelGates, t.own.channel)
                assertEquals(acts.any { it.gate == t.gate && it.line == t.line }, t.own.line)
                assertEquals(LineMechanicsEngine.resolveFixing(c, t.gate, t.line, context = ctx).fixingState, t.fixing)
                assertTrue(t.lean in -1.0..1.0)
            }
            assertEquals(26, f.traits.sumOf { it.conscious.size + it.unconscious.size })
        }
    }

    @Test
    fun differentBirthsGiveDifferentAgentsAndFramesDiffer() {
        fun TwinTraits.shape(z: ZodiacFrame) = frame(z).traits.map { it.own.total to it.fixing }
        assertNotEquals(alice.shape(ZodiacFrame.TROPICAL), bob.shape(ZodiacFrame.TROPICAL))
        assertEquals(alice.shape(ZodiacFrame.TROPICAL), birth("Other name", "1990-06-15", "14:30").shape(ZodiacFrame.TROPICAL))
        assertNotEquals(alice.shape(ZodiacFrame.TROPICAL), alice.shape(ZodiacFrame.SIDEREAL_FAGAN))
        assertNotEquals(alice.shape(ZodiacFrame.TROPICAL), alice.shape(ZodiacFrame.DRACONIC_TRUE))
        assertEquals(4, alice.across(41, 1).size)
    }

    @Test
    fun skyMovesTheTraitsWithoutChangingWhoTheAgentIs() {
        val t0 = Instant.parse("2026-12-27T12:00:00Z")
        val a = TwinTraitEngine.underSky(alice, t0, ctx)
        val b = TwinTraitEngine.underSky(alice, t0.plusSeconds(3 * 86_400), ctx)
        ZodiacFrame.entries.forEach { z ->
            assertEquals(alice.frame(z).traits.map { it.own }, a.frame(z).traits.map { it.own })
            assertTrue(a.frame(z).traits.all { it.now.total >= it.own.total })
            assertTrue(a.frame(z).traits.any { it.isWoken })
            assertNotEquals(a.frame(z).traits.map { it.now }, b.frame(z).traits.map { it.now })
        }
        // Moving to a new sky replaces the old one rather than piling up on it.
        assertEquals(b, TwinTraitEngine.underSky(a, t0.plusSeconds(3 * 86_400), ctx))
    }

    @Test
    fun twoAgentsMeetTheSameSkyAndEachOtherDifferently() {
        val aliceMeets = TwinTraitEngine.meeting(alice, bob, ctx).frame(ZodiacFrame.TROPICAL)
        val bobMeets = TwinTraitEngine.meeting(bob, alice, ctx).frame(ZodiacFrame.TROPICAL)
        assertEquals(aliceMeets.traits.map { it.now }, bobMeets.traits.map { it.now })
        assertNotEquals(aliceMeets.traits.map { it.isWoken }, bobMeets.traits.map { it.isWoken })
        assertTrue(aliceMeets.traits.any { it.fixing != LineFixingState.UNFIXED })
    }

    @Test
    fun standingFollowsStrategyAndAuthority() {
        (alice.frames + bob.frames).forEach { (z, _) ->
            listOf(alice, bob).forEach { twin ->
                val f = twin.frame(z)
                val invited = twin.standing(TwinApproach.INVITED, daysCarried = 30.0, frame = z)
                assertTrue(invited.isCorrect)
                assertEquals(f.chart.type.signature, invited.feelsLike)
                val rushed = twin.standing(TwinApproach.SELF_STARTED, frame = z)
                val waits = f.authority == InnerAuthorityId.EMOTIONAL || f.authority == InnerAuthorityId.LUNAR
                assertEquals(f.type == HumanDesignTypeId.MANIFESTOR && !waits, rushed.isCorrect)
                if (!rushed.isCorrect) assertEquals(f.chart.type.notSelf, rushed.feelsLike)
            }
        }
    }

    @Test
    fun twinFollowsThePersonsOwnChartAndNotTheSampleOrAFriend() {
        val sample = SavedChart(id = "s", name = "Default Sample Chart", primaryChart = true, createdAt = RecordTimestamp(1))
        val me = SavedChart(id = "me", name = "Me", createdAt = RecordTimestamp(2))
        val friend = SavedChart(id = "f", name = "Friend", createdAt = RecordTimestamp(3))
        assertNull(MainViewModel.twinSourceChart(emptyList()))
        assertEquals("s", MainViewModel.twinSourceChart(listOf(sample))?.id)
        assertEquals("me", MainViewModel.twinSourceChart(listOf(sample, friend, me))?.id)
        assertEquals("f", MainViewModel.twinSourceChart(listOf(sample, friend.copy(primaryChart = true), me))?.id)
    }

    @Test
    fun underTheLineEveryPlanetHasItsColorToneAndBaseFromTheTable() {
        listOf(alice, bob).flatMap { it.frames.values }.forEach { f ->
            assertEquals(26, f.traits.sumOf { it.below.size })
            f.traits.flatMap { it.below }.forEach { b ->
                assertEquals(b.activation.tone <= 3, b.direction == com.example.engine.ArrowDirection.L)
                assertNotEquals(b.mode, b.otherMode)
                assertTrue(com.example.engine.VariablesEngine.motivationFor(b.activation.color, 1).name == b.response)
                assertTrue(com.example.engine.VariablesEngine.cognitionFor(b.activation.tone).name == b.sense)
                val base = com.example.engine.VariablesEngine.baseOrientationFor(b.activation.base)
                assertTrue(base.name.contains(b.base.dimension) && base.name.contains(b.base.field) && base.establishedTeaching.contains(b.base.question))
            }
        }
        assertEquals(listOf("Movement", "Evolution", "Being", "Design", "Space"), com.example.engine.BaseDimension.entries.map { it.dimension })
    }

    @Test
    fun meetingYourselfIsTheSameAllTheWayDown() {
        val f = TwinTraitEngine.meeting(alice, alice, ctx).frame(ZodiacFrame.TROPICAL)
        assertTrue(f.carried.all { it.sharedDepth == 2 && it.sharesBase && !it.isWoken })
        assertTrue(f.bridgedChannelIds.isEmpty())
    }

    @Test
    fun centersSitOnTheLineFromMinusFourToFive() {
        val at = alice.frame(ZodiacFrame.TROPICAL).centers.associate { it.center to it.slot }
        assertEquals(-4, at[com.example.engine.CenterId.SOLAR_PLEXUS])
        assertEquals(0, at[com.example.engine.CenterId.THROAT])
        assertEquals(5, at[com.example.engine.CenterId.G])
        assertEquals(((-4..5) - 4).toSet(), at.values.toSet())
    }

    @Test
    fun whereYouStandIsZeroAndNoOrderIsMoved() {
        for (stand in 1..64) {
            val counts = (1..64).map { com.example.engine.HexagramFrom(stand, it) }
            assertEquals((0..63).toSet(), counts.map { it.count }.toSet())
            assertEquals(0, counts.first { it.gate == stand }.count)
            assertTrue(counts.groupBy { it.group }.values.all { it.size == 16 })
        }
        // From Earth, Heaven is 63; from Heaven, Earth is 63; the two counts are each other's mirror.
        (1..64).forEach { g ->
            assertEquals(63, com.example.engine.HexagramFrom(2, g).count + com.example.engine.HexagramFrom(1, g).count)
        }
        val wheel = com.example.engine.HdAssetLoader.constants(ctx).raveMandalaOrder.toList()
        assertEquals(wheel, alice.frame(ZodiacFrame.TROPICAL).traits.chunked(6).map { it.first().gate })
        assertEquals(41, wheel.first())
    }

    @Test
    fun codonTableIsWhatTheLinesSay() {
        val table = (1..64).map { com.example.engine.GeneticCodonCatalog.forGate(it) }
        assertEquals(64, table.map { it.codon }.toSet().size)
        table.forEach {
            assertEquals(com.example.engine.TwinTriggerEngine.codonFor(it.gate), it.codon)
            assertEquals(com.example.engine.AstrologyTranslationEngine.booleanInfoForGate(it.gate).binaryBottomToTop, it.binaryLines)
        }
        table.groupBy { com.example.engine.TwinTriggerEngine.aminoAcidFor(it.gate) }.filterKeys { it != '*' }
            .values.forEach { same -> assertEquals(1, same.map { it.aminoAcid }.toSet().size) }
        assertEquals("Lysine", table[0].aminoAcid)
        assertEquals("Phenylalanine", table[1].aminoAcid)
    }
}
