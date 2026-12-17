package com.example.firebase

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class OpportunityStage(val label: String) {
    DISCOVERED("Discovered"),
    POSITIONED("Positioned"),
    OUTREACH_SENT("Outreach Sent"),
    IN_DIALOGUE("In Dialogue"),
    ACTIVE_WIN("Active Win"),
    ARCHIVED("Archived"),
}

enum class OutreachChannel(val label: String) {
    EMAIL("Email"),
    LINKEDIN_DM("Direct / LinkedIn"),
    WARM_INTRO("Warm Intro"),
}

data class OpportunityItem(
    val id: String,
    val title: String,
    val category: String,
    val targetEntity: String,
    val signalSummary: String,
    val problemGap: String,
    val leverageScore: Int,
    val accessScore: Int,
    val alignmentScore: Int,
    val optionalityScore: Int,
    val compositeScore: Int,
    val tierLabel: String,
    val positioningStatement: String,
    val emailDraft: String,
    val dmDraft: String,
    val introDraft: String,
    val stage: OpportunityStage,
    val createdAtMs: Long,
)

enum class SocialReactionKind(val label: String, val emoji: String) {
    RESONATE("Resonate", "♥"),
    INSIGHT("Insight", "💡"),
    SPARK("Spark", "🔥"),
    CELEBRATE("Celebrate", "🎉"),
}

data class SocialStoryEntry(
    val id: String,
    val authorChartId: String,
    val authorName: String,
    val authorBadge: String,
    val headline: String,
    val bodyText: String,
    val imageUri: String? = null,
    val ringSegments: Int = 3,
    val viewedByUser: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class SocialCommentEntry(
    val id: String,
    val authorName: String,
    val text: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class SocialPostEntry(
    val id: String,
    val authorChartId: String,
    val authorName: String,
    val authorBadge: String,
    val tag: String,
    val bodyText: String,
    val imageUri: String? = null,
    val reactionCounts: Map<SocialReactionKind, Int> = emptyMap(),
    val userReaction: SocialReactionKind? = null,
    val comments: List<SocialCommentEntry> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class SocialChatMessage(
    val id: String,
    val threadId: String, // e.g. "room:transit_weather" or "dm:<chartId>"
    val senderName: String,
    val isMine: Boolean,
    val text: String,
    val imageUri: String? = null,
    val createdAtMs: Long,
)

data class OpportunityAndSocialSnapshot(
    val opportunities: List<OpportunityItem> = emptyList(),
    val stories: List<SocialStoryEntry> = emptyList(),
    val posts: List<SocialPostEntry> = emptyList(),
    val chatMessages: List<SocialChatMessage> = emptyList(),
)

/**
 * Local JSON persistence store for Enkronos Opportunity Engine CRM pipeline +
 * Circle Social Feed, Circular Stories, Reactions, Public Channels & Direct Messages.
 */
class OpportunityAndSocialStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "opportunity_social_store.json")
    private val lock = Any()
    private val _state = MutableStateFlow(load())
    val stateFlow: StateFlow<OpportunityAndSocialSnapshot> = _state.asStateFlow()

    fun addOrUpdateOpportunity(item: OpportunityItem) {
        mutate { snap ->
            val filtered = snap.opportunities.filterNot { it.id == item.id }
            snap.copy(opportunities = listOf(item) + filtered)
        }
    }

    fun seedOpportunitiesIfEmpty(items: List<OpportunityItem>) {
        if (items.isEmpty()) return
        mutate { snap ->
            if (snap.opportunities.isNotEmpty()) snap
            else snap.copy(opportunities = items)
        }
    }

    fun updateOpportunityStage(id: String, stage: OpportunityStage) {
        mutate { snap ->
            snap.copy(
                opportunities = snap.opportunities.map {
                    if (it.id == id) it.copy(stage = stage) else it
                }
            )
        }
    }

    fun deleteOpportunity(id: String) {
        mutate { snap -> snap.copy(opportunities = snap.opportunities.filterNot { it.id == id }) }
    }

    fun addStory(story: SocialStoryEntry) {
        mutate { snap -> snap.copy(stories = listOf(story) + snap.stories) }
    }

    fun markStoryViewed(id: String) {
        mutate { snap ->
            snap.copy(
                stories = snap.stories.map {
                    if (it.id == id) it.copy(viewedByUser = true) else it
                }
            )
        }
    }

    fun addPost(post: SocialPostEntry) {
        mutate { snap -> snap.copy(posts = listOf(post) + snap.posts) }
    }

    fun togglePostReaction(postId: String, reaction: SocialReactionKind) {
        mutate { snap ->
            snap.copy(
                posts = snap.posts.map { post ->
                    if (post.id != postId) return@map post
                    val counts = post.reactionCounts.toMutableMap()
                    val prev = post.userReaction
                    if (prev != null) {
                        val nextVal = ((counts[prev] ?: 1) - 1).coerceAtLeast(0)
                        if (nextVal == 0) counts.remove(prev) else counts[prev] = nextVal
                    }
                    val nextUserReaction = if (prev == reaction) null else reaction
                    if (nextUserReaction != null) {
                        counts[nextUserReaction] = (counts[nextUserReaction] ?: 0) + 1
                    }
                    post.copy(reactionCounts = counts, userReaction = nextUserReaction)
                }
            )
        }
    }

    fun addComment(postId: String, authorName: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val comment = SocialCommentEntry(
            id = newId(),
            authorName = authorName.trim().ifBlank { "You" },
            text = clean.take(600),
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { snap ->
            snap.copy(
                posts = snap.posts.map { p ->
                    if (p.id == postId) p.copy(comments = p.comments + comment) else p
                }
            )
        }
    }

    fun sendChatMessage(threadId: String, senderName: String, isMine: Boolean, text: String, imageUri: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty() && imageUri.isNullOrBlank()) return
        val msg = SocialChatMessage(
            id = newId(),
            threadId = threadId,
            senderName = senderName.trim().ifBlank { "Member" },
            isMine = isMine,
            text = clean.take(1500),
            imageUri = imageUri,
            createdAtMs = System.currentTimeMillis(),
        )
        mutate { snap -> snap.copy(chatMessages = snap.chatMessages + msg) }
    }

    fun newId(): String = UUID.randomUUID().toString()

    private fun mutate(block: (OpportunityAndSocialSnapshot) -> OpportunityAndSocialSnapshot) {
        synchronized(lock) {
            val next = block(_state.value)
            _state.value = next
            save(next)
        }
    }

    private fun load(): OpportunityAndSocialSnapshot = runCatching {
        if (!file.exists()) return OpportunityAndSocialSnapshot()
        val root = JSONObject(file.readText())
        val opps = root.optJSONArray("opportunities")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                OpportunityItem(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    category = o.optString("category"),
                    targetEntity = o.optString("targetEntity"),
                    signalSummary = o.optString("signalSummary"),
                    problemGap = o.optString("problemGap"),
                    leverageScore = o.optInt("leverageScore", 70),
                    accessScore = o.optInt("accessScore", 70),
                    alignmentScore = o.optInt("alignmentScore", 70),
                    optionalityScore = o.optInt("optionalityScore", 70),
                    compositeScore = o.optInt("compositeScore", 70),
                    tierLabel = o.optString("tierLabel", "Strategic Seed"),
                    positioningStatement = o.optString("positioningStatement"),
                    emailDraft = o.optString("emailDraft"),
                    dmDraft = o.optString("dmDraft"),
                    introDraft = o.optString("introDraft"),
                    stage = runCatching { OpportunityStage.valueOf(o.optString("stage")) }.getOrDefault(OpportunityStage.DISCOVERED),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                )
            }
        }.orEmpty()

        val stories = root.optJSONArray("stories")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                SocialStoryEntry(
                    id = o.optString("id"),
                    authorChartId = o.optString("authorChartId"),
                    authorName = o.optString("authorName"),
                    authorBadge = o.optString("authorBadge"),
                    headline = o.optString("headline"),
                    bodyText = o.optString("bodyText"),
                    imageUri = o.optString("imageUri").takeIf { it.isNotBlank() },
                    ringSegments = o.optInt("ringSegments", 3),
                    viewedByUser = o.optBoolean("viewedByUser", false),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                )
            }
        }.orEmpty()

        val posts = root.optJSONArray("posts")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val rObj = o.optJSONObject("reactionCounts")
                val rMap = buildMap<SocialReactionKind, Int> {
                    SocialReactionKind.entries.forEach { k ->
                        val c = rObj?.optInt(k.name, 0) ?: 0
                        if (c > 0) put(k, c)
                    }
                }
                val comments = o.optJSONArray("comments")?.let { cArr ->
                    (0 until cArr.length()).mapNotNull { ci ->
                        val co = cArr.optJSONObject(ci) ?: return@mapNotNull null
                        SocialCommentEntry(
                            id = co.optString("id"),
                            authorName = co.optString("authorName"),
                            text = co.optString("text"),
                            createdAtMs = co.optLong("createdAtMs", System.currentTimeMillis()),
                        )
                    }
                }.orEmpty()
                SocialPostEntry(
                    id = o.optString("id"),
                    authorChartId = o.optString("authorChartId"),
                    authorName = o.optString("authorName"),
                    authorBadge = o.optString("authorBadge"),
                    tag = o.optString("tag"),
                    bodyText = o.optString("bodyText"),
                    imageUri = o.optString("imageUri").takeIf { it.isNotBlank() },
                    reactionCounts = rMap,
                    userReaction = o.optString("userReaction").takeIf { it.isNotBlank() }?.let { runCatching { SocialReactionKind.valueOf(it) }.getOrNull() },
                    comments = comments,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                )
            }
        }.orEmpty()

        val chats = root.optJSONArray("chatMessages")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                SocialChatMessage(
                    id = o.optString("id"),
                    threadId = o.optString("threadId"),
                    senderName = o.optString("senderName"),
                    isMine = o.optBoolean("isMine", true),
                    text = o.optString("text"),
                    imageUri = o.optString("imageUri").takeIf { it.isNotBlank() },
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                )
            }
        }.orEmpty()

        OpportunityAndSocialSnapshot(
            opportunities = opps,
            stories = stories,
            posts = posts,
            chatMessages = chats,
        )
    }.getOrDefault(OpportunityAndSocialSnapshot())

    private fun save(snap: OpportunityAndSocialSnapshot) {
        val root = JSONObject().apply {
            put("opportunities", JSONArray().apply {
                snap.opportunities.forEach { it ->
                    put(JSONObject().apply {
                        put("id", it.id)
                        put("title", it.title)
                        put("category", it.category)
                        put("targetEntity", it.targetEntity)
                        put("signalSummary", it.signalSummary)
                        put("problemGap", it.problemGap)
                        put("leverageScore", it.leverageScore)
                        put("accessScore", it.accessScore)
                        put("alignmentScore", it.alignmentScore)
                        put("optionalityScore", it.optionalityScore)
                        put("compositeScore", it.compositeScore)
                        put("tierLabel", it.tierLabel)
                        put("positioningStatement", it.positioningStatement)
                        put("emailDraft", it.emailDraft)
                        put("dmDraft", it.dmDraft)
                        put("introDraft", it.introDraft)
                        put("stage", it.stage.name)
                        put("createdAtMs", it.createdAtMs)
                    })
                }
            })
            put("stories", JSONArray().apply {
                snap.stories.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("authorChartId", s.authorChartId)
                        put("authorName", s.authorName)
                        put("authorBadge", s.authorBadge)
                        put("headline", s.headline)
                        put("bodyText", s.bodyText)
                        put("imageUri", s.imageUri.orEmpty())
                        put("ringSegments", s.ringSegments)
                        put("viewedByUser", s.viewedByUser)
                        put("createdAtMs", s.createdAtMs)
                    })
                }
            })
            put("posts", JSONArray().apply {
                snap.posts.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("authorChartId", p.authorChartId)
                        put("authorName", p.authorName)
                        put("authorBadge", p.authorBadge)
                        put("tag", p.tag)
                        put("bodyText", p.bodyText)
                        put("imageUri", p.imageUri.orEmpty())
                        put("reactionCounts", JSONObject().apply {
                            p.reactionCounts.forEach { (k, v) -> put(k.name, v) }
                        })
                        put("userReaction", p.userReaction?.name.orEmpty())
                        put("comments", JSONArray().apply {
                            p.comments.forEach { c ->
                                put(JSONObject().apply {
                                    put("id", c.id)
                                    put("authorName", c.authorName)
                                    put("text", c.text)
                                    put("createdAtMs", c.createdAtMs)
                                })
                            }
                        })
                        put("createdAtMs", p.createdAtMs)
                    })
                }
            })
            put("chatMessages", JSONArray().apply {
                snap.chatMessages.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("threadId", m.threadId)
                        put("senderName", m.senderName)
                        put("isMine", m.isMine)
                        put("text", m.text)
                        put("imageUri", m.imageUri.orEmpty())
                        put("createdAtMs", m.createdAtMs)
                    })
                }
            })
        }
        file.writeText(root.toString())
    }
}
