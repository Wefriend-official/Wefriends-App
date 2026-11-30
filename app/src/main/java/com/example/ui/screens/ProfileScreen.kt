package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AppThemeMode
import com.example.model.WeFriendUiState
import com.example.ui.components.StoryViewerDialog
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendGhostButton
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: WeFriendUiState,
    onSelectTheme: (AppThemeMode) -> Unit,
    onUpdateProfilePhoto: (Uri) -> Unit,
    onClearProfilePhoto: () -> Unit,
    onUpdateCoverPhoto: (Uri) -> Unit,
    onClearCoverPhoto: () -> Unit,
    onSaveProfile: (name: String, age: String, interests: String, bio: String) -> Unit,
    onAddTextStory: (String) -> Unit,
    onAddPhotoStory: (Uri, String) -> Unit,
    onDeleteStory: (Int) -> Unit,
    onToggleStoryLike: (Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var age by remember(state.profile.age) { mutableStateOf(state.profile.age) }
    var interests by remember(state.profile.interests) { mutableStateOf(state.profile.interests) }
    var bio by remember(state.profile.bio) { mutableStateOf(state.profile.bio) }

    var showEditProfile by remember { mutableStateOf(false) }
    var showTextStoryDialog by remember { mutableStateOf(false) }
    var pendingStoryPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showManageStoriesDialog by remember { mutableStateOf(false) }
    var storyViewerIndex by remember { mutableStateOf<Int?>(null) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onUpdateProfilePhoto) }

    val coverPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onUpdateCoverPhoto) }

    val storyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pendingStoryPhotoUri = uri }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Instagram Profile Header Card
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                if (state.profile.coverUri.isNotBlank()) {
                    AsyncImage(
                        model = File(state.profile.coverUri),
                        contentDescription = "Profile cover photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // IG Circular Story-Ring Avatar
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(palette.igGradient))
                            .padding(3.dp)
                            .clickable {
                                if (state.stories.isEmpty()) onShowToast("Post a story first")
                                else storyViewerIndex = 0
                            }
                            .testTag("profile_avatar_preview")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(palette.surface2)
                                .border(2.5.dp, palette.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.profile.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = File(state.profile.photoUri),
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Default profile icon",
                                    tint = palette.muted,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    // 3-Column Instagram Stats
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn(
                            count = state.datePlans.size + state.stories.size,
                            label = "Posts"
                        )
                        ProfileStatColumn(
                            count = state.acceptedFriends.size,
                            label = "Friends"
                        )
                        ProfileStatColumn(
                            count = state.groups.count { it.joined },
                            label = "Groups"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = state.profile.name.ifBlank { "Your name" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.text
                )
                if (state.profile.age.isNotBlank()) {
                    Text(
                        text = "${state.profile.age} years · WeFriend",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
                if (state.profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = state.profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.text
                    )
                }
                if (state.profile.interests.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = state.profile.interests,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mint
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Instagram Edit Profile & Theme Pill Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeFriendSecondaryButton(
                        text = if (showEditProfile) "Close editor" else "Edit profile",
                        onClick = { showEditProfile = !showEditProfile },
                        small = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_edit_profile_button")
                    )
                    WeFriendSecondaryButton(
                        text = if (state.themeMode == AppThemeMode.DARK) "Light theme" else "Dark theme",
                        onClick = {
                            onSelectTheme(
                                if (state.themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
                            )
                        },
                        small = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_theme_toggle_button")
                    )
                }
            }
        }

        // Expandable Edit Profile & Theme Appearance Card
        if (showEditProfile) {
            item {
                WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                    Text(
                        text = "Appearance & themes",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeChoiceCard(
                            title = "Instagram Dark",
                            subtitle = "True OLED black",
                            swatchBrush = Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF0095F6))),
                            selected = state.themeMode == AppThemeMode.DARK,
                            onClick = { onSelectTheme(AppThemeMode.DARK) },
                            modifier = Modifier.weight(1f).testTag("theme_dark_card")
                        )
                        ThemeChoiceCard(
                            title = "Instagram Light",
                            subtitle = "Crisp white",
                            swatchBrush = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFF0095F6))),
                            selected = state.themeMode == AppThemeMode.LIGHT,
                            onClick = { onSelectTheme(AppThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f).testTag("theme_light_card")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeFriendSecondaryButton(
                            text = "Profile photo",
                            onClick = {
                                profilePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            small = true,
                            modifier = Modifier.testTag("pick_profile_photo_button")
                        )
                        WeFriendSecondaryButton(
                            text = "Cover photo",
                            onClick = {
                                coverPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            small = true,
                            modifier = Modifier.testTag("pick_cover_photo_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    WeFriendTextField(
                        value = name,
                        onValueChange = { if (it.length <= 35) name = it },
                        label = "Name",
                        placeholder = "Your name",
                        modifier = Modifier.testTag("profile_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WeFriendTextField(
                            value = age,
                            onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = "Age (18+)",
                            placeholder = "18+",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("profile_age_input")
                        )
                        WeFriendTextField(
                            value = interests,
                            onValueChange = { interests = it },
                            label = "Interests",
                            placeholder = "Gaming, art…",
                            modifier = Modifier.weight(1.4f).testTag("profile_interests_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    WeFriendTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 160) bio = it },
                        label = "Bio",
                        placeholder = "Write a short intro",
                        singleLine = false,
                        minLines = 3,
                        modifier = Modifier.testTag("profile_bio_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeFriendPrimaryButton(
                            text = "Save profile",
                            onClick = {
                                onSaveProfile(name, age, interests, bio)
                                showEditProfile = false
                            },
                            modifier = Modifier.testTag("save_profile_button")
                        )
                        WeFriendSecondaryButton(
                            text = "Remove photo",
                            onClick = onClearProfilePhoto,
                            modifier = Modifier.testTag("remove_photo_button")
                        )
                        WeFriendGhostButton(
                            text = "Remove cover",
                            onClick = onClearCoverPhoto,
                            small = true,
                            modifier = Modifier.testTag("remove_cover_button")
                        )
                    }
                }
            }
        }

        // Story Highlights Tray
        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Story Highlights",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    WeFriendPrimaryButton(
                        text = "＋ Add story",
                        onClick = {
                            storyPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        small = true,
                        modifier = Modifier.testTag("add_photo_story_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { showTextStoryDialog = true }
                                .testTag("add_text_story_ring")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(palette.igGradient))
                                    .padding(2.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(palette.surface)
                                        .border(2.dp, palette.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "＋", fontSize = 24.sp, color = palette.text)
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.text,
                                maxLines = 1
                            )
                        }
                    }

                    itemsIndexed(state.stories, key = { _, st -> st.id }) { index, story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { storyViewerIndex = index }
                                .testTag("story_ring_$index")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(palette.igGradient))
                                    .padding(2.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(palette.surface)
                                        .border(2.dp, palette.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (story.photoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = File(story.photoUri),
                                            contentDescription = story.text,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(text = "✨", fontSize = 24.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = story.text.take(12),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (state.stories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    WeFriendGhostButton(
                        text = "Manage / delete stories",
                        onClick = { showManageStoriesDialog = true },
                        small = true,
                        modifier = Modifier.testTag("manage_stories_button")
                    )
                }
            }
        }

        // Instagram 3-column Grid Header
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridOn,
                        contentDescription = "Posts grid",
                        tint = palette.text,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "POSTS & STORIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.text
                    )
                }
                HorizontalDivider(color = palette.text, thickness = 1.5.dp)
            }
        }

        if (state.stories.isEmpty() && state.datePlans.isEmpty()) {
            item {
                WeFriendEmptyState(
                    message = "Share a story or send a post in Plans to see your grid here.",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        } else {
            val gridItems = state.stories.map { Pair(it.text, it.photoUri) } +
                state.datePlans.map { Pair(it.title, it.photoUri) }
            val rows = gridItems.chunked(3)
            items(rows.size) { rowIdx ->
                val row = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (col in 0 until 3) {
                        val item = row.getOrNull(col)
                        if (item != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(palette.surface2)
                                    .border(0.5.dp, palette.line)
                                    .clickable {
                                        val storyIdx = rowIdx * 3 + col
                                        if (storyIdx < state.stories.size) {
                                            storyViewerIndex = storyIdx
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.second.isNotBlank()) {
                                    AsyncImage(
                                        model = File(item.second),
                                        contentDescription = item.first,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = item.first,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.text,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }

    if (showTextStoryDialog) {
        var caption by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTextStoryDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Add text story") },
            text = {
                WeFriendTextField(
                    value = caption,
                    onValueChange = { caption = it.take(120) },
                    label = "Story caption (optional)",
                    placeholder = "Share a quick thought…"
                )
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Post",
                    onClick = {
                        onAddTextStory(caption)
                        showTextStoryDialog = false
                    },
                    small = true
                )
            },
            dismissButton = {
                TextButton(onClick = { showTextStoryDialog = false }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }

    pendingStoryPhotoUri?.let { uri ->
        var caption by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingStoryPhotoUri = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Add photo story") },
            text = {
                WeFriendTextField(
                    value = caption,
                    onValueChange = { caption = it.take(120) },
                    label = "Story caption (optional)",
                    placeholder = "Photo story"
                )
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Post",
                    onClick = {
                        onAddPhotoStory(uri, caption)
                        pendingStoryPhotoUri = null
                    },
                    small = true
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingStoryPhotoUri = null }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }

    if (showManageStoriesDialog) {
        AlertDialog(
            onDismissRequest = { showManageStoriesDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Manage stories") },
            text = {
                if (state.stories.isEmpty()) {
                    Text("No stories posted.", color = palette.muted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.stories.forEachIndexed { idx, st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${st.text}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteStory(idx) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete story ${idx + 1}",
                                        tint = palette.muted
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageStoriesDialog = false }) {
                    Text("Done", color = palette.mint)
                }
            }
        )
    }

    storyViewerIndex?.let { activeIdx ->
        if (state.stories.isNotEmpty()) {
            val safeIdx = activeIdx.coerceIn(0, state.stories.lastIndex)
            StoryViewerDialog(
                stories = state.stories,
                activeIndex = safeIdx,
                authorName = state.profile.name,
                onSelectIndex = { storyViewerIndex = it },
                onToggleLike = onToggleStoryLike,
                onDismiss = { storyViewerIndex = null }
            )
        }
    }
}

@Composable
private fun ProfileStatColumn(count: Int, label: String) {
    val palette = LocalWeFriendColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.text
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )
    }
}

@Composable
private fun ThemeChoiceCard(
    title: String,
    subtitle: String,
    swatchBrush: Brush,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = palette.surface2,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.mint else palette.line
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(swatchBrush)
                    .border(1.dp, palette.line, RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.text
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}
