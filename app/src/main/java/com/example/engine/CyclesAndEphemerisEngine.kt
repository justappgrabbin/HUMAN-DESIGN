package com.example.engine

import android.content.Context
import com.example.firebase.NodeCalculationMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.roundToLong

data class LunarPhaseEvent(
    val phaseName: String,
    val exactTimeUtc: String,
    val exactTimeMs: Long,
    val sunGateLine: String,
    val moonGateLine: String,
    val moonSignCompact: String,
    val isEclipse: Boolean,
    val eclipseKind: String?, // "Solar Eclipse" / "Lunar Eclipse" / null
    val lunarLatDeg: Double,
)

data class EphemerisTransitionEvent(
    val timeUtc: String,
    val timeMs: Long,
    val body: PlanetBody,
    val toGate: Int,
    val toLine: Int,
    val toColor: Int,
    val toTone: Int,
    val signCompact: String,
    val completesNatalChannel: String?,
)

data class ReflectorMoonDay(
    val dayIndex: Int,
    val dateUtc: String,
    val moonGate: Int,
    val moonLine: Int,
    val moonSign: String,
    val temporaryChannels: List<String>,
    val temporaryCenters: List<CenterId>,
    val note: String,
)

data class ReflectorLunarCycleReport(
    val startDateUtc: String,
    val natalIsReflector: Boolean,
    val days: List<ReflectorMoonDay>,
    val summaryNote: String,
)

data class GlobalCycleContext(
    val epochName: String,
    val yearRange: String,
    val backgroundCross: String,
    val keyGates: List<Int>,
    val description: String,
    val shift2027Contrast: String,
)

data class ExtendedCyclesReport(
    val lunarReturn: PlanetaryReturnResult,
    val jupiterReturn: PlanetaryReturnResult,
    val nodalReturn: PlanetaryReturnResult,
    val inverseNodalReturn: PlanetaryReturnResult,
    val hdNewYearUtc: String,
    val hdNewYearYear: Int,
    val lunarPhasesAndEclipses: List<LunarPhaseEvent>,
    val globalCycleContext: GlobalCycleContext,
    val ephemerisTransitions: List<EphemerisTransitionEvent>,
)

/**
 * Extended Cycles, Returns (Lunar, Jupiter, Nodal, Inverse Nodal), Phases, Eclipses,
 * Human Design New Year (Gate 41.1 = 302°), 2027 Global Cycle Context, Ephemeris Calendar,
 * and Reflector 28.5-Day Lunar Tracker.
 */
object CyclesAndEphemerisEngine {

    private const val MS_PER_DAY = 86_400_000.0
    private const val TROPICAL_YEAR_DAYS = 365.24217

    fun computeExtendedCycles(
        natalChart: CalculatedChart,
        referenceYear: Int,
        referenceInstant: Instant = Instant.now(),
        context: Context? = null,
        transitionDays: Int = 30,
    ): ExtendedCyclesReport {
        val natalMs = Instant.parse(natalChart.birthUtcIso).toEpochMilli()
        val refMs = referenceInstant.toEpochMilli()
        val natalMoon = natalChart.personalityActivations.first { it.body == PlanetBody.MOON }.lonDeg
        val natalJup = natalChart.personalityActivations.first { it.body == PlanetBody.JUPITER }.lonDeg
        val natalNode = natalChart.personalityActivations.first { it.body == PlanetBody.NORTH_NODE }.lonDeg
        val natalSNode = natalChart.personalityActivations.first { it.body == PlanetBody.SOUTH_NODE }.lonDeg

        // 1. Next Lunar Return (closest 29-day window around referenceInstant)
        val lr = findBodyPass(
            body = PlanetBody.MOON,
            title = "Monthly Lunar Return (~27.3 days)",
            targetLon = natalMoon,
            startMs = refMs - 2L * 86_400_000L,
            endMs = refMs + 28L * 86_400_000L,
            stepHours = 6.0,
            nodeMode = natalChart.input.nodeMode,
            context = context,
        )

        // 2. Jupiter Return (nearest ~11.86-year cycle to referenceYear)
        val natalYear = natalChart.input.birthDate.take(4).toIntOrNull() ?: 1990
        val refAge = (referenceYear - natalYear).coerceAtLeast(1)
        val jupCycleNum = ((refAge / 11.86).toInt() + if (refAge % 12 > 6) 1 else 0).coerceAtLeast(1)
        val jupCenterMs = natalMs + (jupCycleNum * 11.862 * TROPICAL_YEAR_DAYS * MS_PER_DAY).roundToLong()
        val jr = findBodyPass(
            body = PlanetBody.JUPITER,
            title = "Jupiter Return #$jupCycleNum (~Age ${jupCycleNum * 12})",
            targetLon = natalJup,
            startMs = jupCenterMs - 220L * 86_400_000L,
            endMs = jupCenterMs + 220L * 86_400_000L,
            stepHours = 48.0,
            nodeMode = natalChart.input.nodeMode,
            context = context,
        )

        // 3. Nodal Return (~18.61y) & Inverse Nodal Return (~9.3y)
        val nodeCycle = (((refAge / 18.61).toInt()) + 1).coerceAtLeast(1)
        val nodeCenterMs = natalMs + (nodeCycle * 18.613 * TROPICAL_YEAR_DAYS * MS_PER_DAY).roundToLong()
        val nr = findBodyPass(
            body = PlanetBody.NORTH_NODE,
            title = "Nodal Return #$nodeCycle (Age ~${(nodeCycle * 18.6).toInt()})",
            targetLon = natalNode,
            startMs = nodeCenterMs - 180L * 86_400_000L,
            endMs = nodeCenterMs + 180L * 86_400_000L,
            stepHours = 48.0,
            nodeMode = natalChart.input.nodeMode,
            context = context,
        )

        val invOffset = if (refAge < 18) 9.3 else 27.9
        val invCenterMs = natalMs + (invOffset * TROPICAL_YEAR_DAYS * MS_PER_DAY).roundToLong()
        val inr = findBodyPass(
            body = PlanetBody.NORTH_NODE,
            title = "Inverse Nodal Return (Age ~${invOffset.toInt()})",
            targetLon = natalSNode,
            startMs = invCenterMs - 180L * 86_400_000L,
            endMs = invCenterMs + 180L * 86_400_000L,
            stepHours = 48.0,
            nodeMode = natalChart.input.nodeMode,
            context = context,
        )

        // 4. HD New Year (Sun entering 302.0° = Gate 41.1 around Jan 21–23 of referenceYear)
        val hdNyStart = ZonedDateTime.of(referenceYear, 1, 18, 0, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val hdNyEnd = ZonedDateTime.of(referenceYear, 1, 26, 0, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val hdNy = findBodyPass(
            body = PlanetBody.SUN,
            title = "HD New Year (Gate 41.1)",
            targetLon = 302.0,
            startMs = hdNyStart,
            endMs = hdNyEnd,
            stepHours = 6.0,
            nodeMode = natalChart.input.nodeMode,
            context = context,
        )

        // 5. Lunar Phases & Eclipses (+/- 120 days around referenceInstant)
        val phases = computeLunarPhasesAndEclipses(
            startMs = refMs - 45L * 86_400_000L,
            endMs = refMs + 120L * 86_400_000L,
            context = context,
        )

        // 6. Global Cycle Context
        val global = if (referenceYear < 2027) {
            GlobalCycleContext(
                epochName = "Cross of Planning (First Line Cycle)",
                yearRange = "1615 – Feb 2027",
                backgroundCross = "Right Angle Cross of Planning (37/40 | 9/16)",
                keyGates = listOf(37, 40, 9, 16),
                description = "Global evolutionary background rooted in institutional bargains, tribal support structures (37-40), focused detail, and institutional mastery.",
                shift2027Contrast = "In February 2027, the background precession shifts into the Cross of the Sleeping Phoenix (55/59 | 34/20) — emphasizing sovereign individual empowerment (20-34), emotional spirit mutation (55), and decline of automatic institutional bargains.",
            )
        } else {
            GlobalCycleContext(
                epochName = "Cross of the Sleeping Phoenix (6th Line Shift)",
                yearRange = "Feb 2027 – ~2438",
                backgroundCross = "Right Angle Cross of the Sleeping Phoenix (55/59 | 34/20)",
                keyGates = listOf(55, 59, 34, 20),
                description = "Post-2027 global epoch centered on individual self-sufficiency (Channel 20-34), acoustic/splenic awareness, Solar Plexus mutation (Gate 55), and aura-driven bonding.",
                shift2027Contrast = "Contrasts sharply with the outgoing 1615–2027 Cross of Planning (37/40 | 9/16) — collective institutional safety nets yield to individual Strategy & Authority clarity.",
            )
        }

        // 7. Interactive Ephemeris Transition Calendar
        val transitions = computeEphemerisTransitions(
            natalChart = natalChart,
            startMs = refMs,
            days = transitionDays.coerceIn(7, 45),
            context = context,
        )

        return ExtendedCyclesReport(
            lunarReturn = lr,
            jupiterReturn = jr,
            nodalReturn = nr,
            inverseNodalReturn = inr,
            hdNewYearUtc = hdNy.primaryPass?.exactTimeUtc ?: "$referenceYear-01-22 (Approx)",
            hdNewYearYear = referenceYear,
            lunarPhasesAndEclipses = phases,
            globalCycleContext = global,
            ephemerisTransitions = transitions,
        )
    }

    private fun findBodyPass(
        body: PlanetBody,
        title: String,
        targetLon: Double,
        startMs: Long,
        endMs: Long,
        stepHours: Double,
        nodeMode: NodeCalculationMode,
        context: Context?,
    ): PlanetaryReturnResult {
        val cStart = startMs.coerceAtLeast(EphemerisEngine.EPHEMERIS_START_MS)
        val cEnd = endMs.coerceAtMost(EphemerisEngine.EPHEMERIS_END_MS)
        if (cStart >= cEnd) {
            return PlanetaryReturnResult(body.displayName, title, "out_of_range", targetLon, "", "", emptyList(), null, null, emptyList())
        }
        val stepMs = (stepHours * 3_600_000.0).roundToLong().coerceAtLeast(1_800_000L)
        fun lonAt(t: Long) = EphemerisEngine.bodyLongitudeDeg(body, EphemerisEngine.unixMsToJulianDay(t), nodeMode, context)
        fun diffAt(t: Long) = EphemerisEngine.signedAngleDiff(lonAt(t), targetLon)

        val passes = mutableListOf<ReturnPass>()
        var prevT = cStart
        var prevD = diffAt(prevT)
        var t = cStart + stepMs
        while (t <= cEnd + stepMs) {
            val curT = t.coerceAtMost(cEnd)
            val curD = diffAt(curT)
            if (abs(curD - prevD) < 90.0 && ((prevD <= 0.0 && curD > 0.0) || (prevD >= 0.0 && curD < 0.0))) {
                var lo = prevT
                var hi = curT
                var loD = prevD
                repeat(24) {
                    val mid = (lo + hi) / 2L
                    val midD = diffAt(mid)
                    if ((loD <= 0.0 && midD <= 0.0) || (loD >= 0.0 && midD >= 0.0)) {
                        lo = mid
                        loD = midD
                    } else {
                        hi = mid
                    }
                }
                val exT = (lo + hi) / 2L
                val speed = EphemerisEngine.bodySpeedDegPerDay(body, EphemerisEngine.unixMsToJulianDay(exT), nodeMode, context)
                val dir = when {
                    abs(speed) < 1e-4 -> "stationary"
                    speed > 0 -> "direct"
                    else -> "retrograde"
                }
                val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(lonAt(exT), context)
                if (passes.none { abs(it.exactTimeMs - exT) < 43_200_000L }) {
                    passes += ReturnPass(Instant.ofEpochMilli(exT).toString(), exT, lonAt(exT), dir, "${sub.gate}.${sub.line}")
                }
            }
            prevT = curT
            prevD = curD
            if (curT == cEnd) break
            t += stepMs
        }
        return PlanetaryReturnResult(
            bodyName = body.displayName,
            title = title,
            status = if (passes.isNotEmpty()) "ok" else "not_found",
            targetLongitudeDeg = targetLon,
            windowStartUtc = Instant.ofEpochMilli(cStart).toString(),
            windowEndUtc = Instant.ofEpochMilli(cEnd).toString(),
            passes = passes,
            primaryPass = passes.firstOrNull(),
            annualGatesTheme = null,
            bridgedChannels = emptyList(),
        )
    }

    fun computeLunarPhasesAndEclipses(
        startMs: Long,
        endMs: Long,
        context: Context? = null,
    ): List<LunarPhaseEvent> {
        val cStart = startMs.coerceAtLeast(EphemerisEngine.EPHEMERIS_START_MS)
        val cEnd = endMs.coerceAtMost(EphemerisEngine.EPHEMERIS_END_MS)
        if (cStart >= cEnd) return emptyList()
        val targets = listOf(0.0 to "New Moon", 90.0 to "First Quarter", 180.0 to "Full Moon", 270.0 to "Last Quarter")
        val stepMs = 12L * 3_600_000L

        fun elongAt(t: Long): Double {
            val jd = EphemerisEngine.unixMsToJulianDay(t)
            val s = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, jd, NodeCalculationMode.TRUE, context)
            val m = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MOON, jd, NodeCalculationMode.TRUE, context)
            return EphemerisEngine.mod360(m - s)
        }

        val events = mutableListOf<LunarPhaseEvent>()
        var prevT = cStart
        var prevE = elongAt(prevT)
        var t = cStart + stepMs
        while (t <= cEnd) {
            val curE = elongAt(t)
            for ((targetDeg, label) in targets) {
                val d1 = EphemerisEngine.signedAngleDiff(prevE, targetDeg)
                val d2 = EphemerisEngine.signedAngleDiff(curE, targetDeg)
                if (abs(d2 - d1) < 90.0 && d1 <= 0.0 && d2 > 0.0) {
                    var lo = prevT
                    var hi = t
                    repeat(20) {
                        val mid = (lo + hi) / 2L
                        if (EphemerisEngine.signedAngleDiff(elongAt(mid), targetDeg) <= 0.0) lo = mid else hi = mid
                    }
                    val exT = (lo + hi) / 2L
                    val jd = EphemerisEngine.unixMsToJulianDay(exT)
                    val sLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, jd, NodeCalculationMode.TRUE, context)
                    val mLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MOON, jd, NodeCalculationMode.TRUE, context)
                    val mLat = EphemerisEngine.lunarEclipticLatitudeDeg(jd)
                    val sSub = BodyGraphAnalyzer.longitudeToGateSubstructure(sLon, context)
                    val mSub = BodyGraphAnalyzer.longitudeToGateSubstructure(mLon, context)
                    val eclipseKind = when {
                        targetDeg == 0.0 && abs(mLat) <= 1.54 -> "Solar Eclipse (|β|=${"%.2f".format(abs(mLat))}°)"
                        targetDeg == 180.0 && abs(mLat) <= 1.02 -> "Lunar Eclipse (|β|=${"%.2f".format(abs(mLat))}°)"
                        else -> null
                    }
                    events += LunarPhaseEvent(
                        phaseName = label,
                        exactTimeUtc = Instant.ofEpochMilli(exT).toString(),
                        exactTimeMs = exT,
                        sunGateLine = "${sSub.gate}.${sSub.line}",
                        moonGateLine = "${mSub.gate}.${mSub.line}",
                        moonSignCompact = EphemerisEngine.formatZodiacCompact(mLon),
                        isEclipse = eclipseKind != null,
                        eclipseKind = eclipseKind,
                        lunarLatDeg = mLat,
                    )
                }
            }
            prevT = t
            prevE = curE
            t += stepMs
        }
        return events.sortedBy { it.exactTimeMs }
    }

    fun computeEphemerisTransitions(
        natalChart: CalculatedChart,
        startMs: Long,
        days: Int = 10,
        context: Context? = null,
    ): List<EphemerisTransitionEvent> {
        val constants = HdAssetLoader.constants(context)
        val natalGates = natalChart.allActivatedGateNumbers
        val trackedBodies = listOf(PlanetBody.SUN, PlanetBody.MOON, PlanetBody.MERCURY, PlanetBody.VENUS, PlanetBody.MARS)
        val cStart = startMs.coerceAtLeast(EphemerisEngine.EPHEMERIS_START_MS)
        val cEnd = (startMs + days.toLong() * 86_400_000L).coerceAtMost(EphemerisEngine.EPHEMERIS_END_MS)
        val stepMs = 6L * 3_600_000L
        val transitions = mutableListOf<EphemerisTransitionEvent>()

        for (body in trackedBodies) {
            var prevT = cStart
            var prevSub = BodyGraphAnalyzer.longitudeToGateSubstructure(
                EphemerisEngine.bodyLongitudeDeg(body, EphemerisEngine.unixMsToJulianDay(prevT), natalChart.input.nodeMode, context),
                context,
            )
            var t = cStart + stepMs
            while (t <= cEnd) {
                val curLon = EphemerisEngine.bodyLongitudeDeg(body, EphemerisEngine.unixMsToJulianDay(t), natalChart.input.nodeMode, context)
                val curSub = BodyGraphAnalyzer.longitudeToGateSubstructure(curLon, context)
                if (curSub.gate != prevSub.gate || curSub.line != prevSub.line) {
                    // Refine transition instant to ~10 minutes
                    var lo = prevT
                    var hi = t
                    repeat(6) {
                        val mid = (lo + hi) / 2L
                        val midSub = BodyGraphAnalyzer.longitudeToGateSubstructure(
                            EphemerisEngine.bodyLongitudeDeg(body, EphemerisEngine.unixMsToJulianDay(mid), natalChart.input.nodeMode, context),
                            context,
                        )
                        if (midSub.gate == prevSub.gate && midSub.line == prevSub.line) lo = mid else hi = mid
                    }
                    val bridged = constants.channels.firstOrNull { ch ->
                        !natalGates.contains(curSub.gate) &&
                            ((ch.gateA == curSub.gate && natalGates.contains(ch.gateB)) ||
                                (ch.gateB == curSub.gate && natalGates.contains(ch.gateA)))
                    }
                    transitions += EphemerisTransitionEvent(
                        timeUtc = Instant.ofEpochMilli(hi).toString(),
                        timeMs = hi,
                        body = body,
                        toGate = curSub.gate,
                        toLine = curSub.line,
                        toColor = curSub.color,
                        toTone = curSub.tone,
                        signCompact = EphemerisEngine.formatZodiacCompact(curLon),
                        completesNatalChannel = bridged?.let { "${it.id} ${it.name}" },
                    )
                }
                prevT = t
                prevSub = curSub
                t += stepMs
            }
        }
        return transitions.sortedBy { it.timeMs }
    }

    /**
     * Reflector 28.5-Day Lunar Cycle Tracker: maps Moon across 29 consecutive days
     * starting from `startInstant` and highlights temporary channels/centers bridged on the chart.
     */
    fun buildReflectorLunarCycle(
        chart: CalculatedChart,
        startInstant: Instant = Instant.now(),
        context: Context? = null,
    ): ReflectorLunarCycleReport {
        val constants = HdAssetLoader.constants(context)
        val natalGates = chart.allActivatedGateNumbers
        val startMs = startInstant.toEpochMilli()
        val days = (0 until 29).map { d ->
            val tMs = startMs + d.toLong() * 86_400_000L
            val jd = EphemerisEngine.unixMsToJulianDay(tMs)
            val mLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.MOON, jd, chart.input.nodeMode, context)
            val sub = BodyGraphAnalyzer.longitudeToGateSubstructure(mLon, context)
            val combined = natalGates + sub.gate
            val bridgedCh = constants.channels.filter {
                combined.contains(it.gateA) && combined.contains(it.gateB) &&
                    !(natalGates.contains(it.gateA) && natalGates.contains(it.gateB))
            }
            val bridgedCenters = bridgedCh.flatMap { listOf(it.centerA, it.centerB) }.distinct()
                .filter { !chart.definedCenters.contains(it) }
            val note = if (bridgedCh.isEmpty()) {
                "Moon transits Gate ${sub.gate}.${sub.line} (no new channel bridged — pure witness day)."
            } else {
                "Moon bridges ${bridgedCh.joinToString { "${it.id} ${it.name}" }}!"
            }
            ReflectorMoonDay(
                dayIndex = d + 1,
                dateUtc = Instant.ofEpochMilli(tMs).toString().take(10),
                moonGate = sub.gate,
                moonLine = sub.line,
                moonSign = EphemerisEngine.formatZodiacCompact(mLon),
                temporaryChannels = bridgedCh.map { "${it.id} ${it.name}" },
                temporaryCenters = bridgedCenters,
                note = note,
            )
        }
        val isRef = chart.type.id == HumanDesignTypeId.REFLECTOR
        return ReflectorLunarCycleReport(
            startDateUtc = Instant.ofEpochMilli(startMs).toString().take(10),
            natalIsReflector = isRef,
            days = days,
            summaryNote = if (isRef) {
                "Reflector Strategy: Wait a complete 28.5-day Moon cycle through all 64 gates before locking major decisions."
            } else {
                "Lunar Sampling Lens (${chart.type.name}): Shows which hanging/open gates the fast Moon temporarily bridges across one 29-day rhythm."
            },
        )
    }
}
