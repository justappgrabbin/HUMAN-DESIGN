package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.ActiveTitle
import com.example.engine.Automaton
import com.example.engine.AutomatonMove
import com.example.engine.AutomatonPort
import com.example.engine.AutomataMesh
import com.example.engine.BaseDimension
import com.example.engine.BirthInput
import com.example.engine.EmergentChannels
import com.example.engine.HexagramJoin
import com.example.engine.LetterDimension
import com.example.engine.Named
import com.example.engine.NamedKind
import com.example.engine.SeedTool
import com.example.engine.SwarmWord
import com.example.engine.TitleLevel
import com.example.engine.TwinSwarm
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTraits
import com.example.engine.TwinTriggerEngine
import com.example.engine.TwinTriggerState
import com.example.engine.ZodiacFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwinSwarmTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val now = Instant.parse("2026-12-28T20:44:00Z")
    private fun twin(name: String, date: String, time: String) =
        TwinTraitEngine.underSky(TwinTraitEngine.fromBirth(BirthInput(name, date, time, "America/New_York", -240), ctx), now, ctx)

    private val alice by lazy { twin("Alice", "1990-06-15", "14:30") }
    private val cy by lazy { twin("Cy", "1983-02-20", "06:10") }
    private val di by lazy { twin("Di", "2001-11-03", "22:45") }
    private val around = listOf("Sage", "Home", "Chart", "Network", "Lab").mapIndexed { i, n -> Named(n, NamedKind.PLACE, i == 0) }

    private fun live(t: TwinTraits, steps: Int, near: List<Named> = around, swarm: TwinSwarm = TwinSwarm(ctx, 7)): Pair<TwinSwarm, List<SwarmWord>> {
        swarm.surround(t, near)
        return swarm to (1..steps).flatMap { swarm.move(now.toEpochMilli() + it * 2000L) }
    }

    private fun isActiveIn(t: TwinTraits, w: SwarmWord): Boolean {
        val f = t.frame(w.frame)
        return when (w.title.level) {
            TitleLevel.LINE -> f.trait(w.title.gates.single(), w.title.line!!).now.line
            TitleLevel.GATE, TitleLevel.CHANNEL -> w.title.gates.all { f.trait(it, 1).now.gate }
            TitleLevel.CENTER -> f.centers.any { it.givesNow && it.center.displayName == w.title.title }
            TitleLevel.DIMENSION -> w.title.title == LetterDimension.of(w.frame).dimension
        }
    }

    @Test
    fun itSpellsOnlyTitlesThatAreActiveInThatPersonsChart() {
        listOf(alice, cy, di).forEach { t ->
            val (swarm, words) = live(t, 900)
            println("== ${t.sourceInput.name}: ${words.size} words in 30 minutes: ${words.take(14).map { "${it.sound} ${it.title.spoken}" }}")
            println("   ${swarm.view().perception}\n   ${swarm.view().growing}\n   next ${swarm.view().meetingNext}")
            assertTrue("${t.sourceInput.name} spelled ${words.size}", words.size in 10..200)
            assertTrue(words.all { isActiveIn(t, it) })
            assertTrue(words.all { it.strength > 0 })
        }
    }

    @Test
    fun twoPeopleInTheSamePlaceGetDifferentWords() {
        assertNotEquals(live(alice, 600).second.map { it.title.spoken }.toSet(), live(cy, 600).second.map { it.title.spoken }.toSet())
    }

    @Test
    fun aLetterThatNothingNearbyHoldsIsNeverUsed() {
        // The planets have no G, so with only the sky around it nothing with a G can be finished.
        val (_, words) = live(alice, 900, near = emptyList())
        assertTrue(words.isNotEmpty())
        assertTrue(words.none { 'g' in it.title.letters })
        assertTrue(live(alice, 900).second.any { 'g' in it.title.letters })
    }

    @Test
    fun theSameMomentsGiveTheSameWordsAndItStaysSmall() {
        assertEquals(live(di, 400).second.map { it.title.spoken }, live(di, 400).second.map { it.title.spoken })
        val held = live(alice, 3000).first.view().held
        assertTrue("$held", held.values.all { d -> d.sumOf { it.count } < 700 })
    }

    @Test
    fun aFinishedWordStartsItsChainAtOnce() {
        val word = live(alice, 900).second.first { it.title.level == TitleLevel.GATE }
        val s = TwinTriggerEngine.matched(TwinTriggerState(), alice, word, word.atMs, ctx)
        assertTrue(s.waiting.isEmpty())
        assertTrue(s.openChain.isEmpty() == (TwinTriggerEngine.aminoAcidFor(word.title.gates.single()) == '*'))
        val loud = live(alice, 900).second.fold(TwinTriggerState()) { a, w -> TwinTriggerEngine.matched(a, alice, w, w.atMs, ctx) }
        assertTrue(loud.nudges.isNotEmpty() && loud.situations.isNotEmpty())
        assertTrue(loud.nudges.values.all { kotlin.math.abs(it) <= TwinTriggerEngine.MOST })
        assertEquals(alice.frames.values.first().traits.size, 384)
    }

    @Test
    fun aWordIsFeltOnlyInThePlaneThatMadeIt() {
        live(alice, 900).second.forEach { w ->
            val s = TwinTriggerEngine.matched(TwinTriggerState(), alice, w, w.atMs, ctx)
            assertTrue((s.nudges.keys + s.held.keys).all { it.frame == w.frame })
        }
    }

    @Test
    fun aChannelTitleLandsBothGatesAndTheyJoin() {
        val channel = listOf(alice, cy, di).firstNotNullOf { t -> live(t, 1500).second.firstOrNull { w -> w.title.level == TitleLevel.CHANNEL && w.title.gates.none { TwinTriggerEngine.aminoAcidFor(it) == '*' } }?.let { t to it } }
        val s = TwinTriggerEngine.matched(TwinTriggerState(), channel.first, channel.second, now.toEpochMilli(), ctx)
        assertEquals(channel.second.title.gates, s.openChain.map { it.gate })
        assertTrue(s.openChain[1].joinedBy == HexagramJoin.HARMONY || s.openChain[1].joinedBy == HexagramJoin.RESONANCE)
    }

    @Test
    fun aFullWordOpensItsGateAndLosesReliabilityWithItsLetters() {
        val swarm = TwinSwarm(ctx, 7)
        swarm.surround(cy, around)
        val seen = HashMap<Pair<ZodiacFrame, String>, MutableList<Double>>()
        var steadyLost = false
        repeat(900) {
            val fresh = swarm.move(now.toEpochMilli() + it * 2000L)
            val lit = swarm.view().lit
            fresh.forEach { w -> assertTrue(lit.single { l -> l.frame == w.frame && l.title.letters == w.title.letters }.isFull) }
            lit.forEach { l ->
                assertEquals(l.title.letters.length, l.lit.size)
                if (l.steady && !l.isFull) steadyLost = true
                seen.getOrPut(l.frame to l.title.letters) { mutableListOf() } += l.reliability
            }
        }
        assertFalse(steadyLost)
        assertTrue(seen.values.any { it.last() < 1.0 || it.size < 600 })
        assertTrue("something wore down a letter at a time", seen.values.any { it.distinct().size >= 4 })
        // Nothing around it any more to keep a visiting word: what is lit is always active in the chart now.
        swarm.surround(TwinTraitEngine.fromBirth(cy.sourceInput, ctx), emptyList())
        val own = TwinTraitEngine.fromBirth(cy.sourceInput, ctx)
        assertTrue(swarm.view().lit.filter { it.title.level == TitleLevel.GATE }.all { own.frame(it.frame).trait(it.title.gates.single(), 1).own.gate })
    }

    @Test
    fun theSeedToolsSitAtTheirGates() {
        assertEquals(listOf(SeedTool.LANGUAGE_CONTACT, SeedTool.CONVERSATION), SeedTool.at(listOf(12)))
        assertTrue(SeedTool.at(listOf(1)).isEmpty())
    }

    @Test
    fun capitalsFollowWhatItIs() {
        assertEquals("BEING", ActiveTitle("Being", TitleLevel.DIMENSION, listOf(1), 1).spoken)
        assertEquals("Self-expression", ActiveTitle("Self-Expression", TitleLevel.GATE, listOf(1), null).spoken)
        assertEquals("the zealot", ActiveTitle("The Zealot", TitleLevel.LINE, listOf(4), 6).spoken)
    }

    @Test
    fun uIsSpaceAndEveryLetterHasADimension() {
        assertEquals(BaseDimension.SPACE, LetterDimension.of('U'))
        assertEquals(26, ('a'..'z').map { LetterDimension.of(it) }.size)
        assertEquals(BaseDimension.entries.toSet(), "aeiou".map { LetterDimension.of(it) }.toSet())
    }

    @Test
    fun aCrossingUsedThreeTimesIsAChannel() {
        val c = EmergentChannels()
        assertFalse(c.recordCrossing("a", "b").promoted)
        assertFalse(c.recordCrossing("a", "b").promoted)
        assertTrue(c.recordCrossing("a", "b").promoted)
        assertNull(c["b", "a"])
        val mesh = AutomataMesh()
        fun one(id: String, gives: String) = mesh.register(Automaton(id, BaseDimension.BEING, { s, _ -> AutomatonMove(s) }, gives = AutomatonPort("output", gives)))
        one("x", "letters"); one("y", "numbers")
        assertNotNull(mesh.route("x", "y"))
        assertNull(mesh.route("y", "x"))
    }

    @Test
    fun whatItLearnedIsKept() {
        val (swarm, _) = live(alice, 900)
        val again = TwinSwarm(ctx, 7).apply { remember(swarm.toJson()) }
        assertEquals(swarm.toJson(), again.toJson())
        assertEquals(swarm.view().channels, again.view().channels)
        TwinSwarm(ctx).remember("not json")
        assertEquals(ZodiacFrame.entries.size, swarm.view().held.size)
    }
}
