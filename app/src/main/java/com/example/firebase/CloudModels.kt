package com.example.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class ProvenanceEvidenceState(val wireValue: String, val displayLabel: String) {
    HYPOTHESIS("HYPOTHESIS", "Hypothesis"),
    SYMBOLIC_INTERPRETATION("SYMBOLIC_INTERPRETATION", "Symbolic Interpretation"),
    DIRECT_OBSERVATION("DIRECT_OBSERVATION", "Direct Observation"),
    VERIFIED_RESULT("VERIFIED_RESULT", "Verified Result");

    companion object {
        fun fromWire(raw: String?): ProvenanceEvidenceState =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: HYPOTHESIS
    }
}

enum class PodRole(val wireValue: String, val displayLabel: String) {
    OWNER("owner", "Owner"),
    ADMIN("admin", "Admin"),
    MEMBER("member", "Member");

    companion object {
        fun fromWire(raw: String?): PodRole =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: MEMBER
    }
}

enum class PodResourceKind(val wireValue: String, val displayLabel: String) {
    EXPERIMENT("EXPERIMENT", "Experiment"),
    FINDING("FINDING", "Finding"),
    RESOURCE("RESOURCE", "Shared Resource"),
    ENDEAVOR("ENDEAVOR", "Collective Endeavor"),
    OPEN_POSITION("OPEN_POSITION", "Open Position");

    companion object {
        fun fromWire(raw: String?): PodResourceKind =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: RESOURCE
    }
}

@Keep
@IgnoreExtraProperties
data class ResidentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val hdType: String = "",
    val authority: String = "",
    val profileCode: String = "",
    val incarnationCross: String = "",
    val incarnationQuarter: String = "",
    val definedCenters: List<String> = emptyList(),
    val activatedGates: List<Int> = emptyList(),
    val sunEarthGateLines: List<String> = emptyList(),
    val draconicMeanSunGate: Int = 1,
    val draconicTrueSunGate: Int = 1,
    val faganSunGate: Int = 1,
    val locationCity: String = "",
    val timezoneId: String = "UTC",
    val utcOffsetMinutes: Int = 0,
    val interests: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val goalsAndDreams: String = "",
    val energeticOffering: String = "",
    val seekingSupport: String = "",
    val endeavors: String = "",
    val discoverable: Boolean = true,
    val shareLocation: Boolean = true,
    val openForExchange: Boolean = true,
    val avatarBase64: String? = null,
    val digitalTwinEnabled: Boolean = false,
    val digitalTwinName: String = "Mirror Companion",
    val digitalTwinAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toResonanceBeacon(): ResonanceBeacon = ResonanceBeacon(
        id = userId.ifBlank { id },
        userId = userId.ifBlank { id },
        displayName = displayName.ifBlank { "Resident" },
        hdType = hdType,
        authority = authority,
        profileCode = profileCode,
        incarnationCross = incarnationCross,
        incarnationQuarter = incarnationQuarter,
        definedCenters = definedCenters,
        activatedGates = activatedGates,
        sunEarthGateLines = sunEarthGateLines,
        draconicMeanSunGate = draconicMeanSunGate.coerceIn(1, 64),
        draconicTrueSunGate = draconicTrueSunGate.coerceIn(1, 64),
        faganSunGate = faganSunGate.coerceIn(1, 64),
        locationCity = if (shareLocation) locationCity else "",
        timezoneId = timezoneId,
        utcOffsetMinutes = utcOffsetMinutes,
        goalsAndDreams = goalsAndDreams,
        energeticOffering = energeticOffering,
        seekingSupport = seekingSupport,
        openForExchange = openForExchange,
        createdAt = createdAt?.let { RecordTimestamp(it.seconds, it.nanoseconds) },
        updatedAt = updatedAt?.let { RecordTimestamp(it.seconds, it.nanoseconds) },
    )

    fun toFirestoreMap(includeCreatedAt: Boolean): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName.trim().ifBlank { "Resident" }.take(120))
        put("hdType", hdType.take(64))
        put("authority", authority.take(80))
        put("profileCode", profileCode.take(20))
        put("incarnationCross", incarnationCross.take(160))
        put("incarnationQuarter", incarnationQuarter.take(64))
        put("definedCenters", definedCenters.take(9))
        put("activatedGates", activatedGates.distinct().take(64))
        put("sunEarthGateLines", sunEarthGateLines.take(16))
        put("draconicMeanSunGate", draconicMeanSunGate.coerceIn(1, 64))
        put("draconicTrueSunGate", draconicTrueSunGate.coerceIn(1, 64))
        put("faganSunGate", faganSunGate.coerceIn(1, 64))
        put("locationCity", locationCity.trim().take(140))
        put("timezoneId", timezoneId.trim().ifBlank { "UTC" }.take(100))
        put("utcOffsetMinutes", utcOffsetMinutes.coerceIn(-840, 840))
        put("interests", interests.map { it.trim() }.filter { it.isNotEmpty() }.take(30))
        put("skills", skills.map { it.trim() }.filter { it.isNotEmpty() }.take(30))
        put("goalsAndDreams", goalsAndDreams.trim().take(1200))
        put("energeticOffering", energeticOffering.trim().take(1200))
        put("seekingSupport", seekingSupport.trim().take(1200))
        put("endeavors", endeavors.trim().take(1200))
        put("discoverable", discoverable)
        put("shareLocation", shareLocation)
        put("openForExchange", openForExchange)
        avatarBase64?.takeIf { it.isNotBlank() && it.length <= 320_000 }?.let {
            put("avatarBase64", it)
        }
        put("digitalTwinEnabled", digitalTwinEnabled)
        put("digitalTwinName", digitalTwinName.trim().ifBlank { "Mirror Companion" }.take(80))
        put(
            "digitalTwinAddress",
            digitalTwinAddress.trim().ifBlank { "onto://resident/$userId/twin" }.take(160),
        )
        if (includeCreatedAt) put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PodRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val purpose: String = "",
    val focusDomain: String = "Co-Research",
    val visibility: String = "public", // "public" or "invite_only"
    val neededSkills: List<String> = emptyList(),
    val openPositions: List<String> = emptyList(),
    val pentaGatesCovered: List<Int> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toFirestoreMap(includeCreatedAt: Boolean): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("name", name.trim().ifBlank { "Untitled Pod" }.take(120))
        put("purpose", purpose.trim().ifBlank { "Shared inquiry and collaborative craft" }.take(1200))
        put("focusDomain", focusDomain.trim().ifBlank { "Co-Research" }.take(100))
        put("visibility", if (visibility == "invite_only") "invite_only" else "public")
        put("neededSkills", neededSkills.map { it.trim() }.filter { it.isNotEmpty() }.take(30))
        put("openPositions", openPositions.map { it.trim() }.filter { it.isNotEmpty() }.take(20))
        put("pentaGatesCovered", pentaGatesCovered.distinct().take(16))
        put("memberUids", memberUids.distinct().take(50))
        if (includeCreatedAt) put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PodMemberRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val role: String = "member",
    val hdType: String = "",
    val skills: List<String> = emptyList(),
    val activatedGates: List<Int> = emptyList(),
    @ServerTimestamp val joinedAt: Timestamp? = null,
) {
    val roleEnum: PodRole get() = PodRole.fromWire(role)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "displayName" to displayName.trim().ifBlank { "Resident" }.take(120),
        "role" to PodRole.fromWire(role).wireValue,
        "hdType" to hdType.take(64),
        "skills" to skills.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
        "activatedGates" to activatedGates.distinct().take(64),
        "joinedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class PodMessageRecord(
    @DocumentId val id: String = "",
    val podId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "podId" to podId,
        "senderId" to senderId,
        "senderName" to senderName.trim().ifBlank { "Member" }.take(120),
        "text" to text.trim().take(2000),
        "createdAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class PodResourceRecord(
    @DocumentId val id: String = "",
    val podId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val kind: String = ProvenanceEvidenceState.HYPOTHESIS.wireValue,
    val title: String = "",
    val summary: String = "",
    val provenanceState: String = ProvenanceEvidenceState.HYPOTHESIS.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val kindEnum: PodResourceKind get() = PodResourceKind.fromWire(kind)
    val provenanceEnum: ProvenanceEvidenceState get() = ProvenanceEvidenceState.fromWire(provenanceState)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "podId" to podId,
        "authorId" to authorId,
        "authorName" to authorName.trim().ifBlank { "Member" }.take(120),
        "kind" to kindEnum.wireValue,
        "title" to title.trim().ifBlank { "Shared Artifact" }.take(200),
        "summary" to summary.trim().ifBlank { "Contributed to Pod" }.take(4000),
        "provenanceState" to provenanceEnum.wireValue,
        "createdAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class DmThreadRecord(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DmMessageRecord(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudPostRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBadge: String = "",
    val authorAvatarBase64: String? = null,
    val tag: String = "Reflection",
    val bodyText: String = "",
    val imageBase64: String? = null,
    val visibility: String = "public",
    val provenanceState: String = ProvenanceEvidenceState.DIRECT_OBSERVATION.wireValue,
    val reactionMap: Map<String, String> = emptyMap(), // uid -> reaction enum name
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toSocialPostEntry(
        currentUid: String,
        comments: List<SocialCommentEntry> = emptyList(),
    ): SocialPostEntry {
        val counts = mutableMapOf<SocialReactionKind, Int>()
        reactionMap.values.forEach { raw ->
            val kind = runCatching { SocialReactionKind.valueOf(raw) }.getOrNull()
            if (kind != null) counts[kind] = (counts[kind] ?: 0) + 1
        }
        val mine = reactionMap[currentUid]?.let { runCatching { SocialReactionKind.valueOf(it) }.getOrNull() }
        val ms = (createdAt ?: updatedAt)?.toDate()?.time ?: System.currentTimeMillis()
        return SocialPostEntry(
            id = id,
            authorChartId = authorId,
            authorName = authorName.ifBlank { "Resident" },
            authorBadge = authorBadge,
            tag = tag,
            bodyText = bodyText,
            imageUri = imageBase64,
            reactionCounts = counts,
            userReaction = mine,
            comments = comments,
            createdAtMs = ms,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudCommentRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toSocialCommentEntry(): SocialCommentEntry = SocialCommentEntry(
        id = id,
        authorName = authorName.ifBlank { "Resident" },
        text = text,
        createdAtMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudStoryRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBadge: String = "",
    val headline: String = "",
    val bodyText: String = "",
    val imageBase64: String? = null,
    val ringSegments: Long = 3L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toSocialStoryEntry(viewedByUser: Boolean = false): SocialStoryEntry = SocialStoryEntry(
        id = id,
        authorChartId = authorId,
        authorName = authorName.ifBlank { "Resident" },
        authorBadge = authorBadge,
        headline = headline,
        bodyText = bodyText,
        imageUri = imageBase64,
        ringSegments = ringSegments.toInt().coerceIn(1, 12),
        viewedByUser = viewedByUser,
        createdAtMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class ChannelMessageRecord(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MyLifeVaultEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val layerKey: String = "philosophy",
    val title: String = "",
    val content: String = "",
    val moodOrEnergy: String = "Clear",
    val tags: List<String> = emptyList(),
    val sharedToCircle: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toFirestoreMap(includeCreatedAt: Boolean): Map<String, Any> = buildMap {
        put("userId", userId)
        put("layerKey", layerKey.trim().ifBlank { "philosophy" }.take(64))
        put("title", title.trim().ifBlank { "Vault Entry" }.take(200))
        put("content", content.trim().ifBlank { "..." }.take(12_000))
        put("moodOrEnergy", moodOrEnergy.trim().ifBlank { "Neutral" }.take(120))
        put("tags", tags.map { it.trim() }.filter { it.isNotEmpty() }.take(20))
        put("sharedToCircle", sharedToCircle)
        if (includeCreatedAt) put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class InAppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val kind: String = "resonance",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockRecord(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

object MediaEncodingHelper {
    fun encodeImageUriToBoundedBase64(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 640,
        maxBase64Chars: Int = 240_000,
    ): String? = runCatching {
        val original = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > maxDimensionPx && maxSide > 0) {
                    val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@runCatching null
        }

        val scale = maxDimensionPx.toFloat() / max(original.width, original.height).coerceAtLeast(1).toFloat()
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).roundToInt().coerceAtLeast(1),
                (original.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            original
        }

        var quality = 78
        var encoded = ""
        while (quality >= 25) {
            val baos = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxBase64Chars) {
                encoded = b64
                break
            }
            quality -= 12
        }
        encoded.takeIf { it.isNotBlank() && it.length <= maxBase64Chars }
    }.getOrNull()

    fun decodeBase64ToBitmap(encoded: String?): Bitmap? {
        if (encoded.isNullOrBlank()) return null
        val raw = encoded.substringAfter("base64,", encoded)
        if (raw.startsWith("content://") || raw.startsWith("file://") || raw.startsWith("http")) {
            return null
        }
        return runCatching {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
