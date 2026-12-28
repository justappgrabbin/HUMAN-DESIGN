package com.example.engine

import android.content.Context
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import org.json.JSONArray
import org.json.JSONObject

/**
 * What happens to the twin when letters reach it.
 *
 * Letters are the only input; nothing here knows a word. Each letter is a line, two lines are a nucleotide, three
 * nucleotides are a codon, and a codon is a hexagram. Hexagrams that resonate join into a chain, and when a chain
 * closes, a situation has landed and the next one can start.
 *
 * The twin's Human Design traits are never changed. A hexagram leaves a very small, fading nudge on top of them.
 * CLOSEST marks a closest understanding, each in one place so it can be corrected alone.
 */
enum class HexagramJoin {
    /** The same amino acid, which is the same codon ring. */
    RESONANCE,

    /** The two gates make a channel. */
    HARMONY,
}

/** One hexagram made of six letters. The letters themselves are not kept. */
data class TriggeredHexagram(
    val gate: Int,
    /** Lines that turn over, 1 to 6. A doubled letter stutters, and its line changes. */
    val changing: Set<Int>,
    /** The dimensions its letters carry, as the zodiac frames that hold them. */
    val frames: Set<ZodiacFrame>,
    val joinedBy: HexagramJoin? = null,
) {
    val glyph: String get() = String(Character.toChars(0x4DC0 + gate - 1))
    val codon: String get() = TwinTriggerEngine.codonFor(gate)
    val aminoAcid: Char get() = TwinTriggerEngine.aminoAcidFor(gate)

    /** Three or more dimensions connect, so it is felt. Fewer, and it is only a drift. */
    val isFelt: Boolean get() = frames.size >= 3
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
    /** Lines waiting for enough letters to make a hexagram. */
    val waiting: List<WaitingLine> = emptyList(),
    val openChain: List<TriggeredHexagram> = emptyList(),
    val openTouches: List<TraitTouch> = emptyList(),
    val situations: List<TwinSituation> = emptyList(),
    val nudges: Map<TraitKey, Double> = emptyMap(),
    /** What the Solar Plexus gates are holding and have not let out. */
    val held: Map<TraitKey, Double> = emptyMap(),
    /** How many times each gate was made by the last thing that reached the twin. */
    val counts: Map<Int, Int> = emptyMap(),
    val atMs: Long = 0L,
) {
    fun nudge(frame: ZodiacFrame, gate: Int, line: Int): Double = nudges[TraitKey(frame, gate, line)] ?: 0.0

    /** The strength it was given by its chart and sky, with the little that has been done to it. */
    fun strengthOf(frame: ZodiacFrame, trait: TwinTrait): Double =
        (trait.strength * (1 + nudge(frame, trait.gate, trait.line))).coerceIn(0.0, 1.0)
}

data class TraitKey(val frame: ZodiacFrame, val gate: Int, val line: Int)

data class WaitingLine(val whole: Boolean, val changing: Boolean, val vowel: Char?)

object TwinTriggerEngine {
    /** The vowels carry the dimensions. O is Space, the four together. */
    private val VOWEL_FRAMES: Map<Char, Set<ZodiacFrame>> = mapOf(
        'i' to setOf(ZodiacFrame.DRACONIC_MEAN),   // Movement
        'a' to setOf(ZodiacFrame.SIDEREAL_FAGAN),  // Evolution
        'e' to setOf(ZodiacFrame.TROPICAL),        // Being
        'u' to setOf(ZodiacFrame.DRACONIC_TRUE),   // Design
        'o' to ZodiacFrame.entries.toSet(),        // Space
    )

    /** From the Morphology Trigger Sim: felt or drifting, and what a stutter adds. */
    private const val DRIFT = 1.5
    private const val FELT = 4.0
    private const val STUTTER = 0.35

    /** CLOSEST: how small. One full felt hexagram moves a trait by about a tenth of a percent. */
    private const val STEP = 1.0 / 16_200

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
    private val SLOT: Map<CenterId, Int> = mapOf(
        CenterId.SOLAR_PLEXUS to -4, CenterId.HEAD to -3, CenterId.ROOT to -2, CenterId.SPLEEN to -1,
        CenterId.THROAT to 0, CenterId.SACRAL to 1, CenterId.HEART to 2, CenterId.AJNA to 3, CenterId.G to 5,
    )

    private const val BASES = "UCAG"
    private const val AMINO = "FFLLSSSSYY**CC*WLLLLPPPPHHQQRRRRIIIMTTTTNNKKSSRRVVVVAAAADDEEGGGG"

    private val bitsOf: Map<Int, String> by lazy {
        (1..64).associateWith { AstrologyTranslationEngine.booleanInfoForGate(it).binaryBottomToTop }
    }
    private val gateOf: Map<String, Int> by lazy { bitsOf.entries.associate { (g, b) -> b to g } }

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

    /**
     * Letters to lines. CLOSEST: odd letters are whole and even ones broken, the I Ching's odd and even, with a = 1.
     * A letter said twice in a row is one line that is changing.
     */
    fun linesOf(text: String): List<WaitingLine> {
        val out = mutableListOf<WaitingLine>()
        var last: Char? = null
        for (c in text.lowercase()) {
            if (c !in 'a'..'z') { if (c != '\'') last = null; continue }
            if (c == last) {
                out[out.lastIndex] = out.last().copy(changing = true)
            } else {
                out += WaitingLine(whole = (c - 'a') % 2 == 0, changing = false, vowel = c.takeIf { it in VOWEL_FRAMES })
            }
            last = c
        }
        return out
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

    /** Something said or written reaches the twin. */
    fun trigger(
        state: TwinTriggerState,
        traits: TwinTraits,
        text: String,
        nowMs: Long,
        context: Context? = null,
    ): TwinTriggerState {
        val constants = HdAssetLoader.constants(context)
        var s = rest(state, nowMs)
        val lines = s.waiting + linesOf(text)
        val whole = lines.size / 6 * 6
        s = s.copy(waiting = lines.drop(whole), counts = emptyMap())
        for (six in lines.take(whole).chunked(6)) {
            val made = TriggeredHexagram(
                gate = gateForLines(six.map { it.whole }),
                changing = six.indices.filter { six[it].changing }.map { it + 1 }.toSet(),
                frames = six.mapNotNull { it.vowel }.flatMap { VOWEL_FRAMES.getValue(it) }.toSet(),
            )
            s = land(s, traits, made, six.count { it.changing }, nowMs, constants)
        }
        return s
    }

    private fun land(
        before: TwinTriggerState,
        traits: TwinTraits,
        made: TriggeredHexagram,
        stutters: Int,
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

        val force = (if (hex.isFelt) hex.frames.size * FELT else DRIFT) * (1 + stutters * STUTTER) * STEP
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
        for ((frames, gate, share) in reach) for (frame in frames) s = touch(s, traits.frame(frame), frame, gate, hex, force * share)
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
        val bits = bitsOf.getValue(gate)
        val crowd = s.counts[hex.gate] ?: 1
        for (line in 1..6) {
            val trait = held.trait(gate, line)
            if (!trait.now.gate) continue // what is not activated goes unfelt
            val changes = gate == hex.gate && line in hex.changing
            // The I Ching's own rule: a whole line in an odd place or a broken one in an even place sits right.
            val sitsRight = (bits[line - 1] == '1') == (line % 2 == 1)
            // A changing line is turned over in place, so it pulls the other way.
            val sign = if (sitsRight != changes) 1 else -1
            // Six on the fourth line are six to the fourth. CLOSEST: it is felt as the power, not the count.
            val weight = 1 + line * ln(crowd.toDouble()) / ln(6.0)
            val by = sign * force * weight * (1 + SLOT.getValue(trait.center) / 10.0)
            s = move(s, TraitKey(frame, gate, line), trait.center, by)
        }
        return s
    }

    private fun move(s: TwinTriggerState, key: TraitKey, center: CenterId, by: Double): TwinTriggerState {
        val touches = s.openTouches + TraitTouch(key.frame, key.gate, key.line, by)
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
        put("waiting", JSONArray(s.waiting.map { "${if (it.whole) 1 else 0}${if (it.changing) 1 else 0}${it.vowel ?: '-'}" }))
        put("chain", JSONArray(s.openChain.map(::hexJson)))
        put("open", JSONArray(s.openTouches.map(::touchJson)))
        put("situations", JSONArray(s.situations.map { x ->
            JSONObject().put("at", x.atMs).put("chain", JSONArray(x.chain.map(::hexJson))).put("touched", JSONArray(x.touched.map(::touchJson)))
        }))
        put("nudges", keyed(s.nudges))
        put("held", keyed(s.held))
        put("counts", JSONObject().apply { s.counts.forEach { (g, n) -> put(g.toString(), n) } })
    }.toString()

    fun fromJson(raw: String?): TwinTriggerState = runCatching {
        val o = JSONObject(raw ?: return TwinTriggerState())
        TwinTriggerState(
            waiting = o.getJSONArray("waiting").strings().map { WaitingLine(it[0] == '1', it[1] == '1', it[2].takeIf { c -> c != '-' }) },
            openChain = o.getJSONArray("chain").objects().map(::hexOf),
            openTouches = o.getJSONArray("open").objects().map(::touchOf),
            situations = o.getJSONArray("situations").objects().map { x ->
                TwinSituation(x.getLong("at"), x.getJSONArray("chain").objects().map(::hexOf), x.getJSONArray("touched").objects().map(::touchOf))
            },
            nudges = unkeyed(o.getJSONObject("nudges")),
            held = unkeyed(o.getJSONObject("held")),
            counts = o.getJSONObject("counts").let { c -> c.keys().asSequence().associate { it.toInt() to c.getInt(it) } },
            atMs = o.getLong("at"),
        )
    }.getOrDefault(TwinTriggerState())

    private fun hexJson(h: TriggeredHexagram) = JSONObject().put("g", h.gate).put("c", JSONArray(h.changing.toList()))
        .put("f", JSONArray(h.frames.map { it.id })).put("j", h.joinedBy?.name ?: "")
    private fun hexOf(o: JSONObject) = TriggeredHexagram(
        gate = o.getInt("g"),
        changing = o.getJSONArray("c").let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() },
        frames = o.getJSONArray("f").strings().map(::frameOf).toSet(),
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
