package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SocialGroup
import com.example.model.WeFriendUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GroupListCard
import com.example.ui.components.WeFriendHeroCard
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupsScreen(
    state: WeFriendUiState,
    onCreateGroup: (name: String, desc: String, icon: String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onLeaveGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onInviteToGroup: (String, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var inviteTargetGroup by remember { mutableStateOf<SocialGroup?>(null) }
    var actionTargetGroup by remember { mutableStateOf<SocialGroup?>(null) }
    var confirmDeleteGroup by remember { mutableStateOf<SocialGroup?>(null) }
    var confirmLeaveGroup by remember { mutableStateOf<SocialGroup?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            WeFriendHeroCard(
                eyebrow = "Shared interests",
                title = "Find your group 👥",
                subtitle = "Join a community or start your own group chat.",
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            WeFriendPrimaryButton(
                text = "＋ Create a group",
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("create_group_button")
            )
        }

        items(state.groups, key = { it.docId }) { group ->
            GroupListCard(
                group = group,
                onPrimaryAction = {
                    if (group.joined) onOpenGroup(group.docId) else onJoinGroup(group.docId)
                },
                onInviteClick = if (group.admin) {
                    { inviteTargetGroup = group }
                } else null,
                onLongPress = {
                    if (group.joined || group.admin) {
                        actionTargetGroup = group
                    } else {
                        onShowToast("Join the group first")
                    }
                },
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("👥") }
        val emojiChoices = listOf("👥", "🎮", "🎵", "⚽", "☕", "🎨", "📚", "🏏")

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Create a group", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeFriendTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Group name",
                        placeholder = "e.g. Indie Music Fans",
                        modifier = Modifier.testTag("new_group_name_input")
                    )
                    WeFriendTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Short description",
                        placeholder = "A new community",
                        modifier = Modifier.testTag("new_group_desc_input")
                    )
                    Text(
                        text = "Choose an emoji",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        emojiChoices.forEach { item ->
                            FilterChip(
                                selected = emoji == item,
                                onClick = { emoji = item },
                                label = { Text(item) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.mint.copy(alpha = 0.25f)
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Create",
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onCreateGroup(name, desc, emoji)
                            showCreateDialog = false
                        } else {
                            onShowToast("Enter a group name")
                        }
                    },
                    small = true,
                    modifier = Modifier.testTag("confirm_create_group_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }

    inviteTargetGroup?.let { target ->
        var invitee by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { inviteTargetGroup = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Invite to ${target.name}", style = MaterialTheme.typography.titleLarge) },
            text = {
                WeFriendTextField(
                    value = invitee,
                    onValueChange = { invitee = it },
                    label = "Username or handle",
                    placeholder = "@friend"
                )
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Send invite",
                    onClick = {
                        if (invitee.isNotBlank()) {
                            onInviteToGroup(target.docId, invitee)
                            inviteTargetGroup = null
                        }
                    },
                    small = true
                )
            },
            dismissButton = {
                TextButton(onClick = { inviteTargetGroup = null }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }

    actionTargetGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { actionTargetGroup = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Group actions", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Manage your membership in ${group.name}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    WeFriendSecondaryButton(
                        text = "Leave group",
                        onClick = {
                            actionTargetGroup = null
                            confirmLeaveGroup = group
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (group.admin) {
                        WeFriendSecondaryButton(
                            text = "Delete group",
                            onClick = {
                                actionTargetGroup = null
                                confirmDeleteGroup = group
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetGroup = null }) {
                    Text("Close", color = palette.muted)
                }
            }
        )
    }

    confirmLeaveGroup?.let { group ->
        ConfirmActionDialog(
            title = "Leave group?",
            message = "You will leave ${group.name}. You can rejoin if it remains available.",
            onConfirm = {
                onLeaveGroup(group.docId)
                confirmLeaveGroup = null
            },
            onDismiss = { confirmLeaveGroup = null }
        )
    }

    confirmDeleteGroup?.let { group ->
        ConfirmActionDialog(
            title = "Delete group?",
            message = "This permanently deletes ${group.name} for all members.",
            onConfirm = {
                onDeleteGroup(group.docId)
                confirmDeleteGroup = null
            },
            onDismiss = { confirmDeleteGroup = null }
        )
    }
}
