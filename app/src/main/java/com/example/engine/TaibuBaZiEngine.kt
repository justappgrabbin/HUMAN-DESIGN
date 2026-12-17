package com.example.engine

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.floor

data class HeavenlyStemSpec(
    val index: Int,
    val hanzi: String,
    val pinyin: String,
    val element: String,
    val polarity: String,
)

data class EarthlyBranchSpec(
    val index: Int,
    val hanzi: String,
    val pinyin: String,
    val zodiacAnimal: String,
    val element: String,
    val timeWindow: String,
)

data class BaZiPillar(
    val pillarTitle: String, // Year, Month, Day, Hour
    val stem: HeavenlyStemSpec,
    val branch: EarthlyBranchSpec,
    val jiaZiIndex: Int, // 0..59
) {
    val hanziPair: String get() = "${stem.hanzi}${branch.hanzi}"
    val pinyinPair: String get() = "${stem.pinyin}-${branch.pinyin}"
}

data class WuXingShare(
    val element: String,
    val hanzi: String,
    val score: Double,
    val percentage: Int,
    val strengthLabel: String,
)

data class BaZiChartReport(
    val pillars: List<BaZiPillar>, // Year, Month, Day, Hour
    val dayMaster: HeavenlyStemSpec,
    val zodiacAnimal: String,
    val baZiSolarYear: Int,
    val wuXingShares: List<WuXingShare>,
    val strongestElement: WuXingShare,
    val weakestElement: WuXingShare,
    val elementalSummary: String,
)

data class MeihuaCastReport(
    val seedLabel: String,
    val upperTrigram: YiJingTrigram,
    val lowerTrigram: YiJingTrigram,
    val movingLine: Int, // 1..6
    val primaryHexagram: YiJingHexagramMeta,
    val nuclearHexagram: YiJingHexagramMeta,
    val transformedHexagram: YiJingHexagramMeta,
    val tiTrigram: YiJingTrigram, // Stationary Self
    val yongTrigram: YiJingTrigram, // Moving Circumstance
    val tiYongVerdict: String,
    val tiYongExplanation: String,
)

data class XiaoLiurenPalace(
    val index: Int, // 0..5
    val hanzi: String,
    val pinyin: String,
    val englishTitle: String,
    val element: String,
    val omenTier: String,
    val guidance: String,
)

data class XiaoLiurenReport(
    val stepNumbers: Triple<Int, Int, Int>,
    val monthPalace: XiaoLiurenPalace,
    val dayPalace: XiaoLiurenPalace,
    val finalPalace: XiaoLiurenPalace,
    val allPalaces: List<XiaoLiurenPalace>,
)

data class MajorArcanaCard(
    val number: Int, // 0..21
    val romanNumeral: String,
    val title: String,
    val correspondence: String,
    val uprightTheme: String,
    val contemplativePrompt: String,
)

/**
 * Chinese Metaphysics & Divination Engine inspired by hhszzzz/taibu:
 * - BaZi Four Pillars (八字四柱) with solar LiChun year & Five Tigers / Five Rats stem derivation
 * - Wu Xing Five Elements distribution
 * - Meihua Yishu (梅花易数 · Plum Blossom Numerology) with Ti/Yong element verdict
 * - Xiao Liuren (小六壬 · 6-Palace Finger Divination)
 * - 22 Major Arcana Archetype Draw
 */
object TaibuBaZiEngine {

    val STEMS: List<HeavenlyStemSpec> = listOf(
        HeavenlyStemSpec(0, "甲", "Jiǎ", "Wood", "Yang"),
        HeavenlyStemSpec(1, "乙", "Yǐ", "Wood", "Yin"),
        HeavenlyStemSpec(2, "丙", "Bǐng", "Fire", "Yang"),
        HeavenlyStemSpec(3, "丁", "Dīng", "Fire", "Yin"),
        HeavenlyStemSpec(4, "戊", "Wù", "Earth", "Yang"),
        HeavenlyStemSpec(5, "己", "Jǐ", "Earth", "Yin"),
        HeavenlyStemSpec(6, "庚", "Gēng", "Metal", "Yang"),
        HeavenlyStemSpec(7, "辛", "Xīn", "Metal", "Yin"),
        HeavenlyStemSpec(8, "壬", "Rén", "Water", "Yang"),
        HeavenlyStemSpec(9, "癸", "Guǐ", "Water", "Yin"),
    )

    val BRANCHES: List<EarthlyBranchSpec> = listOf(
        EarthlyBranchSpec(0, "子", "Zǐ", "Rat", "Water", "23:00–00:59"),
        EarthlyBranchSpec(1, "丑", "Chǒu", "Ox", "Earth", "01:00–02:59"),
        EarthlyBranchSpec(2, "寅", "Yín", "Tiger", "Wood", "03:00–04:59"),
        EarthlyBranchSpec(3, "卯", "Mǎo", "Rabbit", "Wood", "05:00–06:59"),
        EarthlyBranchSpec(4, "辰", "Chén", "Dragon", "Earth", "07:00–08:59"),
        EarthlyBranchSpec(5, "巳", "Sì", "Snake", "Fire", "09:00–10:59"),
        EarthlyBranchSpec(6, "午", "Wǔ", "Horse", "Fire", "11:00–12:59"),
        EarthlyBranchSpec(7, "未", "Wèi", "Goat", "Earth", "13:00–14:59"),
        EarthlyBranchSpec(8, "申", "Shēn", "Monkey", "Metal", "15:00–16:59"),
        EarthlyBranchSpec(9, "酉", "Yǒu", "Rooster", "Metal", "17:00–18:59"),
        EarthlyBranchSpec(10, "戌", "Xū", "Dog", "Earth", "19:00–20:59"),
        EarthlyBranchSpec(11, "亥", "Hài", "Pig", "Water", "21:00–22:59"),
    )

    // Pre-Heaven (Fuxi) 1..8 trigram bits (L1..L3 bottom-to-top)
    private val FUXI_BITS = listOf("111", "110", "101", "100", "011", "010", "001", "000")

    val XIAO_LIUREN_PALACES: List<XiaoLiurenPalace> = listOf(
        XiaoLiurenPalace(0, "大安", "Dà Ān", "Great Peace", "Wood", "Auspicious", "Steady foundation and peaceful timing; continue with patience and keep commitments simple."),
        XiaoLiurenPalace(1, "留連", "Liú Lián", "Lingering", "Earth", "Delayed", "Slowed momentum or ambiguity; avoid forcing closure—clarify details and wait for clear air."),
        XiaoLiurenPalace(2, "速喜", "Sù Xǐ", "Swift Joy", "Fire", "Very Auspicious", "Prompt breakthrough and welcome news arrive swiftly; act cleanly while the spark is fresh."),
        XiaoLiurenPalace(3, "赤口", "Chì Kǒu", "Red Mouth", "Metal", "Cautionary", "Friction, sharp words, or dispute risk; guard speech, double-check contracts, and de-escalate."),
        XiaoLiurenPalace(4, "小吉", "Xiǎo Jí", "Small Fortune", "Water", "Auspicious", "Helpful allies and harmonious exchange open the door; modest collaborative steps prosper."),
        XiaoLiurenPalace(5, "空亡", "Kōng Wáng", "Void / Empty", "Earth", "Reflective", "Unstable ground or missing pieces; pause external risk, review assumptions, and rest."),
    )

    val MAJOR_ARCANA: List<MajorArcanaCard> = listOf(
        MajorArcanaCard(0, "0", "The Fool", "Air · Uranus", "Fresh beginnings, unscripted trust, leap beyond habitual limits.", "Where can you step forward with beginner's curiosity rather than rehearsed fear?"),
        MajorArcanaCard(1, "I", "The Magician", "Air · Mercury", "Directed will, lucid skill, translating subtle intent into tangible craft.", "Which existing tools in your hands just need coherent focus right now?"),
        MajorArcanaCard(2, "II", "The High Priestess", "Water · Moon", "Quiet intuition, threshold stillness, listening beneath surface chatter.", "What truth becomes audible only when you stop trying to argue or explain?"),
        MajorArcanaCard(3, "III", "The Empress", "Earth · Venus", "Fertile abundance, embodied warmth, patient organic growth.", "How can you nourish your body and creative work gently without over-forcing?"),
        MajorArcanaCard(4, "IV", "The Emperor", "Fire · Aries", "Clear structure, sovereign boundaries, steady stewardship of responsibility.", "Where does loving structure protect your vitality from scattering?"),
        MajorArcanaCard(5, "V", "The Hierophant", "Earth · Taurus", "Living lineage, shared wisdom, bridging timeless teaching and practice.", "Which principles remain genuinely sacred to you beyond borrowed rules?"),
        MajorArcanaCard(6, "VI", "The Lovers", "Air · Gemini", "Conscious alignment, honest resonance, choosing from whole-hearted truth.", "Does this choice honour both authenticity and genuine mutuality?"),
        MajorArcanaCard(7, "VII", "The Chariot", "Water · Cancer", "Disciplined momentum, harnessing opposing drives toward one clear course.", "How can you steer strong feelings into steady forward traction?"),
        MajorArcanaCard(8, "VIII", "Strength", "Fire · Leo", "Gentle courage, patient heart-presence calming raw instinct.", "What opens when you meet intensity with warmth instead of force?"),
        MajorArcanaCard(9, "IX", "The Hermit", "Earth · Virgo", "Inner lantern, restorative solitude, refining discernment away from noise.", "What clarity awaits in one uncluttered hour of quiet reflection?"),
        MajorArcanaCard(10, "X", "Wheel of Fortune", "Fire · Jupiter", "Turning cycles, synchronicity, graceful adaptation to larger tides.", "What shift in timing is inviting your cooperation rather than resistance?"),
        MajorArcanaCard(11, "XI", "Justice", "Air · Libra", "Clean equilibrium, honest accounting, cause and effect balanced in daylight.", "If you weighed every side fairly today, what adjustment is obvious?"),
        MajorArcanaCard(12, "XII", "The Hanged One", "Water · Neptune", "Inverted perspective, wise pause, letting go of stale control.", "What new meaning appears when you stop pushing and look from upside-down?"),
        MajorArcanaCard(13, "XIII", "Transformation", "Water · Scorpio", "Clean shedding of completed cycles so living energy renews.", "What old chapter is already finished and ready for dignified release?"),
        MajorArcanaCard(14, "XIV", "Temperance", "Fire · Sagittarius", "Alchemical synthesis, patient blending of contrasts into golden measure.", "Where can two opposite needs be harmonized through unhurried pacing?"),
        MajorArcanaCard(15, "XV", "The Shadow Bind", "Earth · Capricorn", "Exposing hidden attachments, reclaiming energy lost to compulsion.", "Which limiting narrative loses power the moment you name it openly?"),
        MajorArcanaCard(16, "XVI", "The Tower", "Fire · Mars", "Sudden clearing of brittle structures so honest sky enters.", "What truth is breaking through an arrangement that had grown too tight?"),
        MajorArcanaCard(17, "XVII", "The Star", "Air · Aquarius", "Quiet renewal, serene hope, pouring clarity back into the collective stream.", "How does generosity flow naturally when you trust your deeper horizon?"),
        MajorArcanaCard(18, "XVIII", "The Moon", "Water · Pisces", "Twilight intuition, navigating mist step by step without panic.", "When the full map isn't lit yet, what is the very next sincere step?"),
        MajorArcanaCard(19, "XIX", "The Sun", "Fire · Sun", "Wholehearted radiance, uncomplicated joy, warm clarity shared freely.", "What brings effortless daylight vitality when you drop self-consciousness?"),
        MajorArcanaCard(20, "XX", "Awakening", "Fire · Pluto", "Resonant call, integration of past chapters into mature purpose.", "What larger calling has been quietly ripening beneath your recent experience?"),
        MajorArcanaCard(21, "XXI", "The World", "Earth · Saturn", "Coherent completion, danced wholeness, standing at the threshold of a new spiral.", "What mastery or milestone deserves conscious celebration before beginning anew?"),
    )

    fun calculateBaZiChart(chart: CalculatedChart): BaZiChartReport {
        val tropSunLon = chart.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }?.lonDeg ?: 0.0
        val birthDate = runCatching { LocalDate.parse(chart.input.birthDate) }.getOrElse { LocalDate.of(1990, 1, 1) }
        val birthTime = runCatching { LocalTime.parse(chart.input.birthTime) }.getOrElse { LocalTime.NOON }

        // 1. Year Pillar (LiChun at 315° Tropical Sun marks BaZi Solar Year boundary)
        val baZiYear = if (birthDate.monthValue <= 2 && tropSunLon in 240.0..314.999999) {
            birthDate.year - 1
        } else {
            birthDate.year
        }
        val yearJiaZi = ((baZiYear - 4) % 60 + 60) % 60
        val yearStemIdx = yearJiaZi % 10
        val yearBranchIdx = yearJiaZi % 12
        val yearPillar = BaZiPillar("Year", STEMS[yearStemIdx], BRANCHES[yearBranchIdx], yearJiaZi)

        // 2. Month Pillar (12 Jie Solar Terms spaced 30° from 315° = Yin Month)
        val solarMonthStep = floor(EphemerisEngine.mod360(tropSunLon - 315.0) / 30.0).toInt().coerceIn(0, 11)
        val monthBranchIdx = (2 + solarMonthStep) % 12
        val yinBaseStem = ((yearStemIdx % 5) * 2 + 2) % 10
        val monthStemIdx = (yinBaseStem + solarMonthStep) % 10
        val monthJiaZi = findJiaZi(monthStemIdx, monthBranchIdx)
        val monthPillar = BaZiPillar("Month", STEMS[monthStemIdx], BRANCHES[monthBranchIdx], monthJiaZi)

        // 3. Day Pillar (Anchored exact: 2000-01-01 = Wu-Wu index 54; JD midnight = 2451545)
        // Standard late-Zi adjustment (23:00-23:59 steps into next solar day stem-branch cycle)
        val civilDateForDay = if (birthTime.hour >= 23) birthDate.plusDays(1) else birthDate
        val jdMidnight = floor(
            EphemerisEngine.julianDayUt(
                civilDateForDay.year,
                civilDateForDay.monthValue,
                civilDateForDay.dayOfMonth,
                12,
                0,
            ) + 0.5
        ).toInt()
        val dayJiaZi = ((jdMidnight + 49) % 60 + 60) % 60
        val dayStemIdx = dayJiaZi % 10
        val dayBranchIdx = dayJiaZi % 12
        val dayPillar = BaZiPillar("Day", STEMS[dayStemIdx], BRANCHES[dayBranchIdx], dayJiaZi)

        // 4. Hour Pillar (Shichen 2h branch + Five Rats stem derivation)
        val hourBranchIdx = ((birthTime.hour + 1) / 2) % 12
        val ziBaseStem = (dayStemIdx % 5) * 2
        val hourStemIdx = (ziBaseStem + hourBranchIdx) % 10
        val hourJiaZi = findJiaZi(hourStemIdx, hourBranchIdx)
        val hourPillar = BaZiPillar("Hour", STEMS[hourStemIdx], BRANCHES[hourBranchIdx], hourJiaZi)

        val pillars = listOf(yearPillar, monthPillar, dayPillar, hourPillar)
        val dayMaster = dayPillar.stem

        // Wu Xing elemental balance across stems (weight 1.2) and branches (weight 1.0)
        val scores = linkedMapOf("Wood" to 0.0, "Fire" to 0.0, "Earth" to 0.0, "Metal" to 0.0, "Water" to 0.0)
        pillars.forEach { p ->
            scores[p.stem.element] = (scores[p.stem.element] ?: 0.0) + 1.2
            scores[p.branch.element] = (scores[p.branch.element] ?: 0.0) + 1.0
        }
        val totalScore = scores.values.sum().coerceAtLeast(1.0)
        val hanziMap = mapOf("Wood" to "木", "Fire" to "火", "Earth" to "土", "Metal" to "金", "Water" to "水")
        val shares = scores.entries.map { (el, sc) ->
            val pct = ((sc / totalScore) * 100.0).toInt()
            val label = when {
                pct >= 28 -> "Abundant"
                pct >= 14 -> "Balanced"
                pct > 0 -> "Light"
                else -> "Absent"
            }
            WuXingShare(el, hanziMap.getValue(el), sc, pct, label)
        }
        val strongest = shares.maxBy { it.score }
        val weakest = shares.minBy { it.score }

        val summary = "Day Master ${dayMaster.hanzi} (${dayMaster.pinyin}, ${dayMaster.polarity} ${dayMaster.element}) " +
            "anchored by ${strongest.element} (${strongest.percentage}%) with ${weakest.element} (${weakest.percentage}%) as the balancing resource."

        return BaZiChartReport(
            pillars = pillars,
            dayMaster = dayMaster,
            zodiacAnimal = yearPillar.branch.zodiacAnimal,
            baZiSolarYear = baZiYear,
            wuXingShares = shares,
            strongestElement = strongest,
            weakestElement = weakest,
            elementalSummary = summary,
        )
    }

    private fun findJiaZi(stemIdx: Int, branchIdx: Int): Int {
        for (i in 0 until 60) {
            if (i % 10 == stemIdx && i % 12 == branchIdx) return i
        }
        return 0
    }

    fun castMeihuaYishu(
        upperSeed: Int,
        lowerSeed: Int,
        hourSeed: Int,
        seedLabel: String = "Manual Seed ($upperSeed, $lowerSeed, $hourSeed)",
    ): MeihuaCastReport {
        val uIdx = ((upperSeed - 1) % 8 + 8) % 8
        val lIdx = ((lowerSeed - 1) % 8 + 8) % 8
        val upperTri = YiJingEngine.TRIGRAMS.getValue(FUXI_BITS[uIdx])
        val lowerTri = YiJingEngine.TRIGRAMS.getValue(FUXI_BITS[lIdx])

        val movingLine = ((upperSeed + lowerSeed + hourSeed - 1) % 6 + 6) % 6 + 1
        val primaryBits = lowerTri.bits + upperTri.bits // L1..L6 bottom-to-top
        val primaryMeta = YiJingEngine.hexagramForBits(primaryBits)

        val nuclearBits = primaryBits.substring(1, 4) + primaryBits.substring(2, 5)
        val nuclearMeta = YiJingEngine.hexagramForBits(nuclearBits)

        val transformedBits = YiJingEngine.toggleLineBit(primaryBits, movingLine)
        val transformedMeta = YiJingEngine.hexagramForBits(transformedBits)

        // Ti = stationary trigram; Yong = trigram containing movingLine
        val (tiTri, yongTri) = if (movingLine <= 3) {
            upperTri to lowerTri
        } else {
            lowerTri to upperTri
        }

        val (verdict, explanation) = evaluateTiYong(tiTri.wuXingElement, yongTri.wuXingElement)
        return MeihuaCastReport(
            seedLabel = seedLabel,
            upperTrigram = upperTri,
            lowerTrigram = lowerTri,
            movingLine = movingLine,
            primaryHexagram = primaryMeta,
            nuclearHexagram = nuclearMeta,
            transformedHexagram = transformedMeta,
            tiTrigram = tiTri,
            yongTrigram = yongTri,
            tiYongVerdict = verdict,
            tiYongExplanation = explanation,
        )
    }

    private fun evaluateTiYong(ti: String, yong: String): Pair<String, String> {
        val generates = mapOf("Wood" to "Fire", "Fire" to "Earth", "Earth" to "Metal", "Metal" to "Water", "Water" to "Wood")
        val controls = mapOf("Wood" to "Earth", "Earth" to "Water", "Water" to "Fire", "Fire" to "Metal", "Metal" to "Wood")
        return when {
            ti == yong -> "Bi He (Harmonious Resonance)" to "Self Ti ($ti) equals Situation Yong ($yong) — cooperative conditions & steady allies."
            generates[yong] == ti -> "Da Ji (Great Auspice)" to "Situation Yong ($yong) nourishes Self Ti ($ti) — supportive external tide brings ease."
            controls[ti] == yong -> "Xiao Ji (Achievable Effort)" to "Self Ti ($ti) regulates Situation Yong ($yong) — disciplined action secures results."
            generates[ti] == yong -> "Xie Qi (Energy Outflow)" to "Self Ti ($ti) feeds Situation Yong ($yong) — watch pacing so generosity doesn't over-expend."
            controls[yong] == ti -> "Ke Ti (Cautionary Friction)" to "Situation Yong ($yong) presses Self Ti ($ti) — hold boundaries and wait for clearer timing."
            else -> "Balanced" to "$ti self facing $yong circumstances."
        }
    }

    fun castXiaoLiuren(monthNum: Int, dayNum: Int, hourNum: Int): XiaoLiurenReport {
        val m = monthNum.coerceAtLeast(1)
        val d = dayNum.coerceAtLeast(1)
        val h = hourNum.coerceAtLeast(1)
        val i1 = (m - 1) % 6
        val i2 = (i1 + d - 1) % 6
        val i3 = (i2 + h - 1) % 6
        return XiaoLiurenReport(
            stepNumbers = Triple(m, d, h),
            monthPalace = XIAO_LIUREN_PALACES[i1],
            dayPalace = XIAO_LIUREN_PALACES[i2],
            finalPalace = XIAO_LIUREN_PALACES[i3],
            allPalaces = XIAO_LIUREN_PALACES,
        )
    }

    fun drawMajorArcana(chart: CalculatedChart, dayOffset: Int = 0): MajorArcanaCard {
        val date = LocalDate.now().plusDays(dayOffset.toLong())
        val pSunGate = chart.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: 1
        val dSunGate = chart.designActivations.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: 1
        val seed = (date.year * 31 + date.dayOfYear * 7 + pSunGate * 3 + dSunGate) % MAJOR_ARCANA.size
        return MAJOR_ARCANA[(seed + MAJOR_ARCANA.size) % MAJOR_ARCANA.size]
    }
}
