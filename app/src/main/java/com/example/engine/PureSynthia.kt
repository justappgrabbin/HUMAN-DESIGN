package com.example.engine

/**
 * Pure Synthia's automata, carried over from Pure-Synthia-v0.4.1 (semantic-mesh/automata/automaton.js, mesh/mesh.js,
 * mesh/channels.js and state-space/transitions.js). Same names, same order, same rules. Each automaton is tiny, owns its
 * own state, and changes only by a named transition; whatever they do together happens through the mesh between them.
 */
enum class NamedTransition(val id: String, val symbol: String, val effect: String) {
    IGNITION("ignition", "→*", "dormant → active"),
    FLOW("flow", "→", "active → active"),
    WEAKENING("weakening", "⇢", "active → weakening"),
    DORMANCY("dormancy", "⇝", "weakening → dormant, topology kept"),
    REACTIVATION("reactivation", "↬", "dormant → active via resonance"),
    FUSION("fusion", "⊕", "n states → bundle"),
    CHAIN("chain", "▸", "ordered append"),
    MIRROR("mirror", "≍", "line order reversed"),
    SHADOW("shadow", "◐", "every line turned over"),
    ROTATION("rotation", "⟳", "reversed and turned over"),
    CORE("core", "⊙", "the nuclear hexagram"),
    BECOMING("becoming", "⇒", "moving line → target state"),
    PERSPECTIVE("perspective", "◇", "dimension change"),
    RECURSION("recursion", "↺", "output re-enters as operand"),
    WEAVE("weave", "⋈", "units → discourse"),
    AUTOMATIZE("automatize", "⚙", "state set → machine"),
}

data class AutomatonPort(val id: String, val type: String)

/** One step an automaton took. */
data class AutomatonStep(val from: String, val input: String?, val transition: NamedTransition, val to: String)

/** What one automaton does with one symbol: where it goes, by which named transition, and what comes out. */
data class AutomatonMove(val to: String, val transition: NamedTransition = NamedTransition.FLOW, val output: String? = null)

open class Automaton(
    val id: String,
    val dimension: BaseDimension,
    private val delta: (state: String, symbol: String?) -> AutomatonMove,
    q0: String = DORMANT,
    val takes: AutomatonPort = AutomatonPort("input", "letters"),
    val gives: AutomatonPort = AutomatonPort("output", "letters"),
) {
    var state: String = q0
        private set
    var calls: Int = 0
        private set
    private val trace = ArrayDeque<AutomatonStep>()
    val history: List<AutomatonStep> get() = trace.toList()
    val last: AutomatonStep? get() = trace.lastOrNull()

    fun step(symbol: String?): String? {
        val move = delta(state, symbol)
        calls++
        trace.addLast(AutomatonStep(state, symbol, move.transition, move.to))
        if (trace.size > REMEMBERED) trace.removeFirst()
        state = move.to
        return move.output
    }

    companion object {
        const val DORMANT = "dormant"
        const val ACTIVE = "active"
        const val WEAKENING = "weakening"
        private const val REMEMBERED = 8
    }
}

/** A crossing from one automaton to another. Used once it is temporary; used three times it is a channel and stays. */
data class Crossing(val a: String, val b: String, val uses: Int, val createdSeq: Int, val promotedSeq: Int? = null) {
    val promoted: Boolean get() = promotedSeq != null
}

class EmergentChannels(private val threshold: Int = PROMOTION_THRESHOLD) {
    private val crossings = LinkedHashMap<Pair<String, String>, Crossing>()
    private var seq = 0

    fun recordCrossing(a: String, b: String): Crossing {
        val key = a to b
        var c = crossings[key] ?: Crossing(a, b, 0, ++seq)
        c = c.copy(uses = c.uses + 1)
        if (!c.promoted && c.uses >= threshold) c = c.copy(promotedSeq = ++seq)
        crossings[key] = c
        return c
    }

    operator fun get(a: String, b: String): Crossing? = crossings[a to b]
    fun all(): List<Crossing> = crossings.values.toList()
    fun promoted(): List<Crossing> = crossings.values.filter { it.promoted }

    fun restore(kept: List<Crossing>) {
        crossings.clear()
        kept.forEach { crossings[it.a to it.b] = it }
        seq = kept.maxOfOrNull { maxOf(it.createdSeq, it.promotedSeq ?: 0) } ?: 0
    }

    companion object {
        const val PROMOTION_THRESHOLD = 3
    }
}

/** Automata plug in here on their own. They reach each other only where what one gives is what the other takes. */
class AutomataMesh {
    private val automata = LinkedHashMap<String, Automaton>()
    val channels = EmergentChannels()

    fun register(a: Automaton): Automaton {
        require(a.id !in automata) { "Duplicate automaton: ${a.id}" }
        automata[a.id] = a
        return a
    }

    operator fun get(id: String): Automaton? = automata[id]
    val size: Int get() = automata.size

    fun compatible(from: String, to: String): Boolean {
        val a = automata[from] ?: return false
        val b = automata[to] ?: return false
        return a.gives.type == b.takes.type
    }

    /** Hand something across. Null when the two cannot reach each other. The target decides for itself what to do with it. */
    fun route(from: String, to: String): Crossing? = if (compatible(from, to)) channels.recordCrossing(from, to) else null
}
