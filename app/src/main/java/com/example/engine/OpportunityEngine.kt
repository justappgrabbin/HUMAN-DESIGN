package com.example.engine

import com.example.firebase.OpportunityItem
import com.example.firebase.OpportunityStage
import com.example.firebase.ResonanceBeacon
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Founder-grade Opportunity Discovery, 4-Axis Scoring, Positioning & Multi-Channel Outreach Engine
 * inspired by enkronos/enkronos-opportunity-engine.
 * Combines real Human Design mechanics (Type, Strategy, Authority, Profile, Cross, Defined/Undefined Centers),
 * Gene Keys Pearl/Core gifts, BaZi element dominance, and Resonance Beacon offerings.
 */
object OpportunityEngine {

    val CATEGORIES = listOf(
        "Strategic Partnership",
        "Advisory / Consulting",
        "Gap / Venture Entry",
        "Speaking / Teaching",
        "Saved Circle Exchange",
    )

    fun evaluateAndCraft(
        chart: CalculatedChart,
        beacon: ResonanceBeacon?,
        title: String,
        category: String,
        targetEntity: String,
        signalSummary: String,
        problemGap: String,
        id: String = UUID.randomUUID().toString(),
        stage: OpportunityStage = OpportunityStage.DISCOVERED,
        createdAtMs: Long = System.currentTimeMillis(),
    ): OpportunityItem {
        val gp = GeneKeysEngine.buildGoldenPath(chart)
        val pSunKey = gp.bySphere(GoldenPathSphereId.LIFES_WORK).keySpec
        val pearlKey = gp.bySphere(GoldenPathSphereId.PEARL).keySpec
        val vocationKey = gp.bySphere(GoldenPathSphereId.CORE_VOCATION).keySpec

        val combinedText = "$title $category $targetEntity $signalSummary $problemGap".lowercase()
        val beaconText = "${beacon?.goalsAndDreams.orEmpty()} ${beacon?.energeticOffering.orEmpty()} ${beacon?.seekingSupport.orEmpty()}".lowercase()

        // Overlap ratio between opportunity terms and user's Beacon goals/offerings
        val tokens = beaconText.split(Regex("""\W+""")).filter { it.length >= 4 }.distinct()
        val keywordMatches = tokens.count { combinedText.contains(it) }
        val tokenBonus = (keywordMatches * 4).coerceAtMost(14)

        // 1. Leverage (0..100): Channel focus + Gene Keys Gift + scalability of category
        val baseLev = when (category) {
            "Gap / Venture Entry" -> 74
            "Strategic Partnership" -> 72
            "Speaking / Teaching" -> 69
            "Advisory / Consulting" -> 66
            else -> 65
        }
        val channelBonus = (chart.definedChannels.size * 3).coerceAtMost(15)
        val motorBonus = if (CenterId.SACRAL in chart.definedCenters || CenterId.THROAT in chart.definedCenters) 6 else 3
        val leverage = (baseLev + channelBonus + motorBonus + (tokenBonus / 2)).coerceIn(45, 98)

        // 2. Access (0..100): Strategy ergonomics + Profile lines (2,4,5 network/projection)
        val lineStr = chart.profile.code
        val networkBonus = when {
            "4" in lineStr -> 12
            "5" in lineStr -> 10
            "2" in lineStr -> 8
            else -> 6
        }
        val strategyMatch = when {
            chart.type.id == HumanDesignTypeId.MANIFESTOR && ("initiat" in combinedText || "venture" in combinedText || "inform" in combinedText) -> 10
            chart.type.id == HumanDesignTypeId.PROJECTOR && ("advis" in combinedText || "guide" in combinedText || "partner" in combinedText) -> 11
            chart.type.id == HumanDesignTypeId.GENERATOR && ("build" in combinedText || "craft" in combinedText || "sprint" in combinedText) -> 10
            chart.type.id == HumanDesignTypeId.MANIFESTING_GENERATOR && ("fast" in combinedText || "multi" in combinedText || "venture" in combinedText) -> 10
            chart.type.id == HumanDesignTypeId.REFLECTOR && ("audit" in combinedText || "pulse" in combinedText || "communit" in combinedText) -> 11
            else -> 6
        }
        val baseAcc = if (category == "Saved Circle Exchange" || category == "Advisory / Consulting") 70 else 64
        val access = (baseAcc + networkBonus + strategyMatch + (tokenBonus / 2)).coerceIn(45, 97)

        // 3. Alignment (0..100): Authority clarity + Incarnation Cross + Beacon goals resonance
        val authorityClarity = when (chart.authority.id) {
            InnerAuthorityId.EMOTIONAL -> 70
            InnerAuthorityId.SACRAL -> 74
            InnerAuthorityId.SPLENIC -> 73
            InnerAuthorityId.EGO_MANIFESTED, InnerAuthorityId.EGO_PROJECTED -> 72
            InnerAuthorityId.SELF_PROJECTED -> 71
            InnerAuthorityId.MENTAL -> 69
            InnerAuthorityId.LUNAR -> 68
        }
        val crossMatch = if (chart.incarnationCross.quarter.lowercase().take(4) in combinedText) 6 else 4
        val alignment = (authorityClarity + crossMatch + tokenBonus + if (beacon?.goalsAndDreams?.isNotBlank() == true) 6 else 0).coerceIn(48, 98)

        // 4. Optionality (0..100): Open center adaptability + cross-frame flexibility
        val openBonus = (chart.undefinedCenters.size * 3).coerceAtMost(15)
        val optionality = (64 + openBonus + if (category == "Strategic Partnership" || category == "Gap / Venture Entry") 8 else 4).coerceIn(48, 96)

        val composite = (leverage * 0.30 + access * 0.25 + alignment * 0.30 + optionality * 0.15).roundToInt().coerceIn(1, 100)
        val tierLabel = when {
            composite >= 82 -> "Prime Leverage"
            composite >= 68 -> "Strategic Entry"
            else -> "Selective Seed"
        }

        val offeringClause = beacon?.energeticOffering?.takeIf { it.isNotBlank() }
            ?: "applying Key ${pSunKey.key} (${pSunKey.gift}) alongside ${chart.incarnationCross.formatted} insight"
        val cleanTitle = title.trim().ifBlank { "Strategic Opening" }
        val cleanTarget = targetEntity.trim().ifBlank { "Aligned Partner" }
        val cleanGap = problemGap.trim().ifBlank { "fragmented execution around complex human-centered coordination" }

        val positioning = "Positioning ($composite/100 · $tierLabel): Rather than competing on generic credentials for $cleanTarget, " +
            "lead as a ${chart.profile.code} ${chart.type.name} anchoring Key ${vocationKey.key} (${vocationKey.gift}) -> Pearl Key ${pearlKey.key} (${pearlKey.gift}). " +
            "Frame your edge as solving \"$cleanGap\" by $offeringClause, paced strictly through ${chart.authority.name} authority."

        val firstName = chart.input.name.split(" ").firstOrNull().orEmpty().ifBlank { "I" }
        val strategyMove = when (chart.type.id) {
            HumanDesignTypeId.PROJECTOR -> "Wait cleanly for recognition before prescribing fixes—ask one diagnostic question that proves you see the bottleneck."
            HumanDesignTypeId.MANIFESTOR -> "Inform impacted stakeholders concisely of the wedge you are opening and invite parallel alignment."
            HumanDesignTypeId.REFLECTOR -> "Share what your sampling of the collective environment already reveals and give collaborators space to mirror back."
            else -> "Respond from genuine sacral vitality—share concrete proof-of-craft rather than abstract pitch fluff."
        }

        val emailDraft = buildString {
            appendLine("Subject: Solving $cleanGap — idea for $cleanTarget")
            appendLine()
            appendLine("Hi $cleanTarget team,")
            appendLine()
            appendLine("I noticed $signalSummary around \"$cleanTitle\". Most approaches overlook $cleanGap.")
            appendLine()
            appendLine("Where I can help: $offeringClause (grounded in ${pSunKey.gift} & ${pearlKey.gift}).")
            appendLine("Open to a brief 15-minute working call to compare notes on this specific wedge?")
            appendLine()
            appendLine("Best,")
            appendLine(firstName)
        }.trim()

        val dmDraft = "Hey $cleanTarget — saw $signalSummary. There's a clear gap around $cleanGap. I focus on $offeringClause; happy to send a 3-bullet teardown if helpful. ($strategyMove)"

        val introDraft = "Forwardable Intro: Could you connect me with $cleanTarget regarding $cleanTitle? They are navigating $cleanGap, and my work in $offeringClause directly addresses that bottleneck."

        return OpportunityItem(
            id = id,
            title = cleanTitle,
            category = category,
            targetEntity = cleanTarget,
            signalSummary = signalSummary.trim().ifBlank { "Chart & Beacon heuristic" },
            problemGap = cleanGap,
            leverageScore = leverage,
            accessScore = access,
            alignmentScore = alignment,
            optionalityScore = optionality,
            compositeScore = composite,
            tierLabel = tierLabel,
            positioningStatement = positioning,
            emailDraft = emailDraft,
            dmDraft = dmDraft,
            introDraft = introDraft,
            stage = stage,
            createdAtMs = createdAtMs,
        )
    }

    fun discoverChartOpportunities(
        chart: CalculatedChart,
        beacon: ResonanceBeacon?,
        matches: List<ResonanceMatchResult>,
    ): List<OpportunityItem> {
        val gp = GeneKeysEngine.buildGoldenPath(chart)
        val lifeWork = gp.bySphere(GoldenPathSphereId.LIFES_WORK).keySpec
        val pearl = gp.bySphere(GoldenPathSphereId.PEARL).keySpec
        val baZi = TaibuBaZiEngine.calculateBaZiChart(chart)

        val items = mutableListOf<OpportunityItem>()

        // 1. Primary Cross + Gene Keys Pearl Market Gap
        items += evaluateAndCraft(
            chart = chart,
            beacon = beacon,
            title = "${lifeWork.gift} -> ${pearl.gift} Signature Initiative",
            category = "Gap / Venture Entry",
            targetEntity = beacon?.locationCity?.takeIf { it.isNotBlank() }?.let { "$it Innovation Ecosystem" } ?: "Niche Builders & Creators",
            signalSummary = "${chart.incarnationCross.formatted} + BaZi ${baZi.strongestElement.element} strength (${baZi.strongestElement.percentage}%)",
            problemGap = "Teams burn out forcing uniform productivity templates instead of structuring roles around ${chart.type.strategyShort} and ${lifeWork.gift}",
            id = "discover_core_${chart.input.birthDate}",
        )

        // 2. Strategy-specific Advisory / Speaking Wedge
        val advisoryTitle = when (chart.type.id) {
            HumanDesignTypeId.PROJECTOR -> "System Architecture & Efficiency Diagnostic Circle"
            HumanDesignTypeId.MANIFESTOR -> "Zero-to-One Catalyst Briefing & Stakeholder Launch"
            HumanDesignTypeId.REFLECTOR -> "28-Day Culture & Environment Health Audit"
            else -> "Hands-On Craft Sprint & Sustainable Output Studio"
        }
        items += evaluateAndCraft(
            chart = chart,
            beacon = beacon,
            title = advisoryTitle,
            category = if (chart.type.id == HumanDesignTypeId.PROJECTOR || chart.type.id == HumanDesignTypeId.REFLECTOR) "Advisory / Consulting" else "Speaking / Teaching",
            targetEntity = "Founders, Coaches & Independent Studios",
            signalSummary = "Profile ${chart.profile.code} · Authority ${chart.authority.name}",
            problemGap = "Decision bottlenecks caused by rushing before ${chart.authority.name} clarity settles",
            id = "discover_strategy_${chart.input.birthDate}",
        )

        // 3. Top Saved Circle Match Collaborative Partnership (if peer exists)
        val topPeer = matches.firstOrNull()
        if (topPeer != null) {
            val emSummary = if (topPeer.electromagneticChannels.isNotEmpty()) {
                topPeer.electromagneticChannels.take(2).joinToString(", ")
            } else {
                topPeer.crossAndMultiFrameNote.take(80)
            }
            items += evaluateAndCraft(
                chart = chart,
                beacon = beacon,
                title = "Joint Venture with ${topPeer.candidate.displayName}",
                category = "Saved Circle Exchange",
                targetEntity = topPeer.candidate.displayName,
                signalSummary = "${topPeer.totalScore}% Resonance · $emSummary",
                problemGap = "Complementary strengths (${chart.type.name} × ${topPeer.candidate.hdType}) still siloed instead of combined in a live project",
                id = "discover_peer_${topPeer.candidate.userId}",
            )
        }

        return items.sortedByDescending { it.compositeScore }
    }
}
