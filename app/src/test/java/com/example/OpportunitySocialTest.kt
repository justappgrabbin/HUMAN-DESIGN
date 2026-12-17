package com.example

import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.OpportunityEngine
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.OpportunityStage
import com.example.firebase.SocialPostEntry
import com.example.firebase.SocialReactionKind
import com.example.firebase.SocialStoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpportunitySocialTest {

    private val ctx by lazy { RuntimeEnvironment.getApplication() }

    private val sampleInput = BirthInput(
        name = "Sample",
        birthDate = "1990-05-15",
        birthTime = "14:22",
        timezoneId = "America/New_York",
        utcOffsetMinutes = -240,
        latitudeDeg = 40.7128,
        longitudeDeg = -74.0060,
        placeLabel = "New York, NY",
    )

    @Test
    fun opportunity_engine_scores_discovers_and_persists_pipeline() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput, ctx)
        val discovered = OpportunityEngine.discoverChartOpportunities(chart, null, emptyList())
        assertTrue(discovered.size >= 2)
        discovered.forEach { opp ->
            assertTrue(opp.leverageScore in 45..98)
            assertTrue(opp.accessScore in 45..97)
            assertTrue(opp.alignmentScore in 48..98)
            assertTrue(opp.optionalityScore in 48..96)
            assertTrue(opp.compositeScore in 1..100)
            assertTrue(opp.positioningStatement.isNotBlank())
            assertTrue(opp.emailDraft.isNotBlank())
            assertTrue(opp.dmDraft.isNotBlank())
            assertTrue(opp.introDraft.isNotBlank())
        }

        val store = OpportunityAndSocialStore(ctx)
        val custom = OpportunityEngine.evaluateAndCraft(
            chart = chart,
            beacon = null,
            title = "Co-founder Diagnostic Guild",
            category = "Strategic Partnership",
            targetEntity = "Studio Alpha",
            signalSummary = "Opening for systems strategist",
            problemGap = "Unclear prioritization cadence",
        )
        store.addOrUpdateOpportunity(custom)
        store.updateOpportunityStage(custom.id, OpportunityStage.OUTREACH_SENT)
        val loaded = store.stateFlow.value.opportunities.first { it.id == custom.id }
        assertEquals(OpportunityStage.OUTREACH_SENT, loaded.stage)
    }

    @Test
    fun circle_social_store_handles_stories_reactions_comments_and_chats() {
        val store = OpportunityAndSocialStore(ctx)
        val story = SocialStoryEntry(
            id = "st1",
            authorChartId = "c1",
            authorName = "Sample",
            authorBadge = "Projector",
            headline = "Moon Gate 57",
            bodyText = "Clean intuitive clarity today.",
        )
        store.addStory(story)
        store.markStoryViewed("st1")
        assertTrue(store.stateFlow.value.stories.first { it.id == "st1" }.viewedByUser)

        val post = SocialPostEntry(
            id = "p1",
            authorChartId = "c1",
            authorName = "Sample",
            authorBadge = "Projector",
            tag = "Insight",
            bodyText = "Testing multi-reaction bar",
        )
        store.addPost(post)
        store.togglePostReaction("p1", SocialReactionKind.RESONATE)
        store.addComment("p1", "Peer", "Strong resonance!")
        val updatedPost = store.stateFlow.value.posts.first { it.id == "p1" }
        assertEquals(SocialReactionKind.RESONATE, updatedPost.userReaction)
        assertEquals(1, updatedPost.reactionCounts[SocialReactionKind.RESONATE])
        assertEquals(1, updatedPost.comments.size)

        store.sendChatMessage("room:transit_weather", "Sample", true, "Hello room!")
        store.sendChatMessage("dm_peer1", "Sample", true, "Direct check-in")
        assertTrue(store.stateFlow.value.chatMessages.any { it.threadId == "room:transit_weather" })
        assertTrue(store.stateFlow.value.chatMessages.any { it.threadId == "dm_peer1" })
    }
}
