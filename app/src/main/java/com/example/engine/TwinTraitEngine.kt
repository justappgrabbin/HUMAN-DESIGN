package com.example.engine

import android.content.Context
import java.time.Instant

/**
 * Human Design traits for the digital twin.
 *
 * Every gate.line on the wheel (64 × 6 = 384) is one trait, the same 384 for everyone. What differs is how
 * strongly an agent holds each one and which way it leans, and both are worked out from its chart in all
 * four zodiac frames. Nothing here says what an agent does or says; it only says what it has to do it with.
 *
 * Whatever the agent meets (the sky now, a person, a thing) is a set of activations. Meeting it re-runs the
 * same rules over the agent's own activations plus the visiting ones, so [TwinTrait.now] can rise above
 * [TwinTrait.own] while the meeting lasts, and [TwinTrait.own] never changes.
 */
data class TwinTrait(
    val gate: Int,
    val line: Int,
    val center: CenterId,
    val title: String,
    val own: TraitLevel,
    val now: TraitLevel,
    /** What fixes the line at this moment. */
    val fixing: LineFixingState,
    /** The agent's own planets on this exact line, with their color, tone and base. */
    val conscious: List<PlanetaryActivation>,
    val unconscious: List<PlanetaryActivation>,
) {
    val gateLine: String get() = "$gate.$line"

    /** Stronger now than the agent holds alone. */
    val isWoken: Boolean get() = now.total > own.total

    /** Slider position: how much (0..1) and towards which pole (+ exalted, − detriment, 0 neither or both). */
    val strength: Double get() = now.total / TraitLevel.MAX.toDouble()
    val lean: Double
        get() = when (fixing) {
            LineFixingState.EXALTED -> strength
            LineFixingState.DETRIMENT -> -strength
            LineFixingState.JUXTAPOSED, LineFixingState.UNFIXED -> 0.0
        }
}

/** Which levels of the chart carry a trait. Its strength is only the count, so no level is weighted by hand. */
data class TraitLevel(val center: Boolean, val gate: Boolean, val channel: Boolean, val line: Boolean) {
    val total: Int get() = listOf(center, gate, channel, line).count { it }

    companion object {
        const val MAX = 4
    }
}

/** A defined center gives its energy steadily; one that is not defined takes in what it meets. */
data class TwinCenter(val center: CenterId, val givesAlone: Boolean, val givesNow: Boolean)

/** One zodiac frame of the agent: its 384 traits, nine centers and the mechanics that steer them. */
data class TwinFrameTraits(
    val chart: CalculatedChart,
    val traits: List<TwinTrait>,
    val centers: List<TwinCenter>,
    /** Channels that exist only while the meeting lasts. */
    val bridgedChannelIds: List<String>,
) {
    val type: HumanDesignTypeId get() = chart.type.id
    val authority: InnerAuthorityId get() = chart.authority.id
    val variables: HumanDesignVariables get() = chart.variables

    private val byGateLine: Map<Pair<Int, Int>, TwinTrait> by lazy { traits.associateBy { it.gate to it.line } }

    fun trait(gate: Int, line: Int): TwinTrait = byGateLine.getValue(gate to line)

    /** Traits on the agent's own planets, strongest first. */
    val carried: List<TwinTrait> by lazy { traits.filter { it.own.line }.sortedByDescending { it.now.total } }

    /** Traits the meeting put a planet on that the agent does not carry alone. */
    val visiting: List<TwinTrait> by lazy {
        traits.filter { it.now.line && !it.own.line }.sortedByDescending { it.now.total }
    }
}

/** How something reached the agent. */
enum class TwinApproach { SELF_STARTED, ASKED, INVITED }

/** Whether acting now fits the agent's design, and what it feels like if it acts anyway. */
data class TwinStanding(
    val entryFits: Boolean,
    val decisionReady: Boolean,
    val feelsLike: String,
) {
    val isCorrect: Boolean get() = entryFits && decisionReady
}

data class TwinTraits(
    val sourceInput: BirthInput,
    val frames: Map<ZodiacFrame, TwinFrameTraits>,
) {
    fun frame(frame: ZodiacFrame): TwinFrameTraits = frames.getValue(frame)

    /** The same trait as it stands in every frame, so mind, body and heart can each carry it differently. */
    fun across(gate: Int, line: Int): Map<ZodiacFrame, TwinTrait> = frames.mapValues { it.value.trait(gate, line) }

    /**
     * Strategy says how something has to arrive; authority says how long it has to be carried first.
     * The agent stays free to act when this is not correct. It then gets its type's not-self feeling.
     */
    fun standing(
        approach: TwinApproach,
        daysCarried: Double = 0.0,
        frame: ZodiacFrame = ZodiacFrame.TROPICAL,
    ): TwinStanding {
        val f = frame(frame)
        val entryFits = when (f.type) {
            HumanDesignTypeId.MANIFESTOR -> true
            HumanDesignTypeId.GENERATOR, HumanDesignTypeId.MANIFESTING_GENERATOR -> approach != TwinApproach.SELF_STARTED
            HumanDesignTypeId.PROJECTOR -> approach == TwinApproach.INVITED
            // A Reflector's strategy is the lunar cycle itself, which its authority below waits for.
            HumanDesignTypeId.REFLECTOR -> true
        }
        val waitDays = when (f.authority) {
            InnerAuthorityId.LUNAR -> TwinTraitEngine.LUNAR_CYCLE_DAYS
            InnerAuthorityId.EMOTIONAL -> TwinTraitEngine.EMOTIONAL_WAIT_DAYS
            else -> 0.0
        }
        val ready = daysCarried >= waitDays
        return TwinStanding(
            entryFits = entryFits,
            decisionReady = ready,
            feelsLike = if (entryFits && ready) f.chart.type.signature else f.chart.type.notSelf,
        )
    }
}

object TwinTraitEngine {
    /** The Moon's sidereal month: once around the whole wheel. */
    const val LUNAR_CYCLE_DAYS = 27.32

    /** Closest understanding: Human Design says "sleep on it" and gives no number, so one day is a floor. */
    const val EMOTIONAL_WAIT_DAYS = 1.0

    /** The agent alone, with nothing visiting. */
    fun fromCharts(frameCharts: Map<ZodiacFrame, CalculatedChart>, context: Context? = null): TwinTraits =
        meet(frameCharts, emptyMap(), context)

    /** Birth date, time and place in; a full set of traits out. */
    fun fromBirth(input: BirthInput, context: Context? = null): TwinTraits =
        fromCharts(chartsFor(input, context), context)

    /** The agent under the sky at [instant], read in each frame from its own birth anchor. */
    fun underSky(traits: TwinTraits, instant: Instant = Instant.now(), context: Context? = null): TwinTraits {
        val jd = EphemerisEngine.unixMsToJulianDay(instant.toEpochMilli())
        val sky = traits.frames.mapValues { (frame, f) ->
            BodyGraphAnalyzer.computeThirteenActivationsInFrame(
                jdUt = jd,
                frame = frame,
                anchorJdUt = f.chart.birthJdUt,
                nodeMode = f.chart.input.nodeMode,
                context = context,
            )
        }
        return meet(traits.charts(), sky, context)
    }

    /** Two agents (or an agent and a person) meeting. The result is [self] while the other is present. */
    fun meeting(self: TwinTraits, other: TwinTraits, context: Context? = null): TwinTraits =
        meet(
            self.charts(),
            other.frames.mapValues { it.value.chart.personalityActivations + it.value.chart.designActivations },
            context,
        )

    fun meet(
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        visiting: Map<ZodiacFrame, List<PlanetaryActivation>>,
        context: Context? = null,
    ): TwinTraits = TwinTraits(
        sourceInput = frameCharts.values.first().input,
        frames = frameCharts.mapValues { (frame, chart) -> frameTraits(chart, visiting[frame].orEmpty(), context) },
    )

    private fun chartsFor(input: BirthInput, context: Context?): Map<ZodiacFrame, CalculatedChart> =
        ZodiacFrame.entries.associateWith { BodyGraphAnalyzer.calculateChartInFrame(input, it, context) }

    private fun TwinTraits.charts() = frames.mapValues { it.value.chart }

    private fun frameTraits(
        chart: CalculatedChart,
        visiting: List<PlanetaryActivation>,
        context: Context?,
    ): TwinFrameTraits {
        val constants = HdAssetLoader.constants(context)
        val ownActs = chart.personalityActivations + chart.designActivations
        val own = Graph(ownActs, constants.channels)
        val now = Graph(ownActs + visiting, constants.channels)
        // Visiting planets fix lines by the same rules as the chart's own, so they join it for that check only.
        val met = chart.copy(designActivations = chart.designActivations + visiting)

        val traits = constants.raveMandalaOrder.toList().flatMap { gate ->
            val center = constants.gatesMeta.getValue(gate).center
            (1..6).map { line ->
                val mechanic = LineMechanicsEngine.resolveFixing(met, gate, line, context = context)
                TwinTrait(
                    gate = gate,
                    line = line,
                    center = center,
                    title = mechanic.title,
                    own = own.level(gate, line, center),
                    now = now.level(gate, line, center),
                    fixing = mechanic.fixingState,
                    conscious = chart.personalityActivations.filter { it.gate == gate && it.line == line },
                    unconscious = chart.designActivations.filter { it.gate == gate && it.line == line },
                )
            }
        }
        return TwinFrameTraits(
            chart = chart,
            traits = traits,
            centers = CenterId.entries.map { TwinCenter(it, it in own.centers, it in now.centers) },
            bridgedChannelIds = (now.channels - own.channels.toSet()).map { it.id },
        )
    }

    private class Graph(activations: List<PlanetaryActivation>, allChannels: List<ChannelMetaData>) {
        private val lines = activations.map { it.gate to it.line }.toSet()
        private val gates = activations.map { it.gate }.toSet()
        val channels = allChannels.filter { it.gateA in gates && it.gateB in gates }
        val centers = channels.flatMap { listOf(it.centerA, it.centerB) }.toSet()
        private val channelGates = channels.flatMap { listOf(it.gateA, it.gateB) }.toSet()

        fun level(gate: Int, line: Int, center: CenterId) = TraitLevel(
            center = center in centers,
            gate = gate in gates,
            channel = gate in channelGates,
            line = (gate to line) in lines,
        )
    }
}
