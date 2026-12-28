package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HexagramJoin
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTriggerEngine
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwinTriggerEngineTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val alice by lazy {
        TwinTraitEngine.fromBirth(BirthInput("Alice", "1990-06-15", "14:30", "America/New_York", -240), ctx)
    }
    private val bob by lazy {
        TwinTraitEngine.fromBirth(BirthInput("Bob", "1988-10-09", "20:30", "Asia/Shanghai", 480), ctx)
    }
    private val t0 = 1_800_000_000_000L
    private val said = "I am proud of the revolution and the juxtaposed innocence. We took a long walk by the water, " +
        "talked about the letters, and she finally told me what she wanted to do with the rest of her life."
    private fun say(text: String, from: TwinTriggerState = TwinTriggerState(), at: Long = t0) =
        TwinTriggerEngine.trigger(from, alice, text, at, ctx)

    @Test
    fun everyCodonRingIsExactlyOneAminoAcid() {
        val rings = (1..64).groupBy { GeneticCodonCatalog.forGate(it).codonRingName }
        assertEquals(21, rings.size)
        rings.values.forEach { gates -> assertEquals(1, gates.map(TwinTriggerEngine::aminoAcidFor).toSet().size) }
        assertEquals(21, (1..64).map(TwinTriggerEngine::aminoAcidFor).toSet().size)
        assertEquals("AUG", TwinTriggerEngine.codonFor(41))
        assertEquals(setOf(12, 33, 56), (1..64).filter { TwinTriggerEngine.aminoAcidFor(it) == '*' }.toSet())
    }

    @Test
    fun sixLettersMakeOneHexagramAndTheRestWait() {
        assertEquals(1, TwinTriggerEngine.gateForLines(TwinTriggerEngine.linesOf("acegik").map { it.whole }))
        assertEquals(2, TwinTriggerEngine.gateForLines(TwinTriggerEngine.linesOf("bdfhjl").map { it.whole }))
        val s = say("acegikbd")
        assertEquals(listOf(1), s.openChain.map { it.gate })
        assertEquals(2, s.waiting.size)
        // A doubled letter is one line that changes; the same letter across two words is not doubled.
        assertEquals(listOf(false, false, true, false, false), TwinTriggerEngine.linesOf("matter").map { it.changing })
        assertTrue(TwinTriggerEngine.linesOf("at two").none { it.changing })
    }

    @Test
    fun resonantHexagramsChainAndAClosedChainIsASituation() {
        val channels = com.example.engine.HdAssetLoader.constants(ctx).channels
        assertEquals(HexagramJoin.RESONANCE, TwinTriggerEngine.joins(1, 14, channels))
        assertEquals(HexagramJoin.HARMONY, TwinTriggerEngine.joins(1, 8, channels))
        assertEquals(null, TwinTriggerEngine.joins(1, 2, channels))
        val twice = say("acegik" + "acegik")
        assertEquals(listOf(1, 1), twice.openChain.map { it.gate })
        assertTrue(twice.situations.isEmpty())
        val closed = say("bdfhjl", twice)
        assertEquals(listOf(1, 1), closed.situations.single().chain.map { it.gate })
        assertEquals(listOf(2), closed.openChain.map { it.gate })
    }

    @Test
    fun theTraitsNeverChangeAndTheNudgesStaySmallAndFade() {
        val before = alice.frames.mapValues { (_, f) -> f.traits.map { it.own to it.now } }
        var s = say(said)
        assertTrue(s.nudges.isNotEmpty())
        val once = s.nudges.values.maxOf { abs(it) }
        assertTrue("one paragraph moved a trait by $once", once < 0.02)
        repeat(400) { s = say(said, s) }
        assertTrue(s.nudges.values.all { abs(it) <= TwinTriggerEngine.MOST })
        assertEquals(before, alice.frames.mapValues { (_, f) -> f.traits.map { it.own to it.now } })
        val (key, now) = s.nudges.maxBy { abs(it.value) }
        val later = TwinTriggerEngine.rest(s, s.atMs + TwinTriggerEngine.HALF_LIFE_MS)
        assertEquals(now / 2, later.nudges.getValue(key), 1e-9)
        println("TRIGGERS one paragraph: hexagrams ${say(said).counts.values.sum()}, largest nudge ${once * 100}%, situations ${say(said).situations.map { x -> x.chain.map { it.gate } }}")
    }

    @Test
    fun whatIsNotActivatedGoesUnfeltAndTwoPeopleAreMovedDifferently() {
        val a = say(said)
        assertTrue(a.nudges.keys.all { alice.frame(it.frame).trait(it.gate, it.line).now.gate })
        val b = TwinTriggerEngine.trigger(TwinTriggerState(), bob, said, t0, ctx)
        assertEquals(a.counts, b.counts)
        assertNotEquals(a.nudges, b.nudges)
        assertTrue(ZodiacFrame.entries.map { f -> a.nudges.filterKeys { it.frame == f }.mapKeys { it.key.gate to it.key.line } }.toSet().size > 1)
    }

    @Test
    fun itIsKeptBetweenOpeningsWithoutTheWords() {
        val s = say("$said Wait")
        val raw = TwinTriggerEngine.toJson(s)
        assertEquals(s, TwinTriggerEngine.fromJson(raw))
        listOf("proud", "revolution", "innocence", "letters").forEach { assertTrue(it !in raw) }
        assertEquals(TwinTriggerState(), TwinTriggerEngine.fromJson("not it"))
    }
}
