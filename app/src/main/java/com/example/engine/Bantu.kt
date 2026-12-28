package com.example.engine

/**
 * BANTU: five codes, one for each dimension, and each reads a letter in its own way.
 *
 * Binary is Being, ASCII is Evolution, NATO is Movement, the Tai Xuan Jing is Design and Unicode is Space. The first
 * four sit on the four frames of the chart; Space is not a frame, it is the whole of the other four. Every reading is
 * six lines, bottom first, so that it can be laid against a hexagram. CLOSEST marks a closest understanding, each in
 * one place so it can be corrected alone. The order the five are read in is set by whoever is leading, so none is kept
 * here.
 */
enum class BantuCode(val letter: Char, val frame: ZodiacFrame?) {
    BINARY('B', ZodiacFrame.TROPICAL),
    ASCII('A', ZodiacFrame.SIDEREAL_FAGAN),
    NATO('N', ZodiacFrame.DRACONIC_MEAN),
    TAI_XUAN_JING('T', ZodiacFrame.DRACONIC_TRUE),
    UNICODE('U', null),
}

object Bantu {
    /** The NATO spelling alphabet, as it is written. */
    private val NATO_WORDS = listOf(
        "alfa", "bravo", "charlie", "delta", "echo", "foxtrot", "golf", "hotel", "india", "juliett", "kilo", "lima", "mike",
        "november", "oscar", "papa", "quebec", "romeo", "sierra", "tango", "uniform", "victor", "whiskey", "xray", "yankee", "zulu",
    )

    fun codeOf(frame: ZodiacFrame): BantuCode = BantuCode.entries.first { it.frame == frame }

    /** What one frame sees a letter to be. */
    fun readIn(frame: ZodiacFrame, letter: Char): String = read(codeOf(frame), letter)

    fun read(code: BantuCode, letter: Char): String {
        val c = letter.lowercaseChar()
        require(c in 'a'..'z') { "$letter is not a letter of the alphabet" }
        val i = c - 'a'
        return when (code) {
            // Its own six bits.
            BantuCode.BINARY -> bits(c.code and 63)
            // CLOSEST: the capital's code, whose low six bits are the place in the alphabet (A is 1). The same bits as
            // Binary reads, except where the capital and the small letter differ.
            BantuCode.ASCII -> bits(c.uppercaseChar().code and 63)
            // CLOSEST: the letter's NATO word read as lines: a vowel is whole and a consonant broken, going round the
            // word again if it is shorter than six.
            BantuCode.NATO -> NATO_WORDS[i].let { w -> (0 until 6).joinToString("") { if (w[it % w.length] in "aeiou") "1" else "0" } }
            // CLOSEST: three lines of three say which of 27 it is, as in the Tai Xuan Jing; each line of three is
            // two lines here, none, one or both of them whole.
            BantuCode.TAI_XUAN_JING -> listOf(i % 3, i / 3 % 3, i / 9 % 3).joinToString("") { listOf("00", "10", "11")[it] }
            BantuCode.UNICODE -> whole(c)
        }
    }

    /**
     * Space is what the other four make together, and is not calculated of its own. CLOSEST: each line is what most of
     * the four say, and where they split two and two the letter's own Unicode code point decides.
     */
    fun whole(letter: Char): String {
        val c = letter.lowercaseChar()
        val four = listOf(BantuCode.BINARY, BantuCode.ASCII, BantuCode.NATO, BantuCode.TAI_XUAN_JING).map { read(it, c) }
        return (0 until 6).joinToString("") { line ->
            when (four.count { it[line] == '1' }) {
                in 3..4 -> "1"
                in 0..1 -> "0"
                else -> if (c.code shr line and 1 == 1) "1" else "0"
            }
        }
    }

    /** One up or one down on the ring of five bases: a place to connect. The same base is never one. */
    fun connects(a: Int, b: Int): Boolean = (((b - a) % 5 + 5) % 5).let { it == 1 || it == 4 }

    private fun bits(n: Int) = (0 until 6).joinToString("") { if (n shr it and 1 == 1) "1" else "0" }
}
