package com.example.engine

data class GeneticCodonInfo(
    val gate: Int,
    val codon: String,
    val aminoAcid: String,
    val codonRingName: String,
    val godheadName: String,
    val godheadQuarter: String,
    val binaryLines: String, // bottom-to-top 6 bits (1=yang, 0=yin)
)

object GeneticCodonCatalog {

    data class GodheadSpec(
        val index: Int, // 0..15 around mandala starting Gate 41
        val name: String,
        val quarter: String,
        val archetypeTheme: String,
        val gates: List<Int>,
    )

    // Exact 16 Faces of the Godhead ordered along the Rave Mandala (starting Gate 13 per Quarter of Initiation,
    // and Gate 41 wraps Keepers of the Wheel -> Kali; here ordered 0..15 aligned with mandala index / 4 shifted to Gate 13).
    val GODHEADS: List<GodheadSpec> = listOf(
        // Quarter of Initiation (Mind) - starts Gate 13
        GodheadSpec(0, "Kali", "Initiation", "Destroyer of false devotion; breaking emotional illusions through lived witness", listOf(13, 49, 30, 55)),
        GodheadSpec(1, "Mitra", "Initiation", "Friendship, social contracts, doubt, grace, and experiential crisis", listOf(37, 63, 22, 36)),
        GodheadSpec(2, "Michael", "Initiation", "Angelic mind: innocence, structured opinion, control, and competitive shock", listOf(25, 17, 21, 51)),
        GodheadSpec(3, "Janus", "Initiation", "Fertility of mind: cyclical growth, ordering chaos, stewardship, and rationalization", listOf(42, 3, 27, 24)),
        // Quarter of Civilization (Form) - starts Gate 2
        GodheadSpec(4, "Maia", "Civilization", "Cosmic mother of material form: direction, assimilation, contribution, and now-ness", listOf(2, 23, 8, 20)),
        GodheadSpec(5, "Lakshmi", "Civilization", "Abundance and resource navigation: expertise, progression, gathering, articulation", listOf(16, 35, 45, 12)),
        GodheadSpec(6, "Parvati", "Civilization", "Domestic and natural rhythms: extremes, stillness, leadership, development", listOf(15, 52, 39, 53)),
        GodheadSpec(7, "Ma'at", "Civilization", "Cosmic order and detail: structural facts, ideas, leading, privacy/retreat", listOf(62, 56, 31, 33)),
        // Quarter of Duality (Bonding) - starts Gate 7
        GodheadSpec(8, "Thoth", "Duality", "Measure and formulation: interactive role, answers, commitment, bonding", listOf(7, 4, 29, 59)),
        GodheadSpec(9, "Harmonia", "Duality", "Relational alchemy: aloneness, confusion, realization, intimacy boundary", listOf(40, 64, 47, 6)),
        GodheadSpec(10, "Christ Consciousness", "Duality", "Bodily love and evolutionary correction: determination, healing, depth, intuition", listOf(46, 18, 48, 57)),
        GodheadSpec(11, "Minerva", "Duality", "Strategic wisdom and tribal memory: endurance, alertness, nurturing values, risk", listOf(32, 50, 28, 44)),
        // Quarter of Mutation (Transformation) - starts Gate 1
        GodheadSpec(12, "Hades", "Mutation", "Underworld and deep transformation: creative source, breakthrough, power, empowerment", listOf(1, 43, 14, 34)),
        GodheadSpec(13, "Prometheus", "Mutation", "Bringing mutational fire: focus, rhythm, ego transmission, formulation of ideas", listOf(9, 5, 26, 11)),
        GodheadSpec(14, "Vishnu", "Mutation", "Preserver of evolutionary order: self-behavior, joy/vitality, opposition, ambition", listOf(10, 58, 38, 54)),
        GodheadSpec(15, "Keepers of the Wheel", "Mutation", "Custodians of cyclical mystery and desire: inner truth, limits, fantasy/hunger, approach", listOf(61, 60, 41, 19)),
    )

    private val GATE_TO_GODHEAD: Map<Int, GodheadSpec> = buildMap {
        GODHEADS.forEach { g -> g.gates.forEach { gate -> put(gate, g) } }
    }

    // Standard I-Ching 6-bit trigram encoding per Ra Uru Hu's Rave Genetics:
    // Bottom-to-top binary (line1..line6), and RNA base mapping:
    // each pair of lines, bottom first, is one base: 11 A, 10 C, 01 G, 00 U (Ra Uru Hu, Book of Letters, p. 199).
    // Three pairs are the codon, and the standard genetic code gives the amino acid.
    private data class CodonEntry(val codon: String, val aminoAcid: String, val ring: String, val bits: String)

    // Complete 64-gate genetic table grounded in Ra Uru Hu's Rave Biology / Codon Ring assignments
    private val CODON_TABLE: Map<Int, CodonEntry> = mapOf(
        1 to CodonEntry("AAA", "Lysine", "Ring of Fire (1, 14)", "111111"),
        2 to CodonEntry("UUU", "Phenylalanine", "Ring of Water (2, 8)", "000000"),
        3 to CodonEntry("CUC", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "100010"),
        4 to CodonEntry("GUG", "Valine", "Ring of Union (4, 7, 29, 59)", "010001"),
        5 to CodonEntry("ACC", "Threonine", "Ring of Light (5, 9, 11, 26)", "111010"),
        6 to CodonEntry("GGA", "Glycine", "Ring of Alchemy (6, 40, 47, 64)", "010111"),
        7 to CodonEntry("GUU", "Valine", "Ring of Union (4, 7, 29, 59)", "010000"),
        8 to CodonEntry("UUC", "Phenylalanine", "Ring of Water (2, 8)", "000010"),
        9 to CodonEntry("ACA", "Threonine", "Ring of Light (5, 9, 11, 26)", "111011"),
        10 to CodonEntry("AGA", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "110111"),
        11 to CodonEntry("ACU", "Threonine", "Ring of Light (5, 9, 11, 26)", "111000"),
        12 to CodonEntry("UGA", "Stop Codon (Opal)", "Ring of Trials (12, 33, 56)", "000111"),
        13 to CodonEntry("CAA", "Glutamine", "Ring of Purification (13, 30)", "101111"),
        14 to CodonEntry("AAG", "Lysine", "Ring of Fire (1, 14)", "111101"),
        15 to CodonEntry("UCU", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "001000"),
        16 to CodonEntry("UGU", "Cysteine", "Ring of Prosperity (16, 45)", "000100"),
        17 to CodonEntry("CGC", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "100110"),
        18 to CodonEntry("GCG", "Alanine", "Ring of Matter (18, 46, 48, 57)", "011001"),
        19 to CodonEntry("AUU", "Isoleucine", "Ring of Gaia (19, 60, 61)", "110000"),
        20 to CodonEntry("UUA", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "000011"),
        21 to CodonEntry("CGG", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "100101"),
        22 to CodonEntry("CCG", "Proline", "Ring of Divinity (22, 36, 37, 63)", "101001"),
        23 to CodonEntry("UUG", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "000001"),
        24 to CodonEntry("CUU", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "100000"),
        25 to CodonEntry("CGA", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "100111"),
        26 to CodonEntry("ACG", "Threonine", "Ring of Light (5, 9, 11, 26)", "111001"),
        27 to CodonEntry("CUG", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "100001"),
        28 to CodonEntry("GAC", "Aspartic Acid", "Ring of Illusion (28, 32)", "011110"),
        29 to CodonEntry("GUC", "Valine", "Ring of Union (4, 7, 29, 59)", "010010"),
        30 to CodonEntry("CAG", "Glutamine", "Ring of Purification (13, 30)", "101101"),
        31 to CodonEntry("UAC", "Tyrosine", "Ring of No Return (31, 62)", "001110"),
        32 to CodonEntry("GAU", "Aspartic Acid", "Ring of Illusion (28, 32)", "011100"),
        33 to CodonEntry("UAA", "Stop Codon (Ochre)", "Ring of Trials (12, 33, 56)", "001111"),
        34 to CodonEntry("AAU", "Asparagine", "Ring of Destiny (34, 43)", "111100"),
        35 to CodonEntry("UGG", "Tryptophan", "Ring of Miracles (35)", "000101"),
        36 to CodonEntry("CCU", "Proline", "Ring of Divinity (22, 36, 37, 63)", "101000"),
        37 to CodonEntry("CCA", "Proline", "Ring of Divinity (22, 36, 37, 63)", "101011"),
        38 to CodonEntry("AGG", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "110101"),
        39 to CodonEntry("UCC", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "001010"),
        40 to CodonEntry("GGU", "Glycine", "Ring of Alchemy (6, 40, 47, 64)", "010100"),
        41 to CodonEntry("AUG", "Methionine (Start)", "Ring of Origin (41)", "110001"),
        42 to CodonEntry("CUA", "Leucine", "Ring of Life & Death (3, 20, 23, 24, 27, 42)", "100011"),
        43 to CodonEntry("AAC", "Asparagine", "Ring of Destiny (34, 43)", "111110"),
        44 to CodonEntry("GAA", "Glutamic Acid", "Ring of Illuminati (44, 50)", "011111"),
        45 to CodonEntry("UGC", "Cysteine", "Ring of Prosperity (16, 45)", "000110"),
        46 to CodonEntry("GCU", "Alanine", "Ring of Matter (18, 46, 48, 57)", "011000"),
        47 to CodonEntry("GGC", "Glycine", "Ring of Alchemy (6, 40, 47, 64)", "010110"),
        48 to CodonEntry("GCC", "Alanine", "Ring of Matter (18, 46, 48, 57)", "011010"),
        49 to CodonEntry("CAC", "Histidine", "Ring of Whirlwind (49, 55)", "101110"),
        50 to CodonEntry("GAG", "Glutamic Acid", "Ring of Illuminati (44, 50)", "011101"),
        51 to CodonEntry("CGU", "Arginine", "Ring of Humanity (10, 17, 21, 25, 38, 51)", "100100"),
        52 to CodonEntry("UCG", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "001001"),
        53 to CodonEntry("UCA", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "001011"),
        54 to CodonEntry("AGU", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "110100"),
        55 to CodonEntry("CAU", "Histidine", "Ring of Whirlwind (49, 55)", "101100"),
        56 to CodonEntry("UAG", "Stop Codon (Amber)", "Ring of Trials (12, 33, 56)", "001101"),
        57 to CodonEntry("GCA", "Alanine", "Ring of Matter (18, 46, 48, 57)", "011011"),
        58 to CodonEntry("AGC", "Serine", "Ring of Seeking (15, 39, 52, 53, 54, 58)", "110110"),
        59 to CodonEntry("GUA", "Valine", "Ring of Union (4, 7, 29, 59)", "010011"),
        60 to CodonEntry("AUC", "Isoleucine", "Ring of Gaia (19, 60, 61)", "110010"),
        61 to CodonEntry("AUA", "Isoleucine", "Ring of Gaia (19, 60, 61)", "110011"),
        62 to CodonEntry("UAU", "Tyrosine", "Ring of No Return (31, 62)", "001100"),
        63 to CodonEntry("CCC", "Proline", "Ring of Divinity (22, 36, 37, 63)", "101010"),
        64 to CodonEntry("GGG", "Glycine", "Ring of Alchemy (6, 40, 47, 64)", "010101"),
    )

    fun forGate(gate: Int): GeneticCodonInfo {
        val god = GATE_TO_GODHEAD[gate] ?: GODHEADS.first()
        val entry = CODON_TABLE[gate] ?: CodonEntry("NNN", "Unassigned", "Unmapped", "000000")
        return GeneticCodonInfo(
            gate = gate,
            codon = entry.codon,
            aminoAcid = entry.aminoAcid,
            codonRingName = entry.ring,
            godheadName = god.name,
            godheadQuarter = god.quarter,
            binaryLines = entry.bits,
        )
    }

    fun godheadForGate(gate: Int): GodheadSpec = GATE_TO_GODHEAD[gate] ?: GODHEADS.first()
}
