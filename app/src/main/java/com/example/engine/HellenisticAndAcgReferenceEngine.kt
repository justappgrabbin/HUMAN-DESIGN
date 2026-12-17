package com.example.engine

import android.content.Context
import kotlin.math.abs
import kotlin.math.floor

enum class AcgAngleType(val code: String, val fullName: String, val angleRole: String) {
    MC("MC", "Midheaven (Culminating Overhead)", "Career trajectory, public reputation, visible leadership & highest aspirations."),
    IC("IC", "Imum Coeli (Anticulminating Underfoot)", "Home sanctuary, ancestral roots, private replenishment & inner emotional grounding."),
    ASC("ASC", "Ascendant (Rising Eastern Horizon)", "First-hand physical vitality, immediate persona, personal agency & fresh starts."),
    DSC("DSC", "Descendant (Setting Western Horizon)", "One-to-one partnerships, magnetic mirrors, client work & relational reciprocity."),
}

data class ArabicLotEntry(
    val name: String,
    val formula: String,
    val lonDeg: Double,
    val formattedDegree: String,
    val signName: String,
    val house: Int,
    val gate: Int,
    val line: Int,
    val gift: String,
    val meaning: String,
)

data class AntisciaPair(
    val sourcePoint: String,
    val antiscionLonDeg: Double,
    val contraLonDeg: Double,
    val formattedAntiscion: String,
    val formattedContra: String,
    val natalHits: List<String>,
)

data class EssentialDignityScore(
    val planet: String,
    val signName: String,
    val score: Int,
    val badges: List<String>, // e.g. "Domicile (+5)", "Day Triplicity (+3)"
    val sectStatus: String,   // "In Sect", "Out of Sect", "Neutral"
)

data class ElderFutharkOverlay(
    val runeSymbol: String,
    val runeName: String,
    val meaning: String,
    val degreeRange: String,
    val bodyLabel: String,
)

data class PlanetaryHourInfo(
    val chaldeanDayLord: String,
    val chaldeanHourLord: String,
    val isDaytime: Boolean,
    val hourIndexOneBased: Int, // 1..12
    val summary: String,
)

data class HellenisticChartReport(
    val sectLabel: String,
    val dayLord: String,
    val planetaryHour: PlanetaryHourInfo,
    val dignityScores: List<EssentialDignityScore>,
    val lots: List<ArabicLotEntry>,
    val antiscia: List<AntisciaPair>,
    val runeOverlays: List<ElderFutharkOverlay>,
)

data class AcgLineInterpretation(
    val bodyId: String,
    val displayName: String,
    val symbol: String,
    val coreTheme: String,
    val angleMeanings: Map<AcgAngleType, String>,
)

/**
 * Hellenistic & Algorithmic Astrology extensions (Essential Dignities, 7 Hermetic Lots,
 * Antiscia / Contra-Antiscia, Chaldean Planetary Hours, Elder Futhark Rune overlay)
 * plus complete 12-body x 4-angle Astrocartography Reference Guide.
 */
object HellenisticAndAcgReferenceEngine {

    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
    )

    // Chaldean order from slowest to fastest: Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon
    private val CHALDEAN_ORDER = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")

    // Day-of-week DayOfWeek.value (1=Mon..7=Sun) -> Chaldean Day Ruler
    private val DAY_RULERS = mapOf(
        1 to "Moon",
        2 to "Mars",
        3 to "Mercury",
        4 to "Jupiter",
        5 to "Venus",
        6 to "Saturn",
        7 to "Sun",
    )

    // Traditional Triplicity Rulers per element: Pair(DayRuler, NightRuler)
    private fun triplicityRuler(signIdx: Int, isDay: Boolean): String = when (signIdx % 4) {
        0 -> if (isDay) "Sun" else "Jupiter"        // Fire
        1 -> if (isDay) "Venus" else "Moon"         // Earth
        2 -> if (isDay) "Saturn" else "Mercury"     // Air
        else -> if (isDay) "Venus" else "Mars"      // Water
    }

    private data class RuneSpec(val glyph: String, val name: String, val essence: String)

    // 24 Elder Futhark Runes mapped 15° each starting 0° Aries
    private val ELDER_FUTHARK = listOf(
        RuneSpec("ᚠ", "Fehu", "Mobile wealth, generative spark, stewarded abundance"),
        RuneSpec("ᚢ", "Uruz", "Untamed vitality, primal endurance, organic courage"),
        RuneSpec("ᚦ", "Thurisaz", "Threshold protection, decisive boundary, catalytic clarity"),
        RuneSpec("ᚨ", "Ansuz", "Inspired speech, signal transmission, ancestral counsel"),
        RuneSpec("ᚱ", "Raidho", "Rhythmic journey, right timing, aligned order"),
        RuneSpec("ᚲ", "Kenaz", "Torch of craft, discerning illumination, transformative fire"),
        RuneSpec("ᚷ", "Gebo", "Balanced gift-exchange, sovereign alliance, hospitality"),
        RuneSpec("ᚹ", "Wunjo", "Harmonic kinship, quiet joy, shared accord"),
        RuneSpec("ᚺ", "Hagalaz", "Crystallising disruption, clearing stale forms, resilience"),
        RuneSpec("ᚾ", "Nauthiz", "Focused constraint, necessity-born ingenuity, patient grit"),
        RuneSpec("ᛁ", "Isa", "Still concentration, crystalline pause, boundary integrity"),
        RuneSpec("ᛃ", "Jera", "Seasonal harvest, patient cycle completion, earned fruit"),
        RuneSpec("ᛇ", "Eihwaz", "Vertical axis, endurance across transitions, deep rooting"),
        RuneSpec("ᛈ", "Perthro", "Unseen timing, sacred mystery, intuition in uncertainty"),
        RuneSpec("ᛉ", "Algiz", "Protective awareness, upright sanctuary, somatic alert"),
        RuneSpec("ᛊ", "Sowilo", "Solar coherence, guiding light, wholehearted clarity"),
        RuneSpec("ᛏ", "Tiwaz", "Principled courage, fair stewardship, upright north star"),
        RuneSpec("ᛒ", "Berkano", "Tender growth, sheltering gestation, quiet renewal"),
        RuneSpec("ᛖ", "Ehwaz", "Mutual trust in motion, loyal stride, partnership sync"),
        RuneSpec("ᛗ", "Mannaz", "Reflective humanity, collective mind, self-knowledge"),
        RuneSpec("ᛚ", "Laguz", "Subtle intuition, fluid adaptability, emotional depth"),
        RuneSpec("ᛜ", "Ingwaz", "Gestating seed, quiet potential before release"),
        RuneSpec("ᛞ", "Dagaz", "Threshold dawn, paradigm shift, clear awakening"),
        RuneSpec("ᛟ", "Othala", "Enduring heritage, living sanctuary, ancestral home"),
    )

    fun runeForLongitude(lonDeg: Double, label: String): ElderFutharkOverlay {
        val norm = EphemerisEngine.mod360(lonDeg)
        val idx = (floor(norm / 15.0).toInt()).coerceIn(0, 23)
        val spec = ELDER_FUTHARK[idx]
        val startDeg = idx * 15
        return ElderFutharkOverlay(
            runeSymbol = spec.glyph,
            runeName = spec.name,
            meaning = spec.essence,
            degreeRange = "${startDeg}°–${startDeg + 15}°",
            bodyLabel = label,
        )
    }

    fun buildHellenisticReport(
        chart: CalculatedChart,
        wheel: AstrologyWheelReport,
        context: Context? = null,
    ): HellenisticChartReport {
        val isDay = wheel.isDayChart
        val sectLabel = if (isDay) "Diurnal (Day Chart · Sun above horizon)" else "Nocturnal (Night Chart · Sun below horizon)"

        // Parse local birth date/time for Planetary Hour approximation (sunrise ~06:00, sunset ~18:00 local)
        val dowValue = runCatching { java.time.LocalDate.parse(chart.input.birthDate).dayOfWeek.value }.getOrDefault(5)
        val dayLord = DAY_RULERS[dowValue] ?: "Sun"
        val hourDecimal = runCatching {
            val parts = chart.input.birthTime.split(":")
            parts[0].toInt() + parts[1].toInt() / 60.0
        }.getOrDefault(12.0)
        val isDaytimeClock = hourDecimal in 6.0..<18.0
        val hourSinceSunrise = if (isDaytimeClock) {
            floor(hourDecimal - 6.0).toInt().coerceIn(0, 11)
        } else {
            val afterSunset = if (hourDecimal >= 18.0) hourDecimal - 18.0 else hourDecimal + 6.0
            12 + floor(afterSunset).toInt().coerceIn(0, 11)
        }
        val dayStartIdx = CHALDEAN_ORDER.indexOf(dayLord).coerceAtLeast(0)
        val hourLord = CHALDEAN_ORDER[(dayStartIdx + hourSinceSunrise) % 7]
        val hourIdx1Based = (hourSinceSunrise % 12) + 1
        val phInfo = PlanetaryHourInfo(
            chaldeanDayLord = dayLord,
            chaldeanHourLord = hourLord,
            isDaytime = isDaytimeClock,
            hourIndexOneBased = hourIdx1Based,
            summary = "Day of $dayLord · ${if (isDaytimeClock) "Day" else "Night"} Hour $hourIdx1Based ruled by $hourLord",
        )

        // Traditional Essential Dignities (Classical 7)
        val classicalIds = setOf("sun", "moon", "mercury", "venus", "mars", "jupiter", "saturn")
        val dignityScores = wheel.placements.filter { it.id in classicalIds }.map { p ->
            val signIdx = p.signIndex
            val badges = mutableListOf<String>()
            var score = 0
            if (p.dignity.contains("Domicile")) {
                score += 5
                badges += "Domicile (+5)"
            }
            if (p.dignity.contains("Exaltation")) {
                score += 4
                badges += "Exaltation (+4)"
            }
            if (triplicityRuler(signIdx, isDay) == p.name) {
                score += 3
                badges += "Triplicity (+3)"
            }
            if (p.dignity.contains("Detriment")) {
                score -= 5
                badges += "Detriment (-5)"
            }
            if (p.dignity.contains("Fall")) {
                score -= 4
                badges += "Fall (-4)"
            }
            if (badges.isEmpty()) badges += "Peregrine (0)"
            val sectStatus = when (p.id) {
                "sun", "jupiter", "saturn" -> if (isDay) "In Sect (Diurnal)" else "Contrary to Sect"
                "moon", "venus", "mars" -> if (!isDay) "In Sect (Nocturnal)" else "Contrary to Sect"
                else -> "Neutral (Mercury)"
            }
            EssentialDignityScore(p.name, "${p.signSymbol} ${p.signName}", score, badges, sectStatus)
        }

        // 7 Classical Hermetic Lots
        val asc = wheel.ascendantDeg
        val sunLon = wheel.placements.firstOrNull { it.id == "sun" }?.lonDeg ?: 0.0
        val moonLon = wheel.placements.firstOrNull { it.id == "moon" }?.lonDeg ?: 0.0
        val mercLon = wheel.placements.firstOrNull { it.id == "mercury" }?.lonDeg ?: 0.0
        val venLon = wheel.placements.firstOrNull { it.id == "venus" }?.lonDeg ?: 0.0
        val marsLon = wheel.placements.firstOrNull { it.id == "mars" }?.lonDeg ?: 0.0
        val jupLon = wheel.placements.firstOrNull { it.id == "jupiter" }?.lonDeg ?: 0.0
        val satLon = wheel.placements.firstOrNull { it.id == "saturn" }?.lonDeg ?: 0.0

        val fortune = EphemerisEngine.mod360(if (isDay) asc + moonLon - sunLon else asc + sunLon - moonLon)
        val spirit = EphemerisEngine.mod360(if (isDay) asc + sunLon - moonLon else asc + moonLon - sunLon)
        val eros = EphemerisEngine.mod360(if (isDay) asc + venLon - spirit else asc + spirit - venLon)
        val necessity = EphemerisEngine.mod360(if (isDay) asc + fortune - mercLon else asc + mercLon - fortune)
        val victory = EphemerisEngine.mod360(if (isDay) asc + jupLon - spirit else asc + spirit - jupLon)
        val courage = EphemerisEngine.mod360(if (isDay) asc + marsLon - fortune else asc + fortune - marsLon)
        val nemesis = EphemerisEngine.mod360(if (isDay) asc + satLon - fortune else asc + fortune - satLon)

        fun buildLot(name: String, formula: String, lon: Double, meaning: String): ArabicLotEntry {
            val sIdx = (floor(lon / 30.0).toInt()).coerceIn(0, 11)
            val house = AstrologyEngine.houseNumberForLongitude(lon, wheel.houseCuspsDeg)
            val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(lon, context)
            val gk = GeneKeysEngine.keyForGate(sub.gate)
            return ArabicLotEntry(
                name = name,
                formula = formula,
                lonDeg = lon,
                formattedDegree = EphemerisEngine.formatZodiacCompact(lon),
                signName = SIGN_NAMES[sIdx],
                house = house,
                gate = sub.gate,
                line = sub.line,
                gift = gk.gift,
                meaning = meaning,
            )
        }

        val lots = listOf(
            buildLot("Lot of Fortune (Tyche)", if (isDay) "ASC + ☽ - ☉" else "ASC + ☉ - ☽", fortune, "Body circumstances, material rhythm, physical thriving."),
            buildLot("Lot of Spirit (Daimon)", if (isDay) "ASC + ☉ - ☽" else "ASC + ☽ - ☉", spirit, "Intentional agency, mind, career calling, soul direction."),
            buildLot("Lot of Eros (Desire)", if (isDay) "ASC + ♀ - Spirit" else "ASC + Spirit - ♀", eros, "Heart-led yearning, passionate devotion & affinity."),
            buildLot("Lot of Necessity (Ananke)", if (isDay) "ASC + Fortune - ☿" else "ASC + ☿ - Fortune", necessity, "Karmic constraints, binding obligations & mastery edges."),
            buildLot("Lot of Victory (Nike)", if (isDay) "ASC + ♃ - Spirit" else "ASC + Spirit - ♃", victory, "Confidence, wise alliances & successful endeavours."),
            buildLot("Lot of Courage (Tolma)", if (isDay) "ASC + ♂ - Fortune" else "ASC + Fortune - ♂", courage, "Bold initiative, executive grit & boundary defense."),
            buildLot("Lot of Nemesis", if (isDay) "ASC + ♄ - Fortune" else "ASC + Fortune - ♄", nemesis, "Hidden weights, humility lessons & sober recalibration."),
        )

        // Antiscia & Contra-Antiscia (solstice mirror 0° Cancer / 0° Capricorn)
        val antiscia = wheel.placements.take(9).map { p ->
            val anti = EphemerisEngine.mod360(180.0 - p.lonDeg)
            val contra = EphemerisEngine.mod360(360.0 - p.lonDeg)
            val hits = mutableListOf<String>()
            wheel.placements.forEach { other ->
                if (other.id == p.id) return@forEach
                val dAnti = abs(EphemerisEngine.signedAngleDiff(anti, other.lonDeg))
                val dContra = abs(EphemerisEngine.signedAngleDiff(contra, other.lonDeg))
                if (dAnti <= 2.0) hits += "Antiscion ☌ ${other.name} (${"%.2f".format(dAnti)}°)"
                if (dContra <= 2.0) hits += "Contra-Antiscion ☌ ${other.name} (${"%.2f".format(dContra)}°)"
            }
            AntisciaPair(
                sourcePoint = "${p.symbol} ${p.name} (${p.formattedDegree})",
                antiscionLonDeg = anti,
                contraLonDeg = contra,
                formattedAntiscion = EphemerisEngine.formatZodiacCompact(anti),
                formattedContra = EphemerisEngine.formatZodiacCompact(contra),
                natalHits = hits,
            )
        }

        // Norse Elder Futhark Overlay for Key Angles & Luminaries
        val runeOverlays = listOfNotNull(
            wheel.placements.firstOrNull { it.id == "sun" }?.let { runeForLongitude(it.lonDeg, "☉ Sun") },
            wheel.placements.firstOrNull { it.id == "moon" }?.let { runeForLongitude(it.lonDeg, "☽ Moon") },
            runeForLongitude(wheel.ascendantDeg, "Asc Ascendant"),
            runeForLongitude(wheel.midheavenDeg, "MC Midheaven"),
        )

        return HellenisticChartReport(
            sectLabel = sectLabel,
            dayLord = dayLord,
            planetaryHour = phInfo,
            dignityScores = dignityScores,
            lots = lots,
            antiscia = antiscia,
            runeOverlays = runeOverlays,
        )
    }

    val ACG_REFERENCE: List<AcgLineInterpretation> = listOf(
        AcgLineInterpretation(
            bodyId = "sun",
            displayName = "Sun",
            symbol = "☉",
            coreTheme = "Vitality, visibility, core authority & creative leadership.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Brightest career recognition, public confidence, natural executive spotlight.",
                AcgAngleType.IC to "Deep solar renewal at home; proud, warm sanctuary and family coherence.",
                AcgAngleType.ASC to "High physical vitality, charismatic presence, authentic self-expression.",
                AcgAngleType.DSC to "Attracts confident, generous partners and luminous collaborators.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "moon",
            displayName = "Moon",
            symbol = "☽",
            coreTheme = "Belonging, emotional memory, home instinct & public receptivity.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Responsive public intuition; nurturing leadership in community-facing roles.",
                AcgAngleType.IC to "Classic 'feels like home' meridian—domestic comfort, rooted memories & rest.",
                AcgAngleType.ASC to "Heightened emotional empathy and intuitive sensitivity to daily spaces.",
                AcgAngleType.DSC to "Draws emotionally warm, caring companions; strong domestic nesting themes.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "mercury",
            displayName = "Mercury",
            symbol = "☿",
            coreTheme = "Mind, writing, commerce, learning & rapid local exchange.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Thrives in writing, speaking, media, teaching, trade & agile thinking.",
                AcgAngleType.IC to "Lively home study, reading sanctuary, bustling conversations with neighbours.",
                AcgAngleType.ASC to "Mental sharpness, curiosity, eloquent self-presentation & rapid errands.",
                AcgAngleType.DSC to "Attracts witty, curious partners, clever negotiators & study peers.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "venus",
            displayName = "Venus",
            symbol = "♀",
            coreTheme = "Ease, beauty, romance, diplomacy, art & financial harmony.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Effortless goodwill in public work; arts, aesthetics, design & graceful prestige.",
                AcgAngleType.IC to "Aesthetically harmonious home life, gentle sensory pleasure & family peace.",
                AcgAngleType.ASC to "Social grace, magnetic charm, self-care, romance & ease in one's skin.",
                AcgAngleType.DSC to "Classic romance & harmonious partnership line; warm mutual affection.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "mars",
            displayName = "Mars",
            symbol = "♂",
            coreTheme = "Drive, courage, physical energy, initiative & competitive edge.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Bold ambition and solo enterprise; watch pacing to avoid workaholic burnout.",
                AcgAngleType.IC to "Active household renovation or athletic grit; clear emotional boundaries help.",
                AcgAngleType.ASC to "High adrenaline, fearless direct action, fitness focus & independence.",
                AcgAngleType.DSC to "Intense passionate sparks; channel competition cleanly so friction stays healthy.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "jupiter",
            displayName = "Jupiter",
            symbol = "♃",
            coreTheme = "Expansion, synchronicity, prosperity, travel & mentorship.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Career breakthroughs, generous mentors, international reach & optimism.",
                AcgAngleType.IC to "Spacious hospitality, abundant household life, philosophical grounding.",
                AcgAngleType.ASC to "Cheerful confidence, luck through exploration, generous physical vitality.",
                AcgAngleType.DSC to "Attracts uplifting, wise, open-hearted allies and beneficial contracts.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "saturn",
            displayName = "Saturn",
            symbol = "♄",
            coreTheme = "Structure, long-term mastery, accountability & realism.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Serious earned authority and enduring foundations through patient discipline.",
                AcgAngleType.IC to "Sober private reflection; rewards careful stewardship of property and duties.",
                AcgAngleType.ASC to "Focused self-restraint, mature boundaries & durable long-arc resilience.",
                AcgAngleType.DSC to "Committed, tested alliances demanding clear agreements and mutual respect.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "uranus",
            displayName = "Uranus",
            symbol = "♅",
            coreTheme = "Breakthrough, freedom, innovation & sudden shifts.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Unconventional career pivots, inventive technology & independent vocation.",
                AcgAngleType.IC to "Unusual living rhythms or sudden moves breaking out of inherited habits.",
                AcgAngleType.ASC to "Electric originality, rapid personal reinvention & authenticity.",
                AcgAngleType.DSC to "Attracts eccentric, freedom-loving collaborators and unexpected meetings.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "neptune",
            displayName = "Neptune",
            symbol = "♆",
            coreTheme = "Imagination, music, spirituality, empathy & porous boundaries.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Inspired artistry, film, healing or contemplative work; verify practical terms.",
                AcgAngleType.IC to "Dreamy peaceful retreat near water; keep grounded household routines.",
                AcgAngleType.ASC to "Poetic sensitivity and compassionate aura; honour rest to avoid fog.",
                AcgAngleType.DSC to "Soulful romantic idealism; practice candid clarity in shared expectations.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "pluto",
            displayName = "Pluto",
            symbol = "♇",
            coreTheme = "Deep regeneration, truth-telling, power & psychological depth.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Profound vocational transformation, research mastery & deep influence.",
                AcgAngleType.IC to "Excavating ancestral patterns and rebuilding bedrock personal integrity.",
                AcgAngleType.ASC to "Magnetic intensity and shedding superficial masks completely.",
                AcgAngleType.DSC to "Transformative deep bonds exposing hidden truths and shared power.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "chiron",
            displayName = "Chiron",
            symbol = "⚷",
            coreTheme = "The Wounded Healer: medicine, teaching & compassionate integration.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Mentorship, healing arts & sharing hard-won wisdom publicly.",
                AcgAngleType.IC to "Tender healing of old family tenderness inside safe private walls.",
                AcgAngleType.ASC to "Honest vulnerability turning sensitivity into steady empathy.",
                AcgAngleType.DSC to "Therapeutic, deeply honest mirrors calling forward mutual growth.",
            ),
        ),
        AcgLineInterpretation(
            bodyId = "north_node",
            displayName = "North Node",
            symbol = "☊",
            coreTheme = "Evolutionary edge, unfamiliar growth & future destiny.",
            angleMeanings = mapOf(
                AcgAngleType.MC to "Public stepping-stone calling you toward uncharted vocational growth.",
                AcgAngleType.IC to "Cultivating a consciously chosen new sense of home and belonging.",
                AcgAngleType.ASC to "Stepping boldly into unfamiliar territory to refine authentic direction.",
                AcgAngleType.DSC to "Fated collaborations stretching you beyond old relational comfort zones.",
            ),
        ),
    )

    fun acgReferenceFor(bodyId: String): AcgLineInterpretation =
        ACG_REFERENCE.firstOrNull { it.bodyId == bodyId } ?: ACG_REFERENCE.first()
}
