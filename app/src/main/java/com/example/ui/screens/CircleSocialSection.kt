package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.CalculatedChart
import com.example.engine.DailyHoroscopeEngine
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.SavedChart
import com.example.firebase.SocialPostEntry
import com.example.firebase.SocialReactionKind
import com.example.firebase.SocialStoryEntry
import com.example.ui.components.DropdownOption
import com.example.ui.components.GroupedDropdownSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SocialSubMode(
    val label: String,
    val subtitle: String,
    val testTag: String,
) {
    FEED_STORIES("Feed & Circular Stories", "Story status rings, media posts & multi-reaction comments", "social_sub_feed"),
    PUBLIC_CHANNELS("Public Channels", "Live topic chat rooms across the Resonance community", "social_sub_channels"),
    DIRECT_MESSAGES("Direct Messages", "Personal 1-on-1 conversations with your Saved Circle", "social_sub_dm"),
}

private data class PublicRoomDef(val id: String, val label: String, val topic: String)

private val PUBLIC_ROOMS = listOf(
    PublicRoomDef("room:transit_weather", "#transit-weather", "Daily sky transits, Moon gates & aura reflections"),
    PublicRoomDef("room:strategy_experiments", "#strategy-experiments", "72-hour somatic logs & authority check-ins"),
    PublicRoomDef("room:synergy_builders", "#synergy-builders", "Co-creation calls, Penta dynamics & skills exchange"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CircleSocialSection(
    chart: CalculatedChart,
    savedCharts: List<SavedChart>,
    store: OpportunityAndSocialStore,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snap by store.stateFlow.collectAsStateWithLifecycle()

    var subModeName by rememberSaveable { mutableStateOf(SocialSubMode.FEED_STORIES.name) }
    val subMode = SocialSubMode.entries.firstOrNull { it.name == subModeName } ?: SocialSubMode.FEED_STORIES

    var activeRoomId by rememberSaveable { mutableStateOf(PUBLIC_ROOMS.first().id) }
    val peers = remember(savedCharts) { savedCharts }
    var activePeerId by rememberSaveable { mutableStateOf(peers.firstOrNull()?.id ?: "self") }

    // Seed an initial chart-grounded story ring & transit post only when store is completely empty
    LaunchedEffect(chart.input.name) {
        if (snap.stories.isEmpty() && snap.posts.isEmpty()) {
            val horo = withContext(Dispatchers.Default) {
                DailyHoroscopeEngine.buildDailyHoroscope(chart, context = context)
            }
            store.addStory(
                SocialStoryEntry(
                    id = "seed_story_${chart.input.birthDate}",
                    authorChartId = chart.input.name,
                    authorName = chart.input.name,
                    authorBadge = "${chart.type.name} · ${chart.profile.code}",
                    headline = "Live Sky (${horo.dateLabel})",
                    bodyText = "${horo.rulingTransitHeadline}. Overall sky score: ${horo.overallVibeScore}% (${horo.powerHourNote}).",
                    ringSegments = 3,
                )
            )
            store.addPost(
                SocialPostEntry(
                    id = "seed_post_${chart.input.birthDate}",
                    authorChartId = chart.input.name,
                    authorName = chart.input.name,
                    authorBadge = "${chart.type.name} · ${chart.authority.name}",
                    tag = "Transit Share",
                    bodyText = "${horo.dailyGuidance} Active Channels: ${chart.definedChannels.joinToString { it.id }.ifEmpty { "Open Receptor" }}.",
                    reactionCounts = mapOf(SocialReactionKind.RESONATE to 1),
                )
            )
            store.sendChatMessage(
                threadId = PUBLIC_ROOMS.first().id,
                senderName = chart.input.name,
                isMine = false,
                text = "Today's sky pulse: ${horo.rulingTransitHeadline}. Share what you're noticing in real conversations!",
            )
        }
    }

    var viewingStoryIdx by remember { mutableStateOf<Int?>(null) }
    var showStoryCreator by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Social Navigation Header
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Circle Social, Stories & Messaging", style = MaterialTheme.typography.titleLarge)
                GroupedDropdownSelector(
                    categoryLabel = "Social Space",
                    selectedValue = subMode,
                    options = remember {
                        SocialSubMode.entries.map { m ->
                            DropdownOption(m, m.label, m.subtitle, testTag = m.testTag)
                        }
                    },
                    onSelect = { subModeName = it.name },
                    anchorTestTag = "social_submode_dropdown",
                    leadingIcon = Icons.Outlined.Forum,
                    compact = true,
                )
            }
        }

        when (subMode) {
            SocialSubMode.FEED_STORIES -> {
                // Circular Status Rings Row (CircularStatusView style)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Circle Stories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { showStoryCreator = true }
                                        .padding(4.dp)
                                        .testTag("social_add_story_btn"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Add Story", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Your Story", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            items(snap.stories.indices.toList()) { idx ->
                                val story = snap.stories[idx]
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .widthIn(max = 76.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            store.markStoryViewed(story.id)
                                            viewingStoryIdx = idx
                                        }
                                        .padding(4.dp)
                                        .testTag("social_story_ring_$idx"),
                                ) {
                                    CircularStoryAvatar(
                                        initials = initialsOf(story.authorName),
                                        segments = story.ringSegments,
                                        viewed = story.viewedByUser,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = story.authorName.split(" ").first(),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Post Composer with Zero-Permission Photo Picker
                var postText by rememberSaveable { mutableStateOf("") }
                var postTag by rememberSaveable { mutableStateOf("Transit Reflection") }
                var postPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) postPhotoUri = uri.toString()
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Share Update to Feed", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = postText,
                            onValueChange = { postText = it },
                            label = { Text("Share an insight, transit note, or milestone...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("social_post_input"),
                        )
                        postPhotoUri?.let { uriStr ->
                            PickedUriThumbnail(uriString = uriStr, onRemove = { postPhotoUri = null })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("social_pick_photo_btn"),
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photo")
                            }
                            Button(
                                onClick = {
                                    if (postText.isNotBlank() || !postPhotoUri.isNullOrBlank()) {
                                        store.addPost(
                                            SocialPostEntry(
                                                id = store.newId(),
                                                authorChartId = chart.input.name,
                                                authorName = chart.input.name,
                                                authorBadge = "${chart.type.name} · ${chart.profile.code}",
                                                tag = postTag,
                                                bodyText = postText.trim(),
                                                imageUri = postPhotoUri,
                                            )
                                        )
                                        postText = ""
                                        postPhotoUri = null
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("social_publish_post_btn"),
                            ) {
                                Text("Post")
                            }
                        }
                    }
                }

                // Social Feed Cards with Multi-Reaction Bar + Expandable Comments
                snap.posts.forEach { post ->
                    SocialPostCard(
                        post = post,
                        currentAuthorName = chart.input.name,
                        onReact = { reaction -> store.togglePostReaction(post.id, reaction) },
                        onComment = { text -> store.addComment(post.id, chart.input.name, text) },
                    )
                }
            }

            SocialSubMode.PUBLIC_CHANNELS -> {
                val selectedRoom = PUBLIC_ROOMS.firstOrNull { it.id == activeRoomId } ?: PUBLIC_ROOMS.first()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GroupedDropdownSelector(
                            categoryLabel = "Public Channel",
                            selectedValue = selectedRoom.id,
                            options = remember {
                                PUBLIC_ROOMS.map { r ->
                                    DropdownOption(r.id, r.label, r.topic, testTag = "social_${r.id.replace(":", "_")}")
                                }
                            },
                            onSelect = { activeRoomId = it },
                            anchorTestTag = "social_room_dropdown",
                            leadingIcon = Icons.Outlined.Public,
                            compact = true,
                        )
                        ChatThreadPanel(
                            threadId = selectedRoom.id,
                            emptyHint = "No messages in ${selectedRoom.label} yet—start the discussion!",
                            messages = snap.chatMessages.filter { it.threadId == selectedRoom.id },
                            onSend = { txt, img ->
                                store.sendChatMessage(selectedRoom.id, chart.input.name, isMine = true, text = txt, imageUri = img)
                            },
                        )
                    }
                }
            }

            SocialSubMode.DIRECT_MESSAGES -> {
                val activePeer = peers.firstOrNull { it.id == activePeerId } ?: peers.firstOrNull()
                val peerThreadId = "dm_${activePeer?.id ?: "circle_note"}"
                val peerTitle = activePeer?.name ?: "Self Reflection Thread"

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (peers.isNotEmpty()) {
                            GroupedDropdownSelector(
                                categoryLabel = "Direct Message Peer",
                                selectedValue = activePeer?.id ?: "",
                                options = remember(peers) {
                                    peers.map { sc ->
                                        DropdownOption(
                                            value = sc.id,
                                            label = sc.name,
                                            subtitle = "${sc.birthDate} · ${sc.placeLabel ?: sc.timezoneId}",
                                            testTag = "social_dm_peer_${sc.id}",
                                        )
                                    }
                                },
                                onSelect = { activePeerId = it },
                                anchorTestTag = "social_dm_peer_dropdown",
                                leadingIcon = Icons.Outlined.Person,
                                compact = true,
                            )
                        }
                        ChatThreadPanel(
                            threadId = peerThreadId,
                            emptyHint = "Start a private Saved Circle note or direct thread with $peerTitle.",
                            messages = snap.chatMessages.filter { it.threadId == peerThreadId },
                            onSend = { txt, img ->
                                store.sendChatMessage(peerThreadId, chart.input.name, isMine = true, text = txt, imageUri = img)
                            },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }

    // Story Viewer Overlay (StoryView style)
    viewingStoryIdx?.let { idx ->
        val story = snap.stories.getOrNull(idx)
        if (story != null) {
            Dialog(onDismissRequest = { viewingStoryIdx = null }) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Segmented Story Progress Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            snap.stories.forEachIndexed { sIdx, _ ->
                                LinearProgressIndicator(
                                    progress = { if (sIdx <= idx) 1f else 0.15f },
                                    modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(story.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(story.authorBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { viewingStoryIdx = null }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close Story")
                            }
                        }
                        story.imageUri?.let { uriStr ->
                            PickedUriThumbnail(uriString = uriStr, onRemove = null)
                        }
                        Text(story.headline, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        Text(story.bodyText, style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    if (idx + 1 < snap.stories.size) {
                                        val next = idx + 1
                                        store.markStoryViewed(snap.stories[next].id)
                                        viewingStoryIdx = next
                                    } else {
                                        viewingStoryIdx = null
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(if (idx + 1 < snap.stories.size) "Next Story" else "Done")
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Story Dialog
    if (showStoryCreator) {
        var headline by remember { mutableStateOf("Daily Check-In") }
        var body by remember { mutableStateOf("") }
        var imageUri by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) imageUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showStoryCreator = false },
            title = { Text("Publish Story Ring") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Headline") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Story Message") }, minLines = 2)
                    imageUri?.let { PickedUriThumbnail(it, onRemove = { imageUri = null }) }
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attach Story Image")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (body.isNotBlank() || !imageUri.isNullOrBlank()) {
                            store.addStory(
                                SocialStoryEntry(
                                    id = store.newId(),
                                    authorChartId = chart.input.name,
                                    authorName = chart.input.name,
                                    authorBadge = "${chart.type.name} · ${chart.profile.code}",
                                    headline = headline.trim().ifBlank { "Story Update" },
                                    bodyText = body.trim(),
                                    imageUri = imageUri,
                                    ringSegments = (snap.stories.size + 1).coerceIn(1, 5),
                                )
                            )
                            showStoryCreator = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStoryCreator = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CircularStoryAvatar(
    initials: String,
    segments: Int,
    viewed: Boolean,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val viewedColor = MaterialTheme.colorScheme.outlineVariant
    val bgColor = MaterialTheme.colorScheme.secondaryContainer
    Box(
        modifier = Modifier.size(60.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = segments.coerceIn(1, 6)
            val gapDeg = if (count == 1) 0f else 14f
            val sweepDeg = (360f / count) - gapDeg
            val strokePx = 3.dp.toPx()
            val color = if (viewed) viewedColor else activeColor
            for (i in 0 until count) {
                drawArc(
                    color = color,
                    startAngle = -90f + i * (360f / count) + gapDeg / 2f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SocialPostCard(
    post: SocialPostEntry,
    currentAuthorName: String,
    onReact: (SocialReactionKind) -> Unit,
    onComment: (String) -> Unit,
) {
    var showReactionPicker by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("social_post_card_${post.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initialsOf(post.authorName), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${post.authorBadge} · ${formatTimestamp(post.createdAtMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = post.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            if (post.bodyText.isNotBlank()) {
                Text(post.bodyText, style = MaterialTheme.typography.bodyMedium)
            }
            post.imageUri?.let { uriStr ->
                PickedUriThumbnail(uriString = uriStr, onRemove = null)
            }

            // android-reactions inspired expandable reaction bar
            if (showReactionPicker) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SocialReactionKind.entries.forEach { reaction ->
                        TextButton(
                            onClick = {
                                onReact(reaction)
                                showReactionPicker = false
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("social_react_${reaction.name.lowercase()}"),
                        ) {
                            Text("${reaction.emoji} ${reaction.label}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            val totalReactions = post.reactionCounts.values.sum()
            val summaryEmojis = post.reactionCounts.entries.joinToString(" ") { "${it.key.emoji}${it.value}" }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showReactionPicker = !showReactionPicker },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("social_react_trigger_${post.id}"),
                ) {
                    val active = post.userReaction
                    Text(
                        text = if (active != null) "${active.emoji} ${active.label} ($totalReactions)" else "React ($totalReactions) $summaryEmojis",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                OutlinedButton(
                    onClick = { showComments = !showComments },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("social_comments_btn_${post.id}"),
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Comments (${post.comments.size})", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (showComments) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    post.comments.forEach { c ->
                        Text(
                            text = "${c.authorName}: ${c.text}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            label = { Text("Reply as $currentAuthorName") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (commentDraft.isNotBlank()) {
                                    onComment(commentDraft)
                                    commentDraft = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Send")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadPanel(
    threadId: String,
    emptyHint: String,
    messages: List<com.example.firebase.SocialChatMessage>,
    onSend: (String, String?) -> Unit,
) {
    var draft by rememberSaveable(threadId) { mutableStateOf("") }
    var imageUri by rememberSaveable(threadId) { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (messages.isEmpty()) {
            Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            messages.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (m.isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (m.isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "${m.senderName} · ${formatTimestamp(m.createdAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        m.imageUri?.let { uriStr ->
                            PickedUriThumbnail(uriString = uriStr, onRemove = null)
                        }
                        if (m.text.isNotBlank()) {
                            Text(m.text, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        imageUri?.let { PickedUriThumbnail(it, onRemove = { imageUri = null }) }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Attach photo")
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Message") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("social_chat_input"),
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank() || !imageUri.isNullOrBlank()) {
                        onSend(draft, imageUri)
                        draft = ""
                        imageUri = null
                    }
                },
                modifier = Modifier.testTag("social_chat_send_btn"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun PickedUriThumbnail(
    uriString: String,
    onRemove: (() -> Unit)?,
) {
    val context = LocalContext.current
    var imgBitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString) {
        imgBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 180.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val bmp = imgBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Attached media",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
        } else {
            Text(
                text = "Media attached",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(12.dp),
            )
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Remove photo")
            }
        }
    }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

private fun formatTimestamp(ms: Long): String =
    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ms))
