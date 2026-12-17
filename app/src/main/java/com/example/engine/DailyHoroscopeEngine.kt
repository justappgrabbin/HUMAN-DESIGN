package com.example.engine

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

data class CosmicRatingBar(
    val category: String,
    val score: Int, // 0..100
    val statusNote: String,
)

data class ZodiacSignPulse(
    val signIndex: Int,
    val signName: String,
    val signSymbol: String,
    val element: String,
    val modality: String,
    val rulingPlanet: String,
    val overallScore: Int,
    val headline: String,
    val dailyInsight: String,
)

data class DailyHoroscopeReport(
    val dateLabel: String,
    val sunSign: String,
    val moonSign: String,
    val risingSign: String,
    val rulingTransitHeadline: String,
    val cosmicMeters: List<CosmicRatingBar>,
    val overallVibeScore: Int,
    val luckyColor: String,
    val luckyNumber: Int,
    val powerHourNote: String,
    val dailyGuidance: String,
    val signPulses: List<ZodiacSignPulse>,
)

data class ZodiacCompatibilityReport(
    val personAName: String,
    val personBName: String,
    val personASign: String,
    val personBSign: String,
    val personAMoon: String,
    val personBMoon: String,
    val compatibilityScore: Int, // 0..100
    val elementDynamic: String,
    val modalityDynamic: String,
    val categoryScores: List<CosmicRatingBar>,
    val topCrossAspects: List<String>,
    val compatibilityNarrative: String,
)

/**
 * Daily Horoscope & Zodiac Compatibility Engine inspired by recepzgrmh/Horoscope_App.
 * Grounded deterministically in real VSOP87 live transit longitudes vs natal Sun/Moon/Ascendant/Venus/Mars.
 */
object DailyHoroscopeEngine {

    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
    )
    private val SIGN_SYMBOLS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
    private val SIGN_ELEMENTS = listOf("Fire", "Earth", "Air", "Water")
    private val SIGN_MODALITIES = listOf("Cardinal", "Fixed", "Mutable")
    private val SIGN_RULERS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars / Pluto", "Jupiter", "Saturn", "Saturn / Uranus", "Jupiter / Neptune",
    )
    private val ELEMENT_COLORS = mapOf(
        "Fire" to "Crimson Amber",
        "Earth" to "Emerald Moss",
        "Air" to "Cerulean Sky",
        "Water" to "Deep Indigo Pearl",
    )

    private data class AspectDef(val name: String, val symbol: String, val deg: Double, val orb: Double, val delta: Int)
    private val TRANSIT_ASPECTS = listOf(
        AspectDef("Conjunction", "☌", 0.0, 7.0, +12),
        AspectDef("Sextile", "⚹", 60.0, 5.5, +10),
        AspectDef("Square", "□", 90.0, 5.5, -7),
        AspectDef("Trine", "△", 120.0, 6.5, +14),
        AspectDef("Opposition", "☍", 180.0, 6.5, -5),
    )

    private fun shortestArc(a: Double, b: Double): Double {
        val d = abs(EphemerisEngine.mod360(a - b))
        return if (d > 180.0) 360.0 - d else d
    }

    fun buildDailyHoroscope(
        chart: CalculatedChart,
        transitInstant: Instant = Instant.now(),
        context: Context? = null,
    ): DailyHoroscopeReport {
        val utcDate = transitInstant.atZone(ZoneOffset.UTC).toLocalDate()
        val jdTransit = EphemerisEngine.julianDayUt(
            utcDate.year, utcDate.monthValue, utcDate.dayOfMonth, 12, 0,
        )
        val wheel = AstrologyEngine.buildWheelReport(chart, HouseSystem.PLACIDUS, context = context)
        val sunLon = wheel.placements.firstOrNull { it.id == "sun" }?.lonDeg ?: 0.0
        val moonLon = wheel.placements.firstOrNull { it.id == "moon" }?.lonDeg ?: 0.0
        val mercLon = wheel.placements.firstOrNull { it.id == "mercury" }?.lonDeg ?: sunLon
        val venLon = wheel.placements.firstOrNull { it.id == "venus" }?.lonDeg ?: sunLon
        val marsLon = wheel.placements.firstOrNull { it.id == "mars" }?.lonDeg ?: sunLon

        val tSun = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, jdTransit, chart.input.nodeMode, context)
        val tMoon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MOON, jdTransit, chart.input.nodeMode, context)
        val tMerc = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MERCURY, jdTransit, chart.input.nodeMode, context)
        val tVen = EphemerisEngine.bodyLongitudeDeg(PlanetBody.VENUS, jdTransit, chart.input.nodeMode, context)
        val tMars = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MARS, jdTransit, chart.input.nodeMode, context)
        val tJup = EphemerisEngine.bodyLongitudeDeg(PlanetBody.JUPITER, jdTransit, chart.input.nodeMode, context)

        fun aspectScore(tLon: Double, nLon: Double, base: Int = 72): Pair<Int, String?> {
            val arc = shortestArc(tLon, nLon)
            val hit = TRANSIT_ASPECTS.firstOrNull { abs(arc - it.deg) <= it.orb }
            return if (hit != null) {
                (base + hit.delta).coerceIn(48, 98) to "${hit.symbol} ${hit.name} (${"%.1f".format(abs(arc - hit.deg))}°)"
            } else {
                base to null
            }
        }

        val (loveScore, venHit) = aspectScore(tVen, venLon, 74)
        val (careerScore, jupHit) = aspectScore(tJup, sunLon, 75)
        val (energyScore, marsHit) = aspectScore(tMars, marsLon, 71)
        val (focusScore, mercHit) = aspectScore(tMerc, mercLon, 73)

        val sunSignIdx = floor(sunLon / 30.0).toInt().coerceIn(0, 11)
        val moonSignIdx = floor(moonLon / 30.0).toInt().coerceIn(0, 11)
        val ascSignIdx = floor(wheel.ascendantDeg / 30.0).toInt().coerceIn(0, 11)

        val tMoonSign = SIGN_NAMES[floor(tMoon / 30.0).toInt().coerceIn(0, 11)]
        val tSunSign = SIGN_NAMES[floor(tSun / 30.0).toInt().coerceIn(0, 11)]
        val headline = listOfNotNull(
            venHit?.let { "Transit ♀ Venus $it Natal ♀ Venus" },
            marsHit?.let { "Transit ♂ Mars $it Natal ♂ Mars" },
            jupHit?.let { "Transit ♃ Jupiter $it Natal ☉ Sun" },
            mercHit?.let { "Transit ☿ Mercury $it Natal ☿ Mercury" },
        ).firstOrNull() ?: "Sky Moon in $tMoonSign illuminates your ${SIGN_NAMES[sunSignIdx]} Sun · ${SIGN_NAMES[ascSignIdx]} Rising axis"

        val overall = ((loveScore + careerScore + energyScore + focusScore) / 4.0).roundToInt()
        val sunElement = SIGN_ELEMENTS[sunSignIdx % 4]
        val hellenistic = HellenisticAndAcgReferenceEngine.buildHellenisticReport(chart, wheel, context)

        val meters = listOf(
            CosmicRatingBar("Love & Connection", loveScore, venHit ?: "Steady Venusian rhythm"),
            CosmicRatingBar("Career & Momentum", careerScore, jupHit ?: "Consistent Jupiterian pacing"),
            CosmicRatingBar("Vitality & Action", energyScore, marsHit ?: "Grounded physical focus"),
            CosmicRatingBar("Mental Clarity", focusScore, mercHit ?: "Clean Mercury discernment"),
        )

        val pulses = (0 until 12).map { sIdx ->
            val midSignLon = sIdx * 30.0 + 15.0
            val mArc = shortestArc(tMoon, midSignLon)
            val vArc = shortestArc(tVen, midSignLon)
            val sArc = shortestArc(tSun, midSignLon)
            val base = 70 +
                (if (abs(mArc - 120.0) < 16 || abs(mArc - 60.0) < 16 || mArc < 16) 10 else if (abs(mArc - 90.0) < 15) -5 else 3) +
                (if (abs(vArc - 120.0) < 16 || vArc < 16) 8 else 2) +
                (if (abs(sArc - 120.0) < 16 || sArc < 16) 8 else 2)
            val sc = base.coerceIn(55, 97)
            val el = SIGN_ELEMENTS[sIdx % 4]
            val mod = SIGN_MODALITIES[sIdx % 3]
            val signName = SIGN_NAMES[sIdx]
            ZodiacSignPulse(
                signIndex = sIdx,
                signName = signName,
                signSymbol = SIGN_SYMBOLS[sIdx],
                element = el,
                modality = mod,
                rulingPlanet = SIGN_RULERS[sIdx],
                overallScore = sc,
                headline = "$signName ($el · $mod): Sky Moon in $tMoonSign & Sun in $tSunSign",
                dailyInsight = when {
                    sc >= 86 -> "High-flow harmonic window for $signName—lean into visible creative conversations and heartfelt outreach."
                    sc >= 74 -> "Constructive steady pulse for $signName—prioritize clear one-step progress over scattered multitasking."
                    else -> "Reflective calibration day for $signName—double-check commitments and protect restorative space."
                },
            )
        }

        val moonGate = BodyGraphAnalyzer.longitudeToGateSubstructure(tMoon, context)
        val dailyGuidance = "Today's sky pairs Sun in $tSunSign with Moon in $tMoonSign (Gate ${moonGate.gate}.${moonGate.line}), activating your " +
            "${SIGN_NAMES[sunSignIdx]} Sun and ${SIGN_NAMES[moonSignIdx]} Moon. Let ${hellenistic.planetaryHour.chaldeanHourLord} hour guide decisive conversations while honouring your ${chart.type.strategyShort}."

        return DailyHoroscopeReport(
            dateLabel = utcDate.toString(),
            sunSign = "${SIGN_SYMBOLS[sunSignIdx]} ${SIGN_NAMES[sunSignIdx]}",
            moonSign = "${SIGN_SYMBOLS[moonSignIdx]} ${SIGN_NAMES[moonSignIdx]}",
            risingSign = "${SIGN_SYMBOLS[ascSignIdx]} ${SIGN_NAMES[ascSignIdx]}",
            rulingTransitHeadline = headline,
            cosmicMeters = meters,
            overallVibeScore = overall,
            luckyColor = ELEMENT_COLORS.getValue(sunElement),
            luckyNumber = ((moonGate.gate + sunSignIdx) % 99).coerceAtLeast(1),
            powerHourNote = "${hellenistic.planetaryHour.chaldeanHourLord} Planetary Hour (${if (hellenistic.planetaryHour.isDaytime) "Diurnal" else "Nocturnal"})",
            dailyGuidance = dailyGuidance,
            signPulses = pulses,
        )
    }

    fun buildZodiacCompatibility(
        chartA: CalculatedChart,
        chartB: CalculatedChart,
        context: Context? = null,
    ): ZodiacCompatibilityReport {
        val wA = AstrologyEngine.buildWheelReport(chartA, HouseSystem.PLACIDUS, context = context)
        val wB = AstrologyEngine.buildWheelReport(chartB, HouseSystem.PLACIDUS, context = context)

        fun placementLon(w: AstrologyWheelReport, id: String) = w.placements.firstOrNull { it.id == id }?.lonDeg ?: 0.0
        val sunA = placementLon(wA, "sun")
        val sunB = placementLon(wB, "sun")
        val moonA = placementLon(wA, "moon")
        val moonB = placementLon(wB, "moon")
        val venA = placementLon(wA, "venus")
        val venB = placementLon(wB, "venus")
        val marsA = placementLon(wA, "mars")
        val marsB = placementLon(wB, "mars")

        val sAIdx = floor(sunA / 30.0).toInt().coerceIn(0, 11)
        val sBIdx = floor(sunB / 30.0).toInt().coerceIn(0, 11)
        val mAIdx = floor(moonA / 30.0).toInt().coerceIn(0, 11)
        val mBIdx = floor(moonB / 30.0).toInt().coerceIn(0, 11)

        val elA = SIGN_ELEMENTS[sAIdx % 4]
        val elB = SIGN_ELEMENTS[sBIdx % 4]
        val modA = SIGN_MODALITIES[sAIdx % 3]
        val modB = SIGN_MODALITIES[sBIdx % 3]

        val elementalScore = when {
            elA == elB -> 92
            (elA == "Fire" && elB == "Air") || (elA == "Air" && elB == "Fire") -> 90
            (elA == "Earth" && elB == "Water") || (elA == "Water" && elB == "Earth") -> 88
            else -> 68
        }

        fun synastryPairScore(a: Double, b: Double, base: Int): Int {
            val arc = shortestArc(a, b)
            val hit = TRANSIT_ASPECTS.firstOrNull { abs(arc - it.deg) <= it.orb }
            return (base + (hit?.delta ?: 0)).coerceIn(52, 98)
        }

        val emotional = synastryPairScore(moonA, moonB, (elementalScore * 0.92).roundToInt())
        val chemistry = maxOf(synastryPairScore(venA, marsB, 78), synastryPairScore(marsA, venB, 78))
        val dialogue = synastryPairScore(placementLon(wA, "mercury"), placementLon(wB, "mercury"), 76)
        val vision = synastryPairScore(sunA, sunB, elementalScore)
        val total = ((emotional + chemistry + dialogue + vision) / 4.0).roundToInt()

        val crossHits = buildList {
            listOf(
                Triple("☉ Sun", sunA, "☉ Sun" to sunB),
                Triple("☽ Moon", moonA, "☽ Moon" to moonB),
                Triple("♀ Venus", venA, "♂ Mars" to marsB),
                Triple("♂ Mars", marsA, "♀ Venus" to venB),
                Triple("♀ Venus", venA, "☉ Sun" to sunB),
            ).forEach { (la, lonA, pairB) ->
                val arc = shortestArc(lonA, pairB.second)
                val asp = TRANSIT_ASPECTS.firstOrNull { abs(arc - it.deg) <= it.orb }
                if (asp != null) {
                    add("${chartA.input.name.split(" ").first()} $la ${asp.symbol} ${chartB.input.name.split(" ").first()} ${pairB.first} (orb ${"%.1f".format(abs(arc - asp.deg))}°)")
                }
            }
        }

        val narrative = "$elA ($modA) × $elB ($modB) pairing (${total}% overall): " +
            if (total >= 84) "Effortless natural resonance—your emotional moons and creative solar rhythms reinforce each other cleanly."
            else if (total >= 72) "Constructive growth synergy—distinct pacing sparks curiosity when shared expectations stay explicit."
            else "High-contrast polarity—powerful attraction paired with different instincts; direct patience unlocks complementarity."

        return ZodiacCompatibilityReport(
            personAName = chartA.input.name,
            personBName = chartB.input.name,
            personASign = "${SIGN_SYMBOLS[sAIdx]} ${SIGN_NAMES[sAIdx]}",
            personBSign = "${SIGN_SYMBOLS[sBIdx]} ${SIGN_NAMES[sBIdx]}",
            personAMoon = "${SIGN_SYMBOLS[mAIdx]} ${SIGN_NAMES[mAIdx]}",
            personBMoon = "${SIGN_SYMBOLS[mBIdx]} ${SIGN_NAMES[mBIdx]}",
            compatibilityScore = total,
            elementDynamic = "$elA × $elB",
            modalityDynamic = "$modA × $modB",
            categoryScores = listOf(
                CosmicRatingBar("Emotional Bonds", emotional, "Lunar sympathy & nervous-system ease"),
                CosmicRatingBar("Venus–Mars Spark", chemistry, "Attraction & creative drive polarity"),
                CosmicRatingBar("Mind & Dialogue", dialogue, "Mercury communication rhythm"),
                CosmicRatingBar("Solar Direction", vision, "Shared values & life trajectory"),
            ),
            topCrossAspects = if (crossHits.isNotEmpty()) crossHits else listOf("Wide-orb cross-element dialogue across ${SIGN_NAMES[sAIdx]} and ${SIGN_NAMES[sBIdx]}."),
            compatibilityNarrative = narrative,
        )
    }
}
