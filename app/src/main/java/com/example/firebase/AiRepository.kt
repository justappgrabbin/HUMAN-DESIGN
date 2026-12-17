package com.example.firebase

import android.content.Context
import com.example.engine.AstrologyEngine
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.AutoMindSearchEngine
import com.example.engine.CalculatedChart
import com.example.engine.DailyHoroscopeEngine
import com.example.engine.DecisionAndCultivationEngine
import com.example.engine.GeneKeysEngine
import com.example.engine.GeneticCodonCatalog
import com.example.engine.GoldenPathSphereId
import com.example.engine.LineMechanicsEngine
import com.example.engine.PlanetBody
import com.example.engine.ReadingContentEngine
import com.example.engine.SecondaryProgressionResult
import com.example.engine.TaibuBaZiEngine
import com.example.engine.VariablesEngine
import com.example.engine.VedAstroExtensionsEngine
import com.example.engine.YiJingEngine
import com.example.engine.ZodiacFrame
import com.example.ui.viewmodel.ConsultantMode
import com.example.ui.viewmodel.DraftSelfManual
import com.example.ui.viewmodel.ResonanceDistilledDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

data class AiConsultationRequest(
    val mode: ConsultantMode,
    val chart: CalculatedChart,
    val frameCharts: Map<ZodiacFrame, CalculatedChart>,
    val progression: SecondaryProgressionResult?,
    val activeManual: SelfManualProfile?,
    val claims: List<ClaimTrial>,
    val history: List<ConsultationMessage>,
    val userMessage: String,
    val attachedDocTitles: List<String>,
    val attachedDocs: List<StudyReferenceDoc> = emptyList(),
)

interface AiRepository {
    val isPlaceholderMode: Boolean

    fun streamConsultation(request: AiConsultationRequest): Flow<String>

    suspend fun synthesizeSelfManual(
        chart: CalculatedChart,
        nextVersion: Int,
        transcript: String,
    ): DraftSelfManual

    suspend fun distillResonanceProfile(
        chart: CalculatedChart,
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
        activeManual: SelfManualProfile?,
        transcript: String,
    ): ResonanceDistilledDraft
}

/**
 * On-device deterministic chart-and-corpus synthesis engine powered by
 * Human Design mechanics (384 lines, Variables, PHS, 4 Zodiac frames, Progressions),
 * the Decision Cabinet, Study Library attachments, and BM25 search across 488 indexed
 * papers & techniques. Operates 100% offline with strict non-prescriptive framing.
 */
class LocalSynthesisAiRepository(
    private val appContext: Context? = null,
) : AiRepository {

    override val isPlaceholderMode: Boolean = false

    override fun streamConsultation(request: AiConsultationRequest): Flow<String> = flow {
        val response = withContext(Dispatchers.Default) {
            buildDeterministicResponse(request)
        }
        delay(60L)
        emit(response)
    }

    private fun buildDeterministicResponse(request: AiConsultationRequest): String {
        val chart = request.chart
        val q = request.userMessage.trim()
        val qLower = q.lowercase()
        val varReport = VariablesEngine.buildReport(chart)
        val definedChannels = chart.definedChannels.joinToString { "${it.id} (${it.name})" }.ifEmpty { "None (Reflector openness)" }
        val openCenters = chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None (All 9 centers defined)" }

        // Check if user referenced specific gate numbers (e.g., "Gate 57" or "57.2")
        val mentionedGates = Regex("""(?i)(?:gate\s*|G)(\d{1,2})|\b(\d{1,2})\.[1-6]\b""")
            .findAll(q)
            .mapNotNull { m -> (m.groupValues[1].ifEmpty { m.groupValues[2] }).toIntOrNull() }
            .filter { it in 1..64 }
            .distinct()
            .take(3)
            .toList()

        val wantsFrames = qLower.contains("draconic") || qLower.contains("fagan") ||
            qLower.contains("sidereal") || qLower.contains("tropical") || qLower.contains("frame") || qLower.contains("layer")
        val wantsProgression = qLower.contains("progress") || qLower.contains("bit") || qLower.contains("boolean")
        val wantsVariables = qLower.contains("variable") || qLower.contains("phs") || qLower.contains("digestion") ||
            qLower.contains("determination") || qLower.contains("environment") || qLower.contains("motivation") ||
            qLower.contains("perspective") || qLower.contains("cognition")
        val wantsGeneKeysYiJing = qLower.contains("gene key") || qLower.contains("golden path") ||
            qLower.contains("shadow") || qLower.contains("siddhi") || qLower.contains("pearl") ||
            qLower.contains("venus") || qLower.contains("yijing") || qLower.contains("i ching") ||
            qLower.contains("hexagram") || qLower.contains("trigram") || qLower.contains("nuclear")
        val wantsEasternBaZi = qLower.contains("bazi") || qLower.contains("four pillar") || qLower.contains("wuxing") ||
            qLower.contains("meihua") || qLower.contains("liuren") || qLower.contains("day master")
        val wantsVedAstroHoroscope = qLower.contains("jyotish") || qLower.contains("vedic") || qLower.contains("kundli") ||
            qLower.contains("panchanga") || qLower.contains("ashtakavarga") || qLower.contains("horoscope") || qLower.contains("tithi")

        val bm25Quotes = runCatching {
            AutoMindSearchEngine.searchBm25(
                query = q,
                studyDocs = request.attachedDocs,
                limit = 3,
                context = appContext,
            )
        }.getOrDefault(emptyList())

        val frameComparisonBlock = if (wantsFrames && request.frameCharts.isNotEmpty()) {
            buildString {
                appendLine("Multi-Frame Comparison (4 Consciousness Layers):")
                ZodiacFrame.entries.forEach { frame ->
                    val fc = request.frameCharts[frame] ?: return@forEach
                    val sun = fc.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }
                    appendLine("- ${frame.label}: ${fc.type.name} · ${fc.authority.name} · Profile ${fc.profile.code} · Sun G${sun?.gateLine ?: "-"} · Channels: ${fc.definedChannels.joinToString { it.id }.ifEmpty { "0" }}")
                }
            }.trimEnd()
        } else null

        val progressionBlock = if (wantsProgression && request.progression != null) {
            val pr = request.progression
            val pSun = pr.progressedChart.personalityActivations.firstOrNull { it.body == PlanetBody.SUN }
            val dSun = pr.progressedChart.designActivations.firstOrNull { it.body == PlanetBody.SUN }
            val pBool = pSun?.let { AstrologyTranslationEngine.booleanInfoForGate(it.gate) }
            buildString {
                appendLine("Secondary Progression Snapshot (+${pr.yearsElapsed.toInt()}y · ${pr.zodiacFrame.shortLabel}):")
                appendLine("- Progressed Type/Profile: ${pr.progressedChart.type.name} · ${pr.progressedChart.profile.code} · P-Sun G${pSun?.gateLine ?: "-"} / D-Sun G${dSun?.gateLine ?: "-"}")
                if (pBool != null) {
                    appendLine("- Progressed Sun Boolean Vector: ${pBool.binaryBottomToTop} (Complement Gate ${pBool.complementGate}, Lo Shu ${pBool.lowerTrigram.loShuNumber}/${pBool.upperTrigram.loShuNumber})")
                }
                if (pr.bridgedChannels.isNotEmpty()) {
                    appendLine("- Newly Bridged Channels vs Natal: ${pr.bridgedChannels.joinToString { "${it.id} ${it.name}" }}")
                }
            }.trimEnd()
        } else null

        val gateDetailsBlock = if (mentionedGates.isNotEmpty()) {
            buildString {
                appendLine("Gate & Line Mechanics Referenced:")
                mentionedGates.forEach { gNum ->
                    val rep = LineMechanicsEngine.inspectGate(gNum, chart, appContext)
                    val codon = GeneticCodonCatalog.forGate(gNum)
                    val actsInGate = (chart.personalityActivations.map { "P" to it } + chart.designActivations.map { "D" to it })
                        .filter { it.second.gate == gNum }
                    val lineSummary = if (actsInGate.isNotEmpty()) {
                        actsInGate.joinToString("; ") { (side, a) ->
                            val lineSpec = rep.lines.firstOrNull { it.line == a.line }
                            "$side ${a.body.displayName} ${a.gateLine} (C${a.color}.T${a.tone}.B${a.base}): ${lineSpec?.title.orEmpty()}"
                        }
                    } else {
                        "Dormant/Transit receptor in active frame (${rep.center.displayName} Center)"
                    }
                    appendLine("- Gate ${rep.gate} (${rep.name}) — Codon ${codon.codon} (${codon.aminoAcid}), Godhead ${codon.godheadName}: $lineSummary")
                }
            }.trimEnd()
        } else null

        val quotesBlock = if (bm25Quotes.isNotEmpty()) {
            buildString {
                appendLine("Grounded Corpus & Study Excerpts:")
                bm25Quotes.forEach { qm ->
                    appendLine("- [${qm.kind}] ${qm.title}: \"${qm.verbatimExcerpt}\"")
                }
            }.trimEnd()
        } else null

        return when (request.mode) {
            ConsultantMode.CHART_READER -> buildString {
                appendLine("1) Layer 1 — Verified Chart Facts (${chart.input.name} · ${chart.zodiacFrame.shortLabel})")
                appendLine("- Type & Strategy: ${chart.type.name} (${chart.type.strategyShort})")
                appendLine("- Inner Authority: ${chart.authority.name} · Profile: ${chart.profile.code} (${chart.profile.name}) · Variables: ${varReport.code}")
                appendLine("- Incarnation Cross: ${chart.incarnationCross.formatted}")
                appendLine("- Defined Channels: $definedChannels")
                appendLine("- Undefined / Open Receptors: $openCenters")
                val goldenPathBlock = if (wantsGeneKeysYiJing) {
                    val gp = GeneKeysEngine.buildGoldenPath(chart)
                    val lw = gp.bySphere(GoldenPathSphereId.LIFES_WORK)
                    val ev = gp.bySphere(GoldenPathSphereId.EVOLUTION)
                    val pe = gp.bySphere(GoldenPathSphereId.PEARL)
                    val yj = YiJingEngine.buildReport(lw.keySpec.key)
                    buildString {
                        appendLine("Gene Keys Golden Path & YiJing Structure (${chart.zodiacFrame.shortLabel}):")
                        appendLine("- Life's Work: Key ${lw.keySpec.key}.${lw.activation.line} (${lw.keySpec.shadow} → ${lw.keySpec.gift} → ${lw.keySpec.siddhi})")
                        appendLine("- Evolution: Key ${ev.keySpec.key}.${ev.activation.line} (${ev.keySpec.shadow} → ${ev.keySpec.gift} → ${ev.keySpec.siddhi})")
                        appendLine("- Pearl: Key ${pe.keySpec.key}.${pe.activation.line} (${pe.keySpec.shadow} → ${pe.keySpec.gift} → ${pe.keySpec.siddhi})")
                        appendLine("- Prime YiJing: ${yj.primary.unicodeChar} #${yj.primary.number} ${yj.primary.pinyin} (Nuclear #${yj.nuclearHexagram.number} ${yj.nuclearHexagram.pinyin}, Opposite #${yj.oppositeHexagram.number}, Inverted #${yj.invertedHexagram.number})")
                    }.trimEnd()
                } else null
                if (wantsVariables) {
                    appendLine("- Variables Detail: D ${varReport.determinationSpec.name} (${varReport.designCognitionSpec.name}) | E ${varReport.environmentSpec.name} | P ${varReport.perspectiveSpec.activeView} (Dist: ${varReport.perspectiveSpec.distractionName}) | M ${varReport.motivationSpec.activeRole} (Transf: ${varReport.motivationSpec.transferenceName})")
                }
                val easternBlock = if (wantsEasternBaZi) {
                    val bazi = TaibuBaZiEngine.calculateBaZiChart(chart)
                    buildString {
                        appendLine("BaZi Four Pillars & Wu Xing Summary:")
                        appendLine("- Pillars (Y/M/D/H): ${bazi.pillars.joinToString(" · ") { "${it.pillarTitle}:${it.hanziPair}" }}")
                        appendLine("- Day Master: ${bazi.dayMaster.hanzi} (${bazi.dayMaster.pinyin}, ${bazi.dayMaster.polarity} ${bazi.dayMaster.element}) · ${bazi.elementalSummary}")
                    }.trimEnd()
                } else null
                val vedAstroBlock = if (wantsVedAstroHoroscope) {
                    val jyotish = AstrologyEngine.calculateJyotishComparison(chart, context = appContext)
                    val panch = VedAstroExtensionsEngine.calculatePanchanga(jyotish, chart.birthJdUt, chart.input.utcOffsetMinutes)
                    val sav = VedAstroExtensionsEngine.calculateAshtakavarga(jyotish)
                    val horo = DailyHoroscopeEngine.buildDailyHoroscope(chart, context = appContext)
                    buildString {
                        appendLine("Vedic Jyotish (Lahiri) & Daily Horoscope:")
                        appendLine("- Birth Panchanga: ${panch.varaName}, ${panch.tithiName} (${panch.paksha}), ${panch.nakshatraName} P${panch.nakshatraPada}, ${panch.yogaName} · SAV ${sav.totalSavBindus} (Peak ${sav.strongestRashi.rashiName}: ${sav.strongestRashi.savBindus})")
                        appendLine("- Daily Horoscope (${horo.dateLabel}): ${horo.overallVibeScore}% · ${horo.rulingTransitHeadline}")
                    }.trimEnd()
                } else null
                goldenPathBlock?.let { appendLine(); appendLine(it) }
                easternBlock?.let { appendLine(); appendLine(it) }
                vedAstroBlock?.let { appendLine(); appendLine(it) }
                frameComparisonBlock?.let { appendLine(); appendLine(it) }
                progressionBlock?.let { appendLine(); appendLine(it) }
                gateDetailsBlock?.let { appendLine(); appendLine(it) }

                appendLine()
                appendLine("2) Layer 2 — Mechanical Hypothesis for Your Question")
                val topChannel = chart.definedChannels.firstOrNull()
                val anchorHint = topChannel?.let {
                    ReadingContentEngine.CHANNEL_EXPRESSIONS[it.id] ?: "${it.id} (${it.name}) shapes how your life force meets the world."
                } ?: "Because zero channels are fixed internally, sampling consistent spaces across a 28.5-day lunar cycle brings genuine clarity."
                appendLine("Regarding \"${q.take(140)}\": $anchorHint Meanwhile, undefined centers ($openCenters) easily absorb surrounding urgency before your ${chart.authority.name} authority settles.")
                quotesBlock?.let { appendLine(); appendLine(it) }

                appendLine()
                appendLine("3) Layer 3 — Falsifiable Reality Test (72h)")
                appendLine("Claim: Honoring ${chart.type.strategyShort} alongside ${chart.authority.name} pacing measurably lowers regret on commitments touching ($openCenters). | Test Criterion: Log 3 real decisions in the Science Lab with immediate body signal vs 48-hour clarity score. | Confidence: 68%")
            }

            ConsultantMode.LIFE_COACH -> {
                val cal = StudyLibraryStore.computeCalibration(request.claims)
                val manualHint = request.activeManual?.let { m ->
                    "Consented Self-Manual (V${m.version}) Anchor: ${m.decisionPrinciples.lineSequence().firstOrNull().orEmpty()}"
                }
                buildString {
                    appendLine("Coaching Calibration for ${chart.input.name} (${chart.type.name} · ${chart.authority.name} · ${varReport.code})")
                    appendLine("- Inquiry Focus: \"${q.take(140)}\"")
                    appendLine("- Science Lab Track Record: ${cal.resolvedClaims}/${cal.totalClaims} resolved claims (${cal.overallAccuracyPct?.let { "$it% weighted accuracy" } ?: "log outcomes to calibrate confidence"}). Avg predicted confidence: ${cal.avgConfidenceResolvedPct?.let { "$it%" } ?: "N/A"}.")
                    manualHint?.let { appendLine("- $it") }
                    frameComparisonBlock?.let { appendLine(); appendLine(it) }
                    gateDetailsBlock?.let { appendLine(); appendLine(it) }
                    appendLine()
                    appendLine("72-Hour Concrete Experiments:")
                    appendLine("1. Strategy Check: Before saying yes to pressure coming into $openCenters, apply '${chart.type.strategyShort}' and allow one ${chart.authority.name} pause cycle.")
                    appendLine("2. Variable Alignment: Notice whether mental motivation drifts toward ${varReport.motivationSpec.transferenceName} instead of grounded ${varReport.motivationSpec.activeRole}, and test one calm adjustment in ${varReport.environmentSpec.name}.")
                    appendLine("3. Somatic Calibration: Log Day outcome & wave level inside the 14-Day Tracker to verify whether energy stayed clean afterward.")
                    quotesBlock?.let { appendLine(); appendLine(it) }
                    appendLine()
                    appendLine("Claim: Applying ${chart.authority.name} wait time before committing around $openCenters raises post-decision clarity over 72 hours. | Test Criterion: Compare clarity 1–5 at decision time vs 48 hours later in Science Lab. | Confidence: 70%")
                }
            }

            ConsultantMode.MIMO_INTERVIEW -> {
                val userTurns = request.history.count { it.role == "user" }
                val priorSummary = request.history.lastOrNull { it.role == "user" }?.content?.take(90)
                val stageHeader = when {
                    userTurns == 0 -> "Stage 1 — Turning Point Discovery"
                    userTurns == 1 -> "Stage 2 — Non-Negotiable Costs & Standards"
                    else -> "Stage 3 — Somatic Authority vs Conditioning Pattern"
                }
                val followUpQuestion = when {
                    userTurns == 0 -> "In the situation you just described (\"${q.take(80)}\"), what concrete price—in time, autonomy, or integrity—were you genuinely willing to pay, and what cost triggered immediate bodily resistance in your ${chart.authority.name} system?"
                    userTurns == 1 -> "Connecting that with what you shared earlier (\"${priorSummary.orEmpty()}\"): when an external deadline presses on your open $openCenters, how can you tell a genuine ${chart.profile.code} resonance apart from borrowed urgency?"
                    else -> "Across your ${chart.definedChannels.size} defined channels ($definedChannels) and ${varReport.code} Variable wiring, what single operating rule would you refuse to violate even if someone offered fast reward? (When ready, tap 'Synthesize Self-Manual' above.)"
                }
                buildString {
                    appendLine("Documentary Interview · $stageHeader")
                    appendLine("Mechanical Mirror (${chart.type.name} · Profile ${chart.profile.code} · ${chart.incarnationCross.name}):")
                    appendLine("- Defined Anchor: $definedChannels")
                    appendLine("- Vulnerability Antenna: $openCenters (watch Perspective distraction toward ${varReport.perspectiveSpec.distractionName})")
                    appendLine()
                    appendLine("Reflection: Your response highlights how ${chart.profile.personalitySunLine}/${chart.profile.designSunLine} themes show up when real stakes appear.")
                    appendLine()
                    appendLine("Next Interview Question:")
                    appendLine(followUpQuestion)
                }
            }

            ConsultantMode.CHOICE_ASSISTANT -> {
                val parsed = parseDilemmaPrompt(q)
                val decisionMap = DecisionAndCultivationEngine.buildDecisionMap(
                    issueTitle = parsed.dilemma,
                    contextSummary = parsed.stakes,
                    optionA = parsed.optionA,
                    optionB = parsed.optionB,
                    selectedAdvisorIds = setOf("analyst", "munger", "laozi", "hd_strategist"),
                    chart = chart,
                )
                val eval = AutoMindSearchEngine.evaluateSixDimensions(
                    optionA = decisionMap.optionA,
                    optionB = decisionMap.optionB,
                    observableCriterion = "Track sleep quality, energy residual & regret 48 hours after a small reversible test.",
                    sourceCitationId = "RA_URUH_AUTH",
                    chart = chart,
                    query = parsed.dilemma,
                )
                buildString {
                    appendLine("Choice Assistant Analysis · Six-Dim Score ${eval.overallScore}/100 (Neutrality ${eval.neutrality}%)")
                    appendLine("- Dilemma: ${decisionMap.issueTitle}")
                    appendLine("- Inner Authority Guardrail: ${decisionMap.bodyGraphAuthorityCheck}")
                    appendLine("- Reversibility Check: ${decisionMap.reversibilityAssessment}")
                    request.activeManual?.let { manual ->
                        appendLine("- Consented Self-Manual V${manual.version} Check: Compare both options against your saved Value Hierarchy (${manual.valueHierarchy.replace('\n', ' ').take(150)}).")
                    }
                    appendLine()
                    appendLine("Multi-Lens Trade-Offs (A: '${decisionMap.optionA}' vs B: '${decisionMap.optionB}'):")
                    decisionMap.advisorNotes.forEach { n ->
                        appendLine("- ${n.advisor.name}: ${n.observation}")
                    }
                    quotesBlock?.let { appendLine(); appendLine(it) }
                    appendLine()
                    appendLine("Minimum Reversible Experiment:")
                    appendLine(decisionMap.neutralNextExperiment)
                }
            }
        }
    }

    private data class ParsedDilemma(
        val dilemma: String,
        val optionA: String,
        val optionB: String,
        val stakes: String,
    )

    private fun parseDilemmaPrompt(text: String): ParsedDilemma {
        val lines = text.lines()
        fun extract(prefix: String): String =
            lines.firstOrNull { it.trim().startsWith(prefix, ignoreCase = true) }
                ?.substringAfter(":")?.trim().orEmpty()
        val dilemma = extract("- Real dilemma").ifBlank { text.take(120) }
        val optA = extract("- Option A").ifBlank { "Option A (Maintain current baseline)" }
        val optB = extract("- Option B").ifBlank { "Option B (Bounded experimental shift)" }
        val stakes = extract("- Known fears/costs/context").ifBlank { text }
        return ParsedDilemma(dilemma, optA, optB, stakes)
    }

    override suspend fun synthesizeSelfManual(
        chart: CalculatedChart,
        nextVersion: Int,
        transcript: String,
    ): DraftSelfManual = withContext(Dispatchers.Default) {
        val varReport = VariablesEngine.buildReport(chart)
        val openCenters = chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None" }
        val definedChannels = chart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "Reflector openness (0 channels)" }
        val userInsights = transcript.lines()
            .filter { it.startsWith("USER:", ignoreCase = true) }
            .map { it.substringAfter(":").trim() }
            .filter { it.isNotBlank() }
            .takeLast(5)
        val turningPointsBlock = if (userInsights.isEmpty()) {
            "Honoring somatic clarity over external pressure."
        } else {
            userInsights.mapIndexed { i, u -> "${i + 1}. Observed reflection: \"${u.take(140)}\"" }.joinToString("\n")
        }

        val valueHierarchy = buildString {
            appendLine("1. Verify decisions through ${chart.authority.name} timing and ${chart.type.strategyShort}.")
            appendLine("2. Protect open-center sensitivity ($openCenters) from borrowed urgency.")
            appendLine("3. Honor ${varReport.code} cognition: ${varReport.determinationSpec.name} (${varReport.designCognitionSpec.name}) + ${varReport.environmentSpec.name}.")
            append("4. Express Profile ${chart.profile.code} (${chart.profile.name}) reliably through $definedChannels.")
        }
        val principles = buildString {
            appendLine("1. Pause before commitments triggered inside $openCenters.")
            appendLine("2. Watch Motivation transference (${varReport.motivationSpec.transferenceName} -> ${varReport.motivationSpec.activeRole}).")
            append("3. Test recurring bets using 48–72 hour reversible experiments rather than impulsive all-or-nothing pivots.")
        }
        val coreTension = "Navigating consistent expression ($definedChannels) alongside open receptivity ($openCenters), while noticing distraction (${varReport.perspectiveSpec.distractionName}) vs natural view (${varReport.perspectiveSpec.activeView})."
        val operatingQs = buildString {
            appendLine("- Did my ${chart.authority.name} authority settle after external urgency passed?")
            appendLine("- What recurring emotional or energetic cost did I accept during past turning points?")
            append("- What concrete 72-hour observable signal would disconfirm my current assumption?")
        }.trimEnd()

        DraftSelfManual(
            version = nextVersion,
            title = "${chart.input.name} Operating Manual V$nextVersion",
            valueHierarchy = valueHierarchy,
            decisionPrinciples = principles,
            coreTension = coreTension,
            operatingQuestions = operatingQs,
            fullMarkdown = buildString {
                appendLine("# ${chart.input.name} Personal Self-Manual (V$nextVersion)")
                appendLine()
                appendLine("## Constitutional Baseline")
                appendLine("- **Type & Strategy**: ${chart.type.name} (${chart.type.strategyShort})")
                appendLine("- **Inner Authority**: ${chart.authority.name}")
                appendLine("- **Profile & Cross**: ${chart.profile.code} ${chart.profile.name} · ${chart.incarnationCross.formatted}")
                appendLine("- **Variable Signature**: ${varReport.code} — ${varReport.sixteenConfig.archetypeTitle}")
                appendLine()
                appendLine("## Recorded Interview Turning Points")
                appendLine(turningPointsBlock)
                appendLine()
                appendLine("## Value Hierarchy")
                appendLine(valueHierarchy)
                appendLine()
                appendLine("## Decision Principles")
                appendLine(principles)
                appendLine()
                appendLine("## Epistemic Framing")
                appendLine("Personal self-exploration scaffold derived deterministically from chart mechanics and interview notes; test every hypothesis in real experience.")
            },
        )
    }

    override suspend fun distillResonanceProfile(
        chart: CalculatedChart,
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
        activeManual: SelfManualProfile?,
        transcript: String,
    ): ResonanceDistilledDraft = withContext(Dispatchers.Default) {
        val varReport = VariablesEngine.buildReport(chart)
        val channels = chart.definedChannels.joinToString { it.name }.ifEmpty { "${chart.type.name} lunar lens" }
        val openCenters = chart.undefinedCenters.take(3).joinToString { it.displayName }.ifEmpty { "clear balanced containment" }
        val recentGoalHint = transcript.lines()
            .lastOrNull { it.startsWith("USER:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()?.take(110)
        val manualLine = activeManual?.valueHierarchy?.lineSequence()?.firstOrNull()?.take(110)
        val progNote = progression?.bridgedChannels?.firstOrNull()?.let { " (Progressed bridge ${it.id} ${it.name})" }.orEmpty()

        ResonanceDistilledDraft(
            locationCity = chart.input.placeLabel.orEmpty(),
            goalsAndDreams = buildString {
                append("Embodying ${chart.incarnationCross.name} (${chart.incarnationCross.quarterName} Quarter) through ${chart.type.strategyShort}$progNote.")
                if (!manualLine.isNullOrBlank()) append(" Focus: $manualLine")
                else if (!recentGoalHint.isNullOrBlank()) append(" Inquiry: $recentGoalHint")
            },
            energeticOffering = "${chart.type.name} (${chart.profile.code} · ${varReport.code}) offering via $channels and ${varReport.motivationSpec.activeRole} perspective.",
            seekingSupport = "Grounded exchange and clear reflection around undefined $openCenters (${varReport.environmentSpec.name} environments).",
        )
    }
}

/**
 * Compatibility alias delegating directly to [LocalSynthesisAiRepository].
 */
class PlaceholderAiRepository(context: Context? = null) : AiRepository {
    private val delegate = LocalSynthesisAiRepository(context)
    override val isPlaceholderMode: Boolean get() = delegate.isPlaceholderMode
    override fun streamConsultation(request: AiConsultationRequest): Flow<String> = delegate.streamConsultation(request)
    override suspend fun synthesizeSelfManual(chart: CalculatedChart, nextVersion: Int, transcript: String): DraftSelfManual =
        delegate.synthesizeSelfManual(chart, nextVersion, transcript)
    override suspend fun distillResonanceProfile(
        chart: CalculatedChart,
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
        activeManual: SelfManualProfile?,
        transcript: String,
    ): ResonanceDistilledDraft = delegate.distillResonanceProfile(chart, frameCharts, progression, activeManual, transcript)
}
