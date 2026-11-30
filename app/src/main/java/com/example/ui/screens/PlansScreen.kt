package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.WeFriendUiState
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendGhostButton
import com.example.ui.components.WeFriendHeroCard
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    state: WeFriendUiState,
    onSetRadius: (Int) -> Unit,
    onSendPlan: (
        title: String,
        date: String,
        time: String,
        place: String,
        note: String,
        recipients: List<String>,
        photoUri: Uri?
    ) -> Boolean,
    onTogglePlanLike: (Long) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    val selectedFriends = remember { mutableStateListOf<String>() }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val postPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedPhotoUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            WeFriendHeroCard(
                eyebrow = "Private posts to friends",
                title = "Plans & Posts 📸",
                subtitle = "Create a plan post and send it only to friends you choose.",
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Nearby range: ${state.discoveryRadiusKm} km",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Slider(
                    value = state.discoveryRadiusKm.toFloat(),
                    onValueChange = { onSetRadius(it.roundToInt()) },
                    valueRange = 1f..5f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.mint,
                        activeTrackColor = palette.mint,
                        inactiveTrackColor = palette.surface3
                    )
                )
                Text(
                    text = "Choose between 1 and 5 km. Posts are shared privately with selected friends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Create a post",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Optional Instagram-style post photo attachment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeFriendSecondaryButton(
                        text = if (selectedPhotoUri == null) "Add post photo" else "Change photo",
                        onClick = {
                            postPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        small = true,
                        modifier = Modifier.testTag("plan_add_photo_button")
                    )
                    if (selectedPhotoUri != null) {
                        WeFriendGhostButton(
                            text = "Remove",
                            onClick = { selectedPhotoUri = null },
                            small = true
                        )
                    }
                }

                if (selectedPhotoUri != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AsyncImage(
                        model = selectedPhotoUri,
                        contentDescription = "Selected post photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                WeFriendTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Post / Plan title",
                    placeholder = "Coffee, movie, walk…",
                    modifier = Modifier.testTag("plan_title_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Date",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        WeFriendSecondaryButton(
                            text = date.ifBlank { "Pick date" },
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_date_button")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Time",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        WeFriendSecondaryButton(
                            text = time.ifBlank { "Pick time" },
                            onClick = { showTimePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_time_button")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                WeFriendTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = "Public meeting place",
                    placeholder = "Cafe, park, public venue",
                    modifier = Modifier.testTag("plan_place_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                WeFriendTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Caption / Details",
                    placeholder = "Write a caption for your post…",
                    singleLine = false,
                    minLines = 3,
                    modifier = Modifier.testTag("plan_note_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // User requested: replace "Send to friends only" with "Send a post"
                Text(
                    text = "Send a post",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.text,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    if (state.acceptedFriends.isEmpty()) {
                        Text(
                            text = "No friends yet. Accept a friend connection first to send a post.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    } else {
                        state.acceptedFriends.forEach { friend ->
                            val checked = selectedFriends.contains(friend)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedFriends.remove(friend)
                                        else selectedFriends.add(friend)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked && !selectedFriends.contains(friend)) {
                                            selectedFriends.add(friend)
                                        } else if (!isChecked) {
                                            selectedFriends.remove(friend)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = palette.mint)
                                )
                                Text(
                                    text = friend,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                WeFriendPrimaryButton(
                    text = "➤ Send a post",
                    onClick = {
                        val success = onSendPlan(
                            title,
                            date,
                            time,
                            place,
                            note,
                            selectedFriends.toList(),
                            selectedPhotoUri
                        )
                        if (success) {
                            title = ""
                            date = ""
                            time = ""
                            place = ""
                            note = ""
                            selectedPhotoUri = null
                            selectedFriends.clear()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_plan_button")
                )
            }
        }

        item {
            Text(
                text = "Sent posts",
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            )
        }

        if (state.datePlans.isEmpty()) {
            item {
                WeFriendEmptyState(
                    message = "No posts sent yet.",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        } else {
            items(state.datePlans, key = { it.id }) { plan ->
                // Instagram-style Post Card
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                ) {
                    // Post Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(palette.igGradient))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(palette.surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "📸", fontSize = 16.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plan.owner.ifBlank { "You" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.text
                            )
                            Text(
                                text = "${plan.place} · ${plan.date} · ${plan.time}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                    }

                    // Post Media or Featured Card
                    if (plan.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = File(plan.photoUri),
                            contentDescription = plan.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            palette.mint.copy(alpha = 0.22f),
                                            palette.violet.copy(alpha = 0.20f)
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 22.dp)
                        ) {
                            Column {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.text
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${plan.place} · ${plan.radiusKm} km range",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted
                                )
                            }
                        }
                    }

                    // Instagram Action Bar (Like, Comment, Share)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onTogglePlanLike(plan.id) }) {
                            Icon(
                                imageVector = if (plan.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Like post",
                                tint = if (plan.likedByMe) palette.igRed else palette.text
                            )
                        }
                        IconButton(onClick = { onShowToast("Open Chats to reply to friends") }) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Reply",
                                tint = palette.text
                            )
                        }
                        IconButton(onClick = { onShowToast("Post shared with ${plan.recipients.joinToString(", ")}") }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Share post",
                                tint = palette.text
                            )
                        }
                    }

                    HorizontalDivider(color = palette.line, thickness = 0.5.dp)

                    // Caption & Recipients Footer
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        if (plan.likesCount > 0) {
                            Text(
                                text = "${plan.likesCount} ${if (plan.likesCount == 1) "like" else "likes"}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.text
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                        if (plan.photoUri.isNotBlank() || plan.note.isNotBlank()) {
                            Text(
                                text = if (plan.note.isNotBlank()) "${plan.title} — ${plan.note}" else plan.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.text
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = "Sent to: ${plan.recipients.joinToString(", ").ifBlank { "No recipients" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mint
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val todayMillis = remember {
            val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }
        val datePickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis >= todayMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            date = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = palette.mint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = palette.surface,
            title = { Text("Choose meetup time", color = palette.text) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        time = String.format(
                            Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) {
                    Text("Select", color = palette.mint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }
}
