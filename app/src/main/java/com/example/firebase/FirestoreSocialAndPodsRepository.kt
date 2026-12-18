package com.example.firebase

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreSocialAndPodsRepository(
    context: Context,
    private val db: FirebaseFirestore = FirestoreProvider.get(context),
) {
    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(24)

    private fun isValidUid(uid: String): Boolean =
        uid.isNotBlank() && !uid.startsWith("local") && !uid.startsWith("test_")

    // -------------------------------------------------------------------------
    // Resident Identity (/residents)
    // -------------------------------------------------------------------------

    fun observeOwnResidentProfile(uid: String): Flow<ResidentProfile?> {
        if (!isValidUid(uid)) return flowOf(null)
        return callbackFlow {
            val path = "residents/$uid"
            val reg = db.collection("residents").document(uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.GET, path)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val profile = snap?.takeIf { it.exists() }
                        ?.toObject(ResidentProfile::class.java)
                        ?.copy(id = snap.id, userId = snap.id)
                    trySend(profile)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeDiscoverableResidents(currentUid: String): Flow<List<ResidentProfile>> {
        if (!isValidUid(currentUid)) return flowOf(emptyList())
        return callbackFlow {
            val reg = db.collection("residents")
                .whereEqualTo("discoverable", true)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "residents")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            doc.toObject(ResidentProfile::class.java)?.copy(id = doc.id, userId = doc.id)
                        }.getOrNull()
                    }.sortedBy { it.displayName.lowercase() }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun upsertResidentProfile(profile: ResidentProfile): Result<Unit> {
        if (!isValidUid(profile.userId)) {
            return Result.failure(IllegalStateException("Google Sign-In required for resident cloud sync."))
        }
        val path = "residents/${profile.userId}"
        return runCatching {
            val docRef = db.collection("residents").document(profile.userId)
            val exists = runCatching { docRef.get().await().exists() }.getOrDefault(false)
            docRef.set(profile.toFirestoreMap(includeCreatedAt = !exists)).await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.WRITE, path) }
    }

    // -------------------------------------------------------------------------
    // Social Posts, Comments & Stories (/posts, /stories)
    // -------------------------------------------------------------------------

    fun observeCircleFeed(currentUid: String): Flow<List<CloudPostRecord>> {
        if (!isValidUid(currentUid)) return flowOf(emptyList())
        val publicFlow: Flow<List<CloudPostRecord>> = callbackFlow {
            val reg = db.collection("posts")
                .whereEqualTo("visibility", "public")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "posts(public)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching { doc.toCloudPost() }.getOrNull()
                    }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
        val mineFlow: Flow<List<CloudPostRecord>> = callbackFlow {
            val reg = db.collection("posts")
                .whereEqualTo("authorId", currentUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "posts(mine)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching { doc.toCloudPost() }.getOrNull()
                    }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
        return combine(publicFlow, mineFlow) { pub, mine ->
            (mine + pub).distinctBy { it.id }
                .sortedByDescending { (it.createdAt ?: it.updatedAt)?.seconds ?: 0L }
        }
    }

    suspend fun createPost(
        authorId: String,
        authorName: String,
        authorBadge: String,
        authorAvatarBase64: String?,
        tag: String,
        bodyText: String,
        imageBase64: String?,
        visibility: String,
        provenanceState: ProvenanceEvidenceState,
    ): Result<String> {
        val id = newId()
        val path = "posts/$id"
        val cleanVis = if (visibility == "private") "private" else "public"
        val payload = buildMap<String, Any> {
            put("authorId", authorId)
            put("authorName", authorName.trim().ifBlank { "Resident" }.take(120))
            put("authorBadge", authorBadge.trim().take(80))
            authorAvatarBase64?.takeIf { it.isNotBlank() && it.length <= 320_000 }?.let {
                put("authorAvatarBase64", it)
            }
            put("tag", tag.trim().ifBlank { "Reflection" }.take(80))
            put("bodyText", bodyText.trim().ifBlank { "..." }.take(4000))
            imageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }?.let {
                put("imageBase64", it)
            }
            put("visibility", cleanVis)
            put("provenanceState", provenanceState.wireValue)
            put("reactionMap", emptyMap<String, String>())
            put("commentCount", 0L)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return runCatching {
            db.collection("posts").document(id).set(payload).await()
            id
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    suspend fun togglePostReaction(
        postId: String,
        uid: String,
        reaction: SocialReactionKind,
    ): Result<Unit> {
        val path = "posts/$postId"
        return runCatching {
            val docRef = db.collection("posts").document(postId)
            val snap = docRef.get().await()
            val rawMap = (snap.get("reactionMap") as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
                ?.toMap()
                .orEmpty()
                .toMutableMap()
            if (rawMap[uid] == reaction.name) rawMap.remove(uid) else rawMap[uid] = reaction.name
            docRef.update(
                mapOf(
                    "reactionMap" to rawMap,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.UPDATE, path) }
    }

    fun observeComments(postId: String): Flow<List<CloudCommentRecord>> {
        if (postId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val path = "posts/$postId/comments"
            val reg = db.collection("posts").document(postId).collection("comments")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            CloudCommentRecord(
                                id = doc.id,
                                authorId = doc.getString("authorId") ?: "",
                                authorName = doc.getString("authorName") ?: "Resident",
                                text = doc.getString("text") ?: "",
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedBy { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun addComment(
        postId: String,
        postAuthorId: String,
        authorId: String,
        authorName: String,
        text: String,
    ): Result<String> {
        val commentId = newId()
        val path = "posts/$postId/comments/$commentId"
        val cleanText = text.trim().take(1200)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        return runCatching {
            val postRef = db.collection("posts").document(postId)
            postRef.collection("comments").document(commentId).set(
                mapOf(
                    "authorId" to authorId,
                    "authorName" to authorName.trim().ifBlank { "Resident" }.take(120),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val count = (runCatching { postRef.get().await().getLong("commentCount") }.getOrNull() ?: 0L) + 1L
            runCatching {
                postRef.update(
                    mapOf(
                        "commentCount" to count,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            if (postAuthorId.isNotBlank() && postAuthorId != authorId) {
                sendNotification(
                    recipientUid = postAuthorId,
                    fromUid = authorId,
                    fromName = authorName,
                    kind = "comment",
                    title = "New comment on your reflection",
                    body = cleanText.take(200),
                    targetId = postId,
                )
            }
            commentId
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    fun observeStories(currentUid: String): Flow<List<CloudStoryRecord>> {
        if (!isValidUid(currentUid)) return flowOf(emptyList())
        val pubFlow: Flow<List<CloudStoryRecord>> = callbackFlow {
            val reg = db.collection("stories")
                .whereEqualTo("visibility", "public")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "stories(public)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents.orEmpty().mapNotNull { runCatching { it.toCloudStory() }.getOrNull() })
                }
            awaitClose { reg.remove() }
        }
        val mineFlow: Flow<List<CloudStoryRecord>> = callbackFlow {
            val reg = db.collection("stories")
                .whereEqualTo("authorId", currentUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "stories(mine)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents.orEmpty().mapNotNull { runCatching { it.toCloudStory() }.getOrNull() })
                }
            awaitClose { reg.remove() }
        }
        return combine(pubFlow, mineFlow) { pub, mine ->
            (mine + pub).distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun createStory(
        authorId: String,
        authorName: String,
        authorBadge: String,
        headline: String,
        bodyText: String,
        imageBase64: String?,
        ringSegments: Int,
        visibility: String = "public",
    ): Result<String> {
        val id = newId()
        val path = "stories/$id"
        val payload = buildMap<String, Any> {
            put("authorId", authorId)
            put("authorName", authorName.trim().ifBlank { "Resident" }.take(120))
            put("authorBadge", authorBadge.trim().take(80))
            put("headline", headline.trim().ifBlank { "Daily Pulse" }.take(140))
            put("bodyText", bodyText.trim().ifBlank { "..." }.take(1500))
            imageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }?.let { put("imageBase64", it) }
            put("ringSegments", ringSegments.toLong().coerceIn(1L, 12L))
            put("visibility", if (visibility == "private") "private" else "public")
            put("createdAt", FieldValue.serverTimestamp())
        }
        return runCatching {
            db.collection("stories").document(id).set(payload).await()
            id
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    // -------------------------------------------------------------------------
    // Public Channels & 1-on-1 DMs (/channels, /dm_threads)
    // -------------------------------------------------------------------------

    fun observeChannelMessages(channelId: String): Flow<List<ChannelMessageRecord>> {
        if (channelId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val path = "channels/$channelId/messages"
            val reg = db.collection("channels").document(channelId).collection("messages")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ChannelMessageRecord(
                                id = doc.id,
                                channelId = doc.getString("channelId") ?: channelId,
                                senderId = doc.getString("senderId") ?: "",
                                senderName = doc.getString("senderName") ?: "Resident",
                                text = doc.getString("text") ?: "",
                                imageBase64 = doc.getString("imageBase64"),
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedBy { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun sendChannelMessage(
        channelId: String,
        senderId: String,
        senderName: String,
        text: String,
        imageBase64: String? = null,
    ): Result<String> {
        val msgId = newId()
        val path = "channels/$channelId/messages/$msgId"
        val payload = buildMap<String, Any> {
            put("channelId", channelId)
            put("senderId", senderId)
            put("senderName", senderName.trim().ifBlank { "Resident" }.take(120))
            put("text", text.trim().take(2000))
            imageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }?.let { put("imageBase64", it) }
            put("createdAt", FieldValue.serverTimestamp())
        }
        return runCatching {
            db.collection("channels").document(channelId).collection("messages").document(msgId)
                .set(payload).await()
            msgId
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    fun observeDmMessages(myUid: String, peerUid: String): Flow<List<DmMessageRecord>> {
        if (!isValidUid(myUid) || !isValidUid(peerUid)) return flowOf(emptyList())
        val threadId = canonicalDmThreadId(myUid, peerUid)
        return callbackFlow {
            val path = "dm_threads/$threadId/messages"
            val reg = db.collection("dm_threads").document(threadId).collection("messages")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        // Missing thread before first message is normal; avoid noisy fatal state
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            DmMessageRecord(
                                id = doc.id,
                                threadId = doc.getString("threadId") ?: threadId,
                                senderId = doc.getString("senderId") ?: "",
                                senderName = doc.getString("senderName") ?: "Resident",
                                text = doc.getString("text") ?: "",
                                imageBase64 = doc.getString("imageBase64"),
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedBy { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun sendDmMessage(
        myUid: String,
        myName: String,
        peerUid: String,
        peerName: String,
        text: String,
        imageBase64: String? = null,
    ): Result<String> {
        val threadId = canonicalDmThreadId(myUid, peerUid)
        val cleanText = text.trim().take(2000)
        val path = "dm_threads/$threadId"
        return runCatching {
            val sortedUids = listOf(myUid, peerUid).sorted()
            val threadRef = db.collection("dm_threads").document(threadId)
            threadRef.set(
                mapOf(
                    "memberUids" to sortedUids,
                    "memberNames" to mapOf(myUid to myName.take(120), peerUid to peerName.take(120)),
                    "lastMessageText" to cleanText.ifBlank { "[Image]" }.take(400),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val msgId = newId()
            val msgPayload = buildMap<String, Any> {
                put("threadId", threadId)
                put("senderId", myUid)
                put("senderName", myName.trim().ifBlank { "Resident" }.take(120))
                put("text", cleanText)
                imageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }?.let { put("imageBase64", it) }
                put("createdAt", FieldValue.serverTimestamp())
            }
            threadRef.collection("messages").document(msgId).set(msgPayload).await()
            sendNotification(
                recipientUid = peerUid,
                fromUid = myUid,
                fromName = myName,
                kind = "direct_message",
                title = "Direct Message from $myName",
                body = cleanText.ifBlank { "Sent an image" }.take(200),
                targetId = threadId,
            )
            msgId
        }.onFailure { logFirestoreError(it, OperationType.WRITE, path) }
    }

    // -------------------------------------------------------------------------
    // Collaborative Pods (/pods)
    // -------------------------------------------------------------------------

    fun observeAccessiblePods(currentUid: String): Flow<List<PodRecord>> {
        if (!isValidUid(currentUid)) return flowOf(emptyList())
        val pubFlow: Flow<List<PodRecord>> = callbackFlow {
            val reg = db.collection("pods")
                .whereEqualTo("visibility", "public")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "pods(public)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents.orEmpty().mapNotNull { runCatching { it.toPodRecord() }.getOrNull() })
                }
            awaitClose { reg.remove() }
        }
        val memberFlow: Flow<List<PodRecord>> = callbackFlow {
            val reg = db.collection("pods")
                .whereArrayContains("memberUids", currentUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, "pods(member)")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents.orEmpty().mapNotNull { runCatching { it.toPodRecord() }.getOrNull() })
                }
            awaitClose { reg.remove() }
        }
        return combine(pubFlow, memberFlow) { pub, mem ->
            (mem + pub).distinctBy { it.id }
                .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
        }
    }

    fun observePodMembers(podId: String): Flow<List<PodMemberRecord>> {
        if (podId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val path = "pods/$podId/members"
            val reg = db.collection("pods").document(podId).collection("members")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching { doc.toPodMember() }.getOrNull()
                    }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observePodMessages(podId: String): Flow<List<PodMessageRecord>> {
        if (podId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val path = "pods/$podId/messages"
            val reg = db.collection("pods").document(podId).collection("messages")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            PodMessageRecord(
                                id = doc.id,
                                podId = doc.getString("podId") ?: podId,
                                senderId = doc.getString("senderId") ?: "",
                                senderName = doc.getString("senderName") ?: "Member",
                                text = doc.getString("text") ?: "",
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedBy { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observePodResources(podId: String): Flow<List<PodResourceRecord>> {
        if (podId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val path = "pods/$podId/resources"
            val reg = db.collection("pods").document(podId).collection("resources")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            PodResourceRecord(
                                id = doc.id,
                                podId = doc.getString("podId") ?: podId,
                                authorId = doc.getString("authorId") ?: "",
                                authorName = doc.getString("authorName") ?: "Member",
                                kind = doc.getString("kind") ?: PodResourceKind.RESOURCE.wireValue,
                                title = doc.getString("title") ?: "",
                                summary = doc.getString("summary") ?: "",
                                provenanceState = doc.getString("provenanceState")
                                    ?: ProvenanceEvidenceState.HYPOTHESIS.wireValue,
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createPod(
        ownerProfile: ResidentProfile,
        name: String,
        purpose: String,
        focusDomain: String,
        visibility: String,
        neededSkills: List<String>,
        openPositions: List<String>,
    ): Result<String> {
        val podId = newId()
        val path = "pods/$podId"
        val pod = PodRecord(
            id = podId,
            ownerUid = ownerProfile.userId,
            name = name,
            purpose = purpose,
            focusDomain = focusDomain,
            visibility = visibility,
            neededSkills = neededSkills,
            openPositions = openPositions,
            pentaGatesCovered = ownerProfile.activatedGates.filter { it in setOf(1, 2, 5, 7, 8, 13, 14, 15, 29, 31, 33, 46) },
            memberUids = listOf(ownerProfile.userId),
        )
        return runCatching {
            val podRef = db.collection("pods").document(podId)
            podRef.set(pod.toFirestoreMap(includeCreatedAt = true)).await()
            val ownerMember = PodMemberRecord(
                id = ownerProfile.userId,
                uid = ownerProfile.userId,
                displayName = ownerProfile.displayName.ifBlank { "Founder" },
                role = PodRole.OWNER.wireValue,
                hdType = ownerProfile.hdType,
                skills = ownerProfile.skills,
                activatedGates = ownerProfile.activatedGates,
            )
            podRef.collection("members").document(ownerProfile.userId)
                .set(ownerMember.toFirestoreMap()).await()
            podId
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    suspend fun joinPublicPod(pod: PodRecord, member: ResidentProfile): Result<Unit> {
        val path = "pods/${pod.id}/members/${member.userId}"
        return runCatching {
            val podRef = db.collection("pods").document(pod.id)
            val nextMembers = (pod.memberUids + member.userId).distinct().take(50)
            podRef.update(
                mapOf(
                    "memberUids" to nextMembers,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            podRef.collection("members").document(member.userId).set(
                PodMemberRecord(
                    id = member.userId,
                    uid = member.userId,
                    displayName = member.displayName.ifBlank { "Resident" },
                    role = PodRole.MEMBER.wireValue,
                    hdType = member.hdType,
                    skills = member.skills,
                    activatedGates = member.activatedGates,
                ).toFirestoreMap()
            ).await()
            if (pod.ownerUid != member.userId) {
                sendNotification(
                    recipientUid = pod.ownerUid,
                    fromUid = member.userId,
                    fromName = member.displayName.ifBlank { "Resident" },
                    kind = "pod_join",
                    title = "Joined ${pod.name}",
                    body = "${member.displayName} joined your collaborative Pod.",
                    targetId = pod.id,
                )
            }
            Unit
        }.onFailure { logFirestoreError(it, OperationType.UPDATE, path) }
    }

    suspend fun inviteMemberToPod(
        pod: PodRecord,
        inviterUid: String,
        inviterName: String,
        target: ResidentProfile,
        role: PodRole = PodRole.MEMBER,
    ): Result<Unit> {
        val path = "pods/${pod.id}/members/${target.userId}"
        return runCatching {
            val podRef = db.collection("pods").document(pod.id)
            val nextMembers = (pod.memberUids + target.userId).distinct().take(50)
            val nextGates = (pod.pentaGatesCovered + target.activatedGates.filter {
                it in setOf(1, 2, 5, 7, 8, 13, 14, 15, 29, 31, 33, 46)
            }).distinct()
            podRef.update(
                mapOf(
                    "memberUids" to nextMembers,
                    "pentaGatesCovered" to nextGates,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            podRef.collection("members").document(target.userId).set(
                PodMemberRecord(
                    id = target.userId,
                    uid = target.userId,
                    displayName = target.displayName.ifBlank { "Resident" },
                    role = if (role == PodRole.OWNER) PodRole.ADMIN.wireValue else role.wireValue,
                    hdType = target.hdType,
                    skills = target.skills,
                    activatedGates = target.activatedGates,
                ).toFirestoreMap()
            ).await()
            sendNotification(
                recipientUid = target.userId,
                fromUid = inviterUid,
                fromName = inviterName,
                kind = "pod_invite",
                title = "Added to Pod: ${pod.name}",
                body = "$inviterName added you as ${role.displayLabel}.",
                targetId = pod.id,
            )
            Unit
        }.onFailure { logFirestoreError(it, OperationType.UPDATE, path) }
    }

    suspend fun updatePodMemberRole(
        podId: String,
        member: PodMemberRecord,
        nextRole: PodRole,
    ): Result<Unit> {
        val path = "pods/$podId/members/${member.uid}"
        val wireRole = if (nextRole == PodRole.OWNER) PodRole.ADMIN.wireValue else nextRole.wireValue
        return runCatching {
            db.collection("pods").document(podId).collection("members").document(member.uid)
                .set(member.copy(role = wireRole).toFirestoreMap()).await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.UPDATE, path) }
    }

    suspend fun sendPodMessage(
        podId: String,
        senderId: String,
        senderName: String,
        text: String,
    ): Result<String> {
        val msgId = newId()
        val path = "pods/$podId/messages/$msgId"
        val msg = PodMessageRecord(
            id = msgId,
            podId = podId,
            senderId = senderId,
            senderName = senderName,
            text = text,
        )
        return runCatching {
            db.collection("pods").document(podId).collection("messages").document(msgId)
                .set(msg.toFirestoreMap()).await()
            msgId
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    suspend fun addPodResource(
        podId: String,
        authorId: String,
        authorName: String,
        kind: PodResourceKind,
        title: String,
        summary: String,
        provenanceState: ProvenanceEvidenceState,
    ): Result<String> {
        val resId = newId()
        val path = "pods/$podId/resources/$resId"
        val rec = PodResourceRecord(
            id = resId,
            podId = podId,
            authorId = authorId,
            authorName = authorName,
            kind = kind.wireValue,
            title = title,
            summary = summary,
            provenanceState = provenanceState.wireValue,
        )
        return runCatching {
            db.collection("pods").document(podId).collection("resources").document(resId)
                .set(rec.toFirestoreMap()).await()
            resId
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    // -------------------------------------------------------------------------
    // My Life Private Vault (/users/{uid}/my_life)
    // -------------------------------------------------------------------------

    fun observeMyLifeVault(uid: String): Flow<List<MyLifeVaultEntry>> {
        if (!isValidUid(uid)) return flowOf(emptyList())
        return callbackFlow {
            val path = "users/$uid/my_life"
            val reg = db.collection("users").document(uid).collection("my_life")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching { doc.toMyLifeVaultEntry() }.getOrNull()
                    }.sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun upsertMyLifeVaultEntry(entry: MyLifeVaultEntry): Result<String> {
        if (!isValidUid(entry.userId)) {
            return Result.failure(IllegalStateException("Google Sign-In required to save private vault records."))
        }
        val id = entry.id.ifBlank { newId() }
        val path = "users/${entry.userId}/my_life/$id"
        return runCatching {
            val docRef = db.collection("users").document(entry.userId).collection("my_life").document(id)
            val exists = runCatching { docRef.get().await().exists() }.getOrDefault(false)
            docRef.set(entry.copy(id = id).toFirestoreMap(includeCreatedAt = !exists)).await()
            id
        }.onFailure { logFirestoreError(it, OperationType.WRITE, path) }
    }

    suspend fun deleteMyLifeVaultEntry(uid: String, entryId: String): Result<Unit> {
        val path = "users/$uid/my_life/$entryId"
        return runCatching {
            db.collection("users").document(uid).collection("my_life").document(entryId).delete().await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.DELETE, path) }
    }

    // -------------------------------------------------------------------------
    // Notifications, Blocking & Reporting
    // -------------------------------------------------------------------------

    fun observeNotifications(uid: String): Flow<List<InAppNotification>> {
        if (!isValidUid(uid)) return flowOf(emptyList())
        return callbackFlow {
            val path = "users/$uid/notifications"
            val reg = db.collection("users").document(uid).collection("notifications")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            InAppNotification(
                                id = doc.id,
                                recipientUid = doc.getString("recipientUid") ?: uid,
                                fromUid = doc.getString("fromUid") ?: "",
                                fromName = doc.getString("fromName") ?: "Resident",
                                kind = doc.getString("kind") ?: "resonance",
                                title = doc.getString("title") ?: "",
                                body = doc.getString("body") ?: "",
                                targetId = doc.getString("targetId") ?: "",
                                read = doc.getBoolean("read") ?: false,
                                createdAt = ts,
                            )
                        }.getOrNull()
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val path = "users/$uid/notifications/$notificationId"
        return runCatching {
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true).await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.UPDATE, path) }
    }

    suspend fun sendNotification(
        recipientUid: String,
        fromUid: String,
        fromName: String,
        kind: String,
        title: String,
        body: String,
        targetId: String = "",
    ) {
        if (!isValidUid(recipientUid) || !isValidUid(fromUid) || recipientUid == fromUid) return
        val id = newId()
        runCatching {
            db.collection("users").document(recipientUid).collection("notifications").document(id)
                .set(
                    mapOf(
                        "recipientUid" to recipientUid,
                        "fromUid" to fromUid,
                        "fromName" to fromName.trim().ifBlank { "Resident" }.take(120),
                        "kind" to kind.take(64),
                        "title" to title.trim().ifBlank { "Notification" }.take(200),
                        "body" to body.trim().take(600),
                        "targetId" to targetId.take(160),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }
    }

    fun observeBlockedUids(uid: String): Flow<Set<String>> {
        if (!isValidUid(uid)) return flowOf(emptySet())
        return callbackFlow {
            val path = "users/$uid/blocks"
            val reg = db.collection("users").document(uid).collection("blocks")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, OperationType.LIST, path)
                        trySend(emptySet())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents.orEmpty().map { it.id }.toSet())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun blockResident(myUid: String, targetUid: String, reason: String = "User muted"): Result<Unit> {
        val path = "users/$myUid/blocks/$targetUid"
        return runCatching {
            db.collection("users").document(myUid).collection("blocks").document(targetUid)
                .set(
                    mapOf(
                        "blockerUid" to myUid,
                        "blockedUid" to targetUid,
                        "reason" to reason.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    suspend fun unblockResident(myUid: String, targetUid: String): Result<Unit> {
        val path = "users/$myUid/blocks/$targetUid"
        return runCatching {
            db.collection("users").document(myUid).collection("blocks").document(targetUid).delete().await()
            Unit
        }.onFailure { logFirestoreError(it, OperationType.DELETE, path) }
    }

    suspend fun submitReport(
        reporterUid: String,
        targetType: String,
        targetId: String,
        reason: String,
    ): Result<String> {
        val id = newId()
        val path = "reports/$id"
        val cleanType = targetType.takeIf { it in setOf("post", "resident", "message", "pod") } ?: "post"
        return runCatching {
            db.collection("reports").document(id).set(
                mapOf(
                    "reporterUid" to reporterUid,
                    "targetType" to cleanType,
                    "targetId" to targetId.take(160),
                    "reason" to reason.trim().ifBlank { "Community policy concern" }.take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            id
        }.onFailure { logFirestoreError(it, OperationType.CREATE, path) }
    }

    private fun canonicalDmThreadId(uidA: String, uidB: String): String {
        val pair = listOf(uidA, uidB).sorted()
        return "${pair[0]}_${pair[1]}"
    }

    private fun DocumentSnapshot.ts(field: String): Timestamp? =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    private fun DocumentSnapshot.toCloudPost(): CloudPostRecord {
        val rawMap = (get("reactionMap") as? Map<*, *>)?.entries
            ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
            ?.toMap()
            .orEmpty()
        return CloudPostRecord(
            id = id,
            authorId = getString("authorId") ?: "",
            authorName = getString("authorName") ?: "Resident",
            authorBadge = getString("authorBadge") ?: "",
            authorAvatarBase64 = getString("authorAvatarBase64"),
            tag = getString("tag") ?: "Reflection",
            bodyText = getString("bodyText") ?: "",
            imageBase64 = getString("imageBase64"),
            visibility = getString("visibility") ?: "public",
            provenanceState = getString("provenanceState") ?: ProvenanceEvidenceState.DIRECT_OBSERVATION.wireValue,
            reactionMap = rawMap,
            commentCount = getLong("commentCount") ?: 0L,
            createdAt = ts("createdAt"),
            updatedAt = ts("updatedAt"),
        )
    }

    private fun DocumentSnapshot.toCloudStory(): CloudStoryRecord = CloudStoryRecord(
        id = id,
        authorId = getString("authorId") ?: "",
        authorName = getString("authorName") ?: "Resident",
        authorBadge = getString("authorBadge") ?: "",
        headline = getString("headline") ?: "",
        bodyText = getString("bodyText") ?: "",
        imageBase64 = getString("imageBase64"),
        ringSegments = getLong("ringSegments") ?: 3L,
        visibility = getString("visibility") ?: "public",
        createdAt = ts("createdAt"),
    )

    private fun DocumentSnapshot.toPodRecord(): PodRecord {
        val skillsRaw = (get("neededSkills") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val posRaw = (get("openPositions") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val gatesRaw = (get("pentaGatesCovered") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
        val membersRaw = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return PodRecord(
            id = id,
            ownerUid = getString("ownerUid") ?: "",
            name = getString("name") ?: "Pod",
            purpose = getString("purpose") ?: "",
            focusDomain = getString("focusDomain") ?: "Co-Research",
            visibility = getString("visibility") ?: "public",
            neededSkills = skillsRaw,
            openPositions = posRaw,
            pentaGatesCovered = gatesRaw,
            memberUids = membersRaw,
            createdAt = ts("createdAt"),
            updatedAt = ts("updatedAt"),
        )
    }

    private fun DocumentSnapshot.toPodMember(): PodMemberRecord {
        val skillsRaw = (get("skills") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val gatesRaw = (get("activatedGates") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
        return PodMemberRecord(
            id = id,
            uid = getString("uid") ?: id,
            displayName = getString("displayName") ?: "Resident",
            role = getString("role") ?: "member",
            hdType = getString("hdType") ?: "",
            skills = skillsRaw,
            activatedGates = gatesRaw,
            joinedAt = ts("joinedAt"),
        )
    }

    private fun DocumentSnapshot.toMyLifeVaultEntry(): MyLifeVaultEntry {
        val tagsRaw = (get("tags") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return MyLifeVaultEntry(
            id = id,
            userId = getString("userId") ?: "",
            layerKey = getString("layerKey") ?: "philosophy",
            title = getString("title") ?: "",
            content = getString("content") ?: "",
            moodOrEnergy = getString("moodOrEnergy") ?: "Clear",
            tags = tagsRaw,
            sharedToCircle = getBoolean("sharedToCircle") ?: false,
            createdAt = ts("createdAt"),
            updatedAt = ts("updatedAt"),
        )
    }
}
