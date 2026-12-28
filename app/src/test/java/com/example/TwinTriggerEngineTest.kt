package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HexagramJoin
import com.example.engine.Bantu
import com.example.engine.BantuCode
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.EphemerisEngine
import com.example.engine.Mesh
import com.example.engine.PlanetBody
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

    /** A word that spells the given nucleotide, found by looking, so no word is written in by hand. */
    private fun wordFor(nucleotide: String, skip: Set<String> = emptySet()): String {
        val letters = "abcdefghijklmnopqrstuvwxyz"
        for (a in letters) for (b in letters) for (c in letters) {
            val w = "$a$b$c"
            if (w !in skip && TwinTriggerEngine.nucleotideOf(w) == nucleotide) return w
        }
        error("no word spells $nucleotide")
    }
    private fun saying(vararg nucleotides: String) = nucleotides.joinToString(" ") { wordFor(it) }

    @Test
    fun theChartIsTheAlphabet() {
        val chart = alice.frame(ZodiacFrame.TROPICAL).chart
        val placed = ('a'..'z').map { TwinTriggerEngine.placement(chart, it) }
        assertEquals(26, placed.size)
        assertEquals(PlanetBody.SUN, placed[0].body)
        assertEquals(PlanetBody.PLUTO, placed[12].body)
        assertEquals(PlanetBody.SUN, placed[13].body)
        assertEquals(PlanetBody.PLUTO, placed[25].body)
        assertEquals(chart.personalityActivations.map { it.gate to it.line }, placed.take(13).map { it.gate to it.line })
        assertEquals(chart.designActivations.map { it.gate to it.line }, placed.drop(13).map { it.gate to it.line })
        // The same letter sits somewhere else in someone else.
        val other = bob.frame(ZodiacFrame.TROPICAL).chart
        assertTrue(('a'..'z').any { TwinTriggerEngine.placement(other, it).gate != TwinTriggerEngine.placement(chart, it).gate })
    }

    @Test
    fun eachDimensionReadsALetterInItsOwnCode() {
        val letters = 'a'..'z'
        BantuCode.entries.forEach { code -> letters.forEach { c -> Bantu.read(code, c).let { assertTrue(it.length == 6 && it.all { x -> x == '0' || x == '1' }) } } }
        // Bottom line first. NATO reads the word: A is alfa, a l f a a l, vowels whole.
        assertEquals("100001", Bantu.read(BantuCode.BINARY, 'a'))
        assertEquals("100000", Bantu.read(BantuCode.ASCII, 'a'))
        assertEquals("100110", Bantu.read(BantuCode.NATO, 'a'))
        assertEquals("000000", Bantu.read(BantuCode.TAI_XUAN_JING, 'a'))
        assertEquals("101111", Bantu.read(BantuCode.TAI_XUAN_JING, 'z'))
        // Each dimension is its own frame, and Space is the whole of the four.
        assertEquals(4, ZodiacFrame.entries.map { Bantu.codeOf(it) }.toSet().size)
        letters.forEach { c ->
            val four = listOf(BantuCode.BINARY, BantuCode.ASCII, BantuCode.NATO, BantuCode.TAI_XUAN_JING).map { Bantu.read(it, c) }
            val whole = Bantu.whole(c)
            (0 until 6).forEach { l -> val ones = four.count { it[l] == '1' }; if (ones != 2) assertEquals(if (ones > 2) '1' else '0', whole[l]) }
        }
        // The dimensions do not all read a letter the same way.
        assertTrue(letters.any { c -> ZodiacFrame.entries.map { Bantu.readIn(it, c) }.toSet().size > 1 })
        // One up, one down or the same on the ring of five.
        assertTrue(Bantu.connects(5, 1) && Bantu.connects(1, 5) && Bantu.connects(2, 3))
        assertTrue(!Bantu.connects(1, 3) && !Bantu.connects(5, 2) && (1..5).none { Bantu.connects(it, it) })
    }

    @Test
    fun everyFrameSitsUnderTheMeshOfTheDay() {
        val s = say("a b c")
        assertEquals(ZodiacFrame.entries.toSet(), s.day.keys)
        val jd = EphemerisEngine.unixMsToJulianDay(t0)
        ZodiacFrame.entries.forEach { f ->
            val chart = alice.frame(f).chart
            val sun = BodyGraphAnalyzer.computeThirteenActivationsInFrame(jd, f, chart.birthJdUt, chart.input.nodeMode, ctx)
                .first { it.body == PlanetBody.SUN }
            assertEquals(sun.gate to sun.line, s.day.getValue(f))
        }
        // A day later the mesh has moved on in at least one frame.
        val next = TwinTriggerEngine.trigger(s, alice, "a b c", t0 + 3 * 24 * 3_600_000L, ctx)
        assertNotEquals(s.day, next.day)
    }

    @Test
    fun meshQualityIsTheSameAtEveryScale() {
        val same = Mesh.of("101010", "101010")
        assertEquals(Mesh.Kind.RESONANCE, same.kind); assertEquals(1.0, same.strength, 0.0); assertTrue(same.differs.isEmpty())
        val opposite = Mesh.of("101010", "010101")
        assertEquals(Mesh.Kind.HARMONY, opposite.kind); assertEquals(1.0, opposite.strength, 0.0); assertEquals(setOf(1, 2, 3, 4, 5, 6), opposite.differs)
        val half = Mesh.of("111000", "110100")
        assertEquals(Mesh.Kind.DISSONANCE, Mesh.of("111111", "111000").kind)
        assertEquals(0.0, Mesh.of("111111", "111000").strength, 0.0)
        assertTrue(!Mesh.of("111111", "111000").meshes)
        assertEquals(setOf(3, 4), half.differs); assertEquals(Mesh.Kind.RESONANCE, half.kind)
        assertEquals(1.0 / 3, half.strength, 1e-9)
    }

    @Test
    fun aLetterAloneIsALittleShakeWhereItSits() {
        val s = say("a b c d e f g h i j k l m n o p q r s t u v w x y z")
        assertTrue(s.waiting.isEmpty() && s.openChain.isEmpty() && s.situations.isEmpty() && s.counts.isEmpty())
        assertTrue(s.nudges.isNotEmpty())
        assertTrue(s.openTouches.isEmpty())
        // Every shake is on a spot that one of the 26 letters sits on in that frame, and on nothing else.
        assertTrue(s.nudges.keys.all { k ->
            val chart = alice.frame(k.frame).chart
            ('a'..'z').any { c -> TwinTriggerEngine.placement(chart, c).let { it.gate == k.gate && it.line == k.line } }
        })
        assertTrue(s.nudges.values.all { abs(it) < 0.001 })
    }

    @Test
    fun aWholeWordIsOneNucleotideAndThreeMakeAHexagram() {
        assertTrue(say("I a I").waiting.isEmpty()) // one letter is not a word
        val two = say(saying("11", "00"))
        assertEquals(2, two.waiting.size)
        assertTrue(two.counts.isEmpty())
        val three = say(wordFor("10"), two)
        assertTrue(three.waiting.isEmpty())
        // Bottom line first: 11 00 10 is A, U, C.
        val gate = TwinTriggerEngine.gateForLines(listOf(true, true, false, false, true, false))
        assertEquals("AUC", TwinTriggerEngine.codonFor(gate))
        assertEquals(mapOf(gate to 1), three.counts)
        assertEquals(gate, three.openChain.single().gate)
    }

    @Test
    fun resonantHexagramsChainAndAClosedChainIsASituation() {
        val channels = com.example.engine.HdAssetLoader.constants(ctx).channels
        assertEquals(HexagramJoin.RESONANCE, TwinTriggerEngine.joins(1, 14, channels))
        assertEquals(HexagramJoin.HARMONY, TwinTriggerEngine.joins(1, 8, channels))
        assertEquals(null, TwinTriggerEngine.joins(1, 2, channels))
        val gate1 = saying("11", "11", "11")
        val twice = say("$gate1 $gate1")
        assertEquals(listOf(1, 1), twice.openChain.map { it.gate })
        assertTrue(twice.situations.isEmpty())
        val closed = say(saying("00", "00", "00"), twice)
        assertEquals(listOf(1, 1), closed.situations.single().chain.map { it.gate })
        assertEquals(listOf(2), closed.openChain.map { it.gate })
        // Where it sits and what it is differ in some lines, and those lines are changing.
        val h = closed.openChain.single()
        ZodiacFrame.entries.forEach { f -> assertTrue(h.changing.getValue(f).all { it in 1..6 }) }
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
