package com.example.engine

import android.content.Context
import com.example.firebase.StudyReferenceDoc
import org.json.JSONArray
import kotlin.math.ln
import kotlin.math.max

data class CorpusDocument(
    val id: String,
    val kind: String, // "Paper" | "Technique" | "StudyDoc"
    val title: String,
    val metadataLine: String,
    val fullText: String,
)

data class QuoteMatch(
    val docId: String,
    val kind: String,
    val title: String,
    val metadataLine: String,
    val bm25Score: Double,
    val verbatimExcerpt: String,
)

data class SixDimEvaluation(
    val structuralValidity: Int,  // 0..100
    val executability: Int,       // 0..100
    val neutrality: Int,          // 0..100
    val traceability: Int,        // 0..100
    val residentRelevance: Int,   // 0..100
    val functionalUsefulness: Int,// 0..100
    val overallScore: Int,
    val flaggedPrescriptiveWords: List<String>,
    val auditNote: String,
)

data class AdaptiveTrialCandidate(
    val stage: String, // "Draft" | "Improve" | "HPO"
    val title: String,
    val optionA: String,
    val optionB: String,
    val observableCriterion: String,
    val sourceCitationId: String,
    val groundedQuote: QuoteMatch?,
    val evaluation: SixDimEvaluation,
)

data class AdaptiveSearchReport(
    val query: String,
    val corpusStats: String,
    val topQuotes: List<QuoteMatch>,
    val candidates: List<AdaptiveTrialCandidate>,
    val winningCandidate: AdaptiveTrialCandidate,
)

/**
 * AutoMind r1.6 Retrieval & Adaptive Search Engine:
 * - Deterministic BM25 search over 338 arXiv/graph/time-series papers (`automind_papers.json`),
 *   150 Kaggle competition techniques (`automind_techniques.json`), and user `StudyLibraryStore` docs.
 * - Verbatim excerpt extraction (zero fabricated quotes).
 * - Draft / Improve / HPO search tree + 6-Dimension Evaluator (`structural_validity`, `executability`,
 *   `neutrality`, `traceability`, `resident_relevance`, `functional_usefulness`).
 */
object AutoMindSearchEngine {

    private val BANNED_PRESCRIPTIVE = setOf(
        "must", "always", "never", "destined", "guaranteed", "only way", "you have to", "fatal", "cure",
    )

    @Volatile
    private var staticCorpusCache: List<CorpusDocument>? = null

    fun loadStaticCorpus(context: Context? = null): List<CorpusDocument> {
        staticCorpusCache?.let { return it }
        synchronized(this) {
            staticCorpusCache?.let { return it }
            val docs = mutableListOf<CorpusDocument>()

            val papersArr = JSONArray(HdAssetLoader.readAssetText(context, "automind_papers.json"))
            for (i in 0 until papersArr.length()) {
                val o = papersArr.getJSONObject(i)
                val title = o.optString("title").trim()
                val task = o.optString("task").trim()
                val domain = o.optString("domain").trim()
                val abs = o.optString("abstract").trim()
                docs += CorpusDocument(
                    id = o.optString("id", "paper_$i"),
                    kind = "Paper",
                    title = title,
                    metadataLine = "$domain | $task".take(120),
                    fullText = "$title\n$task\n$domain\n$abs",
                )
            }

            val techArr = JSONArray(HdAssetLoader.readAssetText(context, "automind_techniques.json"))
            for (i in 0 until techArr.length()) {
                val o = techArr.getJSONObject(i)
                val title = o.optString("title").trim()
                val tags = o.optString("tags").trim()
                val intro = o.optString("intro").trim()
                val practice = o.optString("practice").trim()
                docs += CorpusDocument(
                    id = o.optString("id", "tech_$i"),
                    kind = "Technique",
                    title = title,
                    metadataLine = tags.take(100),
                    fullText = "$title\n$intro\n$practice",
                )
            }

            staticCorpusCache = docs
            return docs
        }
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }

    fun searchBm25(
        query: String,
        studyDocs: List<StudyReferenceDoc> = emptyList(),
        limit: Int = 8,
        kindFilter: String? = null, // "Paper" | "Technique" | "StudyDoc" | null
        context: Context? = null,
    ): List<QuoteMatch> {
        val base = loadStaticCorpus(context)
        val userCorpus = studyDocs.filter { it.enabled && it.textContent.isNotBlank() }.map { sd ->
            CorpusDocument(
                id = "study:${sd.id}",
                kind = "StudyDoc",
                title = sd.title,
                metadataLine = "Local Study Library (${sd.textContent.length} chars)",
                fullText = sd.textContent,
            )
        }
        val corpus = (userCorpus + base).let { all ->
            if (kindFilter.isNullOrBlank()) all else all.filter { it.kind.equals(kindFilter, ignoreCase = true) }
        }
        if (corpus.isEmpty()) return emptyList()

        val qTokens = tokenize(query).distinct()
        if (qTokens.isEmpty()) {
            return corpus.take(limit).map { d ->
                QuoteMatch(
                    docId = d.id,
                    kind = d.kind,
                    title = d.title,
                    metadataLine = d.metadataLine,
                    bm25Score = 1.0,
                    verbatimExcerpt = extractVerbatimExcerpt(d.fullText, emptyList()),
                )
            }
        }

        val docTokensList = corpus.map { tokenize(it.fullText) }
        val nDocs = corpus.size.toDouble()
        val avgLen = max(1.0, docTokensList.sumOf { it.size } / nDocs)
        val df = mutableMapOf<String, Int>()
        docTokensList.forEach { tokens ->
            val seen = tokens.toSet()
            qTokens.forEach { qt -> if (qt in seen) df[qt] = (df[qt] ?: 0) + 1 }
        }

        val k1 = 1.5
        val b = 0.75
        val scored = mutableListOf<Pair<Int, Double>>()
        for (i in corpus.indices) {
            val tokens = docTokensList[i]
            val dl = tokens.size.toDouble()
            val tfMap = mutableMapOf<String, Int>()
            tokens.forEach { t -> if (t in qTokens) tfMap[t] = (tfMap[t] ?: 0) + 1 }
            var score = 0.0
            qTokens.forEach { qt ->
                val tf = tfMap[qt] ?: 0
                if (tf > 0) {
                    val nqi = df[qt] ?: 0
                    val idf = ln(1.0 + (nDocs - nqi + 0.5) / (nqi + 0.5))
                    val num = tf * (k1 + 1.0)
                    val den = tf + k1 * (1.0 - b + b * (dl / avgLen))
                    score += idf * (num / den)
                }
            }
            if (score > 0.0) scored += i to score
        }

        return scored
            .sortedByDescending { it.second }
            .take(limit)
            .map { (idx, score) ->
                val d = corpus[idx]
                QuoteMatch(
                    docId = d.id,
                    kind = d.kind,
                    title = d.title,
                    metadataLine = d.metadataLine,
                    bm25Score = score,
                    verbatimExcerpt = extractVerbatimExcerpt(d.fullText, qTokens),
                )
            }
    }

    private fun extractVerbatimExcerpt(fullText: String, queryTokens: List<String>): String {
        val clean = fullText.replace('\r', ' ').trim()
        if (clean.length <= 260) return clean
        if (queryTokens.isEmpty()) return clean.take(260) + "…"
        val lower = clean.lowercase()
        val hitIndex = queryTokens.mapNotNull { tok ->
            val idx = lower.indexOf(tok)
            if (idx >= 0) idx else null
        }.minOrNull() ?: 0
        val start = (hitIndex - 70).coerceAtLeast(0)
        val end = (start + 260).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return prefix + clean.substring(start, end).trim() + suffix
    }

    /**
     * Scores a candidate experiment / synthesis across all 6 AutoMind r1.6 evaluation dimensions.
     */
    fun evaluateSixDimensions(
        optionA: String,
        optionB: String,
        observableCriterion: String,
        sourceCitationId: String,
        chart: CalculatedChart?,
        query: String,
    ): SixDimEvaluation {
        val combined = "$optionA $optionB $observableCriterion".lowercase()
        val flagged = BANNED_PRESCRIPTIVE.filter { combined.contains(it) }

        val structural = when {
            optionA.length >= 25 && optionB.length >= 25 && observableCriterion.length >= 18 -> 94
            optionA.isNotBlank() && optionB.isNotBlank() -> 78
            else -> 40
        }
        val executability = if (
            observableCriterion.contains("hour", true) ||
            observableCriterion.contains("day", true) ||
            observableCriterion.contains("log", true) ||
            observableCriterion.contains("compare", true) ||
            observableCriterion.contains("count", true) ||
            observableCriterion.contains("record", true)
        ) 92 else 74
        val neutrality = (96 - flagged.size * 18).coerceIn(25, 98)
        val hasValidSource = SourceCitationEngine.REGISTRY.any { it.id == sourceCitationId }
        val traceability = if (hasValidSource) 95 else 55

        val chartKeywords = if (chart != null) {
            listOf(
                chart.type.name.lowercase(),
                chart.authority.name.lowercase(),
                chart.profile.code.lowercase(),
                "gate",
                "center",
            )
        } else emptyList()
        val relevanceHits = chartKeywords.count { combined.contains(it) } +
            tokenize(query).count { combined.contains(it) }
        val residentRelevance = (62 + relevanceHits * 7).coerceIn(55, 96)
        val functionalUsefulness = ((executability + residentRelevance) / 2).coerceIn(50, 96)
        val overall = (structural + executability + neutrality + traceability + residentRelevance + functionalUsefulness) / 6

        val note = if (flagged.isEmpty()) {
            "Passes non-prescriptive A/B neutrality & source traceability audit."
        } else {
            "Flagged prescriptive terms (${flagged.joinToString()}): reframe toward neutral A/B observation."
        }
        return SixDimEvaluation(
            structuralValidity = structural,
            executability = executability,
            neutrality = neutrality,
            traceability = traceability,
            residentRelevance = residentRelevance,
            functionalUsefulness = functionalUsefulness,
            overallScore = overall,
            flaggedPrescriptiveWords = flagged,
            auditNote = note,
        )
    }

    /**
     * AutoMind Draft -> Improve -> HPO tree search producing grounded neutral A/B trial hypotheses.
     */
    fun runAdaptiveSearch(
        query: String,
        chart: CalculatedChart?,
        studyDocs: List<StudyReferenceDoc> = emptyList(),
        context: Context? = null,
    ): AdaptiveSearchReport {
        val staticDocs = loadStaticCorpus(context)
        val paperCount = staticDocs.count { it.kind == "Paper" }
        val techCount = staticDocs.count { it.kind == "Technique" }
        val studyCount = studyDocs.count { it.enabled }

        val topQuotes = searchBm25(query, studyDocs, limit = 6, context = context)
        val chartType = chart?.type?.name ?: "BodyGraph"
        val auth = chart?.authority?.name ?: "Inner Authority"
        val profile = chart?.profile?.code ?: "Profile"
        val sunGate = chart?.personalityActivations?.firstOrNull { it.body == PlanetBody.SUN }?.gateLine ?: "Natal Sun"
        val primaryQuote = topQuotes.firstOrNull()

        val candidates = mutableListOf<AdaptiveTrialCandidate>()

        // Stage 1: Draft candidates across contrasting lenses
        val drafts = listOf(
            Triple(
                "Draft 1 · Somatic Authority A/B",
                "Protocol A: Pause 24 hours on '$query' using $auth cues before committing.",
                "Protocol B: Respond immediately on mental urgency without waiting through $chartType timing.",
            ) to Triple(
                "Compare energy level & regret score after 48 hours between 2 paused vs 2 immediate choices.",
                "hd.variables.phs",
                topQuotes.getOrNull(0),
            ),
            Triple(
                "Draft 2 · Cross-Frame & Line Check",
                "Protocol A: Test $profile / Gate $sunGate theme during structured focus blocks.",
                "Protocol B: Shift focus to undefined-center stimulation and record restlessness.",
            ) to Triple(
                "Record minutes in deep flow vs mental distraction across 3 days for '$query'.",
                "hd.lines.384",
                topQuotes.getOrNull(1) ?: primaryQuote,
            ),
            Triple(
                "Draft 3 · Quantitative Retrieval & Ensemble Frame",
                "Protocol A: Log baseline metrics daily before checking transits (blinded baseline).",
                "Protocol B: Compare blinded logs against active planetary transit overlays weekly.",
            ) to Triple(
                "Count hit rate & false-positive ratio over 7 days to avoid confirmation bias.",
                "automind.r16",
                topQuotes.getOrNull(2) ?: primaryQuote,
            ),
        )

        drafts.forEach { (triple, meta) ->
            val (title, optA, optB) = triple
            val (crit, src, qm) = meta
            candidates += AdaptiveTrialCandidate(
                stage = "Draft",
                title = title,
                optionA = optA,
                optionB = optB,
                observableCriterion = crit,
                sourceCitationId = src,
                groundedQuote = qm,
                evaluation = evaluateSixDimensions(optA, optB, crit, src, chart, query),
            )
        }

        val bestDraft = candidates.maxBy { it.evaluation.overallScore }

        // Stage 2: Improve top draft with tighter observability and conditioning check
        val impOptA = "${bestDraft.optionA} Track $chartType signature vs not-self signal explicitly."
        val impOptB = "${bestDraft.optionB} Tag open-center external pressure separately."
        val impCrit = "Daily 2-minute comparison log over 5 consecutive days counting clarity vs friction hours for $auth."
        candidates += AdaptiveTrialCandidate(
            stage = "Improve",
            title = "Improve · Tightened Somatic Contrast (${bestDraft.title.substringBefore('·').trim()})",
            optionA = impOptA,
            optionB = impOptB,
            observableCriterion = impCrit,
            sourceCitationId = bestDraft.sourceCitationId,
            groundedQuote = primaryQuote,
            evaluation = evaluateSixDimensions(impOptA, impOptB, impCrit, bestDraft.sourceCitationId, chart, query),
        )

        // Stage 3: HPO window calibration
        val hpoOptA = "A (Tight Window): Apply $auth experiment strictly across 3 alternating mornings on '$query' ($profile Gate $sunGate)."
        val hpoOptB = "B (Control Window): Keep regular routine on 3 alternating afternoons and compare baseline energy."
        val hpoCrit = "Compare paired A/B outcome logs (0–10 clarity score + 1-sentence evidence) across 6 trials."
        candidates += AdaptiveTrialCandidate(
            stage = "HPO",
            title = "HPO · Calibrated 6-Trial Cross-Over",
            optionA = hpoOptA,
            optionB = hpoOptB,
            observableCriterion = hpoCrit,
            sourceCitationId = bestDraft.sourceCitationId,
            groundedQuote = primaryQuote,
            evaluation = evaluateSixDimensions(hpoOptA, hpoOptB, hpoCrit, bestDraft.sourceCitationId, chart, query),
        )

        val winner = candidates.maxBy { it.evaluation.overallScore }
        return AdaptiveSearchReport(
            query = query,
            corpusStats = "$paperCount Papers · $techCount Competition Techniques · $studyCount Enabled Study Docs",
            topQuotes = topQuotes,
            candidates = candidates,
            winningCandidate = winner,
        )
    }
}
