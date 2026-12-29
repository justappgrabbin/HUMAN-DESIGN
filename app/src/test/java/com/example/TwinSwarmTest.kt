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
    private val around = listOf("Sage", "Home", "Chart", "Network", "Lab").mapIndexed { i, n -> Named(n, NamedKind.PLACE, i == 0) } +
        listOf("Discover people", "My life vault", "Bodygraph wheel", "Quick capture", "Golden flower").map { Named(it, NamedKind.THING, true) }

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
            // How many depends on who it is and what is near: a letter that meshes with nothing within reach is never picked up.
            assertTrue("${t.sourceInput.name} spelled ${words.size}", words.size in 3..400)
            assertTrue(words.all { isActiveIn(t, it) })
            // Nothing asleep was made.
            words.filter { it.title.level == TitleLevel.GATE || it.title.level == TitleLevel.LINE }.forEach { w ->
                val f = t.frame(w.frame); val g = w.title.gates.single()
                assertTrue(w.title.title, f.trait(g, 1).now.channel || (f.sky + f.company).any { it.gate == g })
            }
            assertTrue(words.all { it.strength > 0 })
            words.forEach { assertEquals(com.example.engine.Scanner.read(it.title.letters, it.frame), it.gates) }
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
        assertEquals(BaseDimension.entries.toSet(), swarm.view().held.keys)
    }

    @Test
    fun eachOfTheFourChartsCarriesTwentySixWordsAndTheirLettersGoTheWayOfTheirDimension() {
        val swarm = TwinSwarm(ctx, 7)
        swarm.surround(alice, around)
        val view = swarm.view()
        assertEquals(104, view.carried.values.sumOf { it.size })
        assertEquals(4, view.carried.size)
        view.carried.forEach { (d, words) ->
            println("$d ${words.size}: ${words.map { it.title }}")
            assertEquals((0..25).toList(), words.map { it.placement })
            words.forEach { w ->
                assertEquals(d, LetterDimension.of(w.frame))
                val chart = alice.frame(w.frame).chart
                val sits = (chart.personalityActivations + chart.designActivations)[w.placement]
                assertEquals(sits.gate to sits.line, w.gate to w.line)
                assertEquals(alice.frame(w.frame).trait(w.gate, w.line).title.substringBefore(" - "), w.title)
                assertTrue(w.letters.length >= 2)
            }
        }
        val up = HashMap<BaseDimension, Double>()
        val across = HashMap<BaseDimension, Double>()
        var before = swarm.whereabouts()
        val started = System.nanoTime()
        repeat(400) { i ->
            swarm.move(now.toEpochMilli() + i * 2000L)
            val at = swarm.whereabouts()
            assertEquals(104, at.size)
            at.forEach { (w, letters) ->
                assertEquals(w.letters.length, letters.size)
                if (w !in view.active) assertEquals("${w.title} is asleep and stays put", before.getValue(w), letters)
                letters.zip(before.getValue(w)).forEach { (n, o) ->
                    assertTrue(kotlin.math.hypot(n.first, n.second) <= 1.0 + 1e-9)
                    val d = LetterDimension.of(w.frame)
                    across.merge(d, kotlin.math.abs(n.first - o.first), Double::plus)
                    up.merge(d, kotlin.math.abs(n.second - o.second), Double::plus)
                }
            }
            before = at
        }
        println("letters ${before.values.sumOf { it.size }}, ${(System.nanoTime() - started) / 400 / 1_000_000.0} ms a moment")
        assertTrue(up.getValue(BaseDimension.MOVEMENT) > across.getValue(BaseDimension.MOVEMENT))
        assertTrue(across.getValue(BaseDimension.BEING) > up.getValue(BaseDimension.BEING))
    }

    @Test
    fun onlyTheActiveWordsTakePartAndTheSkyOrSomeoneElseCanWakeTheRest() {
        fun activeIn(t: TwinTraits) = TwinSwarm(ctx, 7).apply { surround(t, around) }.view()
        val alone = TwinTraitEngine.fromBirth(alice.sourceInput, ctx)
        val own = activeIn(alone)
        // With no sky and nobody there, only what the chart has whole for good.
        own.carried.values.flatten().forEach { w -> assertEquals(alone.frame(w.frame).trait(w.gate, w.line).own.channel, w in own.active) }
        val counts = listOf(alice, cy, di).map { t ->
            val v = activeIn(t)
            println("${t.sourceInput.name}: ${v.moving} of 104 active, ${v.carried.map { (d, w) -> "$d ${w.count { it in v.active }}" }}")
            assertEquals(v.active.size, v.moving)
            v.moving
        }
        assertTrue("$counts", counts.all { it in 1..103 })
        // The sky only ever adds to them, and so does company.
        assertTrue(activeIn(alice).active.containsAll(own.active))
        assertTrue(activeIn(alice).moving > own.moving)
        val with = TwinTraitEngine.underSky(alone, now, ctx, company = cy)
        assertTrue(activeIn(with).active.containsAll(activeIn(alice).active))
        assertTrue(activeIn(with).moving > activeIn(alice).moving)
        // Another day wakes others.
        val later = TwinTraitEngine.underSky(alone, now.plusSeconds(20L * 86_400), ctx)
        assertNotEquals(activeIn(alice).active, activeIn(later).active)
        // The same swarm follows the sky as it turns: what goes to sleep stops where it is.
        val swarm = TwinSwarm(ctx, 7)
        swarm.surround(alice, around); repeat(30) { swarm.move(now.toEpochMilli() + it * 2000L) }
        swarm.surround(later, around)
        val before = swarm.whereabouts()
        swarm.move(now.toEpochMilli() + 99_000L)
        val after = swarm.whereabouts()
        before.keys.forEach { w -> assertEquals(w in swarm.view().active, before[w] != after[w]) }
    }

    @Test
    fun onlyWhatIsWithinReachIsPickedUp() {
        val far = around.map { it.copy(here = false) }
        val (swarm, _) = live(alice, 900, near = far)
        val names = far.map { it.name }.toSet()
        assertTrue(swarm.view().walked.flatMap { it.cameFrom }.none { it in names })
        // A decoration within reach is picked up like anything else.
        val (near, _) = live(alice, 1500)
        assertTrue(near.view().walked.toString(), near.connections().isNotEmpty())
        assertTrue(live(alice, 1500).second.isNotEmpty())
        assertTrue(near.view().walked.flatMap { it.cameFrom }.any { n -> around.any { it.kind == NamedKind.THING && it.name == n } })
    }

    @Test
    fun theFirstCapitalLeadsAndEverythingShiftsToIt() {
        val led = HashSet<BaseDimension>()
        for (t in listOf(alice, cy, di)) for (thing in listOf("Iris", "Aster", "Ember", "Orchid", "Umbra")) {
            val swarm = TwinSwarm(ctx, 7)
            // Nothing else is within reach, so its capital is the only one besides the planets touching the twin.
            swarm.surround(t, listOf(Named(thing, NamedKind.PLACE, true)))
            assertNull(swarm.view().leading)
            repeat(900) { i ->
                val before = swarm.view().leading
                val words = swarm.move(now.toEpochMilli() + i * 2000L)
                val lead = swarm.view().leading
                if (before != null) assertEquals(before, lead)
                if (words.isNotEmpty()) assertNotNull(lead)
                words.forEach { w ->
                    assertEquals(lead!!.dimension, w.leading)
                    // Where Space leads any of the four can be made; otherwise only the one that leads.
                    if (lead.dimension != BaseDimension.SPACE) assertEquals(lead.dimension, LetterDimension.of(w.frame))
                }
            }
            swarm.view().leading?.let {
                assertEquals(it.cameFrom.first().lowercaseChar(), it.letter)
                assertEquals(LetterDimension.ofCapital(it.letter), it.dimension)
                led += it.dimension
            }
            // Somewhere new, the first capital there leads.
            swarm.surround(t, listOf(Named("Sage", NamedKind.PLACE, true)))
            assertNull(swarm.view().leading)
        }
        println("led: $led")
        assertTrue("$led", led.size >= 3)
    }

    @Test
    fun theWalkIsKeptAndIsThePersonsOwn() {
        val (a, words) = live(alice, 1500)
        val (c, _) = live(cy, 1500)
        assertTrue(a.connections().all { it.place == "Sage" })
        assertEquals(a.connections().map { it.first }, (1..a.connections().size).toList())
        assertNotEquals(a.connections(), c.connections())
        val last = a.view().walked.first()
        assertEquals(words.last().title.spoken, last.word)
        assertEquals(words.last().title.letters.length, last.cameFrom.size)
        // Each letter came from something whose name holds it.
        words.last().title.letters.toList().zip(last.cameFrom).forEach { (l, from) -> assertTrue("$l from $from", l in from.lowercase()) }
        // The same person walking somewhere else is not the same walk.
        val elsewhere = live(alice, 1500, near = listOf(Named("Home", NamedKind.PLACE, true)) + around.filter { it.kind == NamedKind.THING }).first
        assertNotEquals(a.connections(), elsewhere.connections())
        // It is still there after closing, and goes on from where it was.
        val again = TwinSwarm(ctx, 7).apply { remember(a.toJson(), alice); surround(alice, around) }
        assertEquals(a.connections(), again.connections())
        assertEquals(a.view().walked, again.view().walked)
    }
}
