package com.example.engine

import android.content.Context
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject

/**
 * The swarm around the twin. It is two swarms at once.
 *
 * The senses move. A chart has 26 placements and each one is a word, so the four charts carry 26 words each. Only the
 * ones that are active now take part; the rest are carried asleep until something wakes them. Every letter of an active
 * word travels in the direction of its chart's dimension, one after another as they are spelled, each leaning on
 * its own, as particle swarms do, toward the best place it has found and the best its dimension has found.
 * What draws it is how it meshes with what is there over the square of the distance (the pull in SYNTH WORLD). They go as
 * far as an arm's length out from the body and no further, so only what is within reach can be picked up.
 *
 * What a letter is comes from the scanner, never from here: a word is a path of gates, and so is the name of anything it
 * meets.
 *
 * The first capital collected leads. A thing's capital is the first letter of its name. Until one is collected letters
 * gather but nothing joins; once one is, everything shifts to that letter's dimension: how every letter is read, where
 * it sits, and which titles it can become.
 *
 * The automata join. Where a letter comes near a thing whose name holds it, it picks that letter up. Picked up letters
 * join end to end, lose the boundary between them and become one piece, but only toward a title that is active in this
 * chart now. A finished title is a word, and its chain starts at once.
 *
 * No letter, thing or title is written here. They are the chart's, the sky's, and whatever has a name around the twin.
 * CLOSEST marks a closest understanding, each in one place so it can be corrected alone.
 */
enum class NamedKind { PLACE, PERSON, THING, PLANET }

/** Something with a name. [here] is what the twin is at or with; the rest are there but far. */
data class Named(val name: String, val kind: NamedKind, val here: Boolean)

enum class TitleLevel { DIMENSION, CENTER, CHANNEL, GATE, LINE }

/** A title in the chart that is active now. */
data class ActiveTitle(val title: String, val level: TitleLevel, val gates: List<Int>, val line: Int?) {
    val letters: String = lettersOf(title)

    /** A dimension is all capitals, a gate has its first letter capital, and the rest are as they come. */
    val spoken: String
        get() = when (level) {
            TitleLevel.DIMENSION -> title.uppercase(Locale.US)
            TitleLevel.GATE -> title.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }
            else -> title.lowercase(Locale.US)
        }

    companion object {
        fun lettersOf(text: String): String = text.lowercase(Locale.US).filter { it in 'a'..'z' }
    }
}

/** One of the 26 words a chart carries: what its placement is called. [placement] counts them in the order of the planets, Personality then Design. */
data class CarriedWord(val frame: ZodiacFrame, val placement: Int, val gate: Int, val line: Int, val title: String) {
    val letters: String = ActiveTitle.lettersOf(title)
}

/**
 * Letters that have become one. What it was made of is kept whole inside it, down to the thing each letter [cameFrom] and
 * the word that picked it up.
 */
data class Piece(val text: String, val strength: Double, val from: List<Piece> = emptyList(), val rested: Int = 0, val cameFrom: String = "", val by: CarriedWord? = null)

/** The capital that was collected first where the twin is, and so what leads there. */
data class Leading(val dimension: BaseDimension, val letter: Char, val cameFrom: String)

/** One place two pieces connected, how often, and when in the walk it first happened. No two people walk the same one. */
data class Connected(val a: String, val b: String, val place: String, val led: BaseDimension, val times: Int, val first: Int)

/** A word as it was made on the walk: where, what led, and what each letter came from, in order. */
data class WalkedWord(val word: String, val frame: ZodiacFrame, val place: String, val led: BaseDimension, val cameFrom: List<String>, val atMs: Long)

/** A finished word. */
data class SwarmWord(
    val title: ActiveTitle,
    /** The one chart it was made in. It belongs to that plane and is felt there. */
    val frame: ZodiacFrame,
    /** The dimension that led when it was made. */
    val leading: BaseDimension,
    val strength: Double,
    val sound: String,
    /** The word before it, when going from that one to this one has become a channel. */
    val channelFrom: String?,
    val atMs: Long,
    /** The gates the scanner writes it with in its plane, letter by letter. */
    val gates: List<Int> = emptyList(),
)

/**
 * A word that is lit, and the place it lights. While every letter is lit whatever is at that gate is fully open. As it
 * loses letters it can be relied on less, by exactly how many are left. [steady] does not wear off.
 */
data class LitWord(val title: ActiveTitle, val frame: ZodiacFrame, val lit: List<Boolean>, val steady: Boolean) {
    val reliability: Double get() = lit.count { it }.toDouble() / lit.size
    val isFull: Boolean get() = lit.all { it }
    val tools: List<SeedTool> get() = SeedTool.at(title.gates)
}

data class SenseReading(val dimension: BaseDimension, val sense: String, val of: String, val how: Mesh.Kind?, val strength: Double)

/** [needs] is every letter it has not met yet. It can only finish near something whose name holds them. */
data class GrowingWord(val dimension: BaseDimension, val piece: String, val toward: String, val needs: String)

data class LetterCount(val letter: Char, val count: Int)

/** What can be seen of the swarm at one moment. The letters themselves are only counted. */
data class SwarmView(
    val step: Long,
    /** How many of the words are active, and so traveling. */
    val moving: Int,
    val senses: List<SenseReading>,
    val growing: List<GrowingWord>,
    /** What it will come in contact with, strongest pull first. */
    val meetingNext: List<String>,
    val words: List<SwarmWord>,
    /** Everything lit now, brightest first. */
    val lit: List<LitWord>,
    val channels: List<Crossing>,
    val held: Map<BaseDimension, List<LetterCount>>,
    /** Null until the first capital here is collected. */
    val leading: Leading? = null,
    /** The last words of the walk, newest first. */
    val walked: List<WalkedWord> = emptyList(),
    /** The 26 words each chart carries. */
    val carried: Map<BaseDimension, List<CarriedWord>> = emptyMap(),
    /** The ones of them that are active now. */
    val active: Set<CarriedWord> = emptySet(),
) {
    /** The senses in plain words, for whatever voice the twin speaks through. It is what is sensed, not what to say. */
    val perception: String
        get() = senses.joinToString("; ") { s ->
            "${s.sense}: ${s.of}" + (s.how?.let { " (${it.name.lowercase(Locale.US)})" } ?: "")
        }
}

object LetterDimension {
    /**
     * Which dimension a letter comes from, by how the mouth makes it (Pure Synthia's letter rule): stops are Movement,
     * the breathy ones Evolution, the nasals Space, and the rest Design. The vowels are the person's own: I is
     * Movement, A is Evolution, E is Being, O is Design, U is Space. So is B: it is Being.
     */
    fun of(letter: Char): BaseDimension = when (letter.lowercaseChar()) {
        'i' -> BaseDimension.MOVEMENT
        'a' -> BaseDimension.EVOLUTION
        'e' -> BaseDimension.BEING
        'o' -> BaseDimension.DESIGN
        'u' -> BaseDimension.SPACE
        'b' -> BaseDimension.BEING
        'c', 'd', 'g', 'k', 'p', 'q', 't', 'x' -> BaseDimension.MOVEMENT
        'f', 'h', 's', 'v', 'z' -> BaseDimension.EVOLUTION
        'm', 'n' -> BaseDimension.SPACE
        else -> BaseDimension.DESIGN
    }

    /** Which dimension a capital leads into: the five BANTU capitals say so themselves, and any other by its letter. */
    fun ofCapital(letter: Char): BaseDimension = Scanner.leads(letter) ?: of(letter)

    fun of(frame: ZodiacFrame): BaseDimension = when (frame) {
        ZodiacFrame.DRACONIC_MEAN -> BaseDimension.MOVEMENT
        ZodiacFrame.SIDEREAL_FAGAN -> BaseDimension.EVOLUTION
        ZodiacFrame.TROPICAL -> BaseDimension.BEING
        ZodiacFrame.DRACONIC_TRUE -> BaseDimension.DESIGN
    }

    /** The chart a dimension is read in. Space has none of its own: it is the whole of the other four. */
    fun frameOf(d: BaseDimension): ZodiacFrame? = ZodiacFrame.entries.firstOrNull { of(it) == d }

    fun senseOf(d: BaseDimension): String = when (d) {
        BaseDimension.MOVEMENT -> "Seeing"
        BaseDimension.EVOLUTION -> "Taste"
        BaseDimension.BEING -> "Touch"
        BaseDimension.DESIGN -> "Smell"
        BaseDimension.SPACE -> "Hearing"
    }
}

/**
 * The noise a gate makes: its lower trigram, then its upper. The eight sounds are described in Pure Synthia's trigram
 * table after Wen (a steady drumbeat, chimes and bells, night crickets...). CLOSEST: the spelling of each as a noise.
 */
object TrigramSound {
    private val NOISE = mapOf(
        "111" to "doom",   // steady slow drumbeat
        "110" to "ding",   // chimes, bells, clanging
        "101" to "zip",    // fast, higher pitched
        "100" to "crash",  // clamorous, boisterous
        "011" to "tweet",  // arias, birdsong
        "010" to "hmmm",   // mantras, lamentations
        "001" to "thrum",  // dark, rounded
        "000" to "chirr",  // silence, night crickets
    )

    fun of(gate: Int): String = AstrologyTranslationEngine.booleanInfoForGate(gate).binaryBottomToTop
        .let { "${NOISE.getValue(it.take(3))}-${NOISE.getValue(it.drop(3))}" }
}

class TwinSwarm(private val context: Context? = null, private val seed: Int = 0) {
    /** One letter of one word. [lines] is how it is read now, which changes with what leads. Its own [dimension] never does. */
    private class Particle(val word: CarriedWord, val index: Int, val letter: Char, var lines: String, val automaton: Automaton, var along: Double, var side: Double) {
        val dimension = LetterDimension.of(word.frame)
        var drift = 0.0
        var bestSide = side
        var bestFit = 0.0
        var upright = false
        var at: String? = null
        var energy = 0.0
    }

    private class Light(val title: ActiveTitle, val frame: ZodiacFrame, val strengths: List<Double>, val steady: Boolean, val since: Long) {
        val lit = BooleanArray(strengths.size) { true }
        fun shown() = LitWord(title, frame, lit.toList(), steady)
    }

    /** One letter of a name, at its gate; or a planet or a person, whose whole name is at theirs. */
    private class Spot(val named: Named, val index: Int, val letters: Set<Char>, val capital: Char?, val x: Double, val y: Double, val gates: Map<ZodiacFrame, Int>) {
        val id = "${named.name}/$index"
    }

    private val mesh = AutomataMesh()
    private val words = EmergentChannels()
    private var particles: List<Particle> = emptyList()
    private var carried: List<CarriedWord> = emptyList()
    private var active: Set<CarriedWord> = emptySet()
    private val awake: List<Particle> get() = particles.filter { it.word in active }
    private var bases: Map<ZodiacFrame, List<Int>> = emptyMap()
    private val strengths = HashMap<String, DoubleArray>()
    private var holding: Map<Char, List<Spot>> = emptyMap()
    private var spots: List<Spot> = emptyList()
    private var titles: Map<ZodiacFrame, List<ActiveTitle>> = emptyMap()
    private var openings: Map<ZodiacFrame, Set<String>> = emptyMap()

    /** What can come straight after each part of a title. */
    private var follows: Map<ZodiacFrame, Map<String, Set<String>>> = emptyMap()
    private val pieces = mutableListOf<Piece>()
    private var leading: Leading? = null
    private var capital: Pair<Leading, Double>? = null
    private var place = ""
    private val connected = LinkedHashMap<List<String>, Connected>()
    private val walked = ArrayDeque<WalkedWord>()
    private val resting = HashMap<Pair<ZodiacFrame, String>, Long>()
    private val made = ArrayDeque<SwarmWord>()
    private val lights = LinkedHashMap<Pair<ZodiacFrame, String>, Light>()
    private var bodyOf: TwinTraits? = null
    private var whose: BirthInput? = null
    private var around: List<Named> = emptyList()
    private var step = 0L

    /** Where the twin is and what it is with. Only what changed is worked out again. */
    fun surround(traits: TwinTraits, near: List<Named>) {
        if (traits === bodyOf && near == around) return
        if (whose != traits.sourceInput) wake(traits)
        if (traits !== bodyOf) {
            titles = ZodiacFrame.entries.associateWith { titlesOf(traits, it) }
            openings = titles.mapValues { (_, all) ->
                all.flatMap { t -> t.letters.indices.flatMap { i -> (i + 1..t.letters.length).map { t.letters.substring(i, it) } } }.toHashSet()
            }
            active = carried.filter { isActive(traits.frame(it.frame), it.gate) }.toSet()
            // Fallen asleep, it is no longer touching anything.
            particles.forEach { if (it.word !in active) { it.at = null; it.energy = 0.0 } }
            follows = titles.mapValues { (_, all) ->
                HashMap<String, LinkedHashSet<String>>().also { after ->
                    for (t in all.map { it.letters }) for (i in t.indices) for (j in i + 1 until t.length) {
                        val next = after.getOrPut(t.substring(i, j)) { LinkedHashSet() }
                        for (k in j + 1..t.length) next += t.substring(j, k)
                    }
                }
            }
            // And what was lit only because of the sky or someone it was with goes out when they go.
            lights.entries.removeAll { (at, _) -> titles.getValue(at.first).none { it.letters == at.second } }
        }
        bodyOf = traits
        around = near
        spots = spotsOf(traits, near)
        holding = ('a'..'z').associateWith { c -> spots.filter { c in it.letters } }
        // CLOSEST: a capital leads for as long as the twin stays in the place. Somewhere new, the first one there leads.
        val now = near.firstOrNull { it.kind == NamedKind.PLACE && it.here }?.name.orEmpty()
        if (now != place) {
            place = now
            leading = null
        }
        shift()
        // Something it was already touching, and still is, is not met again.
        val still = spots.map { it.id }.toSet()
        particles.forEach { it.bestFit = 0.0; if (it.at !in still) it.at = null }
    }

    /** Which charts are being read: the one that leads, or, where Space leads or nothing does yet, all four. */
    private fun frames(): List<ZodiacFrame> = leading?.let { LetterDimension.frameOf(it.dimension) }?.let(::listOf) ?: ZodiacFrame.entries

    /** The chart a word is read in: the one that leads, and its own where none does or Space, which is all of them, does. */
    private fun readIn(w: CarriedWord): ZodiacFrame = leading?.let { LetterDimension.frameOf(it.dimension) } ?: w.frame

    /** Everything turns toward what leads: how each letter is read, where it sits, and what can still be made of the pieces. */
    private fun shift() {
        // Until something leads each word is read in its own dimension.
        val read = carried.associateWith { Scanner.lines(it.letters, readIn(it)) }
        particles.forEach { it.lines = read.getValue(it.word)[it.index] }
        // A piece that cannot become anything in what leads now lets go of its letters, and they stay.
        while (true) {
            val lost = pieces.filter { it.from.isNotEmpty() && frames().none { f -> it.text in openings.getValue(f) } }
            if (lost.isEmpty()) break
            pieces.removeAll(lost)
            pieces += lost.flatMap { it.from }
        }
    }

    private fun wake(traits: TwinTraits) {
        whose = traits.sourceInput
        pieces.clear()
        connected.clear()
        walked.clear()
        leading = null
        place = ""
        made.clear()
        lights.clear()
        resting.clear()
        // CLOSEST: the word of a placement is the title of the line it is on. The gate, center and channel names it belongs
        // to are among the titles its letters can become.
        val sits = ZodiacFrame.entries.associateWith { f -> traits.frame(f).chart.let { it.personalityActivations + it.designActivations } }
        bases = sits.mapValues { (_, all) -> all.map { it.base } }
        carried = sits.flatMap { (f, all) ->
            all.mapIndexed { i, a -> CarriedWord(f, i, a.gate, a.line, traits.frame(f).trait(a.gate, a.line).title.substringBefore(" - ")) }
        }
        particles = carried.flatMap { w ->
            val at = sits.getValue(w.frame)[w.placement]
            val read = Scanner.lines(w.letters, w.frame)
            w.letters.mapIndexed { i, c ->
                val id = "${w.frame.id}/$c"
                Particle(
                    word = w, index = i, letter = c, lines = read[i],
                    automaton = mesh[id] ?: mesh.register(letterAutomaton(id, LetterDimension.of(w.frame))),
                    // It starts from where it sits in the chart: how far round the wheel, and which line. The letters of a
                    // word follow each other, first letter ahead.
                    along = wrap(at.lonDeg / 180.0 - 1.0 - i * SPACING), side = (at.line - 3.5) / 3.0,
                )
            }
        }
    }

    private fun wrap(along: Double): Double = if (along < -1.0) along + 2.0 else along

    /** A letter: asleep until it finds itself in something, awake with it, then weakening back to sleep. */
    private fun letterAutomaton(id: String, d: BaseDimension) = Automaton(id, d, delta = { state, found ->
        when {
            found == "." && state == Automaton.ACTIVE -> AutomatonMove(Automaton.WEAKENING, NamedTransition.WEAKENING)
            found == "." && state == Automaton.WEAKENING -> AutomatonMove(Automaton.DORMANT, NamedTransition.DORMANCY)
            found == "." -> AutomatonMove(state)
            state == Automaton.DORMANT -> AutomatonMove(Automaton.ACTIVE, NamedTransition.IGNITION, found)
            state == Automaton.WEAKENING -> AutomatonMove(Automaton.ACTIVE, NamedTransition.REACTIVATION, found)
            else -> AutomatonMove(Automaton.ACTIVE, NamedTransition.FLOW, found)
        }
    })

    /**
     * CLOSEST: a gate is active while it is part of a whole channel, whether the chart has it whole for good or the sky or
     * whoever it is with completes it, and while a planet of the sky or of that person stands on it. What is not active
     * neither travels nor can be made.
     */
    private fun isActive(held: TwinFrameTraits, gate: Int): Boolean =
        held.trait(gate, 1).now.channel || (held.sky + held.company).any { it.gate == gate }

    private fun titlesOf(traits: TwinTraits, f: ZodiacFrame): List<ActiveTitle> {
        val held = traits.frame(f)
        val constants = HdAssetLoader.constants(context)
        val gates = held.traits.filter { it.now.gate }.map { it.gate }.distinct().filter { isActive(held, it) }
        val sun = held.chart.personalityActivations.first { it.body == PlanetBody.SUN }
        return buildList {
            add(ActiveTitle(LetterDimension.of(f).dimension, TitleLevel.DIMENSION, listOf(sun.gate), sun.line))
            held.centers.filter { it.givesNow }.forEach { c ->
                val strongest = held.traits.filter { it.center == c.center }.maxBy { it.now.total }
                add(ActiveTitle(c.center.displayName, TitleLevel.CENTER, listOf(strongest.gate), strongest.line))
            }
            constants.channels.filter { it.gateA in gates && it.gateB in gates }
                .forEach { add(ActiveTitle(it.name, TitleLevel.CHANNEL, listOf(it.gateA, it.gateB), null)) }
            gates.forEach { add(ActiveTitle(constants.gatesMeta.getValue(it).name, TitleLevel.GATE, listOf(it), null)) }
            held.traits.filter { it.now.line && it.gate in gates }.forEach { add(ActiveTitle(it.title.substringBefore(" - "), TitleLevel.LINE, listOf(it.gate), it.line)) }
        }.filter { it.letters.length >= 2 }.distinctBy { it.letters }
    }

    /**
     * Everything with a name stands on the wheel round the twin: a planet at its gate, the person it is with at the gate
     * of their Sun, and anything else letter by letter, each at the gate the scanner writes it with. CLOSEST: what is here
     * is inside the arm's length, and what is not is as far again beyond it, where it pulls but cannot be picked up.
     */
    private fun spotsOf(traits: TwinTraits, near: List<Named>): List<Spot> {
        val wheel = HdAssetLoader.constants(context).raveMandalaOrder
        fun spot(n: Named, index: Int, letters: String, capital: Char?, gates: Map<ZodiacFrame, Int>): Spot {
            val turn = 2 * Math.PI * wheel.indexOf(gates.getValue(ZodiacFrame.TROPICAL)) / wheel.size
            val far = if (n.here) 0.45 else 2.0
            return Spot(n, index, letters.toSet(), capital, far * cos(turn), far * sin(turn), gates)
        }
        fun whole(n: Named, gates: Map<ZodiacFrame, Int>) = ActiveTitle.lettersOf(n.name).let { spot(n, 0, it, it.first(), gates) }
        val own = ZodiacFrame.entries.associateWith { f -> traits.frame(f).traits.filter { it.own.gate }.map { it.gate }.toSet() }
        val sky = traits.frame(ZodiacFrame.TROPICAL).sky.map { it.body }.map { body ->
            val gates = ZodiacFrame.entries.associateWith { f -> traits.frame(f).sky.first { it.body == body }.gate }
            // A planet touches the twin when it stands on a gate the twin has.
            whole(Named(body.displayName, NamedKind.PLANET, gates.any { (f, g) -> g in own.getValue(f) }), gates)
        }
        return sky + near.filter { ActiveTitle.lettersOf(it.name).isNotEmpty() }.flatMap { n ->
            val theirs = traits.frames.mapValues { it.value.company }.takeIf { n.kind == NamedKind.PERSON && n.here && n.name == traits.companyName }
            if (theirs != null && theirs.values.all { it.isNotEmpty() }) {
                listOf(whole(n, theirs.mapValues { (_, a) -> a.first { it.body == PlanetBody.SUN }.gate }))
            } else {
                val letters = ActiveTitle.lettersOf(n.name)
                val read = ZodiacFrame.entries.associateWith { Scanner.read(letters, it) }
                letters.mapIndexed { i, c -> spot(n, i, "$c", c.takeIf { i == 0 }, read.mapValues { it.value[i] }) }
            }
        }
    }

    /** One moment. Returns the words that were finished in it. */
    fun move(nowMs: Long): List<SwarmWord> {
        if (particles.isEmpty()) return emptyList()
        step++
        val chance = Random(seed * 31L + step)
        sense(chance)
        fade()
        comeApart(pieces)
        if (leading == null) return emptyList()
        // CLOSEST: as many joinings in a moment as there are dimensions that move.
        return ZodiacFrame.entries.mapNotNull { join(chance, nowMs) }
    }

    // ---- the senses

    private fun fit(p: Particle, s: Spot, x: Double, y: Double): Double {
        if (p.letter !in s.letters) return 0.0
        val d = hypot(s.x - x, s.y - y)
        return meshWith(p, s) / (d * d + CLOSE * CLOSE)
    }

    private fun meshWith(p: Particle, s: Spot): Double {
        val gate = s.gates.getValue(readIn(p.word))
        return strengths.getOrPut(p.lines) { DoubleArray(64) { Mesh.of(p.lines, linesOf(it + 1)).strength } }[gate - 1]
    }

    /**
     * Movement goes from the bottom up, Being goes across, Design on the diagonal, Evolution along the plus sign.
     * Space has no chart and so no words of its own to move: it is the whole of the four. Nothing passes the arm's length.
     */
    private fun place(p: Particle): Pair<Double, Double> {
        val (x, y) = when (p.dimension) {
            BaseDimension.MOVEMENT -> p.side to p.along
            BaseDimension.BEING -> p.along to p.side
            BaseDimension.DESIGN -> (p.along + p.side) * HALF_ROOT to (p.along - p.side) * HALF_ROOT
            BaseDimension.EVOLUTION -> if (p.upright) p.side to p.along else p.along to p.side
            BaseDimension.SPACE -> 0.0 to 0.0
        }
        val far = hypot(x, y)
        return if (far <= ARMS_LENGTH) x to y else x / far * ARMS_LENGTH to y / far * ARMS_LENGTH
    }

    /** Where each letter of each word is now, for whoever draws them. The body is at 0,0 and 1 is an arm's length out. */
    fun whereabouts(): Map<CarriedWord, List<Pair<Double, Double>>> = particles.groupBy({ it.word }, ::place)

    private fun sense(chance: Random) {
        capital = null
        val moving = awake
        val fits = moving.associateWith { p -> place(p).let { (x, y) -> holding.getValue(p.letter).maxOfOrNull { fit(p, it, x, y) } ?: 0.0 } }
        for ((dimension, group) in moving.groupBy { it.dimension }) {
            group.forEach { p -> if (fits.getValue(p) >= p.bestFit) { p.bestFit = fits.getValue(p); p.bestSide = p.side } }
            val lead = group.maxBy { it.bestFit }
            for (p in group) {
                // The standard particle swarm step (Clerc and Kennedy), on the side it is free to lean to.
                p.drift = 0.7298 * p.drift + 1.49618 * chance.nextDouble() * (p.bestSide - p.side) +
                    1.49618 * chance.nextDouble() * (lead.bestSide - p.side)
                p.drift = p.drift.coerceIn(-0.3, 0.3)
                p.side = (p.side + p.drift).coerceIn(-1.0, 1.0)
                p.along += STRIDE
                if (p.along > 1.0) {
                    p.along -= 2.0
                    // Down one arm of the plus and then the other.
                    if (dimension == BaseDimension.EVOLUTION) p.upright = !p.upright
                }
                meet(p)
            }
        }
        // They all move in the same moment, so where more than one touched a capital in it, the closest was first.
        capital?.let { leading = it.first; shift() }
    }

    private fun meet(p: Particle) {
        val (x, y) = place(p)
        val near = holding.getValue(p.letter).filter { hypot(it.x - x, it.y - y) < REACH }.minByOrNull { hypot(it.x - x, it.y - y) }
        if (near == null) {
            p.at = null
        } else if (near.id != p.at) {
            p.at = near.id // once each time it comes near
            val strength = meshWith(p, near)
            if (strength > 0.0) {
                p.automaton.step(p.letter.toString())
                p.energy = 1.0
                if (leading == null && near.capital == p.letter) {
                    val far = hypot(near.x - x, near.y - y)
                    if (capital.let { it == null || far < it.second }) capital = Leading(LetterDimension.ofCapital(p.letter), p.letter, near.named.name) to far
                }
                val one = p.letter.toString()
                if (pieces.count { it.text == one } < FULL && frames().any { one in openings.getValue(it) }) {
                    pieces += Piece(one, strength, cameFrom = near.named.name, by = p.word)
                }
            }
        }
        val before = p.energy
        p.energy *= FADES
        if ((before > 0.5 && p.energy <= 0.5) || (before > 0.1 && p.energy <= 0.1)) p.automaton.step(".")
    }

    // ---- the automata

    private fun join(chance: Random, nowMs: Long): SwarmWord? {
        val held = pieces
        val lead = leading ?: return null
        // The titles that can be made now, each in the chart it is active in.
        val ready = frames().flatMap { f -> titles.getValue(f).filter { (resting[f to it.letters] ?: 0L) <= step }.map { f to it } }
        val alike = held.groupBy { it.text }
        // Every two that could be one, and how good the one would be: how much of a title it is, and how well it meshes.
        // What two texts would make is worked out once; every piece is still weighed on its own.
        var best: Triple<Piece, Piece, Double>? = null
        for ((left, lefts) in alike) for (right in frames().flatMapTo(LinkedHashSet()) { follows.getValue(it)[left].orEmpty() }) {
            val rights = alike[right] ?: continue
            val text = left + right
            // One of each is enough to go on with. More of the same would only use up the letters.
            if (text in alike) continue
            val whole = ready.filter { (_, t) -> text in t.letters }.minOfOrNull { (_, t) -> t.letters.length } ?: continue
            for (a in lefts) for (b in rights) {
                if (a === b) continue
                val worth = text.length.toDouble() / whole * (a.strength + b.strength) / 2 * (0.75 + 0.25 * chance.nextDouble())
                if (best == null || worth > best.third) best = Triple(a, b, worth)
            }
        }
        val (a, b) = best ?: return null
        // They join where there is a place to connect: one up or one down. Where there is none they only cross,
        // and the third crossing is a channel, so from then on they join there too.
        val from = lettersIn(a).last()
        val to = lettersIn(b).first()
        val crossing = mesh.route("${from.by!!.frame.id}/${from.text}", "${to.by!!.frame.id}/${to.text}")
        if (!Bantu.connects(baseOf(from.by), baseOf(to.by)) && crossing?.promoted != true) return null

        val i = held.indexOfFirst { it.text == a.text && it.strength == a.strength }
        val first = held.removeAt(i)
        val second = held.removeAt(held.indexOfFirst { it.text == b.text && it.strength == b.strength })
        val n = first.text.length + second.text.length
        val one = Piece(first.text + second.text, (first.strength * first.text.length + second.strength * second.text.length) / n, listOf(first, second))
        val at = listOf(first.text, second.text, place, lead.dimension.name)
        connected[at] = connected[at]?.let { it.copy(times = it.times + 1) } ?: Connected(first.text, second.text, place, lead.dimension, 1, connected.size + 1)
        val (frame, title) = ready.firstOrNull { (_, t) -> t.letters == one.text } ?: run { held += one; return null }
        return finish(frame, title, one, nowMs, lead)
    }

    /** What has waited too long lets go of what it was made of, and a letter that nobody took is gone. */
    private fun comeApart(held: MutableList<Piece>) {
        held.replaceAll { it.copy(rested = it.rested + 1) }
        val tired = held.filter { it.rested > PATIENCE }
        held.removeAll { it.rested > PATIENCE }
        held += tired.flatMap { it.from }.map { it.copy(rested = 0) }
    }

    /** A word loses its letters one at a time, the one that meshed least first. */
    private fun fade() {
        lights.values.forEach { l ->
            if (!l.steady && step > l.since && (step - l.since) % LETTER_LASTS == 0L) {
                l.lit.indices.filter { l.lit[it] }.minByOrNull { l.strengths[it] }?.let { l.lit[it] = false }
            }
        }
        lights.values.removeAll { l -> l.lit.none { it } }
    }

    /** CLOSEST: what the chart has defined for good does not wear off. Everything else does. */
    private fun isSteady(frame: ZodiacFrame, t: ActiveTitle): Boolean {
        val held = bodyOf!!.frame(frame)
        return when (t.level) {
            TitleLevel.DIMENSION -> true
            TitleLevel.CENTER -> held.centers.any { it.givesAlone && it.center.displayName == t.title }
            TitleLevel.CHANNEL -> t.gates.all { held.trait(it, 1).own.gate }
            TitleLevel.GATE -> held.trait(t.gates.single(), 1).own.let { it.gate && it.channel }
            TitleLevel.LINE -> held.trait(t.gates.single(), t.line!!).own.let { it.line && it.channel }
        }
    }

    private fun lettersIn(p: Piece): List<Piece> = if (p.from.isEmpty()) listOf(p) else p.from.flatMap(::lettersIn)
    private fun letterStrengths(p: Piece): List<Double> = if (p.from.isEmpty()) listOf(p.strength) else p.from.flatMap(::letterStrengths)

    private fun finish(frame: ZodiacFrame, title: ActiveTitle, one: Piece, nowMs: Long, lead: Leading): SwarmWord {
        resting[frame to title.letters] = step + REST
        val before = made.firstOrNull()?.title?.spoken
        val crossed = before?.takeIf { it != title.spoken }?.let { words.recordCrossing(it, title.spoken) }
        val noise = TrigramSound.of(title.gates.first())
        val word = SwarmWord(
            title = title, frame = frame, leading = lead.dimension, strength = one.strength,
            sound = if (title.level == TitleLevel.DIMENSION) noise.uppercase(Locale.US) else if (title.level == TitleLevel.GATE) noise.replaceFirstChar { it.uppercase(Locale.US) } else noise,
            channelFrom = crossed?.takeIf { it.promoted }?.a, atMs = nowMs, gates = Scanner.read(title.letters, frame),
        )
        made.addFirst(word)
        walked.addFirst(WalkedWord(title.spoken, frame, place, lead.dimension, lettersIn(one).map { it.cameFrom }, nowMs))
        if (walked.size > WALK_KEPT) walked.removeLast()
        lights[frame to title.letters] = Light(title, frame, letterStrengths(one), isSteady(frame, title), step)
        if (made.size > KEPT) made.removeLast()
        return word
    }

    /** The base under the placement whose word picked the letter up, in the chart it is read in now. */
    private fun baseOf(w: CarriedWord): Int = bases.getValue(readIn(w))[w.placement]

    // ---- what can be seen of it

    fun view(): SwarmView {
        val traits = bodyOf
        val pull = HashMap<Spot, Double>()
        val senses = mutableListOf<SenseReading>()
        if (traits != null) for ((d, group) in awake.groupBy { it.dimension }) {
            val here = spots.associateWith { s -> group.sumOf { p -> place(p).let { (x, y) -> fit(p, s, x, y) } } }
            here.forEach { (s, v) -> pull.merge(s, v, Double::plus) }
            val most = here.maxByOrNull { it.value } ?: continue
            if (most.value <= 0.0) continue
            val frame = LetterDimension.frameOf(d) ?: continue // Space is heard, below
            val sun = traits.frame(frame).chart.personalityActivations.first { it.body == PlanetBody.SUN }.gate
            val meets = Mesh.of(linesOf(most.key.gates.getValue(frame)), linesOf(sun))
            senses += SenseReading(d, LetterDimension.senseOf(d), most.key.named.name, meets.kind, meets.strength)
        }
        // Space is the whole of it: what is heard is the last word the four made.
        made.firstOrNull()?.let { senses += SenseReading(BaseDimension.SPACE, LetterDimension.senseOf(BaseDimension.SPACE), "${it.sound}, ${it.title.spoken}", null, it.strength) }
        return SwarmView(
            step = step,
            moving = active.size,
            senses = senses.sortedBy { it.dimension },
            growing = pieces.filter { it.text.length > 1 }.sortedByDescending { it.text.length }.mapNotNull { piece ->
                val (f, toward) = frames().flatMap { f -> titles.getValue(f).map { f to it } }.filter { (_, t) -> piece.text in t.letters }
                    .minByOrNull { (_, t) -> t.letters.length } ?: return@mapNotNull null
                GrowingWord(LetterDimension.of(f), piece.text, toward.spoken, toward.letters.replaceFirst(piece.text, ""))
            }.distinctBy { it.toward }.take(4),
            meetingNext = pull.entries.filter { it.value > 0 }.sortedByDescending { it.value }.map { it.key.named.name }.distinct().take(4),
            words = made.toList(),
            lit = lights.values.map { it.shown() }.sortedByDescending { it.reliability },
            channels = words.promoted(),
            held = pieces.flatMap { it.text.toList() }.groupBy(LetterDimension::of).let { by ->
                BaseDimension.entries.associateWith { d ->
                    by[d].orEmpty().groupingBy { it }.eachCount().map { LetterCount(it.key, it.value) }
                        .sortedWith(compareByDescending<LetterCount> { it.count }.thenBy { it.letter })
                }
            },
            leading = leading,
            walked = walked.take(KEPT),
            carried = carried.groupBy { LetterDimension.of(it.frame) },
            active = active,
        )
    }

    // ---- what it has learned: which letters and which words have crossed, and the walk: where each connection happened.
    // Kept between openings, on this phone.

    /** Every place two pieces have connected, in the order it first happened. This is what is the person's own. */
    fun connections(): List<Connected> = connected.values.toList()

    fun toJson(): String = JSONObject().put("letters", crossings(mesh.channels.all())).put("words", crossings(words.all()))
        .put("connected", JSONArray(connected.values.map { JSONArray(listOf(it.a, it.b, it.place, it.led.name, it.times, it.first)) }))
        .put("walked", JSONArray(walked.map { JSONArray(listOf(it.word, it.frame.id, it.place, it.led.name, JSONArray(it.cameFrom), it.atMs)) }))
        .toString()

    /** The walk belongs to [person], so waking as the same one keeps it. */
    fun remember(raw: String?, person: TwinTraits? = null) {
        person?.let { wake(it) }
        val o = runCatching { JSONObject(raw ?: "{}") }.getOrDefault(JSONObject())
        connected.clear()
        each(o.optJSONArray("connected")) { Connected(it.getString(0), it.getString(1), it.getString(2), BaseDimension.valueOf(it.getString(3)), it.getInt(4), it.getInt(5)) }
            .forEach { connected[listOf(it.a, it.b, it.place, it.led.name)] = it }
        walked.clear()
        walked += each(o.optJSONArray("walked")) { w ->
            val from = w.getJSONArray(4)
            WalkedWord(w.getString(0), ZodiacFrame.entries.first { it.id == w.getString(1) }, w.getString(2), BaseDimension.valueOf(w.getString(3)), (0 until from.length()).map(from::getString), w.getLong(5))
        }
        mesh.channels.restore(crossingsOf(o.optJSONArray("letters")))
        words.restore(crossingsOf(o.optJSONArray("words")))
    }

    private fun crossings(all: List<Crossing>) = JSONArray(all.map { JSONArray(listOf(it.a, it.b, it.uses, it.createdSeq, it.promotedSeq ?: 0)) })
    private fun <T : Any> each(a: JSONArray?, read: (JSONArray) -> T): List<T> = (0 until (a?.length() ?: 0)).mapNotNull { i -> runCatching { read(a!!.getJSONArray(i)) }.getOrNull() }
    private fun crossingsOf(a: JSONArray?): List<Crossing> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
        runCatching { a!!.getJSONArray(i).let { c -> Crossing(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4).takeIf { it > 0 }) } }.getOrNull()
    }

    private companion object {
        /** CLOSEST: how far a letter goes in one moment, how near is near, and how near counts as touching. */
        const val STRIDE = 0.08
        const val REACH = 0.22

        /** CLOSEST: how close behind each other the letters of a word travel. */
        const val SPACING = 0.02
        const val CLOSE = 0.1

        /** How fast a letter's energy fades once it has moved on. */
        const val FADES = 0.9

        /** Six of one letter is full. */
        const val FULL = 6

        /** CLOSEST: moments a piece waits for its next letter, and moments a finished title rests before it can come again. */
        const val PATIENCE = 90
        const val REST = 600L

        /** CLOSEST: moments before a lit word loses its next letter. */
        const val LETTER_LASTS = 30L
        const val KEPT = 12

        /** How far the letters go from the body. */
        const val ARMS_LENGTH = 1.0
        const val HALF_ROOT = 0.70710678

        /** The words of the walk kept one by one. The connections themselves are all kept. */
        const val WALK_KEPT = 500

        fun linesOf(gate: Int): String = AstrologyTranslationEngine.booleanInfoForGate(gate).binaryBottomToTop
    }
}
