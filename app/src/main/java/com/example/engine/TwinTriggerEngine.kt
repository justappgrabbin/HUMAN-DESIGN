package com.example.engine

import android.content.Context
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import org.json.JSONArray
import org.json.JSONObject

/**
 * How well two things mesh, the same way at every scale: a letter on the spot it sits, a word, a hexagram.
 *
 * Both are read as lines, bottom first. Where they agree the lines hold; where they differ a line is changing. All
 * six agreeing is resonance and none agreeing is the opposite, which is harmony (the swarm's rule for two numbers on a
 * ring of six: the same is resonance, three apart is harmony, anything else is dissonance). CLOSEST: the lines in
 * between are dissonance, graded, and exactly half agreeing is where nothing meshes at all. What does not mesh does
 * not move anything.
 */
object Mesh {
    enum class Kind { RESONANCE, HARMONY, DISSONANCE }

    data class Quality(val agree: Int, val of: Int, val differs: Set<Int>) {
        /** 0 where nothing meshes, 1 where it meshes completely, either way round. */
        val strength: Double get() = abs(2 * agree - of).toDouble() / of
        val kind: Kind get() = when { agree * 2 > of -> Kind.RESONANCE; agree * 2 < of -> Kind.HARMONY; else -> Kind.DISSONANCE }
        val meshes: Boolean get() = strength > 0.0
    }

    /** What it is and where it sits, as lines bottom first ("1" whole, "0" broken). Lines that differ are changing. */
    fun of(what: String, sits: String): Quality {
        require(what.length == sits.length) { "meshing needs the same number of lines" }
        val differs = what.indices.filter { what[it] != sits[it] }.map { it + 1 }.toSet()
        return Quality(what.length - differs.size, what.length, differs)
    }
}

enum class HexagramJoin {
    /** The same amino acid, which is the same codon ring. */
    RESONANCE,

    /** The two gates make a channel. */
    HARMONY,
}

/** One hexagram made of three words. The words themselves are not kept. */
data class TriggeredHexagram(
    val gate: Int,
    /** Per frame: the lines that turn over, 1 to 6, where what the words are and where they sit differ. */
    val changing: Map<ZodiacFrame, Set<Int>> = emptyMap(),
    /** Per frame: how well it meshes there, 0 to 1. Where it does not mesh it moves nothing. */
    val meshes: Map<ZodiacFrame, Double> = emptyMap(),
    /** The dimensions its vowels carry, as the zodiac frames that hold them. */
    val frames: Set<ZodiacFrame> = emptySet(),
    /** Per frame: how many of the places its three words meet at have somewhere to connect, 0, a half or 1. */
    val links: Map<ZodiacFrame, Double> = emptyMap(),
    /** Doubled letters in its words. */
    val stutters: Int = 0,
    val joinedBy: HexagramJoin? = null,
    /** Its swarm finished the title itself, so it is felt in the one plane that made it. */
    val spelled: Boolean = false,
) {
    val glyph: String get() = String(Character.toChars(0x4DC0 + gate - 1))
    val codon: String get() = TwinTriggerEngine.codonFor(gate)
    val aminoAcid: Char get() = TwinTriggerEngine.aminoAcidFor(gate)

    /** Three or more dimensions connect, so it is felt. Fewer, and it is only a drift. */
    val isFelt: Boolean get() = spelled || frames.size >= 3
}

/** A chain that closed. */
data class TwinSituation(
    val atMs: Long,
    val chain: List<TriggeredHexagram>,
    /** Traits it reached: frame, gate, line and how far each was moved. */
    val touched: List<TraitTouch>,
)

data class TraitTouch(val frame: ZodiacFrame, val gate: Int, val line: Int, val by: Double)

data class TwinTriggerState(
    /** Words spelled that are waiting for enough others to make a hexagram. One word is one nucleotide. */
    val waiting: List<Nucleotide> = emptyList(),
    val openChain: List<TriggeredHexagram> = emptyList(),
    val openTouches: List<TraitTouch> = emptyList(),
    val situations: List<TwinSituation> = emptyList(),
    val nudges: Map<TraitKey, Double> = emptyMap(),
    /** What the Solar Plexus gates are holding and have not let out. */
    val held: Map<TraitKey, Double> = emptyMap(),
    /** How many times each gate was made by the last thing that reached the twin. */
    val counts: Map<Int, Int> = emptyMap(),
    /** The mesh each frame sits under: the gate and line of the Sun that day. */
    val day: Map<ZodiacFrame, Pair<Int, Int>> = emptyMap(),
    val atMs: Long = 0L,
) {
    fun nudge(frame: ZodiacFrame, gate: Int, line: Int): Double = nudges[TraitKey(frame, gate, line)] ?: 0.0

    /** The strength it was given by its chart and sky, with the little that has been done to it. */
    fun strengthOf(frame: ZodiacFrame, trait: TwinTrait): Double =
        (trait.strength * (1 + nudge(frame, trait.gate, trait.line))).coerceIn(0.0, 1.0)
}

data class TraitKey(val frame: ZodiacFrame, val gate: Int, val line: Int)

/**
 * A spelled word: two lines, bottom first. [lines] is what the whole reads it as. Each frame also keeps what it
 * reads it as in its own code, where it sits in that frame, and the bases at its two ends, because the difference
 * between what it is and where it sits is what turns a line over once three words have made a hexagram, and the ends
 * are where it connects.
 */
data class Nucleotide(
    val lines: String,
    val reads: Map<ZodiacFrame, String>,
    val sits: Map<ZodiacFrame, String>,
    /** Per frame: the base of the first letter's placement and of the last's. */
    val ends: Map<ZodiacFrame, Pair<Int, Int>>,
    val frames: Set<ZodiacFrame>,
    val stutters: Int,
)

object TwinTriggerEngine {
    /** The vowels carry the dimensions. U is Space, the four together. CLOSEST: O is Design, where vowels are in general. */
    private val VOWEL_FRAMES: Map<Char, Set<ZodiacFrame>> = mapOf(
        'i' to setOf(ZodiacFrame.DRACONIC_MEAN),   // Movement
        'a' to setOf(ZodiacFrame.SIDEREAL_FAGAN),  // Evolution
        'e' to setOf(ZodiacFrame.TROPICAL),        // Being
        'o' to setOf(ZodiacFrame.DRACONIC_TRUE),   // Design
        'u' to ZodiacFrame.entries.toSet(),        // Space
    )

    /** From the Morphology Trigger Sim: felt or drifting, and what a stutter adds. */
    private const val DRIFT = 1.5
    private const val FELT = 4.0
    private const val STUTTER = 0.35

    /** CLOSEST: how small. One full felt hexagram moves a trait by about a tenth of a percent. */
    private const val STEP = 1.0 / 16_200

    /** CLOSEST: a letter on its own is a little shake, a quarter of the smallest felt step. */
    private const val SHAKE = 0.25 * STEP

    /** CLOSEST: a trait is never moved by more than a tenth of itself, so it stays that trait. */
    const val MOST = 0.1

    /** CLOSEST: a nudge is half gone after a day. */
    const val HALF_LIFE_MS = 24L * 60 * 60 * 1000

    /** CLOSEST: how much the Solar Plexus holds before it all comes out at once. */
    private const val LETS_GO = 0.005

    /** Situations kept to look back on. */
    private const val KEPT = 12

    /**
     * Where each center sits on the slot scale. Throat, G and Solar Plexus are given; the other six are CLOSEST.
     * CLOSEST too: the slot as strength, a tenth more or less for each step from the Throat.
     */
    internal val SLOT: Map<CenterId, Int> = mapOf(
        CenterId.SOLAR_PLEXUS to -4, CenterId.HEAD to -3, CenterId.ROOT to -2, CenterId.SPLEEN to -1,
        CenterId.THROAT to 0, CenterId.SACRAL to 1, CenterId.HEART to 2, CenterId.AJNA to 3, CenterId.G to 5,
    )

    private const val BASES = "UCAG"
    private const val AMINO = "FFLLSSSSYY**CC*WLLLLPPPPHHQQRRRRIIIMTTTTNNKKSSRRVVVVAAAADDEEGGGG"

    private val bitsOf: Map<Int, String> by lazy {
        (1..64).associateWith { AstrologyTranslationEngine.booleanInfoForGate(it).binaryBottomToTop }
    }
    private val gateOf: Map<String, Int> by lazy { bitsOf.entries.associate { (g, b) -> b to g } }

    /** The six lines of a gate, bottom first. */
    fun linesOfGate(gate: Int): String = bitsOf.getValue(gate)

    /** The gate six lines make, bottom first. */
    fun gateOfLines(lines: String): Int = gateOf.getValue(lines)

    fun gateForLines(lines: List<Boolean>): Int = gateOf.getValue(lines.joinToString("") { if (it) "1" else "0" })

    /**
     * Two lines are one nucleotide, bottom line first. Read this way, each of Ra's 21 codon rings is exactly one
     * amino acid (three of the gates are the stops), which is how the pairing was checked.
     */
    fun codonFor(gate: Int): String = bitsOf.getValue(gate).chunked(2).joinToString("") {
        when (it) { "11" -> "A"; "00" -> "U"; "10" -> "C"; else -> "G" }
    }

    /** One-letter amino acid by the standard genetic code; `*` is a stop. */
    fun aminoAcidFor(gate: Int): Char {
        val (a, b, c) = codonFor(gate).map { BASES.indexOf(it) }
        return AMINO[a * 16 + b * 4 + c]
    }

    fun joins(a: Int, b: Int, channels: List<ChannelMetaData>): HexagramJoin? = when {
        aminoAcidFor(a) == '*' || aminoAcidFor(b) == '*' -> null
        aminoAcidFor(a) == aminoAcidFor(b) -> HexagramJoin.RESONANCE
        channels.any { (it.gateA == a && it.gateB == b) || (it.gateA == b && it.gateB == a) } -> HexagramJoin.HARMONY
        else -> null
    }

    // ---- the alphabet. The chart is the alphabet: 26 placements, 13 on each side, one for each letter.

    /**
     * CLOSEST: A to M are the Personality side and N to Z the Design side, each in the order of the planets (Sun,
     * Earth, North Node, South Node, Moon, Mercury, Venus, Mars, Jupiter, Saturn, Uranus, Neptune, Pluto), so A is the
     * Personality Sun. The same letter sits on a different gate and line in each person, and in each frame.
     */
    fun placement(chart: CalculatedChart, letter: Char): PlanetaryActivation {
        val i = letter.lowercaseChar() - 'a'
        require(i in 0..25) { "$letter is not a letter of the alphabet" }
        val body = PlanetBody.entries[i % 13]
        return (if (i < 13) chart.personalityActivations else chart.designActivations).first { it.body == body }
    }

    /** What a letter is to Being, as six lines bottom first: its own six bits. */
    fun identity(letter: Char): String = Bantu.read(BantuCode.BINARY, letter)

    /** Words are runs of letters. CLOSEST: A to Z only, and an apostrophe stays inside its word. */
    fun wordsOf(text: String): List<String> =
        text.lowercase().replace("'", "").split(Regex("[^a-z]+")).filter { it.isNotEmpty() }

    private fun asInt(lines: String) = lines.foldIndexed(0) { i, acc, c -> if (c == '1') acc or (1 shl i) else acc }
    private fun turn(v: Int, k: Int): Int = (k % 6).let { ((v shl it) or (v shr (6 - it))) and 63 }

    /**
     * Six lines folded to the two a nucleotide holds. CLOSEST: each letter is turned one place further round than the
     * one before, so the spelling order counts, then all are laid over one another, and the three pairs of lines over
     * each other.
     */
    private fun nucleotideOfLines(perLetter: List<String>): String {
        val v = perLetter.indices.fold(0) { acc, i -> acc xor turn(asInt(perLetter[i]), i) }
        val x = (v and 3) xor ((v shr 2) and 3) xor ((v shr 4) and 3)
        return "${x and 1}${(x shr 1) and 1}"
    }

    /** What a whole word is to the whole, as one nucleotide. */
    fun nucleotideOf(word: String): String = nucleotideOfLines(word.map(Bantu::whole))

    /** The gate a name makes, from the letters it is spelled with. CLOSEST: folded the way a word is, but kept as six lines. */
    internal fun gateNamed(name: String): Int {
        val v = name.lowercase().filter { it in 'a'..'z' }.foldIndexed(0) { i, acc, c -> acc xor turn(asInt(Bantu.whole(c)), i) }
        return gateOf.getValue((0 until 6).joinToString("") { if (v shr it and 1 == 1) "1" else "0" })
    }

    private fun spell(word: String, traits: TwinTraits): Nucleotide {
        val charts = ZodiacFrame.entries.associateWith { traits.frame(it).chart }
        return Nucleotide(
            lines = nucleotideOf(word),
            reads = ZodiacFrame.entries.associateWith { f -> nucleotideOfLines(word.map { Bantu.readIn(f, it) }) },
            sits = ZodiacFrame.entries.associateWith { f ->
                nucleotideOfLines(word.map { bitsOf.getValue(placement(charts.getValue(f), it).gate) })
            },
            ends = ZodiacFrame.entries.associateWith { f ->
                placement(charts.getValue(f), word.first()).base to placement(charts.getValue(f), word.last()).base
            },
            frames = word.mapNotNull { VOWEL_FRAMES[it] }.flatten().toSet(),
            stutters = word.zipWithNext().count { (a, b) -> a == b },
        )
    }

    /** Three nucleotides make a codon, and a codon is a hexagram. */
    private fun codonOf(three: List<Nucleotide>): TriggeredHexagram {
        val what = three.joinToString("") { it.lines }
        val meshed = ZodiacFrame.entries.associateWith { f ->
            Mesh.of(three.joinToString("") { it.reads.getValue(f) }, three.joinToString("") { it.sits.getValue(f) })
        }
        return TriggeredHexagram(
            gate = gateOf.getValue(what),
            changing = meshed.mapValues { it.value.differs },
            meshes = meshed.mapValues { it.value.strength },
            frames = three.flatMap { it.frames }.toSet(),
            links = ZodiacFrame.entries.associateWith { f ->
                three.zipWithNext().count { (a, b) -> Bantu.connects(a.ends.getValue(f).second, b.ends.getValue(f).first) } / 2.0
            },
            stutters = three.sumOf { it.stutters },
        )
    }

    // ---- the mesh each frame sits under: the day

    /** The gate and line of the Sun now, read in each frame from the twin's own birth anchor. */
    private fun dayOf(traits: TwinTraits, nowMs: Long, context: Context?): Map<ZodiacFrame, Pair<Int, Int>> {
        val jd = EphemerisEngine.unixMsToJulianDay(nowMs)
        return ZodiacFrame.entries.associateWith { f ->
            val chart = traits.frame(f).chart
            val sun = BodyGraphAnalyzer.computeThirteenActivationsInFrame(jd, f, chart.birthJdUt, chart.input.nodeMode, context)
                .first { it.body == PlanetBody.SUN }
            sun.gate to sun.line
        }
    }

    /**
     * How much a spot of the twin is lit by the day: its gate meshes with the Sun's gate, and its line is the Sun's line
     * or the one across from it (the same, or three apart on the ring of six). CLOSEST: half as much when nothing meshes,
     * half as much again for each.
     */
    private fun lit(day: Map<ZodiacFrame, Pair<Int, Int>>, frame: ZodiacFrame, gate: Int, line: Int): Double {
        val (g, l) = day[frame] ?: return 1.0
        val inLine = if (line == l || abs(line - l) == 3) 1.0 else 0.0
        return 0.5 + (Mesh.of(bitsOf.getValue(gate), bitsOf.getValue(g)).strength + inLine) / 2
    }

    /** Let time pass: nudges fade. */
    fun rest(state: TwinTriggerState, nowMs: Long): TwinTriggerState {
        if (state.atMs == 0L || nowMs <= state.atMs) return state.copy(atMs = maxOf(state.atMs, nowMs))
        val left = 0.5.pow((nowMs - state.atMs).toDouble() / HALF_LIFE_MS)
        return state.copy(
            nudges = state.nudges.mapValues { it.value * left }.filterValues { abs(it) > 1e-7 },
            atMs = nowMs,
        )
    }

    /**
     * Something said or written reaches the twin. Every letter shakes the spot where it sits in the twin, a little. A
     * spelled word is one nucleotide, and the third one makes a hexagram, which is the big event.
     */
    fun trigger(
        state: TwinTriggerState,
        traits: TwinTraits,
        text: String,
        nowMs: Long,
        context: Context? = null,
    ): TwinTriggerState {
        val constants = HdAssetLoader.constants(context)
        var s = rest(state, nowMs).copy(counts = emptyMap(), day = dayOf(traits, nowMs, context))
        val here = HashMap<TraitKey, Int>() // how many letters have landed on each spot by this one thing
        for (word in wordsOf(text)) {
            word.forEach { s = shake(s, traits, it, here) }
            if (word.length < 2) continue // one letter is not a word; it only shook
            s = s.copy(waiting = s.waiting + spell(word, traits))
            if (s.waiting.size == 3) {
                val made = codonOf(s.waiting)
                s = land(s.copy(waiting = emptyList()), traits, made, nowMs, constants)
            }
        }
        return s
    }

    /**
     * The swarm finished a title of this chart. It is already a hexagram, so nothing waits for three words: its gate lands
     * at once, or both gates one after the other when it is a channel, and the chain goes on from there.
     */
    fun matched(
        state: TwinTriggerState,
        traits: TwinTraits,
        word: SwarmWord,
        nowMs: Long,
        context: Context? = null,
    ): TwinTriggerState {
        val constants = HdAssetLoader.constants(context)
        val start = rest(state, nowMs).copy(counts = emptyMap(), day = dayOf(traits, nowMs, context))
        return word.title.gates.fold(start) { s, gate ->
            val hexagram = TriggeredHexagram(
                gate = gate,
                changing = word.title.line?.let { mapOf(word.frame to setOf(it)) }.orEmpty(),
                meshes = mapOf(word.frame to word.strength),
                frames = setOf(word.frame),
                links = mapOf(word.frame to 1.0),
                spelled = true,
                stutters = word.title.letters.zipWithNext().count { (a, b) -> a == b },
            )
            land(s, traits, hexagram, nowMs, constants)
        }
    }

    /** A letter on its own touches the spot where it sits, and only that. Where it does not mesh with the spot, nothing. */
    private fun shake(state: TwinTriggerState, traits: TwinTraits, letter: Char, here: MutableMap<TraitKey, Int>): TwinTriggerState {
        var s = state
        for (frame in ZodiacFrame.entries) {
            val held = traits.frame(frame)
            val spot = placement(held.chart, letter)
            val mesh = Mesh.of(Bantu.readIn(frame, letter), bitsOf.getValue(spot.gate))
            if (!mesh.meshes) continue
            val key = TraitKey(frame, spot.gate, spot.line)
            val trait = held.trait(spot.gate, spot.line)
            if (!trait.now.gate) continue
            val crowd = here.merge(key, 1, Int::plus) ?: 1
            val by = turnedBy(spot.gate, spot.line, spot.line in mesh.differs) * SHAKE * mesh.strength * lit(s.day, frame, spot.gate, spot.line) *
                weight(spot.line, crowd) * (1 + SLOT.getValue(trait.center) / 10.0)
            s = move(s, key, trait.center, by, record = false)
        }
        return s
    }

    /**
     * The I Ching's own rule: a whole line in an odd place or a broken one in an even place sits right. A changing
     * line is turned over in place, so it pulls the other way.
     */
    private fun turnedBy(gate: Int, line: Int, changes: Boolean): Int {
        val sitsRight = (bitsOf.getValue(gate)[line - 1] == '1') == (line % 2 == 1)
        return if (sitsRight != changes) 1 else -1
    }

    /** Six on the fourth line are six to the fourth. CLOSEST: it is felt as the power, not the count. */
    private fun weight(line: Int, crowd: Int) = 1 + line * ln(crowd.toDouble()) / ln(6.0)

    private fun land(
        before: TwinTriggerState,
        traits: TwinTraits,
        made: TriggeredHexagram,
        nowMs: Long,
        constants: HdConstantsBundle,
    ): TwinTriggerState {
        var s = before
        // Gate 41 is the start codon and 12, 33 and 56 are the stops, as in a cell.
        val stop = made.aminoAcid == '*'
        val join = s.openChain.lastOrNull()?.takeIf { made.gate != START_GATE }?.let { joins(it.gate, made.gate, constants.channels) }
        if (join == null) s = close(s, nowMs)
        val hex = made.copy(joinedBy = join)
        if (stop) return s
        s = s.copy(openChain = s.openChain + hex, counts = s.counts + (hex.gate to (s.counts[hex.gate] ?: 0) + 1))

        val force = (if (hex.isFelt) hex.frames.size * FELT else DRIFT) * (1 + hex.stutters * STUTTER) * STEP
        val partners = constants.channels.mapNotNull {
            when (hex.gate) { it.gateA -> it.gateB; it.gateB -> it.gateA; else -> null }
        }
        // How it lands is decided by how it joined, not chosen: beside, glued, melted, or all of the chain at once.
        val reach: List<Triple<Set<ZodiacFrame>, Int, Double>> = when {
            join != null && s.openChain.size >= 3 ->
                s.openChain.map { it.gate }.distinct().map { Triple(ZodiacFrame.entries.toSet(), it, 0.45) }
            join == HexagramJoin.HARMONY ->
                listOf(Triple(hex.frames, hex.gate, 0.7), Triple(setOf(ZodiacFrame.DRACONIC_MEAN), hex.gate, 0.3))
            join == HexagramJoin.RESONANCE ->
                listOf(Triple(hex.frames, hex.gate, 0.6)) + partners.map { Triple(hex.frames, it, 0.6) }
            else -> listOf(Triple(hex.frames, hex.gate, 1.0))
        }
        for ((frames, gate, share) in reach) for (frame in frames) {
            // Where the hexagram does not mesh with this frame it moves nothing there.
            // Nor where its words have nowhere to connect, up one or down one.
            val meshes = (hex.meshes[frame] ?: 0.0) * (hex.links[frame] ?: 0.0)
            if (meshes > 0.0) s = touch(s, traits.frame(frame), frame, gate, hex, force * share * meshes)
        }
        return s
    }

    private fun touch(
        state: TwinTriggerState,
        held: TwinFrameTraits,
        frame: ZodiacFrame,
        gate: Int,
        hex: TriggeredHexagram,
        force: Double,
    ): TwinTriggerState {
        var s = state
        val crowd = s.counts[hex.gate] ?: 1
        for (line in 1..6) {
            val trait = held.trait(gate, line)
            if (!trait.now.gate) continue // what is not activated goes unfelt
            val changes = gate == hex.gate && line in hex.changing[frame].orEmpty()
            val by = turnedBy(gate, line, changes) * force * lit(s.day, frame, gate, line) * weight(line, crowd) * (1 + SLOT.getValue(trait.center) / 10.0)
            s = move(s, TraitKey(frame, gate, line), trait.center, by, record = true)
        }
        return s
    }

    private fun move(s: TwinTriggerState, key: TraitKey, center: CenterId, by: Double, record: Boolean): TwinTriggerState {
        val touches = if (record) s.openTouches + TraitTouch(key.frame, key.gate, key.line, by) else s.openTouches
        if (center == CenterId.SOLAR_PLEXUS && by < 0) {
            val holding = (s.held[key] ?: 0.0) + by
            if (holding > -LETS_GO) return s.copy(held = s.held + (key to holding), openTouches = touches)
            return s.copy(held = s.held - key, nudges = s.nudges + (key to bounded((s.nudges[key] ?: 0.0) + holding)), openTouches = touches)
        }
        return s.copy(nudges = s.nudges + (key to bounded((s.nudges[key] ?: 0.0) + by)), openTouches = touches)
    }

    private fun bounded(v: Double) = v.coerceIn(-MOST, MOST)

    /** The chain ends. Two or more joined hexagrams are a situation; one alone just passes. */
    private fun close(s: TwinTriggerState, nowMs: Long): TwinTriggerState {
        val landed = if (s.openChain.size < 2) emptyList() else listOf(
            TwinSituation(
                atMs = nowMs,
                chain = s.openChain,
                touched = s.openTouches.groupBy { Triple(it.frame, it.gate, it.line) }
                    .map { (k, v) -> TraitTouch(k.first, k.second, k.third, v.sumOf { it.by }) }
                    .sortedByDescending { abs(it.by) },
            ),
        )
        return s.copy(openChain = emptyList(), openTouches = emptyList(), situations = (landed + s.situations).take(KEPT))
    }

    /**
     * How the twin stands in a situation. It came to the twin, so it was asked; it is carried for as long as the
     * twin's own authority needs, and until then acting on it would not be correct.
     */
    fun standing(situation: TwinSituation, traits: TwinTraits, nowMs: Long, frame: ZodiacFrame): TwinStanding =
        traits.standing(TwinApproach.ASKED, (nowMs - situation.atMs) / (24.0 * 60 * 60 * 1000), frame)

    // ---- keeping it between openings. Only lines and results are written, never the text.

    fun toJson(s: TwinTriggerState): String = JSONObject().apply {
        put("at", s.atMs)
        put("waiting", JSONArray(s.waiting.map(::nucJson)))
        put("chain", JSONArray(s.openChain.map(::hexJson)))
        put("open", JSONArray(s.openTouches.map(::touchJson)))
        put("situations", JSONArray(s.situations.map { x ->
            JSONObject().put("at", x.atMs).put("chain", JSONArray(x.chain.map(::hexJson))).put("touched", JSONArray(x.touched.map(::touchJson)))
        }))
        put("nudges", keyed(s.nudges))
        put("held", keyed(s.held))
        put("counts", JSONObject().apply { s.counts.forEach { (g, n) -> put(g.toString(), n) } })
        put("day", JSONObject().apply { s.day.forEach { (f, gl) -> put(f.id, "${gl.first}.${gl.second}") } })
    }.toString()

    fun fromJson(raw: String?): TwinTriggerState = runCatching {
        val o = JSONObject(raw ?: return TwinTriggerState())
        TwinTriggerState(
            waiting = o.getJSONArray("waiting").objects().map(::nucOf),
            openChain = o.getJSONArray("chain").objects().map(::hexOf),
            openTouches = o.getJSONArray("open").objects().map(::touchOf),
            situations = o.getJSONArray("situations").objects().map { x ->
                TwinSituation(x.getLong("at"), x.getJSONArray("chain").objects().map(::hexOf), x.getJSONArray("touched").objects().map(::touchOf))
            },
            nudges = unkeyed(o.getJSONObject("nudges")),
            held = unkeyed(o.getJSONObject("held")),
            counts = o.getJSONObject("counts").let { c -> c.keys().asSequence().associate { it.toInt() to c.getInt(it) } },
            day = o.getJSONObject("day").let { d -> d.keys().asSequence().associate { k -> frameOf(k) to d.getString(k).split(".").let { it[0].toInt() to it[1].toInt() } } },
            atMs = o.getLong("at"),
        )
    }.getOrDefault(TwinTriggerState())

    private fun nucJson(n: Nucleotide) = JSONObject().put("l", n.lines).put("n", n.stutters)
        .put("f", JSONArray(n.frames.map { it.id }))
        .put("r", JSONObject().apply { n.reads.forEach { (f, v) -> put(f.id, v) } })
        .put("s", JSONObject().apply { n.sits.forEach { (f, v) -> put(f.id, v) } })
        .put("e", JSONObject().apply { n.ends.forEach { (f, v) -> put(f.id, "${v.first}.${v.second}") } })
    private fun nucOf(o: JSONObject): Nucleotide {
        fun lines(k: String) = o.getJSONObject(k).let { m -> m.keys().asSequence().associate { frameOf(it) to m.getString(it) } }
        return Nucleotide(
            lines = o.getString("l"),
            reads = lines("r"),
            sits = lines("s"),
            ends = lines("e").mapValues { (_, v) -> v.split(".").let { it[0].toInt() to it[1].toInt() } },
            frames = o.getJSONArray("f").strings().map(::frameOf).toSet(),
            stutters = o.getInt("n"),
        )
    }
    private fun hexJson(h: TriggeredHexagram) = JSONObject().put("g", h.gate).put("n", h.stutters)
        .put("c", JSONObject().apply { h.changing.forEach { (f, l) -> put(f.id, JSONArray(l.toList())) } })
        .put("m", JSONObject().apply { h.meshes.forEach { (f, q) -> put(f.id, q) } })
        .put("k", JSONObject().apply { h.links.forEach { (f, q) -> put(f.id, q) } })
        .put("f", JSONArray(h.frames.map { it.id })).put("j", h.joinedBy?.name ?: "")
    private fun hexOf(o: JSONObject) = TriggeredHexagram(
        gate = o.getInt("g"),
        changing = o.getJSONObject("c").let { m -> m.keys().asSequence().associate { k -> frameOf(k) to m.getJSONArray(k).let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } } },
        meshes = o.getJSONObject("m").let { m -> m.keys().asSequence().associate { frameOf(it) to m.getDouble(it) } },
        links = o.getJSONObject("k").let { m -> m.keys().asSequence().associate { frameOf(it) to m.getDouble(it) } },
        frames = o.getJSONArray("f").strings().map(::frameOf).toSet(),
        stutters = o.getInt("n"),
        joinedBy = HexagramJoin.entries.firstOrNull { it.name == o.getString("j") },
    )
    private fun touchJson(t: TraitTouch) = JSONObject().put("f", t.frame.id).put("g", t.gate).put("l", t.line).put("b", t.by)
    private fun touchOf(o: JSONObject) = TraitTouch(frameOf(o.getString("f")), o.getInt("g"), o.getInt("l"), o.getDouble("b"))
    private fun keyed(m: Map<TraitKey, Double>) = JSONObject().apply { m.forEach { (k, v) -> put("${k.frame.id}/${k.gate}/${k.line}", v) } }
    private fun unkeyed(o: JSONObject) = o.keys().asSequence().associate { k ->
        val (f, g, l) = k.split("/")
        TraitKey(frameOf(f), g.toInt(), l.toInt()) to o.getDouble(k)
    }
    private fun frameOf(id: String) = ZodiacFrame.entries.first { it.id == id }
    private fun JSONArray.strings() = (0 until length()).map { getString(it) }
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

    private const val START_GATE = 41
}
