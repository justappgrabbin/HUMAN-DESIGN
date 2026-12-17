package com.example.engine

import android.content.Context
import com.example.firebase.NodeCalculationMode
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class HouseSystem(val wireId: String, val displayName: String) {
    PLACIDUS("placidus", "Placidus"),
    WHOLE_SIGN("wholeSign", "Whole Sign"),
    EQUAL("equal", "Equal (from Asc)"),
    PORPHYRY("porphyry", "Porphyry"),
    KOCH("koch", "Koch"),
}

data class CanonicalAddress13(
    val dimension: String,   // e.g. "Personality", "Design", "Transit", "Angles"
    val planet: String,
    val zodiacSign: String,
    val gate: Int,
    val line: Int,
    val color: Int,
    val tone: Int,
    val base: Int,
    val deg: Int,
    val min: Int,
    val sec: Int,
    val arcSec: Double,
    val house: Int,
) {
    val compact: String
        get() = "$planet · $zodiacSign ${deg}°${"%02d".format(min)}'${"%02d".format(sec)}\" · H$house · $gate.$line.$color.$tone.$base"
}

data class AstroPointPlacement(
    val id: String,
    val name: String,
    val symbol: String,
    val lonDeg: Double,
    val retrograde: Boolean,
    val signIndex: Int,
    val signName: String,
    val signSymbol: String,
    val formattedDegree: String,
    val house: Int,
    val dignity: String,
    val gateSubstructure: GateSubstructure,
    val canonical13: CanonicalAddress13,
)

enum class AspectKind(
    val displayName: String,
    val symbol: String,
    val angleDeg: Double,
    val defaultOrbDeg: Double,
    val isMajor: Boolean,
    val harmonicNature: String,
) {
    CONJUNCTION("Conjunction", "☌", 0.0, 8.0, true, "Fusion"),
    SEMISEXTILE("Semisextile", "⚺", 30.0, 2.0, false, "Subtle Transition"),
    SEMISQUARE("Semisquare", "∠", 45.0, 2.5, false, "Friction"),
    SEXTILE("Sextile", "⚹", 60.0, 6.0, true, "Opportunity"),
    SQUARE("Square", "□", 90.0, 7.0, true, "Tension / Action"),
    TRINE("Trine", "△", 120.0, 7.5, true, "Flow / Harmony"),
    SESQUIQUADRATE("Sesquiquadrate", "⚼", 135.0, 2.5, false, "Irritation"),
    QUINCUNX("Quincunx", "⚻", 150.0, 3.0, false, "Adjustment"),
    OPPOSITION("Opposition", "☍", 180.0, 8.0, true, "Polarity / Awareness"),
}

data class AspectConfig(
    val includeMinor: Boolean = false,
    val orbScale: Double = 1.0, // 0.5x tight .. 1.25x wide
)

data class AspectHit(
    val pointA: String,
    val pointB: String,
    val kind: AspectKind,
    val exactAngleDeg: Double,
    val orbDeg: Double,
    val applying: Boolean,
)

data class AspectPattern(
    val name: String,
    val points: List<String>,
    val description: String,
)

data class GlobalCityPreset(
    val name: String,
    val country: String,
    val timezoneId: String,
    val utcOffsetMinutes: Int,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
)

data class AstrologyWheelReport(
    val zodiacFrame: ZodiacFrame,
    val houseSystem: HouseSystem,
    val effectiveHouseSystem: HouseSystem,
    val polarFallbackAdvisory: String?,
    val hasCoordinates: Boolean,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val placeLabel: String,
    val ascendantDeg: Double,
    val descendantDeg: Double,
    val midheavenDeg: Double,
    val imumCoeliDeg: Double,
    val partOfFortuneDeg: Double,
    val vertexDeg: Double,
    val chironDeg: Double?,
    val meanLilithDeg: Double,
    val trueLilithDeg: Double,
    val houseCuspsDeg: List<Double>, // 12 houses (index 0 = House 1)
    val placements: List<AstroPointPlacement>,
    val aspects: List<AspectHit>,
    val patterns: List<AspectPattern>,
    val isDayChart: Boolean,
    val elementBalance: Map<String, Int>,
    val modalityBalance: Map<String, Int>,
)

data class PlanetaryAcgLines(
    val body: PlanetBody,
    val mcLonDeg: Double,  // -180..180
    val icLonDeg: Double,
    val ascCurve: List<Pair<Double, Double>>, // (latDeg, lonDeg)
    val dscCurve: List<Pair<Double, Double>>,
)

data class CityAcgResonance(
    val city: GlobalCityPreset,
    val nearestLines: List<String>,
    val closestDistanceDeg: Double,
)

data class ExtraAcgLines(
    val id: String,
    val displayName: String,
    val symbol: String,
    val mcLonDeg: Double,
    val icLonDeg: Double,
    val ascCurve: List<Pair<Double, Double>>,
    val dscCurve: List<Pair<Double, Double>>,
)

data class AstrocartographyReport(
    val birthUtcIso: String,
    val gastDeg: Double,
    val planetaryLines: List<PlanetaryAcgLines>,
    val cityResonances: List<CityAcgResonance>,
    val extraLines: List<ExtraAcgLines> = emptyList(),
)

data class JyotishPlacement(
    val name: String,
    val symbol: String,
    val lahiriLonDeg: Double,
    val rashiSign: String,
    val rashiHouse: Int,
    val nakshatra: String,
    val nakshatraLord: String,
    val pada: Int,
    val navamshaSign: String,
)

data class VimshottariDashaPeriod(
    val lord: String,
    val yearsDuration: Double,
    val startYear: Double,
    val endYear: Double,
    val isCurrent: Boolean,
)

data class JyotishComparisonReport(
    val ayanamsaLabel: String,
    val ayanamsaDeg: Double,
    val siderealAscDeg: Double,
    val ascNakshatra: String,
    val moonNakshatra: String,
    val moonPada: Int,
    val placements: List<JyotishPlacement>,
    val dashaTimeline: List<VimshottariDashaPeriod>,
    val nonEquivalenceNotice: String,
)

object AstrologyEngine {

    val CITY_PRESETS: List<GlobalCityPreset> = listOf(
        GlobalCityPreset("New York", "USA", "America/New_York", -240, 40.7128, -74.0060),
        GlobalCityPreset("Los Angeles", "USA", "America/Los_Angeles", -420, 34.0522, -118.2437),
        GlobalCityPreset("Chicago", "USA", "America/Chicago", -300, 41.8781, -87.6298),
        GlobalCityPreset("London", "UK", "Europe/London", 0, 51.5074, -0.1278),
        GlobalCityPreset("Paris", "France", "Europe/Paris", 60, 48.8566, 2.3522),
        GlobalCityPreset("Zurich", "Switzerland", "Europe/Zurich", 60, 47.3769, 8.5417),
        GlobalCityPreset("Ibiza", "Spain", "Europe/Madrid", 60, 38.9067, 1.4206),
        GlobalCityPreset("Tokyo", "Japan", "Asia/Tokyo", 540, 35.6762, 139.6503),
        GlobalCityPreset("Shanghai", "China", "Asia/Shanghai", 480, 31.2304, 121.4737),
        GlobalCityPreset("Mumbai", "India", "Asia/Kolkata", 330, 19.0760, 72.8777),
        GlobalCityPreset("Sydney", "Australia", "Australia/Sydney", 600, -33.8688, 151.2093),
        GlobalCityPreset("São Paulo", "Brazil", "America/Sao_Paulo", -180, -23.5505, -46.6333),
        GlobalCityPreset("Cape Town", "South Africa", "Africa/Johannesburg", 120, -33.9249, 18.4241),
        GlobalCityPreset("Reykjavik", "Iceland", "Atlantic/Reykjavik", 0, 64.1466, -21.9426),
    )

    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )
    private val SIGN_SYMBOLS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
    private val SIGN_ELEMENTS = listOf("Fire", "Earth", "Air", "Water")
    private val SIGN_MODALITIES = listOf("Cardinal", "Fixed", "Mutable")

    private const val DEG = Math.PI / 180.0

    fun mod180Signed(lonDeg: Double): Double {
        val m = ((lonDeg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        return if (m == -180.0) 180.0 else m
    }

    /** Vertex = western intersection of prime vertical and ecliptic (approx co-latitude ascendant at RAMC+180). */
    fun vertexDeg(ramcDeg: Double, geoLatDeg: Double, epsDeg: Double): Double {
        val lat = geoLatDeg.coerceIn(-89.0, 89.0)
        if (abs(lat) < 0.01) return EphemerisEngine.mod360(ramcDeg + 270.0)
        val colatRad = (90.0 - lat) * DEG
        val ramcRad = EphemerisEngine.mod360(ramcDeg + 180.0) * DEG
        val epsRad = epsDeg * DEG
        val y = -cos(ramcRad)
        val x = sin(ramcRad) * cos(epsRad) + tan(colatRad) * sin(epsRad)
        return EphemerisEngine.mod360(atan2(y, x) / DEG)
    }

    /** Computes Placidus intermediate house cusp using iterative semi-arc trisection (Meeus / Campion). */
    private fun placidusCuspDeg(
        ramcDeg: Double,
        latDeg: Double,
        epsDeg: Double,
        house: Int, // 11, 12, 2, 3
    ): Double {
        val latRad = latDeg * DEG
        val epsRad = epsDeg * DEG
        val f = when (house) {
            11 -> 1.0 / 3.0
            12 -> 2.0 / 3.0
            2 -> 2.0 / 3.0
            else -> 1.0 / 3.0
        }
        val nocturnal = house == 2 || house == 3
        val hOffset = when (house) {
            11 -> 30.0
            12 -> 60.0
            2 -> 120.0
            else -> 150.0
        }
        var cuspRamc = EphemerisEngine.mod360(ramcDeg + hOffset)
        repeat(12) {
            // Equatorial declination of ecliptic point at cuspRamc (approximate from atan(tan(ramc)/cos(eps)))
            val rRad = cuspRamc * DEG
            val lon = EphemerisEngine.mod360(atan2(sin(rRad), cos(rRad) * cos(epsRad)) / DEG)
            val dec = asin((sin(lon * DEG) * sin(epsRad)).coerceIn(-0.999, 0.999))
            val ad = asin((tan(dec) * tan(latRad)).coerceIn(-0.999, 0.999)) / DEG
            val md = if (!nocturnal) 90.0 + ad else 90.0 - ad
            val targetRa = if (!nocturnal) {
                EphemerisEngine.mod360(ramcDeg + f * md)
            } else {
                EphemerisEngine.mod360(ramcDeg + 180.0 - f * md)
            }
            cuspRamc = targetRa
        }
        val rFinal = cuspRamc * DEG
        return EphemerisEngine.mod360(atan2(sin(rFinal), cos(rFinal) * cos(epsRad)) / DEG)
    }

    /** Computes Koch Birthplace House Cusps (11, 12, 2, 3) via Ascendant declination arc. */
    private fun kochCuspDeg(ramcDeg: Double, latDeg: Double, epsDeg: Double, mcDeg: Double, ascDeg: Double): List<Double> {
        val latRad = latDeg * DEG
        val epsRad = epsDeg * DEG
        val mcDec = asin((sin(mcDeg * DEG) * sin(epsRad)).coerceIn(-0.999, 0.999))
        val adMc = asin((tan(mcDec) * tan(latRad)).coerceIn(-0.999, 0.999)) / DEG
        fun cuspAt(raDeg: Double): Double {
            val r = raDeg * DEG
            return EphemerisEngine.mod360(atan2(sin(r), cos(r) * cos(epsRad)) / DEG)
        }
        val c10 = mcDeg
        val c1 = ascDeg
        val c11 = cuspAt(ramcDeg + 30.0 + adMc / 3.0)
        val c12 = cuspAt(ramcDeg + 60.0 + 2.0 * adMc / 3.0)
        val c2 = cuspAt(ramcDeg + 120.0 + 2.0 * adMc / 3.0)
        val c3 = cuspAt(ramcDeg + 150.0 + adMc / 3.0)
        val c4 = EphemerisEngine.mod360(c10 + 180.0)
        val c5 = EphemerisEngine.mod360(c11 + 180.0)
        val c6 = EphemerisEngine.mod360(c12 + 180.0)
        val c7 = EphemerisEngine.mod360(c1 + 180.0)
        val c8 = EphemerisEngine.mod360(c2 + 180.0)
        val c9 = EphemerisEngine.mod360(c3 + 180.0)
        return listOf(c1, c2, c3, c4, c5, c6, c7, c8, c9, c10, c11, c12)
    }

    fun computeHouseCusps(
        ramcDeg: Double,
        latDeg: Double,
        epsDeg: Double,
        ascDeg: Double,
        mcDeg: Double,
        requested: HouseSystem,
        frameOffsetDeg: Double,
    ): Pair<List<Double>, HouseSystem> {
        val polar = abs(latDeg) >= 66.5
        val effective = if (polar && (requested == HouseSystem.PLACIDUS || requested == HouseSystem.KOCH)) {
            HouseSystem.PORPHYRY
        } else {
            requested
        }
        val tropAsc = ascDeg
        val tropMc = mcDeg

        val tropCusps: List<Double> = when (effective) {
            HouseSystem.WHOLE_SIGN -> {
                val frameAsc = EphemerisEngine.mod360(tropAsc - frameOffsetDeg)
                val startSign = (floor(frameAsc / 30.0).toInt() * 30.0)
                return List(12) { idx -> EphemerisEngine.mod360(startSign + idx * 30.0) } to effective
            }
            HouseSystem.EQUAL -> List(12) { idx -> EphemerisEngine.mod360(tropAsc + idx * 30.0) }
            HouseSystem.PORPHYRY -> {
                val ic = EphemerisEngine.mod360(tropMc + 180.0)
                val dsc = EphemerisEngine.mod360(tropAsc + 180.0)
                val q1 = EphemerisEngine.mod360(ic - tropAsc) / 3.0
                val q4 = EphemerisEngine.mod360(tropAsc - tropMc) / 3.0
                val c1 = tropAsc
                val c2 = EphemerisEngine.mod360(tropAsc + q1)
                val c3 = EphemerisEngine.mod360(tropAsc + 2.0 * q1)
                val c4 = ic
                val c10 = tropMc
                val c11 = EphemerisEngine.mod360(tropMc + q4)
                val c12 = EphemerisEngine.mod360(tropMc + 2.0 * q4)
                listOf(
                    c1, c2, c3, c4,
                    EphemerisEngine.mod360(c11 + 180.0), EphemerisEngine.mod360(c12 + 180.0),
                    dsc, EphemerisEngine.mod360(c2 + 180.0), EphemerisEngine.mod360(c3 + 180.0),
                    c10, c11, c12
                )
            }
            HouseSystem.KOCH -> kochCuspDeg(ramcDeg, latDeg, epsDeg, tropMc, tropAsc)
            HouseSystem.PLACIDUS -> {
                val c1 = tropAsc
                val c10 = tropMc
                val c11 = placidusCuspDeg(ramcDeg, latDeg, epsDeg, 11)
                val c12 = placidusCuspDeg(ramcDeg, latDeg, epsDeg, 12)
                val c2 = placidusCuspDeg(ramcDeg, latDeg, epsDeg, 2)
                val c3 = placidusCuspDeg(ramcDeg, latDeg, epsDeg, 3)
                listOf(
                    c1, c2, c3, EphemerisEngine.mod360(c10 + 180.0),
                    EphemerisEngine.mod360(c11 + 180.0), EphemerisEngine.mod360(c12 + 180.0),
                    EphemerisEngine.mod360(c1 + 180.0), EphemerisEngine.mod360(c2 + 180.0),
                    EphemerisEngine.mod360(c3 + 180.0), c10, c11, c12,
                )
            }
        }
        return tropCusps.map { EphemerisEngine.mod360(it - frameOffsetDeg) } to effective
    }

    fun houseNumberForLongitude(lonDeg: Double, cusps: List<Double>): Int {
        if (cusps.size < 12) return 1
        val norm = EphemerisEngine.mod360(lonDeg)
        for (i in 0 until 12) {
            val start = cusps[i]
            val end = cusps[(i + 1) % 12]
            val span = EphemerisEngine.mod360(end - start)
            val delta = EphemerisEngine.mod360(norm - start)
            if (delta in 0.0..span) return i + 1
        }
        return 1
    }

    fun buildCanonical13(
        dimension: String,
        name: String,
        lonDeg: Double,
        house: Int,
        context: Context? = null,
    ): CanonicalAddress13 {
        val norm = EphemerisEngine.mod360(lonDeg)
        val signIdx = (floor(norm / 30.0).toInt()).coerceIn(0, 11)
        val inSign = norm - signIdx * 30.0
        val deg = floor(inSign).toInt()
        val remMin = (inSign - deg) * 60.0
        val min = floor(remMin).toInt()
        val arcSec = (remMin - min) * 60.0
        val sec = floor(arcSec).toInt().coerceIn(0, 59)
        val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(norm, context)
        return CanonicalAddress13(
            dimension = dimension,
            planet = name,
            zodiacSign = SIGN_NAMES[signIdx],
            gate = sub.gate,
            line = sub.line,
            color = sub.color,
            tone = sub.tone,
            base = sub.base,
            deg = deg,
            min = min,
            sec = sec,
            arcSec = arcSec,
            house = house,
        )
    }

    fun buildWheelReport(
        chart: CalculatedChart,
        houseSystem: HouseSystem = HouseSystem.PLACIDUS,
        aspectConfig: AspectConfig = AspectConfig(),
        overrideLatDeg: Double? = null,
        overrideLonDeg: Double? = null,
        overridePlaceLabel: String? = null,
        context: Context? = null,
    ): AstrologyWheelReport {
        val hasCoords = overrideLatDeg != null || (chart.input.latitudeDeg != null && chart.input.longitudeDeg != null)
        val lat = overrideLatDeg ?: chart.input.latitudeDeg ?: 40.7128 // Explicit fallback NY when unset
        val lon = overrideLonDeg ?: chart.input.longitudeDeg ?: -74.0060
        val placeLabel = overridePlaceLabel ?: chart.input.placeLabel ?: if (hasCoords) "${"%.2f".format(lat)}, ${"%.2f".format(lon)}" else "Default (New York 40.71°N, 74.01°W — add coords in Chart Editor)"

        val jd = chart.birthJdUt
        val frame = chart.zodiacFrame
        val frameOffset = EphemerisEngine.eclipticOffsetForFrame(frame, jd, jd, context)
        val eps = EphemerisEngine.trueObliquityDeg(jd)
        val ramc = EphemerisEngine.localSiderealTimeDeg(jd, lon)
        val tropAsc = EphemerisEngine.ascendantDeg(ramc, lat, eps)
        val tropMc = EphemerisEngine.midheavenDeg(ramc, eps)
        val tropVtx = vertexDeg(ramc, lat, eps)

        val (cusps, effSystem) = computeHouseCusps(ramc, lat, eps, tropAsc, tropMc, houseSystem, frameOffset)
        val asc = EphemerisEngine.mod360(tropAsc - frameOffset)
        val dsc = EphemerisEngine.mod360(asc + 180.0)
        val mc = EphemerisEngine.mod360(tropMc - frameOffset)
        val ic = EphemerisEngine.mod360(mc + 180.0)
        val vtx = EphemerisEngine.mod360(tropVtx - frameOffset)

        val sunAct = chart.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }
            ?: chart.personalityActivations.firstOrNull()
        val moonAct = chart.personalityActivations.firstOrNull { it.body == PlanetBody.MOON }
            ?: sunAct
        val sunLonDeg = sunAct?.lonDeg ?: 0.0
        val moonLonDeg = moonAct?.lonDeg ?: 0.0
        val sunHouse = houseNumberForLongitude(sunLonDeg, cusps)
        val isDay = sunHouse in 7..12
        val pof = if (isDay) {
            EphemerisEngine.mod360(asc + moonLonDeg - sunLonDeg)
        } else {
            EphemerisEngine.mod360(asc + sunLonDeg - moonLonDeg)
        }

        val birthMs = runCatching { java.time.Instant.parse(chart.birthUtcIso).toEpochMilli() }
            .getOrElse { EphemerisEngine.julianDayToUnixMs(jd) }
        val chironRaw = EphemerisEngine.chironLongitudeDeg(birthMs, context)
        val chiron = chironRaw?.let { EphemerisEngine.mod360(it - frameOffset) }
        val meanLilith = EphemerisEngine.mod360(EphemerisEngine.lilithMeanLongitudeDeg(jd) - frameOffset)
        val trueLilith = EphemerisEngine.mod360(EphemerisEngine.lilithTrueLongitudeDeg(jd) - frameOffset)

        fun buildPoint(
            id: String,
            name: String,
            symbol: String,
            pLon: Double,
            retro: Boolean,
            dignity: String,
        ): AstroPointPlacement {
            val norm = EphemerisEngine.mod360(pLon)
            val signIdx = (floor(norm / 30.0).toInt()).coerceIn(0, 11)
            val house = houseNumberForLongitude(norm, cusps)
            val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(norm, context)
            val c13 = buildCanonical13("Personality", name, norm, house, context)
            return AstroPointPlacement(
                id = id,
                name = name,
                symbol = symbol,
                lonDeg = norm,
                retrograde = retro,
                signIndex = signIdx,
                signName = SIGN_NAMES[signIdx],
                signSymbol = SIGN_SYMBOLS[signIdx],
                formattedDegree = EphemerisEngine.formatZodiacCompact(norm),
                house = house,
                dignity = dignity,
                gateSubstructure = sub,
                canonical13 = c13,
            )
        }

        val placements = buildList {
            chart.personalityActivations
                .filter { it.body != PlanetBody.EARTH } // Exclude Earth counterweight from standard astro wheel unless requested; South Node kept!
                .forEach { act ->
                    val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                    add(buildPoint(act.body.key, act.body.displayName, act.body.symbol, act.lonDeg, act.retrograde, astro.dignity))
                }
            chiron?.let { add(buildPoint("chiron", "Chiron", "⚷", it, false, "Wounded Healer")) }
            add(buildPoint("lilith_mean", "Black Moon Lilith (Mean)", "⚸", meanLilith, false, "Mean Apogee"))
            add(buildPoint("lilith_true", "Lilith (True/Osc.)", "⚸'", trueLilith, false, "Osculating Apogee"))
            add(buildPoint("asc", "Ascendant", "Asc", asc, false, "Horizon Angle"))
            add(buildPoint("mc", "Midheaven", "MC", mc, false, "Meridian Angle"))
            add(buildPoint("pof", "Part of Fortune", "⊗", pof, false, if (isDay) "Day Lot" else "Night Lot"))
            add(buildPoint("vertex", "Vertex", "Vx", vtx, false, "Fated Auxiliary Angle"))
        }

        val aspectKinds = AspectKind.entries.filter { aspectConfig.includeMinor || it.isMajor }
        val aspectPoints = placements.filter { it.id !in setOf("lilith_true") }
        val hits = mutableListOf<AspectHit>()
        for (i in aspectPoints.indices) {
            for (j in i + 1 until aspectPoints.size) {
                val a = aspectPoints[i]
                val b = aspectPoints[j]
                if ((a.id == "north_node" && b.id == "south_node") || (a.id == "asc" && b.id == "mc")) continue
                val sep = abs(EphemerisEngine.signedAngleDiff(a.lonDeg, b.lonDeg))
                for (ak in aspectKinds) {
                    val maxOrb = ak.defaultOrbDeg * aspectConfig.orbScale
                    val orb = abs(sep - ak.angleDeg)
                    if (orb <= maxOrb) {
                        hits += AspectHit(
                            pointA = a.name,
                            pointB = b.name,
                            kind = ak,
                            exactAngleDeg = sep,
                            orbDeg = orb,
                            applying = orb <= maxOrb * 0.45,
                        )
                        break
                    }
                }
            }
        }
        hits.sortBy { it.orbDeg }

        val patterns = detectAspectPatterns(placements, hits)
        val elemCounts = mutableMapOf("Fire" to 0, "Earth" to 0, "Air" to 0, "Water" to 0)
        val modCounts = mutableMapOf("Cardinal" to 0, "Fixed" to 0, "Mutable" to 0)
        placements.take(10).forEach { p ->
            val el = SIGN_ELEMENTS[p.signIndex % 4]
            val mo = SIGN_MODALITIES[p.signIndex % 3]
            elemCounts[el] = (elemCounts[el] ?: 0) + 1
            modCounts[mo] = (modCounts[mo] ?: 0) + 1
        }

        val advisory = if (effSystem != houseSystem) {
            "High latitude (${"%.1f".format(lat)}°): ${houseSystem.displayName} is undefined inside the polar circle; fell back to ${effSystem.displayName}."
        } else null

        return AstrologyWheelReport(
            zodiacFrame = frame,
            houseSystem = houseSystem,
            effectiveHouseSystem = effSystem,
            polarFallbackAdvisory = advisory,
            hasCoordinates = hasCoords,
            latitudeDeg = lat,
            longitudeDeg = lon,
            placeLabel = placeLabel,
            ascendantDeg = asc,
            descendantDeg = dsc,
            midheavenDeg = mc,
            imumCoeliDeg = ic,
            partOfFortuneDeg = pof,
            vertexDeg = vtx,
            chironDeg = chiron,
            meanLilithDeg = meanLilith,
            trueLilithDeg = trueLilith,
            houseCuspsDeg = cusps,
            placements = placements,
            aspects = hits,
            patterns = patterns,
            isDayChart = isDay,
            elementBalance = elemCounts,
            modalityBalance = modCounts,
        )
    }

    private fun detectAspectPatterns(
        placements: List<AstroPointPlacement>,
        aspects: List<AspectHit>,
    ): List<AspectPattern> {
        val core = placements.filter { it.id !in setOf("lilith_mean", "lilith_true", "pof", "vertex", "south_node") }
        val byPair = mutableMapOf<Pair<String, String>, AspectKind>()
        aspects.forEach { hit ->
            byPair[hit.pointA to hit.pointB] = hit.kind
            byPair[hit.pointB to hit.pointA] = hit.kind
        }
        val patterns = mutableListOf<AspectPattern>()

        // Stellium (3+ points within 10 deg orb of same core or sign)
        for (i in core.indices) {
            val cluster = core.filter { abs(EphemerisEngine.signedAngleDiff(core[i].lonDeg, it.lonDeg)) <= 10.0 }
            if (cluster.size >= 3) {
                val names = cluster.map { it.name }.sorted()
                val key = names.joinToString(", ")
                if (patterns.none { it.name.startsWith("Stellium") && it.points.containsAll(names) }) {
                    patterns += AspectPattern("Stellium (${cluster.first().signName})", names, "Concentrated focal cluster: $key.")
                }
            }
        }

        // 3-body patterns: Grand Trine, T-Square, Yod
        for (i in core.indices) {
            for (j in i + 1 until core.size) {
                for (k in j + 1 until core.size) {
                    val a = core[i].name
                    val b = core[j].name
                    val c = core[k].name
                    val ab = byPair[a to b]
                    val bc = byPair[b to c]
                    val ac = byPair[a to c]
                    if (ab == AspectKind.TRINE && bc == AspectKind.TRINE && ac == AspectKind.TRINE) {
                        patterns += AspectPattern("Grand Trine", listOf(a, b, c), "Elemental harmonic triangle linking $a, $b, and $c.")
                    }
                    if (ab == AspectKind.OPPOSITION && bc == AspectKind.SQUARE && ac == AspectKind.SQUARE) {
                        patterns += AspectPattern("T-Square (Apex $c)", listOf(a, b, c), "$c channels dynamic tension across $a ☍ $b.")
                    } else if (ac == AspectKind.OPPOSITION && ab == AspectKind.SQUARE && bc == AspectKind.SQUARE) {
                        patterns += AspectPattern("T-Square (Apex $b)", listOf(a, b, c), "$b channels dynamic tension across $a ☍ $c.")
                    } else if (bc == AspectKind.OPPOSITION && ab == AspectKind.SQUARE && ac == AspectKind.SQUARE) {
                        patterns += AspectPattern("T-Square (Apex $a)", listOf(a, b, c), "$a channels dynamic tension across $b ☍ $c.")
                    }
                    if (ab == AspectKind.SEXTILE && bc == AspectKind.QUINCUNX && ac == AspectKind.QUINCUNX) {
                        patterns += AspectPattern("Yod (Apex $c)", listOf(a, b, c), "Finger of Destiny adjusting $a ⚹ $b into focal $c.")
                    } else if (ac == AspectKind.SEXTILE && ab == AspectKind.QUINCUNX && bc == AspectKind.QUINCUNX) {
                        patterns += AspectPattern("Yod (Apex $b)", listOf(a, b, c), "Finger of Destiny adjusting $a ⚹ $c into focal $b.")
                    } else if (bc == AspectKind.SEXTILE && ab == AspectKind.QUINCUNX && ac == AspectKind.QUINCUNX) {
                        patterns += AspectPattern("Yod (Apex $a)", listOf(a, b, c), "Finger of Destiny adjusting $b ⚹ $c into focal $a.")
                    }
                }
            }
        }
        return patterns.distinctBy { "${it.name}:${it.points.sorted()}" }.take(12)
    }

    fun calculateAstrocartography(
        chart: CalculatedChart,
        context: Context? = null,
    ): AstrocartographyReport {
        val jd = chart.birthJdUt
        val eps = EphemerisEngine.trueObliquityDeg(jd)
        val gast = EphemerisEngine.greenwichApparentSiderealTimeDeg(jd)
        val acgBodies = listOf(
            PlanetBody.SUN, PlanetBody.MOON, PlanetBody.MERCURY, PlanetBody.VENUS,
            PlanetBody.MARS, PlanetBody.JUPITER, PlanetBody.SATURN,
            PlanetBody.URANUS, PlanetBody.NEPTUNE, PlanetBody.PLUTO,
        )

        val lats = (-64..64 step 4).map { it.toDouble() }

        fun buildCurvesForTropLon(tropLon: Double): Triple<Double, Double, Pair<List<Pair<Double, Double>>, List<Pair<Double, Double>>>> {
            val (ra, dec) = EphemerisEngine.eclipticToEquatorialDeg(tropLon, 0.0, eps)
            val mcLon = mod180Signed(ra - gast)
            val icLon = mod180Signed(mcLon + 180.0)
            val ascCurve = mutableListOf<Pair<Double, Double>>()
            val dscCurve = mutableListOf<Pair<Double, Double>>()
            val tanDec = tan(dec * DEG)
            for (lat in lats) {
                val arg = (-tan(lat * DEG) * tanDec).coerceIn(-0.9999, 0.9999)
                val haDeg = kotlin.math.acos(arg) / DEG
                ascCurve += lat to mod180Signed(ra - haDeg - gast)
                dscCurve += lat to mod180Signed(ra + haDeg - gast)
            }
            return Triple(mcLon, icLon, ascCurve to dscCurve)
        }

        val lines = acgBodies.map { body ->
            val tropLon = EphemerisEngine.bodyLongitudeDeg(body, jd, chart.input.nodeMode, context)
            val (mcLon, icLon, curves) = buildCurvesForTropLon(tropLon)
            PlanetaryAcgLines(body, mcLon, icLon, curves.first, curves.second)
        }

        val birthMs = runCatching { java.time.Instant.parse(chart.birthUtcIso).toEpochMilli() }
            .getOrElse { EphemerisEngine.julianDayToUnixMs(jd) }
        val chironTropLon = EphemerisEngine.chironLongitudeDeg(birthMs, context)
        val nnTropLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.NORTH_NODE, jd, chart.input.nodeMode, context)
        val extraLines = buildList {
            if (chironTropLon != null) {
                val (mcLon, icLon, curves) = buildCurvesForTropLon(chironTropLon)
                add(ExtraAcgLines("chiron", "Chiron", "⚷", mcLon, icLon, curves.first, curves.second))
            }
            val (mcLon, icLon, curves) = buildCurvesForTropLon(nnTropLon)
            add(ExtraAcgLines("north_node", "North Node", "☊", mcLon, icLon, curves.first, curves.second))
        }

        val cityHits = CITY_PRESETS.map { city ->
            val hits = mutableListOf<Pair<Double, String>>()
            fun checkCityHit(symbol: String, name: String, mcLon: Double, icLon: Double, tropLon: Double) {
                val dMc = abs(mod180Signed(city.longitudeDeg - mcLon))
                val dIc = abs(mod180Signed(city.longitudeDeg - icLon))
                if (dMc <= 5.0) hits += dMc to "$symbol $name MC (${"%.1f".format(dMc)}°)"
                if (dIc <= 5.0) hits += dIc to "$symbol $name IC (${"%.1f".format(dIc)}°)"
                val (ra, dec) = EphemerisEngine.eclipticToEquatorialDeg(tropLon, 0.0, eps)
                val arg = (-tan(city.latitudeDeg * DEG) * tan(dec * DEG))
                if (abs(arg) <= 1.0) {
                    val haDeg = kotlin.math.acos(arg) / DEG
                    val dAsc = abs(mod180Signed(city.longitudeDeg - mod180Signed(ra - haDeg - gast)))
                    val dDsc = abs(mod180Signed(city.longitudeDeg - mod180Signed(ra + haDeg - gast)))
                    if (dAsc <= 5.0) hits += dAsc to "$symbol $name ASC (${"%.1f".format(dAsc)}°)"
                    if (dDsc <= 5.0) hits += dDsc to "$symbol $name DSC (${"%.1f".format(dDsc)}°)"
                }
            }

            lines.forEach { pl ->
                val tropLon = EphemerisEngine.bodyLongitudeDeg(pl.body, jd, chart.input.nodeMode, context)
                checkCityHit(pl.body.symbol, pl.body.displayName, pl.mcLonDeg, pl.icLonDeg, tropLon)
            }
            extraLines.forEach { ex ->
                val lon = if (ex.id == "chiron") chironTropLon else nnTropLon
                if (lon != null) checkCityHit(ex.symbol, ex.displayName, ex.mcLonDeg, ex.icLonDeg, lon)
            }
            val sorted = hits.sortedBy { it.first }
            CityAcgResonance(
                city = city,
                nearestLines = sorted.take(3).map { it.second },
                closestDistanceDeg = sorted.firstOrNull()?.first ?: 99.0,
            )
        }.sortedBy { it.closestDistanceDeg }

        return AstrocartographyReport(chart.birthUtcIso, gast, lines, cityHits, extraLines)
    }

    // -------------------------------------------------------------------------
    // Jyotish Lahiri Sidereal Comparison (automind/resonance/jyotish.py port)
    // -------------------------------------------------------------------------

    private data class NakshatraSpec(val name: String, val lord: String)

    private val NAKSHATRAS = listOf(
        NakshatraSpec("Ashwini", "Ketu"), NakshatraSpec("Bharani", "Venus"), NakshatraSpec("Krittika", "Sun"),
        NakshatraSpec("Rohini", "Moon"), NakshatraSpec("Mrigashira", "Mars"), NakshatraSpec("Ardra", "Rahu"),
        NakshatraSpec("Punarvasu", "Jupiter"), NakshatraSpec("Pushya", "Saturn"), NakshatraSpec("Ashlesha", "Mercury"),
        NakshatraSpec("Magha", "Ketu"), NakshatraSpec("Purva Phalguni", "Venus"), NakshatraSpec("Uttara Phalguni", "Sun"),
        NakshatraSpec("Hasta", "Moon"), NakshatraSpec("Chitra", "Mars"), NakshatraSpec("Swati", "Rahu"),
        NakshatraSpec("Vishakha", "Jupiter"), NakshatraSpec("Anuradha", "Saturn"), NakshatraSpec("Jyeshtha", "Mercury"),
        NakshatraSpec("Mula", "Ketu"), NakshatraSpec("Purva Ashadha", "Venus"), NakshatraSpec("Uttara Ashadha", "Sun"),
        NakshatraSpec("Shravana", "Moon"), NakshatraSpec("Dhanishta", "Mars"), NakshatraSpec("Shatabhisha", "Rahu"),
        NakshatraSpec("Purva Bhadrapada", "Jupiter"), NakshatraSpec("Uttara Bhadrapada", "Saturn"), NakshatraSpec("Revati", "Mercury"),
    )

    private val VIMSHOTTARI_ORDER = listOf(
        "Ketu" to 7.0, "Venus" to 20.0, "Sun" to 6.0, "Moon" to 10.0, "Mars" to 7.0,
        "Rahu" to 18.0, "Jupiter" to 16.0, "Saturn" to 19.0, "Mercury" to 17.0,
    )

    fun lahiriAyanamsaDeg(jdUt: Double): Double {
        val yearsFromJ2000 = (jdUt - EphemerisEngine.J2000_JD) / 365.242199
        return 23.857092 + 0.0139697 * yearsFromJ2000
    }

    fun calculateJyotishComparison(
        chart: CalculatedChart,
        latDeg: Double = chart.input.latitudeDeg ?: 40.7128,
        lonDeg: Double = chart.input.longitudeDeg ?: -74.0060,
        context: Context? = null,
    ): JyotishComparisonReport {
        val jd = chart.birthJdUt
        val ayanamsa = lahiriAyanamsaDeg(jd)
        val eps = EphemerisEngine.trueObliquityDeg(jd)
        val ramc = EphemerisEngine.localSiderealTimeDeg(jd, lonDeg)
        val tropAsc = EphemerisEngine.ascendantDeg(ramc, latDeg, eps)
        val sidAsc = EphemerisEngine.mod360(tropAsc - ayanamsa)
        val ascSignIdx = (floor(sidAsc / 30.0).toInt()).coerceIn(0, 11)

        fun nakPada(sidLon: Double): Triple<NakshatraSpec, Int, String> {
            val norm = EphemerisEngine.mod360(sidLon)
            val span = 360.0 / 27.0 // 13.3333°
            val nakIdx = (floor(norm / span).toInt()).coerceIn(0, 26)
            val inNak = norm - nakIdx * span
            val pada = ((floor(inNak / (span / 4.0)).toInt()) + 1).coerceIn(1, 4)
            val navIdx = (floor(norm / (30.0 / 9.0)).toInt()) % 12
            return Triple(NAKSHATRAS[nakIdx], pada, SIGN_NAMES[navIdx])
        }

        val bodies = listOf(
            PlanetBody.SUN, PlanetBody.MOON, PlanetBody.MARS, PlanetBody.MERCURY,
            PlanetBody.JUPITER, PlanetBody.VENUS, PlanetBody.SATURN,
            PlanetBody.NORTH_NODE, PlanetBody.SOUTH_NODE,
        )

        val placements = buildList {
            val (ascNak, ascPada, ascNav) = nakPada(sidAsc)
            add(
                JyotishPlacement(
                    name = "Lagna (Ascendant)",
                    symbol = "Asc",
                    lahiriLonDeg = sidAsc,
                    rashiSign = SIGN_NAMES[ascSignIdx],
                    rashiHouse = 1,
                    nakshatra = ascNak.name,
                    nakshatraLord = ascNak.lord,
                    pada = ascPada,
                    navamshaSign = ascNav,
                )
            )
            bodies.forEach { b ->
                val tropLon = EphemerisEngine.bodyLongitudeDeg(b, jd, chart.input.nodeMode, context)
                val sidLon = EphemerisEngine.mod360(tropLon - ayanamsa)
                val sIdx = (floor(sidLon / 30.0).toInt()).coerceIn(0, 11)
                val house = ((sIdx - ascSignIdx + 12) % 12) + 1
                val (nak, pada, nav) = nakPada(sidLon)
                val label = when (b) {
                    PlanetBody.NORTH_NODE -> "Rahu (North Node)"
                    PlanetBody.SOUTH_NODE -> "Ketu (South Node)"
                    else -> b.displayName
                }
                add(JyotishPlacement(label, b.symbol, sidLon, SIGN_NAMES[sIdx], house, nak.name, nak.lord, pada, nav))
            }
        }

        val moonPlace = placements.firstOrNull { it.symbol == PlanetBody.MOON.symbol } ?: placements.first()
        val moonSidLon = moonPlace.lahiriLonDeg
        val span = 360.0 / 27.0
        val moonNakIdx = (floor(moonSidLon / span).toInt()).coerceIn(0, 26)
        val fracElapsed = (moonSidLon - moonNakIdx * span) / span
        val startLordIdx = VIMSHOTTARI_ORDER.indexOfFirst { it.first == NAKSHATRAS[moonNakIdx].lord }.coerceAtLeast(0)

        val natalYear = chart.input.birthDate.take(4).toDoubleOrNull() ?: 1990.0
        val curYear = java.time.LocalDate.now().year.toDouble()
        val timeline = mutableListOf<VimshottariDashaPeriod>()
        var cursorYear = natalYear
        for (i in 0 until 9) {
            val (lord, fullYears) = VIMSHOTTARI_ORDER[(startLordIdx + i) % 9]
            val dur = if (i == 0) fullYears * (1.0 - fracElapsed) else fullYears
            val endY = cursorYear + dur
            timeline += VimshottariDashaPeriod(
                lord = lord,
                yearsDuration = dur,
                startYear = cursorYear,
                endYear = endY,
                isCurrent = curYear in cursorYear..endY,
            )
            cursorYear = endY
        }

        val (ascNakSpec, _, _) = nakPada(sidAsc)
        return JyotishComparisonReport(
            ayanamsaLabel = "Chitra Paksha Lahiri Sidereal",
            ayanamsaDeg = ayanamsa,
            siderealAscDeg = sidAsc,
            ascNakshatra = ascNakSpec.name,
            moonNakshatra = moonPlace.nakshatra,
            moonPada = moonPlace.pada,
            placements = placements,
            dashaTimeline = timeline,
            nonEquivalenceNotice = "Jyotish uses Lahiri Chitra Paksha Sidereal (whole-sign Rashis & 27 Nakshatras), distinct from Human Design Tropical and Fagan-Bradley Sidereal frames.",
        )
    }
}
