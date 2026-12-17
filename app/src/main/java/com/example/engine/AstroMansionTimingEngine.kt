package com.example.engine

import android.content.Context
import kotlin.math.abs
import kotlin.math.floor

data class AnnualProfectionReport(
    val ageYears: Int,
    val profectedHouse: Int, // 1..12
    val profectedSign: String,
    val signSymbol: String,
    val lordOfYear: String,
    val lordNatalHouse: Int,
    val lordNatalSign: String,
    val topicSummary: String,
)

data class ZodiacalReleasingPeriod(
    val signName: String,
    val signSymbol: String,
    val ruler: String,
    val durationYears: Int,
    val startAge: Double,
    val endAge: Double,
    val isCurrent: Boolean,
    val isPeakPeriod: Boolean, // Angular from Lot of Fortune
    val isLoosingOfBond: Boolean,
)

data class FixedStarHit(
    val starName: String,
    val constellation: String,
    val magnitude: Double,
    val currentLonDeg: Double,
    val formattedDegree: String,
    val conjunctBody: String,
    val orbDeg: Double,
    val archetype: String,
)

data class SolarArcPoint(
    val bodyName: String,
    val symbol: String,
    val natalLonDeg: Double,
    val solarArcLonDeg: Double,
    val solarArcFormatted: String,
    val directedGate: Int,
    val directedLine: Int,
    val directedAspectsToNatal: List<String>,
)

data class AstroMansionTimingReport(
    val referenceYear: Int,
    val solarArcOffsetDeg: Double,
    val annualProfection: AnnualProfectionReport,
    val zodiacalReleasingSpirit: List<ZodiacalReleasingPeriod>,
    val zodiacalReleasingFortune: List<ZodiacalReleasingPeriod>,
    val fixedStarHits: List<FixedStarHit>,
    val solarArcDirections: List<SolarArcPoint>,
)

/**
 * High-precision classical timing & stellar techniques inspired by mustafayavuzak/astromansion-python:
 * - Annual Profections & Lord of the Year
 * - Hellenistic Zodiacal Releasing (Lot of Spirit & Lot of Fortune, Valens L1 periods + Peak/LB flags)
 * - Solar Arc Directions (~1°/yr solar arc forward from progressed Sun)
 * - Fixed Star Precession & Conjunctions (Aldebaran, Regulus, Antares, Fomalhaut, Spica, Sirius, Algol, Vega...)
 */
object AstroMansionTimingEngine {

    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
    )
    private val SIGN_SYMBOLS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
    private val TRADITIONAL_RULERS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter",
    )
    private val VALENS_YEARS = listOf(15, 8, 20, 25, 19, 20, 8, 15, 12, 27, 30, 12)

    private val HOUSE_TOPICS = mapOf(
        1 to "Vitality, personal direction, embodiment & direct self-initiative.",
        2 to "Material livelihood, self-worth, resources & tangible stewardship.",
        3 to "Daily mind, communication, siblings, local craft & short journeys.",
        4 to "Home, roots, ancestry, real estate & private inner sanctuary.",
        5 to "Creativity, joy, romance, artistic play & children/creative offspring.",
        6 to "Daily habits, craft service, bodily maintenance & disciplined routines.",
        7 to "Committed partnerships, marriage, open allies & one-to-one contracts.",
        8 to "Shared resources, intimacy, depth transformation & inherited trusts.",
        9 to "Higher learning, teaching, worldview, publishing & long horizons.",
        10 to "Vocation, public reputation, leadership & career milestones.",
        11 to "Community networks, allies, patrons & shared aspirations.",
        12 to "Solitude, contemplative incubation, behind-the-scenes synthesis & rest.",
    )

    private data class StarSpec(
        val name: String,
        val constellation: String,
        val mag: Double,
        val lonJ2000Deg: Double,
        val archetype: String,
    )

    // J2000 tropical ecliptic longitudes (IAU / Brady catalog, precessed at 50.29"/year)
    private val FIXED_STARS = listOf(
        StarSpec("Alcyone (Pleiades)", "Taurus", 2.87, 60.00, "Sorrow turned visionary depth, mystical clarity & high standards."),
        StarSpec("Aldebaran (Royal Star East)", "Taurus", 0.86, 69.79, "Courageous integrity, honour in public leadership & truth-testing."),
        StarSpec("Rigel", "Orion", 0.13, 76.83, "Inventive mastery, teaching skill & enduring technical stewardship."),
        StarSpec("Betelgeuse", "Orion", 0.42, 88.76, "Martial distinction, bold visibility & rapid honour."),
        StarSpec("Sirius", "Canis Major", -1.46, 104.08, "Brightest star: amplification of ordinary effort into lasting renown."),
        StarSpec("Castor", "Gemini", 1.58, 110.24, "Acute intellect, storytelling flair & nimble duality."),
        StarSpec("Pollux", "Gemini", 1.14, 113.22, "Fierce strategic wit refined through lived struggle."),
        StarSpec("Regulus (Royal Star North)", "Leo", 1.35, 149.83, "Heart of the Lion: noble authority tempered by forgiving humility."),
        StarSpec("Spica", "Virgo", 0.97, 203.84, "Radiant harvest of talent, artistry, protection & graceful poise."),
        StarSpec("Arcturus", "Boötes", -0.05, 204.24, "Pioneer spirit opening new pathways ahead of collective norms."),
        StarSpec("Antares (Royal Star West)", "Scorpio", 0.96, 249.77, "Obsessive intensity called toward calm strategic perspective."),
        StarSpec("Vega", "Lyra", 0.03, 285.32, "Musical enchantment, artistic charisma & idealist clarity."),
        StarSpec("Altair", "Aquila", 0.76, 301.78, "Bold swift action, eagle-eyed decisiveness & fearless ascent."),
        StarSpec("Fomalhaut (Royal Star South)", "Piscis Austrinus", 1.16, 333.87, "Dreaming idealism requiring pure devotion without delusion."),
        StarSpec("Algol", "Perseus", 2.12, 56.17, "Raw volcanic kundalini potency calling for composed sovereignty."),
    )

    fun buildReport(
        chart: CalculatedChart,
        wheel: AstrologyWheelReport,
        hellenistic: HellenisticChartReport,
        referenceYear: Int = java.time.LocalDate.now().year,
        context: Context? = null,
    ): AstroMansionTimingReport {
        val natalYear = chart.input.birthDate.take(4).toIntOrNull() ?: 1990
        val age = (referenceYear - natalYear).coerceAtLeast(0)

        // 1. Annual Profections (Whole-sign house rotation: House 1 at age 0, 12, 24...)
        val profHouse = (age % 12) + 1
        val ascSignIdx = (floor(wheel.ascendantDeg / 30.0).toInt()).coerceIn(0, 11)
        val profSignIdx = (ascSignIdx + profHouse - 1) % 12
        val lordName = TRADITIONAL_RULERS[profSignIdx]
        val lordPlacement = wheel.placements.firstOrNull { it.name == lordName }
        val profection = AnnualProfectionReport(
            ageYears = age,
            profectedHouse = profHouse,
            profectedSign = SIGN_NAMES[profSignIdx],
            signSymbol = SIGN_SYMBOLS[profSignIdx],
            lordOfYear = lordName,
            lordNatalHouse = lordPlacement?.house ?: profHouse,
            lordNatalSign = lordPlacement?.let { "${it.signSymbol} ${it.signName}" } ?: SIGN_NAMES[profSignIdx],
            topicSummary = HOUSE_TOPICS[profHouse].orEmpty(),
        )

        // 2. Zodiacal Releasing from Spirit & Fortune (120-year horizon)
        fun releasePeriods(startLon: Double, fortuneSignIdx: Int): List<ZodiacalReleasingPeriod> {
            val startSign = (floor(startLon / 30.0).toInt()).coerceIn(0, 11)
            val list = mutableListOf<ZodiacalReleasingPeriod>()
            var cursor = 0.0
            for (step in 0 until 12) {
                val idx = (startSign + step) % 12
                val dur = VALENS_YEARS[idx]
                val end = cursor + dur.toDouble()
                // Angular signs from Fortune (1st, 4th, 7th, 10th) mark Peak periods in Hellenistic doctrine
                val diffFromFortune = (idx - fortuneSignIdx + 12) % 12
                val isPeak = diffFromFortune in setOf(0, 3, 6, 9)
                // Loosing of the Bond conceptually appears in later chapters when sub-periods wrap past 180°; mark 7th sign jump
                val isLb = step >= 6 && step % 6 == 0
                list += ZodiacalReleasingPeriod(
                    signName = SIGN_NAMES[idx],
                    signSymbol = SIGN_SYMBOLS[idx],
                    ruler = TRADITIONAL_RULERS[idx],
                    durationYears = dur,
                    startAge = cursor,
                    endAge = end,
                    isCurrent = age.toDouble() >= cursor && age.toDouble() < end,
                    isPeakPeriod = isPeak,
                    isLoosingOfBond = isLb,
                )
                cursor = end
            }
            return list
        }

        val fortuneLot = hellenistic.lots.firstOrNull { it.name.contains("Fortune") }
        val spiritLot = hellenistic.lots.firstOrNull { it.name.contains("Spirit") }
        val fortuneSignIdx = fortuneLot?.let { (floor(it.lonDeg / 30.0).toInt()).coerceIn(0, 11) } ?: ascSignIdx
        val zrSpirit = releasePeriods(spiritLot?.lonDeg ?: wheel.partOfFortuneDeg, fortuneSignIdx)
        val zrFortune = releasePeriods(fortuneLot?.lonDeg ?: wheel.partOfFortuneDeg, fortuneSignIdx)

        // 3. Fixed Stars Precessed to Birth Epoch
        val yearsFromJ2000 = (chart.birthJdUt - EphemerisEngine.J2000_JD) / 365.242199
        val precessionDeg = (50.29 / 3600.0) * yearsFromJ2000
        val starHits = buildList {
            FIXED_STARS.forEach { star ->
                val starLon = EphemerisEngine.mod360(star.lonJ2000Deg + precessionDeg)
                wheel.placements.forEach { pt ->
                    val orb = abs(EphemerisEngine.signedAngleDiff(starLon, pt.lonDeg))
                    if (orb <= 1.5) {
                        add(
                            FixedStarHit(
                                starName = star.name,
                                constellation = star.constellation,
                                magnitude = star.mag,
                                currentLonDeg = starLon,
                                formattedDegree = EphemerisEngine.formatZodiacCompact(starLon),
                                conjunctBody = "${pt.symbol} ${pt.name}",
                                orbDeg = orb,
                                archetype = star.archetype,
                            )
                        )
                    }
                }
            }
        }.sortedBy { it.orbDeg }

        // 4. Solar Arc Directions at Age (1 day post-birth per year of life -> Sun arc delta)
        val progressedJd = chart.birthJdUt + age.toDouble()
        val natalSunTrop = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, chart.birthJdUt, chart.input.nodeMode, context)
        val progSunTrop = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, progressedJd, chart.input.nodeMode, context)
        val solarArcDeg = EphemerisEngine.mod360(progSunTrop - natalSunTrop)

        val coreIds = setOf("sun", "moon", "mercury", "venus", "mars", "jupiter", "saturn", "asc", "mc")
        val solarArcDirections = wheel.placements.filter { it.id in coreIds }.map { pt ->
            val directedLon = EphemerisEngine.mod360(pt.lonDeg + solarArcDeg)
            val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(directedLon, context)
            val hits = buildList {
                wheel.placements.filter { it.id in coreIds }.forEach { natalPt ->
                    val sep = abs(EphemerisEngine.signedAngleDiff(directedLon, natalPt.lonDeg))
                    for ((degTarget, sym) in listOf(0.0 to "☌", 90.0 to "□", 180.0 to "☍", 120.0 to "△")) {
                        val orb = abs(sep - degTarget)
                        if (orb <= 1.2) {
                            add("SA ${pt.symbol} $sym Natal ${natalPt.symbol} (${"%.2f".format(orb)}°)")
                        }
                    }
                }
            }
            SolarArcPoint(
                bodyName = pt.name,
                symbol = pt.symbol,
                natalLonDeg = pt.lonDeg,
                solarArcLonDeg = directedLon,
                solarArcFormatted = EphemerisEngine.formatZodiacCompact(directedLon),
                directedGate = sub.gate,
                directedLine = sub.line,
                directedAspectsToNatal = hits,
            )
        }

        return AstroMansionTimingReport(
            referenceYear = referenceYear,
            solarArcOffsetDeg = solarArcDeg,
            annualProfection = profection,
            zodiacalReleasingSpirit = zrSpirit,
            zodiacalReleasingFortune = zrFortune,
            fixedStarHits = starHits,
            solarArcDirections = solarArcDirections,
        )
    }
}
