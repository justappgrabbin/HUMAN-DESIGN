package com.example.engine

data class YiJingTrigram(
    val bits: String, // Bottom-to-Top L1..L3 ('1'=Yang, '0'=Yin)
    val symbol: String, // ☰..☷
    val pinyin: String,
    val englishName: String,
    val natureImage: String,
    val wuXingElement: String,
    val familyRole: String,
    val bodyPart: String,
    val quality: String,
    val loShuNumber: Int,
)

data class YiJingHexagramMeta(
    val number: Int,
    val unicodeChar: String,
    val pinyin: String,
    val classicalTitle: String,
    val imageJudgement: String,
)

data class YiJingStructuralReport(
    val primary: YiJingHexagramMeta,
    val binaryBottomToTop: String, // L1..L6
    val shaoYongIndex: Int, // 0..63 binary rank (Kun=0, Qian=63)
    val lowerTrigram: YiJingTrigram,
    val upperTrigram: YiJingTrigram,
    val wuXingInteraction: String,
    val nuclearHexagram: YiJingHexagramMeta, // Hu Gua (L2-L3-L4 / L3-L4-L5)
    val oppositeHexagram: YiJingHexagramMeta, // Cuo Gua (all 6 lines flipped)
    val invertedHexagram: YiJingHexagramMeta, // Zong Gua (upside-down L6..L1)
    val isSelfOpposite: Boolean,
    val isSelfInverted: Boolean,
    val booleanInfo: BooleanHexagramInfo,
    val codonInfo: GeneticCodonInfo,
    val geneKey: GeneKeySpec,
)

/**
 * YiJing (I Ching) 64-Hexagram & Trigram Structural Engine inspired by schokee/Astrolo.
 * Computes Unicode hexagrams, Ba Gua (8 Trigrams), Wu Xing elements, Nuclear (Hu Gua),
 * Opposite (Cuo Gua), Inverted (Zong Gua), and live changing-line transforms.
 */
object YiJingEngine {

    val TRIGRAMS: Map<String, YiJingTrigram> = listOf(
        YiJingTrigram("111", "☰", "Qián", "The Creative", "Heaven", "Metal", "Father", "Head", "Strong, initiating, luminous clarity", 6),
        YiJingTrigram("000", "☷", "Kūn", "The Receptive", "Earth", "Earth", "Mother", "Belly", "Yielding, sustaining, spacious container", 2),
        YiJingTrigram("100", "☳", "Zhèn", "The Arousing", "Thunder", "Wood", "Eldest Son", "Foot", "Sudden movement, awakening shock", 3),
        YiJingTrigram("010", "☵", "Kǎn", "The Abysmal", "Water", "Water", "Middle Son", "Ear", "Flowing through depth, danger & courage", 1),
        YiJingTrigram("001", "☶", "Gèn", "Keeping Still", "Mountain", "Earth", "Youngest Son", "Hand", "Stillness, boundary, meditative pause", 8),
        YiJingTrigram("011", "☴", "Xùn", "The Gentle", "Wind / Wood", "Wood", "Eldest Daughter", "Thigh", "Penetrating subtlety, steady influence", 4),
        YiJingTrigram("101", "☲", "Lí", "The Clinging", "Fire", "Fire", "Middle Daughter", "Eye", "Clarity, radiance, interdependent warmth", 9),
        YiJingTrigram("110", "☱", "Duì", "The Joyous", "Lake", "Metal", "Youngest Daughter", "Mouth", "Open expression, delight, reflection", 7),
    ).associateBy { it.bits }

    private data class RawHex(val num: Int, val pinyin: String, val title: String, val judgement: String)

    private val KING_WEN_META: Map<Int, RawHex> = listOf(
        RawHex(1, "Qián", "The Creative", "Origination, perseverance, and sustained creative power aligned with heaven."),
        RawHex(2, "Kūn", "The Receptive", "Spacious devotion that receives, nurtures, and brings latent form to maturity."),
        RawHex(3, "Zhūn", "Difficulty at the Beginning", "Sprouting life ordering early chaos through patient allies and small steady steps."),
        RawHex(4, "Méng", "Youthful Folly", "Sincere inquiry seeking clear guidance; learning through respectful curiosity."),
        RawHex(5, "Xū", "Waiting (Nourishment)", "Confident patience before the crossing—nourishing energy until timing ripens."),
        RawHex(6, "Sòng", "Conflict", "Contention balanced by inner pause; seeking impartial synthesis before escalating."),
        RawHex(7, "Shī", "The Army", "Disciplined collective focus led by earned maturity and clear purpose."),
        RawHex(8, "Bǐ", "Holding Together", "Voluntary union around a coherent centre—seeking shared resonance cleanly."),
        RawHex(9, "Xiǎo Chù", "The Taming Power of the Small", "Subtle persistent focus accumulating strength through small, quiet refinements."),
        RawHex(10, "Lǚ", "Treading (Conduct)", "Walking lightly alongside formidable forces through courtesy and self-awareness."),
        RawHex(11, "Tài", "Peace", "Heaven and earth in harmonious circulation—prosperity through unobstructed exchange."),
        RawHex(12, "Pǐ", "Stagnation (Standstill)", "When outer dialogue closes, withdraw silently to guard integrity and timing."),
        RawHex(13, "Tóng Rén", "Fellowship", "Open-hearted community in the clear light—uniting differences through shared spirit."),
        RawHex(14, "Dà Yǒu", "Possession in Great Measure", "Abundant clarity stewarded humbly for the benefit of all."),
        RawHex(15, "Qiān", "Modesty", "Mountain beneath earth—true greatness levelling extremes with quiet grace."),
        RawHex(16, "Yù", "Enthusiasm", "Thunder sounding from the earth—contagious momentum attuned to rhythmic preparation."),
        RawHex(17, "Suí", "Following", "Adapting naturally to the movement of the times without losing inner calm."),
        RawHex(18, "Gǔ", "Work on What Has Been Spoiled", "Patient restoration—correcting inherited distortion from the root outward."),
        RawHex(19, "Lín", "Approach", "Rising vitality meeting the world with generosity while remembering seasons shift."),
        RawHex(20, "Guān", "Contemplation (View)", "Clear quiet observation from high vantage—revealing patterns through stillness."),
        RawHex(21, "Shì Kè", "Biting Through", "Resolute action biting through obstacles to restore clean, fair order."),
        RawHex(22, "Bì", "Grace", "Fire illuminating the foot of the mountain—beauty adorning substance without vanity."),
        RawHex(23, "Bō", "Splitting Apart", "Shedding outdated outer structures cleanly while sheltering the living seed below."),
        RawHex(24, "Fù", "Return (The Turning Point)", "One yang line returning below—quiet organic renewal without forcing pace."),
        RawHex(25, "Wú Wàng", "Innocence (The Unexpected)", "Spontaneous truth moving in alignment with nature rather than ulterior motive."),
        RawHex(26, "Dà Chù", "The Taming Power of the Great", "Mountain holding heaven—accumulating deep strength and studying enduring wisdom."),
        RawHex(27, "Yí", "Nourishment (Corners of the Mouth)", "Attending carefully to what we take in and what words we nourish others with."),
        RawHex(28, "Dà Guò", "Preponderance of the Great", "A beam bearing extraordinary weight—bold passage guided by stillness beneath."),
        RawHex(29, "Kǎn", "The Abysmal (Water)", "Water flowing endlessly through ravines—maintaining heart sincerity inside uncertainty."),
        RawHex(30, "Lí", "The Clinging (Fire)", "Luminosity depending on gentle fuel—radiant clarity rooted in receptivity."),
        RawHex(31, "Xián", "Influence (Wooing)", "Lake atop mountain—receptive stillness welcoming authentic resonance and attraction."),
        RawHex(32, "Héng", "Duration", "Thunder and wind in steady dance—enduring consistency inside ongoing motion."),
        RawHex(33, "Dùn", "Retreat", "Wise strategic stepping back before exhaustion, preserving strength and dignity."),
        RawHex(34, "Dà Zhuàng", "The Power of the Great", "Thunder above heaven—mighty force tempered by restraint and right timing."),
        RawHex(35, "Jìn", "Progress", "Sun rising bright above earth—effortless expansion recognised in the open."),
        RawHex(36, "Míng Yí", "Darkening of the Light", "Guarding inner clarity quietly beneath heavy times through perseverance."),
        RawHex(37, "Jiā Rén", "The Family (The Clan)", "Warm inner order and sincere mutual trust anchoring outward action."),
        RawHex(38, "Kuí", "Opposition", "Fire rising while lake sinks—honouring distinct poles to find shared craft in small steps."),
        RawHex(39, "Jiǎn", "Obstruction", "Water above mountain—turning back to cultivate inner allies when the road blocks."),
        RawHex(40, "Jiě", "Deliverance", "Thunder and rain releasing long tension—forgiving promptly and returning to ease."),
        RawHex(41, "Sǔn", "Decrease", "Paring away excess from below to enrich the higher vessel with simplicity."),
        RawHex(42, "Yì", "Increase", "Wind and thunder mutually amplifying growth—generous overflow serving the whole."),
        RawHex(43, "Guài", "Breakthrough (Resoluteness)", "Lake risen to heaven—decisive truth spoken cleanly without harsh violence."),
        RawHex(44, "Gòu", "Coming to Meet", "Gentle wind beneath heaven—meeting unexpected impulses with lucid awareness."),
        RawHex(45, "Cuì", "Gathering Together", "Lake above earth—uniting people around shared integrity and steady readiness."),
        RawHex(46, "Shēng", "Pushing Upward", "Wood growing steadily from earth—patient step-by-step ascent without shortcuts."),
        RawHex(47, "Kùn", "Oppression (Exhaustion)", "Lake drained beneath water—testing sincerity and joy when outward means contract."),
        RawHex(48, "Jǐng", "The Well", "Wood drawing living water—unchanging community resource requiring clear maintenance."),
        RawHex(49, "Gé", "Revolution (Molting)", "Fire and water transforming one another—authentic renewal when the old skin is ready."),
        RawHex(50, "Dǐng", "The Cauldron", "Wood feeding fire inside a sacred vessel—refining raw experience into nourishing culture."),
        RawHex(51, "Zhèn", "The Arousing (Shock)", "Double thunder—startling wakefulness dissolving into composed laughter and awe."),
        RawHex(52, "Gèn", "Keeping Still (Mountain)", "Stillness resting upon stillness—quiet presence anchoring the whole nervous system."),
        RawHex(53, "Jiàn", "Development (Gradual Progress)", "Tree rooted steadily on the mountain—unhurried maturation building lasting bonds."),
        RawHex(54, "Guī Mèi", "The Marrying Maiden", "Honouring secondary roles and long-arc purpose within complex commitments."),
        RawHex(55, "Fēng", "Abundance (Fullness)", "Thunder and fire blazing together—radiant zenith lived cleanly without fear of eclipse."),
        RawHex(56, "Lǚ", "The Wanderer", "Fire passing swiftly over the mountain—alert, light-footed poise across unfamiliar terrain."),
        RawHex(57, "Xùn", "The Gentle (Penetrating Wind)", "Continuous gentle breeze—subtle persistence reaching deeper than blunt force."),
        RawHex(58, "Duì", "The Joyous (Lake)", "Lakes replenishing one another—shared delight, honest dialogue, and lightness of spirit."),
        RawHex(59, "Huàn", "Dispersion (Dissolution)", "Wind over water—gently dissolving rigid barriers so stagnation flows again."),
        RawHex(60, "Jié", "Limitation", "Water held within lake banks—conscious structure turning boundless flow into craft."),
        RawHex(61, "Zhōng Fú", "Inner Truth", "Wind over lake—hollow open centre resonating with effortless sincerity."),
        RawHex(62, "Xiǎo Guò", "Preponderance of the Small", "Thunder above mountain—attending to modest, careful details while flying low."),
        RawHex(63, "Jì Jì", "After Completion", "Water and fire in exact alternation—alert poise just past peak achievement."),
        RawHex(64, "Wèi Jì", "Before Completion", "Fire above water—calm careful ordering on the threshold of a new cycle."),
    ).associateBy { it.num }

    private val BINARY_TO_GATE: Map<String, Int> =
        AstrologyTranslationEngine.GATE_BINARY.entries.associate { (g, b) -> b to g }

    fun unicodeForHexagram(number: Int): String {
        val clamped = number.coerceIn(1, 64)
        return String(Character.toChars(0x4DC0 + (clamped - 1)))
    }

    fun metaForHexagram(number: Int): YiJingHexagramMeta {
        val clamped = number.coerceIn(1, 64)
        val raw = KING_WEN_META.getValue(clamped)
        return YiJingHexagramMeta(
            number = clamped,
            unicodeChar = unicodeForHexagram(clamped),
            pinyin = raw.pinyin,
            classicalTitle = raw.title,
            imageJudgement = raw.judgement,
        )
    }

    fun hexagramForBits(bitsBottomToTop: String): YiJingHexagramMeta {
        val normalized = bitsBottomToTop.padEnd(6, '0').take(6)
        val num = BINARY_TO_GATE[normalized] ?: 1
        return metaForHexagram(num)
    }

    fun binaryForHexagram(number: Int): String =
        AstrologyTranslationEngine.GATE_BINARY[number.coerceIn(1, 64)] ?: "111111"

    fun toggleLineBit(bitsBottomToTop: String, lineIndexOneBased: Int): String {
        val idx = (lineIndexOneBased - 1).coerceIn(0, 5)
        val chars = bitsBottomToTop.padEnd(6, '0').take(6).toCharArray()
        chars[idx] = if (chars[idx] == '1') '0' else '1'
        return String(chars)
    }

    fun buildReport(hexagramNumber: Int): YiJingStructuralReport {
        val num = hexagramNumber.coerceIn(1, 64)
        val bits = binaryForHexagram(num)
        val lowerBits = bits.substring(0, 3)
        val upperBits = bits.substring(3, 6)
        val lowerTrigram = TRIGRAMS.getValue(lowerBits)
        val upperTrigram = TRIGRAMS.getValue(upperBits)

        // Nuclear (Hu Gua): Lower = L2,L3,L4; Upper = L3,L4,L5
        val nuclearBits = bits.substring(1, 4) + bits.substring(2, 5)
        val oppositeBits = bits.map { if (it == '1') '0' else '1' }.joinToString("")
        val invertedBits = bits.reversed()

        val nuclearNum = BINARY_TO_GATE[nuclearBits] ?: num
        val oppositeNum = BINARY_TO_GATE[oppositeBits] ?: num
        val invertedNum = BINARY_TO_GATE[invertedBits] ?: num

        val shaoYong = bits.reversed().toInt(2)
        val interaction = wuXingRelation(lowerTrigram.wuXingElement, upperTrigram.wuXingElement)

        return YiJingStructuralReport(
            primary = metaForHexagram(num),
            binaryBottomToTop = bits,
            shaoYongIndex = shaoYong,
            lowerTrigram = lowerTrigram,
            upperTrigram = upperTrigram,
            wuXingInteraction = interaction,
            nuclearHexagram = metaForHexagram(nuclearNum),
            oppositeHexagram = metaForHexagram(oppositeNum),
            invertedHexagram = metaForHexagram(invertedNum),
            isSelfOpposite = (oppositeNum == num),
            isSelfInverted = (invertedNum == num),
            booleanInfo = AstrologyTranslationEngine.booleanInfoForGate(num),
            codonInfo = GeneticCodonCatalog.forGate(num),
            geneKey = GeneKeysEngine.keyForGate(num),
        )
    }

    private fun wuXingRelation(lower: String, upper: String): String {
        if (lower == upper) return "Same Element ($lower + $upper): Doubled resonance & reinforced elemental field."
        val generates = mapOf("Wood" to "Fire", "Fire" to "Earth", "Earth" to "Metal", "Metal" to "Water", "Water" to "Wood")
        val controls = mapOf("Wood" to "Earth", "Earth" to "Water", "Water" to "Fire", "Fire" to "Metal", "Metal" to "Wood")
        return when {
            generates[lower] == upper -> "Lower $lower nourishes Upper $upper (Generative Wu Xing cycle)."
            generates[upper] == lower -> "Upper $upper nourishes Lower $lower (Supportive descending flow)."
            controls[lower] == upper -> "Lower $lower regulates Upper $upper (Inner discipline shaping expression)."
            controls[upper] == lower -> "Upper $upper tempers Lower $lower (Creative tension calling for refinement)."
            else -> "$lower foundation meeting $upper horizon."
        }
    }
}
