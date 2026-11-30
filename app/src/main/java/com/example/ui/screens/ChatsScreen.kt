package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CallType
import com.example.model.WeFriendUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.theme.LocalWeFriendColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    state: WeFriendUiState,
    onOpenPrivateChat: (Int) -> Unit,
    onStartCall: (peerName: String, peerEmoji: String, callType: CallType, chatIndex: Int) -> Unit,
    onDeletePrivateChat: (Int) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onOpenRequests: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    var searchQuery by remember { mutableStateOf("") }
    var chatIndexToDelete by remember { mutableStateOf<Int?>(null) }
    var friendToRemove by remember { mutableStateOf<String?>(null) }

    val sortedChats = remember(state.privateChats, searchQuery) {
        state.privateChats
            .mapIndexed { index, chat -> Triple(index, chat, chat.messages.size) }
            .filter { (_, chat, _) ->
                searchQuery.isBlank() || chat.name.contains(searchQuery, ignoreCase = true)
            }
            .sortedByDescending { it.third }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Instagram Direct Search Pill
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search", color = palette.muted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search chats",
                        tint = palette.muted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.surface3,
                    unfocusedContainerColor = palette.surface3,
                    focusedBorderColor = palette.line,
                    unfocusedBorderColor = palette.line,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text
                ),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("chats_search_input")
            )
        }

        // Instagram Notes / Active Friends horizontal tray
        item {
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item {
                    NoteAvatarItem(
                        name = "Your note",
                        emoji = "😊",
                        noteText = state.profile.interests.split(",").firstOrNull()?.trim()?.ifBlank { "Say hi!" } ?: "Say hi!",
                        isOnline = true,
                        onClick = {}
                    )
                }
                items(state.samplePeople, key = { "note_${it.name}" }) { person ->
                    val existingChatIdx = state.privateChats.indexOfFirst { it.name == person.name }
                    NoteAvatarItem(
                        name = person.name,
                        emoji = person.emoji,
                        noteText = person.note.ifBlank { "Active" },
                        isOnline = person.isOnline,
                        onClick = {
                            if (existingChatIdx >= 0) {
                                onOpenPrivateChat(existingChatIdx)
                            }
                        }
                    )
                }
            }
        }

        // Instagram Messages / Requests header row
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Messages",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.text
                )
                Text(
                    text = if (state.incomingRequests.isNotEmpty()) {
                        "Requests (${state.incomingRequests.size})"
                    } else {
                        "Requests"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.mint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenRequests() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("chats_open_requests_button")
                )
            }
        }

        if (sortedChats.isEmpty()) {
            item {
                WeFriendEmptyState(
                    message = "Private chats appear after mutual connections.",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        } else {
            items(sortedChats.size, key = { idx -> "${sortedChats[idx].first}_${sortedChats[idx].second.name}" }) { rank ->
                val (originalIndex, chat, count) = sortedChats[rank]
                val lastMessage = chat.messages.lastOrNull()
                val preview = lastMessage?.text ?: "No messages yet"
                val timeLabel = lastMessage?.timestampLabel ?: "Now"

                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onOpenPrivateChat(originalIndex) },
                            onLongClick = { chatIndexToDelete = originalIndex }
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("open_chat_$originalIndex"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(palette.igGradient))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(palette.surface2)
                                    .border(2.dp, palette.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = chat.emoji, fontSize = 24.sp)
                            }
                        }
                        if (chat.isOnline) {
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(palette.onlineGreen)
                                    .border(2.5.dp, palette.background, CircleShape)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$preview · $timeLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${rank + 1} · $count msgs",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mint
                        )
                    }

                    // Instagram quick Audio & Video call actions right on each DM row
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { onStartCall(chat.name, chat.emoji, CallType.AUDIO, originalIndex) },
                            modifier = Modifier.testTag("chat_row_audio_call_$originalIndex")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Audio call ${chat.name}",
                                tint = palette.text,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(chat.name, chat.emoji, CallType.VIDEO, originalIndex) },
                            modifier = Modifier.testTag("chat_row_video_call_$originalIndex")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = "Video call ${chat.name}",
                                tint = palette.text,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.acceptedFriends.isNotEmpty()) {
            item {
                WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                    Text(
                        text = "Friends list",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.acceptedFriends.forEach { friendName ->
                            val chatIdx = state.privateChats.indexOfFirst { it.name == friendName }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = { if (chatIdx >= 0) onOpenPrivateChat(chatIdx) },
                                        onLongClick = { friendToRemove = friendName }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = friendName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text
                                    )
                                    Text(
                                        text = "Friend · Long-press to remove",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                                if (chatIdx >= 0) {
                                    Row {
                                        IconButton(
                                            onClick = { onStartCall(friendName, "💬", CallType.AUDIO, chatIdx) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Call,
                                                contentDescription = "Call $friendName",
                                                tint = palette.mint
                                            )
                                        }
                                        IconButton(
                                            onClick = { onStartCall(friendName, "💬", CallType.VIDEO, chatIdx) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Videocam,
                                                contentDescription = "Video call $friendName",
                                                tint = palette.mint
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    chatIndexToDelete?.let { idx ->
        ConfirmActionDialog(
            title = "Delete chat?",
            message = "This removes the conversation from your chat list in this demo.",
            onConfirm = {
                onDeletePrivateChat(idx)
                chatIndexToDelete = null
            },
            onDismiss = { chatIndexToDelete = null }
        )
    }

    friendToRemove?.let { name ->
        ConfirmActionDialog(
            title = "Remove friend?",
            message = "Remove $name from your friends list and delete its chat from this demo?",
            onConfirm = {
                onRemoveFriend(name)
                friendToRemove = null
            },
            onDismiss = { friendToRemove = null }
        )
    }
}

@Composable
private fun NoteAvatarItem(
    name: String,
    emoji: String,
    noteText: String,
    isOnline: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surface3,
            shadowElevation = 2.dp,
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Text(
                text = noteText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .border(1.dp, palette.line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 24.sp)
            }
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(palette.onlineGreen)
                        .border(2.dp, palette.background, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
