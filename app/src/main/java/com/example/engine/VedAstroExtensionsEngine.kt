package com.example.engine

import android.content.Context
import kotlin.math.abs
import kotlin.math.floor

data class MuhurthaWindow(
    val name: String,
    val timeWindow: String,
    val quality: String,
    val guidance: String,
)

data class PanchangaReport(
    val varaName: String,
    val varaLord: String,
    val tithiNumber: Int, // 1..30
    val paksha: String,
    val tithiName: String,
    val tithiClass: String,
    val nakshatraName: String,
    val nakshatraLord: String,
    val nakshatraPada: Int,
    val yogaName: String,
    val yogaQuality: String,
    val karanaName: String,
    val moonRashi: String,
    val sunRashi: String,
    val muhurthaWindows: List<MuhurthaWindow>,
)

data class SignBinduEntry(
    val rashiIndex: Int, // 0..11 (Aries..Pisces)
    val rashiName: String,
    val rashiShort: String,
    val savBindus: Int,
    val bhinnaBreakdown: Map<String, Int>,
    val strengthLabel: String,
)

data class AshtakavargaReport(
    val entries: List<SignBinduEntry>,
    val totalSavBindus: Int, // Classical Parasara total = 337
    val strongestRashi: SignBinduEntry,
    val lightestRashi: SignBinduEntry,
    val grahaTotals: Map<String, Int>,
)

data class KootaScoreItem(
    val name: String,
    val sanskritConcept: String,
    val score: Double,
    val maxScore: Double,
    val personAPillar: String,
    val personBPillar: String,
    val verdict: String,
)

data class AshtakootaMatchReport(
    val personAName: String,
    val personBName: String,
    val personAMoon: String,
    val personBMoon: String,
    val kootas: List<KootaScoreItem>,
    val totalScore: Double,
    val maxTotalScore: Double,
    val tierLabel: String,
    val manglikNoteA: String,
    val manglikNoteB: String,
    val doshaSummary: String,
)

/**
 * Vedic Jyotish Calculation Engine inspired by VedAstro (VedAstro.org).
 * Implements deterministic 5-Limb Panchanga + Muhurtha windows, Parasara Sarva Ashtakavarga
 * (exact 337-Bindu matrix), and Ashtakoota 36-Point Kundli Matching.
 */
object VedAstroExtensionsEngine {

    private val RASHI_NAMES = listOf(
        "Mesha (Aries)", "Vrishabha (Taurus)", "Mithuna (Gemini)", "Karka (Cancer)",
        "Simha (Leo)", "Kanya (Virgo)", "Tula (Libra)", "Vrishchika (Scorpio)",
        "Dhanu (Sagittarius)", "Makara (Capricorn)", "Kumbha (Aquarius)", "Meena (Pisces)",
    )
    private val RASHI_SHORT = listOf("Ari", "Tau", "Gem", "Can", "Leo", "Vir", "Lib", "Sco", "Sag", "Cap", "Aqu", "Pis")
    private val RASHI_LORDS = listOf("Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter")

    private val VARA_LORDS = listOf(
        "Ravivara (Sunday)" to "Sun",
        "Somavara (Monday)" to "Moon",
        "Mangalavara (Tuesday)" to "Mars",
        "Budhavara (Wednesday)" to "Mercury",
        "Guruvara (Thursday)" to "Jupiter",
        "Shukravara (Friday)" to "Venus",
        "Shanivara (Saturday)" to "Saturn",
    )

    private val RAHU_KAAL_BY_DAY = listOf(
        "16:30 – 18:00", // Sun
        "07:30 – 09:00", // Mon
        "15:00 – 16:30", // Tue
        "12:00 – 13:30", // Wed
        "13:30 – 15:00", // Thu
        "10:30 – 12:00", // Fri
        "09:00 – 10:30", // Sat
    )

    private val TITHI_NAMES = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima",
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Amavasya",
    )

    private val YOGA_NAMES = listOf(
        "Vishkambha" to "Mixed / Watchful",
        "Preeti" to "Auspicious (Fondness)",
        "Ayushman" to "Auspicious (Vitality)",
        "Saubhagya" to "Auspicious (Fortune)",
        "Shobhana" to "Auspicious (Splendor)",
        "Atiganda" to "Challenging (Obstacle)",
        "Sukarma" to "Auspicious (Right Action)",
        "Dhriti" to "Auspicious (Steadiness)",
        "Shoola" to "Sensitive (Sharp)",
        "Ganda" to "Challenging (Knot)",
        "Vriddhi" to "Auspicious (Growth)",
        "Dhruva" to "Auspicious (Fixed)",
        "Vyaghata" to "Sensitive (Tension)",
        "Harshana" to "Auspicious (Joy)",
        "Vajra" to "Mixed (Decisive)",
        "Siddhi" to "Auspicious (Attainment)",
        "Vyatipata" to "Reflective (Pause)",
        "Variyan" to "Auspicious (Comfort)",
        "Parigha" to "Sensitive (Boundary)",
        "Shiva" to "Auspicious (Grace)",
        "Siddha" to "Auspicious (Accomplishment)",
        "Sadhya" to "Auspicious (Skillful)",
        "Shubha" to "Auspicious (Radiant)",
        "Shukla" to "Auspicious (Luminous)",
        "Brahma" to "Auspicious (Creative)",
        "Indra" to "Auspicious (Leadership)",
        "Vaidhriti" to "Reflective (Solitude)",
    )

    private val NAK_NAMES = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha",
        "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati",
    )

    private val NAK_LORDS = listOf(
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury",
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury",
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury",
    )

    // Parashari Ashtakavarga benefic houses (1-based from each reference donor sign)
    // Donors: Sun, Moon, Mars, Merc, Jup, Ven, Sat, Lagna
    private val ASHTAKA_RULES: Map<String, Map<String, IntArray>> = mapOf(
        "Sun" to mapOf(
            "Sun" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "Moon" to intArrayOf(3, 6, 10, 11),
            "Mars" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "Mercury" to intArrayOf(3, 5, 6, 9, 10, 11, 12),
            "Jupiter" to intArrayOf(5, 6, 9, 11),
            "Venus" to intArrayOf(6, 7, 12),
            "Saturn" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "Lagna" to intArrayOf(3, 4, 6, 10, 11, 12),
        ),
        "Moon" to mapOf(
            "Sun" to intArrayOf(3, 6, 7, 8, 10, 11),
            "Moon" to intArrayOf(1, 3, 6, 7, 10, 11),
            "Mars" to intArrayOf(2, 3, 5, 6, 9, 10, 11),
            "Mercury" to intArrayOf(1, 3, 4, 5, 7, 8, 10, 11),
            "Jupiter" to intArrayOf(1, 4, 7, 8, 10, 11, 12),
            "Venus" to intArrayOf(3, 4, 5, 7, 9, 10, 11),
            "Saturn" to intArrayOf(3, 5, 6, 11),
            "Lagna" to intArrayOf(3, 6, 10, 11),
        ),
        "Mars" to mapOf(
            "Sun" to intArrayOf(3, 5, 6, 10, 11),
            "Moon" to intArrayOf(3, 6, 11),
            "Mars" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "Mercury" to intArrayOf(3, 5, 6, 11),
            "Jupiter" to intArrayOf(6, 10, 11, 12),
            "Venus" to intArrayOf(6, 8, 11, 12),
            "Saturn" to intArrayOf(1, 4, 7, 8, 9, 10, 11),
            "Lagna" to intArrayOf(1, 3, 6, 10, 11),
        ),
        "Mercury" to mapOf(
            "Sun" to intArrayOf(5, 6, 9, 11, 12),
            "Moon" to intArrayOf(2, 4, 6, 8, 10, 11),
            "Mars" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "Mercury" to intArrayOf(1, 3, 5, 6, 9, 10, 11, 12),
            "Jupiter" to intArrayOf(6, 8, 11, 12),
            "Venus" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11),
            "Saturn" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "Lagna" to intArrayOf(1, 2, 4, 6, 8, 10, 11),
        ),
        "Jupiter" to mapOf(
            "Sun" to intArrayOf(1, 2, 3, 4, 7, 8, 9, 10, 11),
            "Moon" to intArrayOf(2, 5, 7, 9, 11),
            "Mars" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "Mercury" to intArrayOf(1, 2, 4, 5, 6, 9, 10, 11),
            "Jupiter" to intArrayOf(1, 2, 3, 4, 7, 8, 10, 11),
            "Venus" to intArrayOf(2, 5, 6, 9, 10, 11),
            "Saturn" to intArrayOf(3, 5, 6, 12),
            "Lagna" to intArrayOf(1, 2, 4, 5, 6, 7, 9, 10, 11),
        ),
        "Venus" to mapOf(
            "Sun" to intArrayOf(8, 11, 12),
            "Moon" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11, 12),
            "Mars" to intArrayOf(3, 5, 6, 9, 11, 12),
            "Mercury" to intArrayOf(3, 5, 6, 9, 11),
            "Jupiter" to intArrayOf(5, 8, 9, 10, 11),
            "Venus" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 10, 11),
            "Saturn" to intArrayOf(3, 4, 5, 8, 9, 10, 11),
            "Lagna" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11),
        ),
        "Saturn" to mapOf(
            "Sun" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "Moon" to intArrayOf(3, 6, 11),
            "Mars" to intArrayOf(3, 5, 6, 10, 11, 12),
            "Mercury" to intArrayOf(6, 8, 9, 10, 11, 12),
            "Jupiter" to intArrayOf(5, 6, 11, 12),
            "Venus" to intArrayOf(6, 11, 12),
            "Saturn" to intArrayOf(3, 5, 6, 11),
            "Lagna" to intArrayOf(1, 3, 4, 6, 10, 11),
        ),
    )

    // 27 Nakshatra attributes for Ashtakoota: Gana (0=Deva,1=Manushya,2=Rakshasa), Nadi (0=Aadi,1=Madhya,2=Antya), Yoni (0..13)
    private val NAK_GANA = intArrayOf(
        0, 1, 2, 1, 0, 1, 0, 0, 2,
        2, 1, 1, 0, 2, 0, 2, 0, 2,
        2, 1, 1, 0, 2, 2, 1, 1, 0,
    )
    private val NAK_NADI = intArrayOf(
        0, 1, 2, 2, 1, 0, 0, 1, 2,
        0, 1, 2, 2, 1, 0, 0, 1, 2,
        0, 1, 2, 2, 1, 0, 0, 1, 2,
    )
    private val NAK_YONI = intArrayOf(
        0, 1, 2, 3, 3, 4, 5, 2, 5,
        6, 6, 7, 8, 9, 8, 9, 10, 10,
        4, 11, 12, 11, 13, 0, 13, 7, 1,
    )
    private val YONI_NAMES = listOf(
        "Ashwa (Horse)", "Gaja (Elephant)", "Mesha (Sheep)", "Sarpa (Serpent)",
        "Shwana (Dog)", "Marjara (Cat)", "Mushaka (Rat)", "Gau (Cow)",
        "Mahisha (Buffalo)", "Vyaghra (Tiger)", "Mriga (Deer)", "Vanara (Monkey)",
        "Nakula (Mongoose)", "Simha (Lion)",
    )
    // Enemy Yoni pairs (score 0); same=4; friendly=3; neutral=2
    private val YONI_ENEMIES = setOf(
        0 to 8, 8 to 0, 1 to 13, 13 to 1, 2 to 11, 11 to 2,
        3 to 12, 12 to 3, 4 to 10, 10 to 4, 5 to 6, 6 to 5, 7 to 9, 9 to 7,
    )

    // Planetary friendship table (0=Friend, 1=Neutral, 2=Enemy)
    private val PLANET_KEYS = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")
    private val FRIENDSHIP_TABLE: Map<String, Map<String, Int>> = mapOf(
        "Sun" to mapOf("Sun" to 0, "Moon" to 0, "Mars" to 0, "Mercury" to 1, "Jupiter" to 0, "Venus" to 2, "Saturn" to 2),
        "Moon" to mapOf("Sun" to 0, "Moon" to 0, "Mars" to 1, "Mercury" to 0, "Jupiter" to 1, "Venus" to 1, "Saturn" to 1),
        "Mars" to mapOf("Sun" to 0, "Moon" to 0, "Mars" to 0, "Mercury" to 2, "Jupiter" to 0, "Venus" to 1, "Saturn" to 1),
        "Mercury" to mapOf("Sun" to 0, "Moon" to 2, "Mars" to 1, "Mercury" to 0, "Jupiter" to 1, "Venus" to 0, "Saturn" to 1),
        "Jupiter" to mapOf("Sun" to 0, "Moon" to 0, "Mars" to 0, "Mercury" to 2, "Jupiter" to 0, "Venus" to 2, "Saturn" to 1),
        "Venus" to mapOf("Sun" to 2, "Moon" to 2, "Mars" to 1, "Mercury" to 0, "Jupiter" to 1, "Venus" to 0, "Saturn" to 0),
        "Saturn" to mapOf("Sun" to 2, "Moon" to 2, "Mars" to 2, "Mercury" to 0, "Jupiter" to 1, "Venus" to 0, "Saturn" to 0),
    )

    fun calculatePanchanga(
        jyotish: JyotishComparisonReport,
        jdUt: Double,
        utcOffsetMinutes: Int = 0,
    ): PanchangaReport {
        val sunSid = jyotish.placements.firstOrNull { it.name == "Sun" }?.lahiriLonDeg ?: 0.0
        val moonSid = jyotish.placements.firstOrNull { it.name == "Moon" }?.lahiriLonDeg ?: 0.0

        // Local weekday: JD 0.5 at noon Jan 1 4713 BC was Monday (dayOfWeek = 1 in Sun=0..Sat=6).
        val localJd = jdUt + (utcOffsetMinutes / 1440.0)
        val dayIdx = (floor(localJd + 1.5).toInt() % 7 + 7) % 7
        val (varaName, varaLord) = VARA_LORDS[dayIdx]

        // 1. Tithi (1..30)
        val lunarSunDiff = EphemerisEngine.mod360(moonSid - sunSid)
        val tithiIdx = floor(lunarSunDiff / 12.0).toInt().coerceIn(0, 29)
        val tithiNumber = tithiIdx + 1
        val paksha = if (tithiNumber <= 15) "Shukla Paksha (Waxing)" else "Krishna Paksha (Waning)"
        val tithiClass = when ((tithiNumber - 1) % 5) {
            0 -> "Nanda (Joy & Initiation)"
            1 -> "Bhadra (Stability & Study)"
            2 -> "Jaya (Victory & Action)"
            3 -> "Rikta (Clearing & Letting Go)"
            else -> "Poorna (Completion & Abundance)"
        }

        // 2. Nakshatra
        val nakSpan = 360.0 / 27.0
        val nakIdx = floor(moonSid / nakSpan).toInt().coerceIn(0, 26)
        val pada = floor(((moonSid - nakIdx * nakSpan) / (nakSpan / 4.0))).toInt().coerceIn(0, 3) + 1

        // 3. Yoga
        val sumLon = EphemerisEngine.mod360(sunSid + moonSid)
        val yogaIdx = floor(sumLon / nakSpan).toInt().coerceIn(0, 26)
        val (yogaName, yogaQuality) = YOGA_NAMES[yogaIdx]

        // 4. Karana (half-Tithi, 0..59)
        val karanaHalfIdx = floor(lunarSunDiff / 6.0).toInt().coerceIn(0, 59)
        val movableKaranas = listOf("Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti (Bhadra)")
        val karanaName = when (karanaHalfIdx) {
            0 -> "Kimstughna (Fixed)"
            57 -> "Shakuni (Fixed)"
            58 -> "Chatushpada (Fixed)"
            59 -> "Naga (Fixed)"
            else -> movableKaranas[(karanaHalfIdx - 1) % 7]
        }

        val sunRashi = RASHI_NAMES[floor(sunSid / 30.0).toInt().coerceIn(0, 11)]
        val moonRashi = RASHI_NAMES[floor(moonSid / 30.0).toInt().coerceIn(0, 11)]

        val muhurthas = listOf(
            MuhurthaWindow(
                name = "Brahma Muhurtha",
                timeWindow = "04:24 – 05:12 (Pre-Dawn)",
                quality = "Sattvic Contemplation",
                guidance = "Ideal window for meditation, scripture, subtle study, and clear intention.",
            ),
            MuhurthaWindow(
                name = "Abhijit Muhurtha",
                timeWindow = "11:36 – 12:24 (Solar Noon)",
                quality = if (dayIdx == 3) "Mixed (Wednesday overlap)" else "Vijayasri (Auspicious Peak)",
                guidance = "Midday triumph window traditionally favored for beginning important ventures.",
            ),
            MuhurthaWindow(
                name = "Rahu Kaal",
                timeWindow = RAHU_KAAL_BY_DAY[dayIdx],
                quality = "Cautionary / Non-Routine Pause",
                guidance = "Avoid forcing major new contracts during ${varaName.substringBefore(" ")}'s Rahu Kaal; favor routine or inner work.",
            ),
        )

        return PanchangaReport(
            varaName = varaName,
            varaLord = varaLord,
            tithiNumber = tithiNumber,
            paksha = paksha,
            tithiName = TITHI_NAMES[tithiIdx],
            tithiClass = tithiClass,
            nakshatraName = NAK_NAMES[nakIdx],
            nakshatraLord = NAK_LORDS[nakIdx],
            nakshatraPada = pada,
            yogaName = yogaName,
            yogaQuality = yogaQuality,
            karanaName = karanaName,
            moonRashi = moonRashi,
            sunRashi = sunRashi,
            muhurthaWindows = muhurthas,
        )
    }

    fun calculateAshtakavarga(jyotish: JyotishComparisonReport): AshtakavargaReport {
        val ascSignIdx = floor(jyotish.siderealAscDeg / 30.0).toInt().coerceIn(0, 11)
        val donorSignIdx = mutableMapOf("Lagna" to ascSignIdx)
        listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn").forEach { g ->
            val lon = jyotish.placements.firstOrNull { it.name == g }?.lahiriLonDeg ?: 0.0
            donorSignIdx[g] = floor(lon / 30.0).toInt().coerceIn(0, 11)
        }

        // Compute 7x12 Bhinna Ashtakavarga matrices
        val bhinnaByGraha: Map<String, IntArray> = ASHTAKA_RULES.mapValues { (_, rules) ->
            val arr = IntArray(12)
            rules.forEach { (donor, offsets) ->
                val baseSign = donorSignIdx[donor] ?: 0
                offsets.forEach { houseOffset ->
                    val targetSign = (baseSign + houseOffset - 1) % 12
                    arr[targetSign] += 1
                }
            }
            arr
        }

        val entries = (0 until 12).map { rIdx ->
            val breakdown = linkedMapOf<String, Int>()
            var sum = 0
            bhinnaByGraha.forEach { (graha, arr) ->
                breakdown[graha] = arr[rIdx]
                sum += arr[rIdx]
            }
            val strength = when {
                sum >= 30 -> "Strong (≥30)"
                sum >= 25 -> "Balanced (25–29)"
                else -> "Sensitive (<25)"
            }
            SignBinduEntry(
                rashiIndex = rIdx,
                rashiName = RASHI_NAMES[rIdx],
                rashiShort = RASHI_SHORT[rIdx],
                savBindus = sum,
                bhinnaBreakdown = breakdown,
                strengthLabel = strength,
            )
        }

        val grahaTotals = bhinnaByGraha.mapValues { (_, arr) -> arr.sum() }
        return AshtakavargaReport(
            entries = entries,
            totalSavBindus = entries.sumOf { it.savBindus },
            strongestRashi = entries.maxBy { it.savBindus },
            lightestRashi = entries.minBy { it.savBindus },
            grahaTotals = grahaTotals,
        )
    }

    fun calculateAshtakootaMatch(
        chartA: CalculatedChart,
        chartB: CalculatedChart,
        context: Context? = null,
    ): AshtakootaMatchReport {
        val jA = AstrologyEngine.calculateJyotishComparison(chartA, context = context)
        val jB = AstrologyEngine.calculateJyotishComparison(chartB, context = context)
        val moonA = jA.placements.firstOrNull { it.name == "Moon" }?.lahiriLonDeg ?: 0.0
        val moonB = jB.placements.firstOrNull { it.name == "Moon" }?.lahiriLonDeg ?: 0.0

        val rashiA = floor(moonA / 30.0).toInt().coerceIn(0, 11)
        val rashiB = floor(moonB / 30.0).toInt().coerceIn(0, 11)
        val span = 360.0 / 27.0
        val nakA = floor(moonA / span).toInt().coerceIn(0, 26)
        val nakB = floor(moonB / span).toInt().coerceIn(0, 26)

        // 1. Varna (1 pt): Water=Brahmin(3), Fire=Kshatriya(2), Earth=Vaishya(1), Air=Shudra(0)
        fun varnaRank(r: Int) = when (r % 4) {
            3 -> 3 // Cancer/Scorpio/Pisces -> Water
            0 -> 2 // Aries/Leo/Sag -> Fire
            1 -> 1 // Taurus/Virgo/Cap -> Earth
            else -> 0 // Gemini/Libra/Aquarius -> Air
        }
        val varnaNames = listOf("Shudra (Service)", "Vaishya (Craft)", "Kshatriya (Leadership)", "Brahmin (Contemplative)")
        val vA = varnaRank(rashiA)
        val vB = varnaRank(rashiB)
        val varnaPts = if (vA == vB || abs(vA - vB) <= 1) 1.0 else 0.5

        // 2. Vashya (2 pts): Sign magnetic affinity
        fun vashyaGroup(r: Int) = when (r) {
            2, 5, 6, 8, 10 -> "Dwipada (Human)"
            0, 1, 9 -> "Chatushpada (Quadruped)"
            3, 11 -> "Jalachara (Aquatic)"
            4 -> "Vanachara (Feline)"
            else -> "Keeta (Scorpio)"
        }
        val vgA = vashyaGroup(rashiA)
        val vgB = vashyaGroup(rashiB)
        val vashyaPts = when {
            rashiA == rashiB || vgA == vgB -> 2.0
            vgA == "Dwipada (Human)" && vgB == "Jalachara (Aquatic)" -> 1.0
            vgB == "Dwipada (Human)" && vgA == "Jalachara (Aquatic)" -> 1.0
            else -> 0.5
        }

        // 3. Tara (3 pts): 9-star cycle distance both directions
        val stepAB = ((nakB - nakA + 27) % 27) % 9 + 1
        val stepBA = ((nakA - nakB + 27) % 27) % 9 + 1
        val inauspiciousTaras = setOf(3, 5, 7)
        val aOk = stepAB !in inauspiciousTaras
        val bOk = stepBA !in inauspiciousTaras
        val taraPts = when {
            aOk && bOk -> 3.0
            aOk || bOk -> 1.5
            else -> 0.0
        }

        // 4. Yoni (4 pts)
        val yA = NAK_YONI[nakA]
        val yB = NAK_YONI[nakB]
        val yoniPts = when {
            yA == yB -> 4.0
            (yA to yB) in YONI_ENEMIES -> 0.0
            (yA % 3 == yB % 3) -> 3.0
            else -> 2.0
        }

        // 5. Graha Maitri (5 pts)
        val lA = RASHI_LORDS[rashiA]
        val lB = RASHI_LORDS[rashiB]
        val fAB = FRIENDSHIP_TABLE[lA]?.get(lB) ?: 1
        val fBA = FRIENDSHIP_TABLE[lB]?.get(lA) ?: 1
        val maitriPts = when {
            lA == lB || (fAB == 0 && fBA == 0) -> 5.0
            (fAB == 0 && fBA == 1) || (fAB == 1 && fBA == 0) -> 4.0
            (fAB == 1 && fBA == 1) || (fAB == 0 && fBA == 2) || (fAB == 2 && fBA == 0) -> 3.0
            (fAB == 1 && fBA == 2) || (fAB == 2 && fBA == 1) -> 1.0
            else -> 0.5
        }

        // 6. Gana (6 pts)
        val gNames = listOf("Deva", "Manushya", "Rakshasa")
        val gA = NAK_GANA[nakA]
        val gB = NAK_GANA[nakB]
        val ganaPts = when {
            gA == gB -> 6.0
            (gA == 0 && gB == 1) || (gA == 1 && gB == 0) -> 5.0
            (gA == 0 && gB == 2) || (gA == 2 && gB == 0) -> 1.0
            else -> 0.0
        }

        // 7. Bhakoot (7 pts)
        val relHouse = ((rashiB - rashiA + 12) % 12) + 1
        val bhakootPts = when (relHouse) {
            1, 3, 4, 7, 10, 11 -> 7.0
            else -> if (lA == lB) 7.0 else 0.0 // Same Rashi Lord cancels Bhakoot Dosha
        }

        // 8. Nadi (8 pts)
        val nNames = listOf("Aadi (Vata)", "Madhya (Pitta)", "Antya (Kapha)")
        val nA = NAK_NADI[nakA]
        val nB = NAK_NADI[nakB]
        val nadiPts = when {
            nA != nB -> 8.0
            rashiA == rashiB && nakA != nakB -> 4.0 // Partial cancellation by distinct Nakshatra
            else -> 0.0
        }

        val kootas = listOf(
            KootaScoreItem("Varna", "Ego & Temperament", varnaPts, 1.0, varnaNames[vA], varnaNames[vB], if (varnaPts >= 1.0) "Harmonious" else "Partial"),
            KootaScoreItem("Vashya", "Magnetic Pull", vashyaPts, 2.0, vgA, vgB, if (vashyaPts >= 1.5) "Natural Draw" else "Adaptive"),
            KootaScoreItem("Tara", "Lunar Destiny Rhythm", taraPts, 3.0, "Tara $stepAB", "Tara $stepBA", if (taraPts >= 1.5) "Supportive" else "Mind Timing"),
            KootaScoreItem("Yoni", "Instinctive Chemistry", yoniPts, 4.0, YONI_NAMES[yA], YONI_NAMES[yB], if (yoniPts >= 3.0) "Magnetic" else if (yoniPts >= 2.0) "Balanced" else "Contrast"),
            KootaScoreItem("Graha Maitri", "Planetary Mind Bond", maitriPts, 5.0, "$lA", "$lB", if (maitriPts >= 4.0) "Deep Friendship" else "Bridging Styles"),
            KootaScoreItem("Gana", "Social Nature", ganaPts, 6.0, gNames[gA], gNames[gB], if (ganaPts >= 5.0) "Aligned" else "Respect Pace"),
            KootaScoreItem("Bhakoot", "Emotional & Growth Axis", bhakootPts, 7.0, "${RASHI_SHORT[rashiA]} (1)", "${RASHI_SHORT[rashiB]} ($relHouse)", if (bhakootPts > 0.0) "Supportive" else "Growth Friction ($relHouse-house)"),
            KootaScoreItem("Nadi", "Vitality & Prana Flow", nadiPts, 8.0, nNames[nA], nNames[nB], if (nadiPts >= 8.0) "Complementary" else "Same Nadi Watch"),
        )

        val total = kootas.sumOf { it.score }
        val tier = when {
            total >= 28.0 -> "Uttama (Exceptional Affinity)"
            total >= 21.0 -> "Madhyama-Uttama (Strong Harmony)"
            total >= 18.0 -> "Samanya (Balanced Foundation)"
            else -> "Vishishta (Conscious Growth Match)"
        }

        val marsHouseA = jA.placements.firstOrNull { it.name == "Mars" }?.rashiHouse ?: 1
        val marsHouseB = jB.placements.firstOrNull { it.name == "Mars" }?.rashiHouse ?: 1
        val manglikHouses = setOf(1, 2, 4, 7, 8, 12)
        val mA = marsHouseA in manglikHouses
        val mB = marsHouseB in manglikHouses
        val manglikNoteA = if (mA) "Mars in Rashi House $marsHouseA (Manglik focus)" else "Mars in House $marsHouseA (Non-Manglik)"
        val manglikNoteB = if (mB) "Mars in Rashi House $marsHouseB (Manglik focus)" else "Mars in House $marsHouseB (Non-Manglik)"

        val doshaNotes = buildList {
            if (nadiPts == 0.0) add("Same Nadi (${nNames[nA]}) invites deliberate physical & lifestyle pacing.")
            if (bhakootPts == 0.0) add("Bhakoot $relHouse-house polarity calls for clear financial & emotional dialogue.")
            if (mA != mB) add("Asymmetric Mars placement — direct communication dissolves friction.")
            if (isEmpty()) add("No major Nadi or Bhakoot Doshas detected.")
        }.joinToString(" ")

        return AshtakootaMatchReport(
            personAName = chartA.input.name,
            personBName = chartB.input.name,
            personAMoon = "${RASHI_NAMES[rashiA]} · ${NAK_NAMES[nakA]}",
            personBMoon = "${RASHI_NAMES[rashiB]} · ${NAK_NAMES[nakB]}",
            kootas = kootas,
            totalScore = total,
            maxTotalScore = 36.0,
            tierLabel = tier,
            manglikNoteA = manglikNoteA,
            manglikNoteB = manglikNoteB,
            doshaSummary = doshaNotes,
        )
    }
}
