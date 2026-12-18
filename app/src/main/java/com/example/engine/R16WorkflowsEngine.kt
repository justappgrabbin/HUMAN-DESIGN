package com.example.engine

import com.example.firebase.AssessmentRecordEntry
import com.example.firebase.AssessmentSettings
import com.example.firebase.CultivationProfile
import com.example.firebase.DailyCheckInEntry
import com.example.firebase.EndeavorEntry
import com.example.firebase.ResidentExtensionEntry
import com.example.firebase.StudyReferenceDoc
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

data class SageCoachWorkflowSpec(
    val skillId: String,
    val title: String,
    val englishGuide: String,
    val reflectionPrompts: List<String>,
    val sourceBoundary: String = "Optional specialized workflow; never a governing rule over your life or chart.",
)

data class DevelopmentResourceSpec(
    val name: String,
    val url: String,
    val readmeSha: String,
    val nativeRole: String,
    val resonanceBoundary: String,
    val status: String,
)

data class CultivationProtocolSpec(
    val layerNumber: Int,
    val layer: CultivationLayer,
    val protocolTitle: String,
    val defaultTarget: String,
    val alternativeOption: String,
    val prompts: List<String>,
)

data class KnowledgeExtractionReport(
    val sha256: String,
    val chunkCount: Int,
    val sentenceCount: Int,
    val topKeywords: List<Pair<String, Int>>,
    val extractiveSummary: String,
)

data class KnowledgeQuoteResult(
    val docId: String,
    val docTitle: String,
    val chunkSequence: Int,
    val score: Double,
    val exactPhraseMatch: Boolean,
    val quote: String,
)

data class PlayEvaluationOutcome(
    val status: String, // "Supported" | "Contradicted" | "Inconclusive"
    val observedProportion: Double,
    val targetMatches: Int,
    val totalChoices: Int,
    val summary: String,
)

data class DueAssessmentStatus(
    val due: Boolean,
    val prompt: String,
    val reason: String,
    val scheduledDate: String,
    val extension: ResidentExtensionEntry?,
)

/**
 * Pure Kotlin port of AutoMind Resonance r1.6 deterministic workflows:
 * - Sage Coach 4 optional specialized workflows
 * - 7 Development Resources read-only inventory
 * - 6-Layer Autonomous Cultivation protocols & contradiction-driven direction updates
 * - Knowledge text extraction (CSV/JSON/HTML/MD/TXT), extractive summary, keywords & quoted retrieval
 * - Playable A/B experience session evaluation (Supported / Contradicted / Inconclusive)
 * - Safe extension URL validation & daily local-time assessment due gating
 * - Practical Assistance context assembly
 */
object R16WorkflowsEngine {

    private val STOP_WORDS = setOf(
        "a", "an", "and", "are", "as", "at", "be", "been", "but", "by", "for", "from", "has", "have",
        "how", "i", "in", "into", "is", "it", "its", "of", "on", "or", "our", "that", "the", "their",
        "this", "to", "was", "we", "were", "what", "when", "where", "which", "who", "why", "will", "with", "you", "your",
    )

    val SAGE_WORKFLOWS: List<SageCoachWorkflowSpec> = listOf(
        SageCoachWorkflowSpec(
            skillId = "career",
            title = "Career Direction & Evidence",
            englishGuide = "Clarify career direction, evidence, concrete options, and a resident-chosen experiment. Does not assign a career or rank the resident.",
            reflectionPrompts = listOf(
                "What specific craft or problem feels energizing enough to work on without external applause?",
                "What evidence from the past 90 days shows genuine demand or flow?",
                "What reversible 2-week skill experiment tests this direction safely?",
            ),
        ),
        SageCoachWorkflowSpec(
            skillId = "startup",
            title = "Startup & Value Discovery",
            englishGuide = "Examine the problem, real customer evidence, hard constraints, reversible tests, and the next decision without predicting outcomes.",
            reflectionPrompts = listOf(
                "Who loses sleep over this problem right now, and how do they solve it today?",
                "What unvalidated assumption, if false, invalidates the whole thesis?",
                "What non-scalable manual pilot can test willingness to adopt this week?",
            ),
        ),
        SageCoachWorkflowSpec(
            skillId = "crisis",
            title = "Crisis Grounding & De-Escalation",
            englishGuide = "Slow down, identify immediate physical needs and human support, and choose one safe next step. Not emergency or clinical care.",
            reflectionPrompts = listOf(
                "What immediate physiological need (rest, water, space, quiet) requires attention in the next 15 minutes?",
                "Which pressures are actually acute today versus projected into next month?",
                "Who is one trusted person you can reach out to for steady presence?",
            ),
        ),
        SageCoachWorkflowSpec(
            skillId = "spiritual",
            title = "Contemplative Integration & Meaning",
            englishGuide = "Reflect on practice, lived awareness, and grounded integration without imposing dogma or treating inner experiences as diagnoses.",
            reflectionPrompts = listOf(
                "Where in the body is today's tension or openness physically felt right now?",
                "Notice if a spiritual concept is bypassing a practical boundary or honest feeling.",
                "What simple, repeatable daily attention practice feels genuine rather than performative?",
            ),
        ),
    )

    val DEVELOPMENT_RESOURCES: List<DevelopmentResourceSpec> = listOf(
        DevelopmentResourceSpec(
            name = "autofit.js",
            url = "https://github.com/Auto-Plugin/autofit.js",
            readmeSha = "80b95d2f6b2afed2777a21bc1a93ac58fdb9f98a",
            nativeRole = "TypeScript proportional scaling for fixed-design desktop interfaces.",
            resonanceBoundary = "Reference only; Android keeps native responsive Material 3 adaptive layouts.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "AI Knowledge Bank",
            url = "https://github.com/Greatbeing/AI-Knowledge-Bank",
            readmeSha = "d8d2974bbbfbd0dfcd23874cc12164022c2ad7a7",
            nativeRole = "Cross-vault knowledge, tools, and cases retrieval.",
            resonanceBoundary = "Architectural reference; zero external Supabase or unverified voting endpoints active.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "BAM Engine",
            url = "https://github.com/kganitis/bam-engine",
            readmeSha = "07bde446aab1e6516145cc59385ba74c20531fa2",
            nativeRole = "Agent-based macroeconomic simulation of households, firms, and banks.",
            resonanceBoundary = "Method reference only; not a resident financial predictor or scoring engine.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "Symbiotic Intelligence Ecosystem (SIE)",
            url = "https://github.com/HJH-asd/Symbiotic-Intelligence-Ecosystem-SIE",
            readmeSha = "389e3e9fd971281a97b7dff31d79f2df5ddec265",
            nativeRole = "Conceptual research agenda on cooperation, ecological context & self-correction.",
            resonanceBoundary = "Governance reference only; explicitly marked provisional conceptual research.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "DRL via Evolution",
            url = "https://github.com/Korosh-Rajaei/DRL_via_Evolution",
            readmeSha = "43d94851dd85e8fa261b2545e7baa3ef54bc20b7",
            nativeRole = "REINFORCE, Cross-Entropy Method, and Evolution Strategies comparisons.",
            resonanceBoundary = "Reference benchmark for comparative evaluator loops; zero RL weights loaded.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "Easel",
            url = "https://github.com/ZJU-REAL/Easel",
            readmeSha = "0699c0ad6c0583f9a8da8d388da068ad3fa3df6a",
            nativeRole = "Profile-driven workspace joining planning, production, and attribution.",
            resonanceBoundary = "Reference for persistent resident profiles; no third-party publishing connector.",
            status = "inspected; not integrated or executed",
        ),
        DevelopmentResourceSpec(
            name = "PostSider",
            url = "https://github.com/lumizone/postsider",
            readmeSha = "86b157fea12a235fb7c9ab7b01f77658d286b500",
            nativeRole = "Draft-first human-approved scheduling & durable workflow boundary.",
            resonanceBoundary = "Design pattern reference for approval-gated actions; nothing published externally.",
            status = "inspected; not integrated or executed",
        ),
    )

    val CULTIVATION_PROTOCOLS: List<CultivationProtocolSpec> = listOf(
        CultivationProtocolSpec(
            layerNumber = 1,
            layer = CultivationLayer.BODY_OS,
            protocolTitle = "Baseline before demand",
            defaultTarget = "take a brief walk",
            alternativeOption = "take a water pause",
            prompts = listOf(
                "Before focused work, choose a brief walk or a water pause.",
                "When energy dips, choose a brief walk or a water pause.",
                "At the next transition, choose a brief walk or a water pause.",
            ),
        ),
        CultivationProtocolSpec(
            layerNumber = 2,
            layer = CultivationLayer.CRISIS_OS,
            protocolTitle = "Space before impulse",
            defaultTarget = "write a note before responding",
            alternativeOption = "take three breaths before responding",
            prompts = listOf(
                "Before answering a message, choose writing a note or taking three breaths.",
                "Before a small commitment, choose writing a note or taking three breaths.",
                "Before your next response, choose writing a note or taking three breaths.",
            ),
        ),
        CultivationProtocolSpec(
            layerNumber = 3,
            layer = CultivationLayer.TIME_OS,
            protocolTitle = "One protected block",
            defaultTarget = "work in one morning block",
            alternativeOption = "work in one afternoon block",
            prompts = listOf(
                "For one quarter-goal task, choose a morning block or an afternoon block.",
                "For your next focus session, choose a morning block or an afternoon block.",
                "For tomorrow's planning, choose a morning block or an afternoon block.",
            ),
        ),
        CultivationProtocolSpec(
            layerNumber = 4,
            layer = CultivationLayer.RELATIONSHIP_OS,
            protocolTitle = "Signal before pressure",
            defaultTarget = "discuss the concern in writing",
            alternativeOption = "discuss the concern in conversation",
            prompts = listOf(
                "A commitment is becoming uncertain. Choose writing or conversation to discuss it.",
                "A small concern appears in a relationship. Choose writing or conversation to discuss it.",
                "Before promising something, choose writing or conversation to clarify capacity.",
            ),
        ),
        CultivationProtocolSpec(
            layerNumber = 5,
            layer = CultivationLayer.DECISION_OS,
            protocolTitle = "Decisions with a holding period",
            defaultTarget = "list reversible options first",
            alternativeOption = "list decision constraints first",
            prompts = listOf(
                "For a reversible choice, list its options first or its constraints first.",
                "For a quarter-goal choice, list its options first or its constraints first.",
                "For a choice you may discuss, list its options first or its constraints first.",
            ),
        ),
        CultivationProtocolSpec(
            layerNumber = 6,
            layer = CultivationLayer.IDENTITY_OS,
            protocolTitle = "Self-defined direction",
            defaultTarget = "describe the next step privately",
            alternativeOption = "describe the next step with a trusted person",
            prompts = listOf(
                "Choose whether to write your next step privately or discuss it with someone you trust.",
                "Choose whether to review your direction alone or with a trusted sounding board.",
                "Choose whether to record your own reason privately or exchange reasons with a peer.",
            ),
        ),
    )

    fun protocolForLayer(layer: CultivationLayer): CultivationProtocolSpec =
        CULTIVATION_PROTOCOLS.firstOrNull { it.layer == layer } ?: CULTIVATION_PROTOCOLS.first()

    fun flipTargetOnContradiction(spec: CultivationProtocolSpec, previousTarget: String): String =
        if (previousTarget == spec.defaultTarget) spec.alternativeOption else spec.defaultTarget

    fun evaluatePlaySession(
        targetOption: String,
        operator: String, // ">=" | "<=" | "=="
        expectedValue: Double,
        expectedRounds: Int,
        choices: List<String>,
    ): PlayEvaluationOutcome {
        val targetCount = choices.count { it == targetOption }
        val observed = if (choices.isNotEmpty()) targetCount.toDouble() / choices.size.toDouble() else 0.0
        val enough = choices.size >= expectedRounds
        val supported = when (operator) {
            ">=" -> observed >= expectedValue
            "<=" -> observed <= expectedValue
            "==" -> observed == expectedValue
            else -> observed >= expectedValue
        }
        val status = when {
            !enough -> "Inconclusive"
            supported -> "Supported"
            else -> "Contradicted"
        }
        val summary = "$targetCount of ${choices.size} choices matched '$targetOption' (observed ${"%.3f".format(Locale.US, observed)}, threshold $operator ${"%.2f".format(Locale.US, expectedValue)})."
        return PlayEvaluationOutcome(
            status = status,
            observedProportion = observed,
            targetMatches = targetCount,
            totalChoices = choices.size,
            summary = summary,
        )
    }

    fun tokenize(text: String): List<String> =
        Regex("""[^\W\d_]{2,}|\d+(?:\.\d+)?""")
            .findAll(text.lowercase(Locale.US))
            .map { it.value }
            .filter { it !in STOP_WORDS }
            .toList()

    fun cleanUploadedText(filename: String, rawText: String): String {
        val lower = filename.lowercase(Locale.US)
        val processed = when {
            lower.endsWith(".html") || lower.endsWith(".htm") -> rawText
                .replace(Regex("""(?is)<(script|style).*?>.*?</\1>"""), " ")
                .replace(Regex("""<[^>]+>"""), " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
            lower.endsWith(".csv") -> rawText
                .lines()
                .filter { it.isNotBlank() }
                .joinToString("\n") { line ->
                    line.split(',').joinToString(" | ") { it.trim().trim('"') }
                }
            else -> rawText
        }
        return processed.replace(Regex("""[\t ]+"""), " ").trim()
    }

    fun chunkText(text: String, target: Int = 1400): List<String> {
        val paragraphs = text.split(Regex("""\n\s*\n""")).map { it.trim() }.filter { it.isNotEmpty() }
        val output = mutableListOf<String>()
        var current = ""
        for (rawParagraph in paragraphs) {
            var paragraph = rawParagraph
            while (paragraph.length > (target * 3) / 2) {
                var cut = paragraph.lastIndexOf(' ', target)
                if (cut < target / 2) cut = target
                val piece = paragraph.substring(0, cut).trim()
                paragraph = paragraph.substring(cut).trim()
                if (current.isNotEmpty()) {
                    output += current
                    current = ""
                }
                if (piece.isNotEmpty()) output += piece
            }
            if (current.isNotEmpty() && current.length + paragraph.length + 2 > target) {
                output += current
                current = paragraph
            } else {
                current = if (current.isEmpty()) paragraph else "$current\n\n$paragraph"
            }
        }
        if (current.isNotEmpty()) output += current
        return if (output.isEmpty() && text.isNotBlank()) listOf(text.take(target)) else output
    }

    fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun extractSummaryAndKeywords(text: String): KnowledgeExtractionReport {
        val allTokens = tokenize(text)
        val freq = mutableMapOf<String, Int>()
        allTokens.forEach { t -> freq[t] = (freq[t] ?: 0) + 1 }
        val topKeywords = freq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(12)
            .map { it.key to it.value }

        val sentences = text.split(Regex("""(?<=[.!?。！？])\s+|\n+"""))
            .map { it.trim() }
            .filter { it.length > 25 }

        val ranked = sentences.take(200)
            .mapIndexed { idx, s ->
                val sTokens = tokenize(s)
                val density = sTokens.sumOf { freq[it] ?: 0 }.toDouble() / max(1, sTokens.size).toDouble()
                Triple(idx, s, density)
            }
            .sortedWith(compareByDescending<Triple<Int, String, Double>> { it.third }.thenBy { it.first })
            .take(3)
            .sortedBy { it.first }

        val summary = ranked.joinToString(" ") { it.second }.take(1800)
        return KnowledgeExtractionReport(
            sha256 = sha256Hex(text),
            chunkCount = chunkText(text).size,
            sentenceCount = sentences.size,
            topKeywords = topKeywords,
            extractiveSummary = summary.ifBlank { text.take(400) },
        )
    }

    fun searchKnowledgeExactQuotes(
        docs: List<StudyReferenceDoc>,
        query: String,
        limit: Int = 8,
    ): List<KnowledgeQuoteResult> {
        val qTokens = tokenize(query).toSet()
        if (qTokens.isEmpty()) return emptyList()
        val enabledDocs = docs.filter { it.enabled && it.textContent.isNotBlank() }
        val numDocs = enabledDocs.size
        val candidates = mutableListOf<KnowledgeQuoteResult>()
        val lowerQuery = query.lowercase(Locale.US)

        for (doc in enabledDocs) {
            val docChunks = chunkText(doc.textContent)
            docChunks.forEachIndexed { seq, chunkText ->
                val words = tokenize(chunkText)
                val counts = mutableMapOf<String, Int>()
                words.forEach { w -> counts[w] = (counts[w] ?: 0) + 1 }
                val overlap = qTokens.intersect(counts.keys)
                if (overlap.isEmpty()) return@forEachIndexed
                val exactPhrase = chunkText.lowercase(Locale.US).contains(lowerQuery)
                var score = overlap.sumOf { term ->
                    (1.0 + ln((counts[term] ?: 1).toDouble())) * (1.0 + ln((1 + numDocs).toDouble()))
                }
                score /= max(1.0, sqrt(words.size.toDouble()))
                if (exactPhrase) score *= 2.0

                val chunkLower = chunkText.lowercase(Locale.US)
                val startHit = overlap.mapNotNull { t -> chunkLower.indexOf(t).takeIf { it >= 0 } }.minOrNull() ?: 0
                val start = (startHit - 140).coerceAtLeast(0)
                val end = (start + 520).coerceAtMost(chunkText.length)
                val quote = chunkText.substring(start, end).trim()
                candidates += KnowledgeQuoteResult(
                    docId = doc.id,
                    docTitle = doc.title,
                    chunkSequence = seq + 1,
                    score = score,
                    exactPhraseMatch = exactPhrase,
                    quote = quote,
                )
            }
        }
        return candidates.sortedByDescending { it.score }.take(limit)
    }

    fun buildPracticalAssistanceBrief(
        residentName: String,
        chart: CalculatedChart?,
        profile: CultivationProfile,
        endeavors: List<EndeavorEntry>,
        dailyLogs: List<DailyCheckInEntry>,
        studyDocs: List<StudyReferenceDoc>,
    ): String {
        val activeEndeavor = endeavors.firstOrNull { !it.completed }
        val goal = activeEndeavor?.purpose?.ifBlank { activeEndeavor.title }
            ?: profile.quarterGoal.ifBlank { profile.northStar }
            ?: "Clarify your next concrete weekly accomplishment"
        val nextAction = activeEndeavor?.nextAction?.ifBlank { "Define one reversible 30-minute step" }
            ?: "Run one bounded 48-hour experiment aligned with your Inner Authority"
        val query = listOf(goal, profile.currentPattern, nextAction).filter { it.isNotBlank() }.joinToString(" ")
        val quoteHits = if (query.isNotBlank()) searchKnowledgeExactQuotes(studyDocs, query, limit = 4) else emptyList()
        val recentLogs = dailyLogs.take(4)

        return buildString {
            appendLine("=== AutoMind Practical Assistance Context ($residentName) ===")
            if (chart != null) {
                appendLine("Chart Grounding: ${chart.type.name} · ${chart.authority.name} · ${chart.profile.code} (${chart.zodiacFrame.shortLabel})")
            }
            appendLine("Active Objective: $goal")
            appendLine("Next Accomplishment: $nextAction")
            if (profile.currentPattern.isNotBlank() || profile.riskSignal.isNotBlank()) {
                appendLine("Constraints to Design Around: ${listOf(profile.currentPattern, profile.riskSignal).filter { it.isNotBlank() }.joinToString(" | ")}")
            }
            appendLine("Sounding Board: ${profile.soundingBoard.ifBlank { "Self-chosen reviewer" }}")
            appendLine()
            appendLine("Recent Evidence Memory (${recentLogs.size} daily check-ins, ${quoteHits.size} doc quotes):")
            if (recentLogs.isEmpty() && quoteHits.isEmpty()) {
                appendLine("• No daily logs or matching document quotes recorded yet.")
            } else {
                recentLogs.forEach { l ->
                    appendLine("• [Daily ${l.logDate} · Res ${l.resonanceScore}/4 Mood ${l.moodScore}/4] ${l.note}")
                }
                quoteHits.forEach { q ->
                    appendLine("• [Doc: ${q.docTitle} §${q.chunkSequence}] \"${q.quote.take(180)}\"")
                }
            }
            appendLine()
            appendLine("Review Checklist: (1) What changed after attempting the step? (2) What helped or obstructed it? (3) Smallest reversible revision?")
            appendLine("Provenance Boundary: Deterministic local context assembly. Resident may edit, postpone, or discard any suggestion.")
        }
    }

    fun validateExtensionUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return Result.success("")
        val parsed = runCatching { URI(trimmed) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid URL syntax"))
        val scheme = parsed.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Launch URL must start with https:// or http://"))
        }
        if (parsed.host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Launch URL must include a valid domain host"))
        }
        return Result.success(trimmed)
    }

    fun checkAssessmentDue(
        settings: AssessmentSettings,
        extension: ResidentExtensionEntry?,
        records: List<AssessmentRecordEntry>,
        localDate: String,
        localTime: String,
    ): DueAssessmentStatus {
        if (extension == null) {
            return DueAssessmentStatus(false, "", "Selected extension was not found.", localDate, null)
        }
        if (!settings.enabled) {
            return DueAssessmentStatus(false, "", "Timed assessment reminders are switched off.", localDate, extension)
        }
        if (!extension.enabled) {
            return DueAssessmentStatus(false, "", "'${extension.name}' is currently disabled in Apps & Extensions.", localDate, extension)
        }
        val alreadyRecorded = records.any { it.extensionId == extension.id && it.scheduledDate == localDate }
        if (alreadyRecorded) {
            return DueAssessmentStatus(false, "", "Today's assessment ($localDate) for '${extension.name}' is already recorded.", localDate, extension)
        }
        if (localTime < settings.assessmentTimeHhMm) {
            return DueAssessmentStatus(false, "", "Scheduled for ${settings.assessmentTimeHhMm} local time (current check: $localTime).", localDate, extension)
        }
        return DueAssessmentStatus(
            due = true,
            prompt = extension.assessmentPrompt,
            reason = "Due now for '${extension.name}' ($localDate $localTime). Record your independent observation.",
            scheduledDate = localDate,
            extension = extension,
        )
    }
}
