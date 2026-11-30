package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.model.SocialGroup
import com.example.ui.components.WeFriendMediaImage
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun GroupChatScreen(
    group: SocialGroup?,
    onSendMessage: (String, String) -> Unit,
    onSendPhoto: (String, Uri) -> Unit,
    onStartGroupCall: (SocialGroup, CallType) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    BackHandler(onBack = onBack)

    if (group == null) {
        onBack()
        return
    }

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onSendPhoto(group.docId, it) }
    }

    LaunchedEffect(group.messages.size) {
        if (group.messages.isNotEmpty()) {
            listState.animateScrollToItem(group.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            // Instagram Group DM Header with Audio & Video Call
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("group_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "All groups",
                        tint = palette.text
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.surface3),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = group.icon, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.text
                    )
                    Text(
                        text = "${group.members} members",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }

                IconButton(
                    onClick = { onStartGroupCall(group, CallType.AUDIO) },
                    modifier = Modifier.testTag("group_audio_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Group audio call",
                        tint = palette.text
                    )
                }
                IconButton(
                    onClick = { onStartGroupCall(group, CallType.VIDEO) },
                    modifier = Modifier.testTag("group_video_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = "Group video call",
                        tint = palette.text,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            HorizontalDivider(color = palette.line, thickness = 0.5.dp)

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(group.messages, key = { it.docId }) { msg ->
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
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.text,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.mine) Alignment.End else Alignment.Start
                        ) {
                            if (!msg.mine) {
                                Text(
                                    text = msg.from,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                                )
                            }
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
                                    .padding(
                                        horizontal = if (msg.imageUri.isNotBlank()) 6.dp else 14.dp,
                                        vertical = if (msg.imageUri.isNotBlank()) 6.dp else 10.dp
                                    )
                            ) {
                                if (msg.imageUri.isNotBlank()) {
                                    WeFriendMediaImage(
                                        source = msg.imageUri,
                                        contentDescription = "Group photo",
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
                        }
                    }
                }
            }

            // Instagram pill composer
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
                            text = "Message group…",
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
                                    onSendMessage(group.docId, input)
                                    input = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_message_input")
                    )
                }

                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(group.docId, input)
                            input = ""
                        }
                    },
                    modifier = Modifier.testTag("group_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send group message",
                        tint = if (input.isNotBlank()) palette.mint else palette.muted
                    )
                }
            }
        }
    }
}
