package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.PrivateChat
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.WeFriendMediaImage
import com.example.ui.theme.LocalWeFriendColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrivateChatScreen(
    chat: PrivateChat?,
    onSendMessage: (String) -> Unit,
    onSendPhoto: (Uri) -> Unit,
    onToggleReaction: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onStartCall: (CallType) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    BackHandler(onBack = onBack)

    if (chat == null) {
        onBack()
        return
    }

    var input by remember { mutableStateOf("") }
    var messageToDelete by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onSendPhoto)
    }

    LaunchedEffect(chat.messages.size) {
        if (chat.messages.isNotEmpty()) {
            listState.animateScrollToItem(chat.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            // Instagram DM Top Bar with Audio & Video Call buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("private_chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.text
                    )
                }

                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.surface3),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = chat.emoji, fontSize = 18.sp)
                    }
                    if (chat.isOnline) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(palette.onlineGreen)
                                .border(2.dp, palette.background, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chat.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.text
                    )
                    Text(
                        text = chat.activeStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }

                IconButton(
                    onClick = { onStartCall(CallType.AUDIO) },
                    modifier = Modifier.testTag("dm_audio_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Audio call",
                        tint = palette.text
                    )
                }
                IconButton(
                    onClick = { onStartCall(CallType.VIDEO) },
                    modifier = Modifier.testTag("dm_video_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = "Video call",
                        tint = palette.text,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            HorizontalDivider(color = palette.line, thickness = 0.5.dp)

            // Message Thread
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(chat.messages, key = { it.docId }) { msg ->
                    if (msg.isCallLog) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.surface2,
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.line)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (msg.text.contains("Video", ignoreCase = true)) {
                                            Icons.Filled.Videocam
                                        } else {
                                            Icons.Filled.Call
                                        },
                                        contentDescription = null,
                                        tint = palette.mint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.text
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.mine) Alignment.End else Alignment.Start
                        ) {
                            Box {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 275.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 20.dp,
                                                topEnd = 20.dp,
                                                bottomStart = if (msg.mine) 20.dp else 6.dp,
                                                bottomEnd = if (msg.mine) 6.dp else 20.dp
                                            )
                                        )
                                        .background(
                                            if (msg.mine) {
                                                Brush.linearGradient(
                                                    listOf(palette.bubbleMineStart, palette.bubbleMineEnd)
                                                )
                                            } else {
                                                Brush.linearGradient(
                                                    listOf(palette.bubbleOther, palette.bubbleOther)
                                                )
                                            }
                                        )
                                        .combinedClickable(
                                            onClick = { onToggleReaction(msg.docId) },
                                            onLongClick = { if (msg.mine) messageToDelete = msg }
                                        )
                                        .padding(
                                            horizontal = if (msg.imageUri.isNotBlank()) 6.dp else 14.dp,
                                            vertical = if (msg.imageUri.isNotBlank()) 6.dp else 10.dp
                                        )
                                ) {
                                    if (msg.imageUri.isNotBlank()) {
                                        WeFriendMediaImage(
                                            source = msg.imageUri,
                                            contentDescription = "Shared photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 210.dp, height = 220.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                    } else {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (msg.mine) palette.bubbleMineText else palette.bubbleOtherText
                                        )
                                    }
                                }

                                if (msg.reaction.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.surface2,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .align(if (msg.mine) Alignment.BottomStart else Alignment.BottomEnd)
                                            .padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = msg.reaction,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Instagram DM Pill Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.surface3)
                    .border(1.dp, palette.line, RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.mint)
                        .testTag("dm_pick_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "Send photo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (input.isEmpty()) {
                        Text(
                            text = "Message…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                        cursorBrush = SolidColor(palette.mint),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (input.isNotBlank()) {
                                    onSendMessage(input)
                                    input = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_message_input")
                    )
                }

                if (input.isBlank()) {
                    IconButton(
                        onClick = { onSendMessage("❤️") },
                        modifier = Modifier.testTag("dm_quick_heart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Send heart",
                            tint = palette.igRed
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            onSendMessage(input)
                            input = ""
                        },
                        modifier = Modifier.testTag("private_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = palette.mint
                        )
                    }
                }
            }
        }
    }

    messageToDelete?.let { msg ->
        ConfirmActionDialog(
            title = "Unsend message?",
            message = "Remove \"${msg.text}\" from this conversation?",
            confirmText = "Unsend",
            onConfirm = {
                onDeleteMessage(msg.docId)
                messageToDelete = null
            },
            onDismiss = { messageToDelete = null }
        )
    }
}
