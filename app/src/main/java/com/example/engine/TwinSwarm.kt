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
 * The senses move. Each of the 26 letters of the chart is one particle in each of the four frames, traveling the path of
 * its dimension and leaning, as particle swarms do, toward the best place it has found and the best its dimension has
 * found. What draws it is how it meshes with what is there over the square of the distance (the pull in SYNTH WORLD).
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

/** Letters that have become one. What it was made of is kept whole inside it. */
data class Piece(val text: String, val strength: Double, val from: List<Piece> = emptyList(), val rested: Int = 0)

/** A finished word. */
data class SwarmWord(
    val title: ActiveTitle,
    /** The one chart it was made in. It belongs to that plane and is felt there. */
    val frame: ZodiacFrame,
    /** The dimension of its first letter, which leads the rest. */
    val leading: BaseDimension,
    val strength: Double,
    val sound: String,
    /** The word before it, when going from that one to this one has become a channel. */
    val channelFrom: String?,
    val atMs: Long,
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
     * Movement, A is Evolution, E is Being, U is Space. CLOSEST: O is Design, which is where vowels are in general.
     */
    fun of(letter: Char): BaseDimension = when (letter.lowercaseChar()) {
        'i' -> BaseDimension.MOVEMENT
        'a' -> BaseDimension.EVOLUTION
        'e' -> BaseDimension.BEING
        'o' -> BaseDimension.DESIGN
        'u' -> BaseDimension.SPACE
        'b', 'c', 'd', 'g', 'k', 'p', 'q', 't', 'x' -> BaseDimension.MOVEMENT
        'f', 'h', 's', 'v', 'z' -> BaseDimension.EVOLUTION
        'm', 'n' -> BaseDimension.SPACE
        else -> BaseDimension.DESIGN
    }

    fun of(frame: ZodiacFrame): BaseDimension = when (frame) {
        ZodiacFrame.DRACONIC_MEAN -> BaseDimension.MOVEMENT
        ZodiacFrame.SIDEREAL_FAGAN -> BaseDimension.EVOLUTION
        ZodiacFrame.TROPICAL -> BaseDimension.BEING
        ZodiacFrame.DRACONIC_TRUE -> BaseDimension.DESIGN
    }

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
    private class Particle(val frame: ZodiacFrame, val letter: Char, val lines: String, val base: Int, val automaton: Automaton, var along: Double, var side: Double) {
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

    private class Spot(val named: Named, val letters: Set<Char>, val x: Double, val y: Double, val gates: Map<ZodiacFrame, Int>)

    private val mesh = AutomataMesh()
    private val words = EmergentChannels()
    private var particles: List<Particle> = emptyList()
    private var spots: List<Spot> = emptyList()
    private var titles: Map<ZodiacFrame, List<ActiveTitle>> = emptyMap()
    private var openings: Map<ZodiacFrame, Set<String>> = emptyMap()
    private val pieces = ZodiacFrame.entries.associateWith { mutableListOf<Piece>() }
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
            // What was growing toward a title that is not active any more comes apart.
            pieces.forEach { (f, all) -> all.removeAll { it.text !in openings.getValue(f) } }
            // And what was lit only because of the sky or someone it was with goes out when they go.
            lights.entries.removeAll { (at, _) -> titles.getValue(at.first).none { it.letters == at.second } }
        }
        bodyOf = traits
        around = near
        spots = spotsOf(traits, near)
        particles.forEach { it.bestFit = 0.0; it.at = null }
    }

    private fun wake(traits: TwinTraits) {
        whose = traits.sourceInput
        pieces.values.forEach { it.clear() }
        made.clear()
        lights.clear()
        resting.clear()
        val fresh = particles.isEmpty()
        particles = ZodiacFrame.entries.flatMap { f ->
            val chart = traits.frame(f).chart
            ('a'..'z').map { c ->
                val sits = TwinTriggerEngine.placement(chart, c)
                val id = "${f.id}/$c"
                Particle(
                    frame = f, letter = c, lines = Bantu.readIn(f, c), base = sits.base,
                    automaton = if (fresh) mesh.register(letterAutomaton(id, LetterDimension.of(f))) else mesh[id]!!,
                    // It starts from where it sits in the chart: how far round the wheel, and which line.
                    along = sits.lonDeg / 180.0 - 1.0, side = (sits.line - 3.5) / 3.0,
                )
            }
        }
    }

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

    private fun titlesOf(traits: TwinTraits, f: ZodiacFrame): List<ActiveTitle> {
        val held = traits.frame(f)
        val constants = HdAssetLoader.constants(context)
        val gates = held.traits.filter { it.now.gate }.map { it.gate }.distinct()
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
            held.traits.filter { it.now.line }.forEach { add(ActiveTitle(it.title.substringBefore(" - "), TitleLevel.LINE, listOf(it.gate), it.line)) }
        }.filter { it.letters.length >= 2 }.distinctBy { it.letters }
    }

    /**
     * Everything with a name stands on the wheel round the twin: a planet at its gate, the person it is with at the
     * gate of their Sun, and anything else at the gate its own letters make. CLOSEST: what is here is half as far away.
     */
    private fun spotsOf(traits: TwinTraits, near: List<Named>): List<Spot> {
        val wheel = HdAssetLoader.constants(context).raveMandalaOrder
        fun spot(n: Named, gates: Map<ZodiacFrame, Int>): Spot {
            val turn = 2 * Math.PI * wheel.indexOf(gates.getValue(ZodiacFrame.TROPICAL)) / wheel.size
            val far = if (n.here) 0.45 else 0.9
            return Spot(n, ActiveTitle.lettersOf(n.name).toSet(), far * cos(turn), far * sin(turn), gates)
        }
        val own = ZodiacFrame.entries.associateWith { f -> traits.frame(f).traits.filter { it.own.gate }.map { it.gate }.toSet() }
        val sky = traits.frame(ZodiacFrame.TROPICAL).sky.map { it.body }.map { body ->
            val gates = ZodiacFrame.entries.associateWith { f -> traits.frame(f).sky.first { it.body == body }.gate }
            // A planet touches the twin when it stands on a gate the twin has.
            spot(Named(body.displayName, NamedKind.PLANET, gates.any { (f, g) -> g in own.getValue(f) }), gates)
        }
        return sky + near.filter { ActiveTitle.lettersOf(it.name).isNotEmpty() }.map { n ->
            val theirs = traits.frames.mapValues { it.value.company }.takeIf { n.kind == NamedKind.PERSON && n.here && n.name == traits.companyName }
            val gates = if (theirs != null && theirs.values.all { it.isNotEmpty() }) {
                theirs.mapValues { (_, a) -> a.first { it.body == PlanetBody.SUN }.gate }
            } else TwinTriggerEngine.gateNamed(n.name).let { g -> ZodiacFrame.entries.associateWith { g } }
            spot(n, gates)
        }
    }

    /** One moment. Returns the words that were finished in it. */
    fun move(nowMs: Long): List<SwarmWord> {
        if (particles.isEmpty()) return emptyList()
        step++
        val chance = Random(seed * 31L + step)
        sense(chance)
        fade()
        return ZodiacFrame.entries.mapNotNull { join(it, chance, nowMs) }
    }

    // ---- the senses

    private fun fit(p: Particle, s: Spot, x: Double, y: Double): Double {
        if (p.letter !in s.letters) return 0.0
        val d = hypot(s.x - x, s.y - y)
        return meshWith(p, s) / (d * d + CLOSE * CLOSE)
    }

    private fun meshWith(p: Particle, s: Spot) = Mesh.of(p.lines, linesOf(s.gates.getValue(p.frame))).strength

    /** Movement goes from the bottom up, Being goes across, Design on the diagonal, Evolution along the plus sign. */
    private fun place(p: Particle): Pair<Double, Double> = when (p.frame) {
        ZodiacFrame.DRACONIC_MEAN -> p.side to p.along
        ZodiacFrame.TROPICAL -> p.along to p.side
        ZodiacFrame.DRACONIC_TRUE -> (p.along + p.side) / 2 to (p.along - p.side) / 2
        ZodiacFrame.SIDEREAL_FAGAN -> if (p.upright) p.side to p.along else p.along to p.side
    }

    private fun sense(chance: Random) {
        val fits = particles.associateWith { p -> place(p).let { (x, y) -> spots.maxOfOrNull { fit(p, it, x, y) } ?: 0.0 } }
        for ((frame, group) in particles.groupBy { it.frame }) {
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
                    if (frame == ZodiacFrame.SIDEREAL_FAGAN) p.upright = !p.upright
                }
                meet(p)
            }
        }
    }

    private fun meet(p: Particle) {
        val (x, y) = place(p)
        val near = spots.filter { p.letter in it.letters && hypot(it.x - x, it.y - y) < REACH }.minByOrNull { hypot(it.x - x, it.y - y) }
        if (near == null) {
            p.at = null
        } else if (near.named.name != p.at) {
            p.at = near.named.name // once each time it comes near
            val strength = meshWith(p, near)
            if (strength > 0.0) {
                p.automaton.step(p.letter.toString())
                p.energy = 1.0
                val held = pieces.getValue(p.frame)
                if (held.count { it.text == p.letter.toString() } < FULL && p.letter.toString() in openings.getValue(p.frame)) {
                    held += Piece(p.letter.toString(), strength)
                }
            }
        }
        val before = p.energy
        p.energy *= FADES
        if ((before > 0.5 && p.energy <= 0.5) || (before > 0.1 && p.energy <= 0.1)) p.automaton.step(".")
    }

    // ---- the automata

    private fun join(frame: ZodiacFrame, chance: Random, nowMs: Long): SwarmWord? {
        val held = pieces.getValue(frame)
        comeApart(held)
        val open = openings.getValue(frame)
        val awake = titles.getValue(frame).filter { (resting[frame to it.letters] ?: 0L) <= step }
        // Every two that could be one, and how good the one would be: how much of a title it is, and how well it meshes.
        var best: Triple<Piece, Piece, Double>? = null
        for (a in held) for (b in held) {
            if (a === b) continue
            val text = a.text + b.text
            if (text !in open) continue
            val whole = awake.filter { text in it.letters }.minOfOrNull { it.letters.length } ?: continue
            val worth = text.length.toDouble() / whole * (a.strength + b.strength) / 2 * (0.75 + 0.25 * chance.nextDouble())
            if (best == null || worth > best.third) best = Triple(a, b, worth)
        }
        val (a, b) = best ?: return null
        // They join where there is a place to connect: one up or one down. Where there is none they only cross,
        // and the third crossing is a channel, so from then on they join there too.
        val from = letter(frame, a.text.last())
        val to = letter(frame, b.text.first())
        val crossing = mesh.route(from.automaton.id, to.automaton.id)
        if (!Bantu.connects(from.base, to.base) && crossing?.promoted != true) return null

        val i = held.indexOfFirst { it.text == a.text && it.strength == a.strength }
        val first = held.removeAt(i)
        val second = held.removeAt(held.indexOfFirst { it.text == b.text && it.strength == b.strength })
        val n = first.text.length + second.text.length
        val one = Piece(first.text + second.text, (first.strength * first.text.length + second.strength * second.text.length) / n, listOf(first, second))
        val title = awake.firstOrNull { it.letters == one.text }
        if (title == null) { held += one; return null }
        return finish(frame, title, one, nowMs)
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

    private fun letterStrengths(p: Piece): List<Double> = if (p.from.isEmpty()) listOf(p.strength) else p.from.flatMap(::letterStrengths)

    private fun finish(frame: ZodiacFrame, title: ActiveTitle, one: Piece, nowMs: Long): SwarmWord {
        resting[frame to title.letters] = step + REST
        val before = made.firstOrNull()?.title?.spoken
        val crossed = before?.takeIf { it != title.spoken }?.let { words.recordCrossing(it, title.spoken) }
        val noise = TrigramSound.of(title.gates.first())
        val word = SwarmWord(
            title = title, frame = frame, leading = LetterDimension.of(title.letters.first()), strength = one.strength,
            sound = if (title.level == TitleLevel.DIMENSION) noise.uppercase(Locale.US) else if (title.level == TitleLevel.GATE) noise.replaceFirstChar { it.uppercase(Locale.US) } else noise,
            channelFrom = crossed?.takeIf { it.promoted }?.a, atMs = nowMs,
        )
        made.addFirst(word)
        lights[frame to title.letters] = Light(title, frame, letterStrengths(one), isSteady(frame, title), step)
        if (made.size > KEPT) made.removeLast()
        return word
    }

    private fun letter(f: ZodiacFrame, c: Char) = particles.first { it.frame == f && it.letter == c }

    // ---- what can be seen of it

    fun view(): SwarmView {
        val traits = bodyOf
        val pull = HashMap<Spot, Double>()
        val senses = mutableListOf<SenseReading>()
        if (traits != null) for ((frame, group) in particles.groupBy { it.frame }) {
            val here = spots.associateWith { s -> group.sumOf { p -> place(p).let { (x, y) -> fit(p, s, x, y) } } }
            here.forEach { (s, v) -> pull.merge(s, v, Double::plus) }
            val most = here.maxByOrNull { it.value } ?: continue
            if (most.value <= 0.0) continue
            val sun = traits.frame(frame).chart.personalityActivations.first { it.body == PlanetBody.SUN }.gate
            val meets = Mesh.of(linesOf(most.key.gates.getValue(frame)), linesOf(sun))
            val d = LetterDimension.of(frame)
            senses += SenseReading(d, LetterDimension.senseOf(d), most.key.named.name, meets.kind, meets.strength)
        }
        // Space is the whole of it: what is heard is the last word the four made.
        made.firstOrNull()?.let { senses += SenseReading(BaseDimension.SPACE, LetterDimension.senseOf(BaseDimension.SPACE), "${it.sound}, ${it.title.spoken}", null, it.strength) }
        return SwarmView(
            step = step,
            moving = particles.size,
            senses = senses.sortedBy { it.dimension },
            growing = ZodiacFrame.entries.mapNotNull { f ->
                val piece = pieces.getValue(f).filter { it.text.length > 1 }.maxByOrNull { it.text.length } ?: return@mapNotNull null
                val toward = titles.getValue(f).filter { piece.text in it.letters }.minByOrNull { it.letters.length } ?: return@mapNotNull null
                GrowingWord(LetterDimension.of(f), piece.text, toward.spoken, toward.letters.replaceFirst(piece.text, ""))
            }.sortedBy { it.dimension },
            meetingNext = pull.entries.filter { it.value > 0 }.sortedByDescending { it.value }.map { it.key.named.name }.distinct().take(4),
            words = made.toList(),
            lit = lights.values.map { it.shown() }.sortedByDescending { it.reliability },
            channels = words.promoted(),
            held = ZodiacFrame.entries.associate { f ->
                LetterDimension.of(f) to pieces.getValue(f).flatMap { it.text.toList() }.groupingBy { it }.eachCount()
                    .map { LetterCount(it.key, it.value) }.sortedWith(compareByDescending<LetterCount> { it.count }.thenBy { it.letter })
            },
        )
    }

    // ---- what it has learned: which letters and which words have crossed. Kept between openings.

    fun toJson(): String = JSONObject().put("letters", crossings(mesh.channels.all())).put("words", crossings(words.all())).toString()

    fun remember(raw: String?) {
        val o = runCatching { JSONObject(raw ?: "{}") }.getOrDefault(JSONObject())
        mesh.channels.restore(crossingsOf(o.optJSONArray("letters")))
        words.restore(crossingsOf(o.optJSONArray("words")))
    }

    private fun crossings(all: List<Crossing>) = JSONArray(all.map { JSONArray(listOf(it.a, it.b, it.uses, it.createdSeq, it.promotedSeq ?: 0)) })
    private fun crossingsOf(a: JSONArray?): List<Crossing> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
        runCatching { a!!.getJSONArray(i).let { c -> Crossing(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4).takeIf { it > 0 }) } }.getOrNull()
    }

    private companion object {
        /** CLOSEST: how far a letter goes in one moment, how near is near, and how near counts as touching. */
        const val STRIDE = 0.08
        const val REACH = 0.22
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

        fun linesOf(gate: Int): String = AstrologyTranslationEngine.booleanInfoForGate(gate).binaryBottomToTop
    }
}
