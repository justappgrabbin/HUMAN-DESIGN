package com.example.engine

enum class EpistemicStatus(val label: String, val badge: String) {
    SOURCE_ESTABLISHED("Source-Established Mechanics", "Source"),
    ASTRONOMICAL_CALC("Astronomically Calculated Value", "Astro Calc"),
    INTERPRETIVE("Interpretive Synthesis", "Interpretive"),
    RESEARCH_HYPOTHESIS("Research Hypothesis / Experimental", "Hypothesis"),
    UNRESOLVED("Unresolved / No Source Mapping", "Unresolved"),
}

data class SourceRecord(
    val id: String,
    val domain: String,
    val status: EpistemicStatus,
    val primaryAuthority: String,
    val citationBasis: String,
    val boundaryNote: String,
)

object SourceCitationEngine {

    val REGISTRY: List<SourceRecord> = listOf(
        SourceRecord(
            id = "hd.mandala.substructure",
            domain = "Rave Mandala 64×6×6×6×5 Geometry",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — The Rave I'Ching & The Definitive Book of Human Design",
            citationBasis = "360° wheel starting at Gate 41.1 = 302°00'00\" (2° Aquarius); 5°37'30\" per gate, 0°56'15\" per line, 0°09'22.5\" per color, 0°01'33.75\" per tone, 0°00'18.75\" per base.",
            boundaryNote = "Geometric subdivision and order are fixed source mechanics; planetary positions depend on the chosen astronomical ephemeris and zodiac frame.",
        ),
        SourceRecord(
            id = "hd.solar.design_88",
            domain = "Design Imprint (−88° Solar Arc)",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — Design Crystal Entry & −88° Solar Calculation",
            citationBasis = "Design activation instant solved where apparent Tropical Sun longitude equals Natal Sun − 88.000000° (~88–89 days pre-birth).",
            boundaryNote = "Solar-arc solution uses iterative Regula-Falsi on VSOP87 geocentric Sun longitude.",
        ),
        SourceRecord(
            id = "hd.variables.phs",
            domain = "Primary Health System (Determination, Cognition, Environment)",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — PHS Practitioner Manuals & Color/Tone Lectures",
            citationBasis = "Design Sun Color (1–6 Determination) & Tone (1–3 Left / 4–6 Right conditions + 6 Cognitions); Design Nodes Color (1–6 Environment) & Tone (1–3 Observed/Passive vs 4–6 Observer/Active).",
            boundaryNote = "NON-MEDICAL NOTICE: PHS digestion and environment mechanics describe traditional Human Design dietary/environmental hypotheses for personal experimentation, never medical diagnosis, nutritional prescription, or clinical treatment.",
        ),
        SourceRecord(
            id = "hd.variables.rave_psych",
            domain = "Rave Psychology (Perspective, Motivation, Transference, 16 Variables)",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — Rave Psychology Year 1–3 & The 16 Variables",
            citationBasis = "Personality Sun Color (1–6 Motivation & 1↔4 / 2↔5 / 3↔6 Transference) and Tone (Strategic L vs Receptive R Mind); Personality Nodes Color (1–6 Perspective & 1↔4 / 2↔5 / 3↔6 Distraction) and Tone (View L/R).",
            boundaryNote = "Base (1–5) represents crystal orientation and body-personality bridge geometry; secondary trait inferences beyond documented Base archetypes remain marked unresolved.",
        ),
        SourceRecord(
            id = "hd.lines.384",
            domain = "384 Lines, Exaltations, Detriments & Fixing",
            status = EpistemicStatus.INTERPRETIVE,
            primaryAuthority = "Ra Uru Hu — The Rave I'Ching & Line Companion",
            citationBasis = "Each of 64 gates × 6 lines carries documented Exaltation and Detriment planetary rulers; chart activations or harmonic opposite gates fix exaltation (▲), detriment (▼), or juxtaposition (✴).",
            boundaryNote = "Original interpretive summaries grounded in Rave I'Ching keynote themes; no verbatim copyrighted text reproduced.",
        ),
        SourceRecord(
            id = "hd.genetics.codons",
            domain = "64 Genetic Codons, Amino Acids & 16 Godheads",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — Rave Biology, Genetics & The 16 Faces of the Godhead",
            citationBasis = "64 hexagrams mapped via standard RNA codon assignments to the 20 amino acids and 3 Stop codons (Gates 12, 33, 56), and partitioned into 16 four-gate Godhead sectors across the 4 Quarters.",
            boundaryNote = "Symbolic structural correspondence in Human Design cosmology; not a substitute for molecular genetics or medical testing.",
        ),
        SourceRecord(
            id = "hd.dreamrave",
            domain = "DreamRave (5-Center, 15-Gate Matrix)",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — DreamRave I & II (Light Field, Earth Plane, Demon Realm)",
            citationBasis = "Sleeping configuration reduces to 5 centers (Root, Sacral, Spleen, G, Throat) and 15 gates across Light Field (1,8,20,57,62), Earth Plane (5,12,15,27,50), and Demon Realm (19,28,38,42,53); offline centers (Head, Ajna, Heart, Solar Plexus) drop out.",
            boundaryNote = "Mechanical sleep-conditioning matrix rather than symbolic dream interpretation.",
        ),
        SourceRecord(
            id = "hd.penta_wa",
            domain = "Penta (Family/BG5), Wa & Design of Forms",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Ra Uru Hu — Penta, BG5 Business Institute & Design of Forms Lectures",
            citationBasis = "Penta forms across 3–5 charts along the 12-gate, 6-channel G–Sacral–Throat vertical core (15-5, 2-14, 29-46, 13-33, 7-31, 1-8); Wa operates across 9–16+ auras; Non-human Forms (Cells, Plants, Insects, Birds/Reptiles/Fish, Mammals) use distinct center/gate topologies.",
            boundaryNote = "Mechanically distinct from 2-person composites; nonhuman forms never borrow human mental/ego conditioning.",
        ),
        SourceRecord(
            id = "astro.ephemeris",
            domain = "VSOP87, Meeus Moon/Nodes/Lilith, Chiron, Houses & Astrocartography",
            status = EpistemicStatus.ASTRONOMICAL_CALC,
            primaryAuthority = "Jean Meeus Astronomical Algorithms (VSOP87B/D, Ch. 37, 47) & JPL Horizons Reference",
            citationBasis = "Tropical ecliptic, Fagan-Bradley SVP Sidereal, Draconic Mean/True frames kept explicit; GMST/GAST, True Obliquity, Placidus/Whole-Sign/Equal/Porphyry/Koch cusps, Aspects, Relocation & ACG MC/IC/ASC/DSC loci computed deterministically.",
            boundaryNote = "Placidus cusps become undefined inside polar circles (|lat| ≥ 66.5°), falling back cleanly to Equal/Porphyry advisory.",
        ),
        SourceRecord(
            id = "automind.r16",
            domain = "AutoMind Resonance r1.6 (Programmable Matter, Adaptive Search, Knowledge, Decision Cabinet, Cultivation)",
            status = EpistemicStatus.RESEARCH_HYPOTHESIS,
            primaryAuthority = "AutoMind Resonance Network r1.6 (Hanakata Puckered Sheet, AutoMind Tree Search, Decision Cabinet, MyLife OS, Stellar Lab)",
            citationBasis = "Exact 24×24 puckered-sheet lattice with 13 icosahedral unit states & Langevin dynamics; deterministic BM25 retrieval over 338 papers & 150 techniques + Draft/Improve/HPO tree search; neutral A/B hypothesis protocols.",
            boundaryNote = "Physical lattice simulations, BM25 rankings, and cultivation prompts are structured exploration aids, never proof of metaphysical claims.",
        ),
        SourceRecord(
            id = "gk.golden_path",
            domain = "Gene Keys & The Golden Path (11 Hologenetic Spheres)",
            status = EpistemicStatus.INTERPRETIVE,
            primaryAuthority = "Richard Rudd — Gene Keys & The Golden Path (Activation, Venus & Pearl Sequences)",
            citationBasis = "Maps Personality/Design Sun, Earth, Moon, Venus, Mars, and Jupiter onto the 11 Spheres (Life's Work, Evolution, Radiance, Purpose, Attraction, IQ, EQ, SQ, Core/Vocation, Culture, Pearl) across Shadow, Gift, and Siddhi frequencies.",
            boundaryNote = "Contemplative synthesis derived deterministically from exact planetary gate/line positions; supports all 4 zodiac frames.",
        ),
        SourceRecord(
            id = "yijing.hexagrams",
            domain = "YiJing (I Ching) 64 Hexagrams & Structural Geometry",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "King Wen Sequence, Ba Gua (8 Trigrams) & Hu Gua / Cuo Gua / Zong Gua Transforms",
            citationBasis = "Exact 6-bit Yin/Yang line vectors encoding Lower/Upper Trigrams, Wu Xing Five Elements, Nuclear (lines 2-4/3-5), Opposite (bitwise complement), and Inverted (line-reversed) hexagrams.",
            boundaryNote = "Structural combinatorial identities invariant across astronomical frames.",
        ),
        SourceRecord(
            id = "jyotish.vedastro",
            domain = "Vedic Jyotish (D1 Kundli, Panchanga, Sarva Ashtakavarga & Ashtakoota Match)",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Brihat Parashara Hora Shastra & Chitra Paksha Lahiri Sidereal Tradition",
            citationBasis = "Sidereal Lahiri longitudes converted into 12-Rashi D1 North-Indian house charts, 5-limb Panchanga (Vara, Tithi, Nakshatra, Yoga, Karana), Parasara 337-Bindu Sarva Ashtakavarga matrices, and 36-point Ashtakoota synastry.",
            boundaryNote = "Vedic Sidereal Rashis differ systematically from Tropical zodiac signs by the Lahiri Ayanamsa (~23°–24°).",
        ),
        SourceRecord(
            id = "eastern.taibu",
            domain = "BaZi Four Pillars (八字), Wu Xing, Meihua Yishu & Xiao Liuren",
            status = EpistemicStatus.SOURCE_ESTABLISHED,
            primaryAuthority = "Classical Chinese Solar Term Calendar, Five Tigers/Rats Rules, Shao Yong Meihua Yishu & Xiao Liuren",
            citationBasis = "Derives Year/Month pillars from solar longitude (315° LiChun & 12 Jie boundaries), exact Julian-day 60-JiaZi Day pillar, 2-hour Shichen Hour pillar, Ti/Yong trigram five-element verdicts, and 6-Palace modular counts.",
            boundaryNote = "Traditional Eastern timing/contemplative instruments alongside symbolic Major Arcana archetypes.",
        ),
        SourceRecord(
            id = "astro.horoscope",
            domain = "Daily Transit Horoscope & Zodiac Synastry Compatibility",
            status = EpistemicStatus.INTERPRETIVE,
            primaryAuthority = "Deterministic VSOP87 Geocentric Transit Aspects & Classical Elemental/Modality Affinity",
            citationBasis = "Evaluates live Sun/Moon/Mercury/Venus/Mars/Jupiter angular orbs against natal placements and synastry cross-aspects.",
            boundaryNote = "Interpretive synthesis anchored to calculated VSOP87 positions rather than ungrounded generic templates.",
        ),
    )

    fun recordsForDomainPrefix(prefix: String): List<SourceRecord> =
        REGISTRY.filter { it.id.startsWith(prefix) }
}
