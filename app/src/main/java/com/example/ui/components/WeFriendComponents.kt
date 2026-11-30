package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.WeFriendMediaHelper
import com.example.model.NearbyPerson
import com.example.model.SocialGroup
import com.example.ui.theme.LocalWeFriendColors
import java.io.File

@Composable
fun WeFriendMediaImage(
    source: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val model = androidx.compose.runtime.remember(source) {
        when {
            source.startsWith("data:image") -> WeFriendMediaHelper.decodeDataUriBytes(source) ?: source
            source.startsWith("http") || source.startsWith("content://") -> source
            else -> File(source)
        }
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun WeFriendBrandLogo(
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 26
) {
    val palette = LocalWeFriendColors.current
    val brandText = buildAnnotatedString {
        withStyle(SpanStyle(color = palette.text, fontWeight = FontWeight.Black)) {
            append("We")
        }
        withStyle(
            SpanStyle(
                brush = Brush.horizontalGradient(colors = palette.igGradient),
                fontWeight = FontWeight.Black
            )
        ) {
            append("Friend")
        }
    }
    Text(
        text = brandText,
        style = MaterialTheme.typography.displaySmall.copy(
            fontSize = fontSizeSp.sp,
            letterSpacing = (-0.8).sp
        ),
        modifier = modifier
    )
}

@Composable
fun WeFriendTopHeader(
    incomingRequestsCount: Int,
    unreadChatsCount: Int,
    onOpenRequests: () -> Unit,
    onOpenChats: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Column(modifier = modifier.fillMaxWidth().background(palette.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                WeFriendBrandLogo(fontSizeSp = 25)
                Text(
                    text = "Meet nearby · Connect",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                    color = palette.muted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Instagram Heart Activity / Requests icon with red badge
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onOpenRequests,
                        modifier = Modifier.testTag("header_requests_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FavoriteBorder,
                            contentDescription = "Friend requests",
                            tint = palette.text,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    if (incomingRequestsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(palette.igRed)
                        )
                    }
                }

                // Instagram Direct Messenger shortcut icon with count badge
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onOpenChats,
                        modifier = Modifier.testTag("header_direct_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Direct messages",
                            tint = palette.text,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    if (unreadChatsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp, end = 4.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(palette.igRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = unreadChatsCount.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color.White
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Logout,
                        contentDescription = "Log out",
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = palette.line, thickness = 0.5.dp)
    }
}

@Composable
fun WeFriendBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        color = palette.badgeBg,
        border = BorderStroke(1.dp, palette.badgeBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.badgeText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun WeFriendHeroCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isFamilyPriority: Boolean = false
) {
    val palette = LocalWeFriendColors.current
    val startColor = if (isFamilyPriority) palette.familyStart else palette.heroStart
    val endColor = if (isFamilyPriority) palette.familyEnd else palette.heroEnd
    val borderColor = if (isFamilyPriority) palette.familyBorder else palette.heroBorder

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(brush = Brush.linearGradient(colors = listOf(startColor, endColor)))
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = if (isFamilyPriority) palette.violet else palette.mint
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )
        }
    }
}

@Composable
fun WeFriendSectionCard(
    modifier: Modifier = Modifier,
    isFamilyPriority: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalWeFriendColors.current
    val bgBrush = if (isFamilyPriority) {
        Brush.linearGradient(listOf(palette.familyStart, palette.familyEnd))
    } else {
        Brush.linearGradient(listOf(palette.surface, palette.surface))
    }
    val borderColor = if (isFamilyPriority) palette.familyBorder else palette.line

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
fun WeFriendPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false
) {
    val palette = LocalWeFriendColors.current
    val shape = RoundedCornerShape(if (small) 8.dp else 10.dp)

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.mint,
            contentColor = palette.buttonTextOnMint,
            disabledContainerColor = palette.surface3,
            disabledContentColor = palette.muted
        ),
        contentPadding = PaddingValues(
            horizontal = if (small) 14.dp else 18.dp,
            vertical = if (small) 8.dp else 12.dp
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = text,
            style = if (small) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WeFriendSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false
) {
    val palette = LocalWeFriendColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(if (small) 8.dp else 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.surface3,
            contentColor = palette.text
        ),
        contentPadding = PaddingValues(
            horizontal = if (small) 13.dp else 16.dp,
            vertical = if (small) 8.dp else 11.dp
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = text,
            style = if (small) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            else MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WeFriendGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false
) {
    val palette = LocalWeFriendColors.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(if (small) 8.dp else 10.dp),
        border = BorderStroke(1.dp, palette.line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.text),
        contentPadding = PaddingValues(
            horizontal = if (small) 12.dp else 14.dp,
            vertical = if (small) 7.dp else 10.dp
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = text,
            style = if (small) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            else MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WeFriendEmptyState(
    message: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WeFriendTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val palette = LocalWeFriendColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.muted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = palette.muted.copy(alpha = 0.7f)) },
            singleLine = singleLine,
            minLines = minLines,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.surface2,
                unfocusedContainerColor = palette.surface2,
                focusedBorderColor = palette.mint,
                unfocusedBorderColor = palette.line,
                focusedTextColor = palette.text,
                unfocusedTextColor = palette.text,
                cursorColor = palette.mint
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PersonCard(
    person: NearbyPerson,
    actionLabel: String,
    isPrimaryAction: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Instagram circular story-ring avatar
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(palette.igGradient))
                .padding(2.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(53.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .border(2.dp, palette.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (person.photoUri.isNotBlank()) {
                    WeFriendMediaImage(
                        source = person.photoUri,
                        contentDescription = person.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(53.dp).clip(CircleShape)
                    )
                } else {
                    Text(text = person.emoji, fontSize = 24.sp)
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            val heading = if (person.age > 0) "${person.name}, ${person.age}" else person.name
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = person.dist,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
            if (person.interest.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = person.interest,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isPrimaryAction) {
            WeFriendPrimaryButton(
                text = actionLabel,
                onClick = onActionClick,
                small = true,
                modifier = Modifier.testTag("person_action_${person.uid}")
            )
        } else {
            WeFriendSecondaryButton(
                text = actionLabel,
                onClick = onActionClick,
                small = true,
                modifier = Modifier.testTag("person_action_${person.uid}")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupListCard(
    group: SocialGroup,
    onPrimaryAction: () -> Unit,
    onInviteClick: (() -> Unit)? = null,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onPrimaryAction,
                onLongClick = onLongPress
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(palette.igGradient))
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .border(2.dp, palette.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = group.icon, fontSize = 22.sp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = group.desc,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${group.members} members",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mint
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (group.joined) {
                WeFriendSecondaryButton(
                    text = "Message",
                    onClick = onPrimaryAction,
                    small = true,
                    modifier = Modifier.testTag("open_group_${group.docId}")
                )
            } else {
                WeFriendPrimaryButton(
                    text = "Join",
                    onClick = onPrimaryAction,
                    small = true,
                    modifier = Modifier.testTag("join_group_${group.docId}")
                )
            }
            if (group.admin && onInviteClick != null) {
                WeFriendGhostButton(
                    text = "Invite",
                    onClick = onInviteClick,
                    small = true,
                    modifier = Modifier.testTag("invite_group_${group.docId}")
                )
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String = "Confirm",
    dismissText: String = "Cancel",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.muted,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            WeFriendPrimaryButton(
                text = confirmText,
                onClick = onConfirm,
                small = true,
                modifier = Modifier.testTag("dialog_confirm_button")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_button")
            ) {
                Text(dismissText, color = palette.muted)
            }
        }
    )
}
