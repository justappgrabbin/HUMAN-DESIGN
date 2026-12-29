package com.example.engine

/**
 * The scanner. A hexagram is six bubbles, whole or broken; two bubbles are one base, three bases are a codon, and a
 * codon is a letter, so a word is a path of gates and the same path reads back as the word.
 *
 * Most letters have more than one gate. Which one a letter takes is up to the capital that leads: it sets the order, and
 * each letter takes the next gate in that order that can spell it, counting on from where the last one landed. Movement
 * counts in King Wen, Evolution in Mawangdui, and Being round the wheel from 41. Design has no order of its own: it is
 * the crossing. It flips every line first and then counts on in Evolution's order. Space has none either: it is what
 * the four make together.
 */
object Scanner {
    /** The capitals are BANTU: B is Being, A Evolution, N Movement, T Design, U Space. */
    fun leads(capital: Char): BaseDimension? = when (capital.uppercaseChar()) {
        'B' -> BaseDimension.BEING
        'A' -> BaseDimension.EVOLUTION
        'N' -> BaseDimension.MOVEMENT
        'T' -> BaseDimension.DESIGN
        'U' -> BaseDimension.SPACE
        else -> null
    }

    /** Every gate that spells a letter. */
    private val gates: Map<Char, List<Int>> by lazy {
        val spelled = (1..64).groupBy { TwinTriggerEngine.aminoAcidFor(it) }
        val stop = spelled.getValue('*').associateBy { TwinTriggerEngine.codonFor(it) }
        ('a'..'z').associateWith { c ->
            when (c) {
                // In the table J and Z are read from two of the stops.
                'j' -> listOf(stop.getValue("UGA"))
                'z' -> listOf(stop.getValue("UAG"))
                // X is T, turned.
                'x' -> spelled.getValue('T')
                // B, O and U are blank in the table, and each belongs to a dimension: B is Being, O is Design, U is Space.
                // B starts from M, where Being starts.
                'b' -> spelled.getValue('M')
                // CLOSEST: O the same way, from T, where Design starts.
                'o' -> spelled.getValue('T')
                // CLOSEST: Space is the stop between words, and cells do read U from the stop UGA.
                'u' -> listOf(stop.getValue("UGA"))
                else -> spelled.getValue(c.uppercaseChar())
            }
        }
    }

    fun gatesOf(letter: Char): List<Int> = gates.getValue(letter.lowercaseChar())

    private fun ofBits(n: Int) = TwinTriggerEngine.gateOfLines((5 downTo 0).joinToString("") { if (n shr it and 1 == 1) "1" else "0" })
    private fun flipped(gate: Int) = TwinTriggerEngine.gateOfLines(TwinTriggerEngine.linesOfGate(gate).map { if (it == '1') '0' else '1' }.joinToString(""))

    val kingWen: List<Int> = (1..64).toList()

    /** Each upper trigram in turn, first with itself below and then with the others. */
    val mawangdui: List<Int> by lazy {
        val up = listOf("111", "001", "010", "100", "000", "110", "101", "011")
        val low = listOf("111", "000", "001", "110", "010", "101", "100", "011")
        up.flatMap { u -> (listOf(u) + (low - u)).map { TwinTriggerEngine.gateOfLines(it + u) } }
    }

    /** From 41 it counts down, then up, then down again until it is back: the wheel. */
    val wheel: List<Int> by lazy { ((49 downTo 32) + (0..31) + (63 downTo 50)).map(::ofBits) }

    private class Way(val capital: Char, order: List<Int>, val crosses: Boolean = false) {
        val at = IntArray(65).also { a -> order.forEachIndexed { i, g -> a[g] = i } }
    }

    private val ways: Map<BaseDimension, Way> by lazy {
        mapOf(
            BaseDimension.MOVEMENT to Way('n', kingWen),
            BaseDimension.EVOLUTION to Way('a', mawangdui),
            BaseDimension.BEING to Way('b', wheel),
            BaseDimension.DESIGN to Way('t', mawangdui, crosses = true),
        )
    }

    /** The gates a word is written with when [dimension] leads, one for each of its letters. */
    fun read(word: String, dimension: BaseDimension): List<Int> {
        val way = ways.getValue(dimension)
        var last = gatesOf(way.capital).minBy { way.at[it] }
        return word.lowercase().filter { it in 'a'..'z' }.map { c ->
            val from = way.at[if (way.crosses) flipped(last) else last]
            gatesOf(c).minBy { (way.at[it] - from - 1).mod(64) }.also { last = it }
        }
    }

    fun read(word: String, frame: ZodiacFrame): List<Int> = read(word, LetterDimension.of(frame))

    /** The same, as six lines for each letter, bottom first. */
    fun lines(word: String, frame: ZodiacFrame): List<String> = read(word, frame).map(TwinTriggerEngine::linesOfGate)

    /** What the four make of each letter together. CLOSEST: each line is what most of them have, and Being settles a tie. */
    fun whole(word: String): List<String> {
        val four = ZodiacFrame.entries.associateWith { lines(word, it) }
        return four.getValue(ZodiacFrame.TROPICAL).mapIndexed { i, being ->
            (0 until 6).joinToString("") { l ->
                when (four.values.count { it[i][l] == '1' }) { in 3..4 -> "1"; in 0..1 -> "0"; else -> being[l].toString() }
            }
        }
    }
}
