package com.example.engine

/**
 * One hexagram read from where you stand on another. Where you stand is always 0, and everything else is how it
 * differs from there: the lines that would have to change, and the count they make with the bottom line as 1.
 *
 * No order is kept or changed here. Standing on Earth (gate 2) gives the count that starts with Earth at 0; standing on
 * Heaven (gate 1) gives the one that starts with Heaven. They are one rule seen from two places.
 */
data class HexagramFrom(val standing: Int, val gate: Int) {
    val changing: Set<Int> = Mesh.of(lines(gate), lines(standing)).differs
    val count: Int = changing.sumOf { 1 shl (it - 1) }

    /** The two top lines split the 64 into four groups of 16. 0 is the group you are standing in. */
    val group: Int get() = count / 16

    companion object {
        private fun lines(gate: Int) = AstrologyTranslationEngine.booleanInfoForGate(gate).binaryBottomToTop
    }
}
