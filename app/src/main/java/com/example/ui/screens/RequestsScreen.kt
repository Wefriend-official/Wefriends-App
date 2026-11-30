package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WeFriendUiState
import com.example.ui.components.PersonCard
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendGhostButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun RequestsScreen(
    state: WeFriendUiState,
    onAcceptRequest: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeFriendGhostButton(
                    text = "← Back",
                    onClick = onBack,
                    small = true,
                    modifier = Modifier.testTag("requests_back_button")
                )
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = "Requests ♡",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage new connections and pending invites.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            }
        }

        if (state.incomingRequests.isEmpty()) {
            item {
                WeFriendEmptyState(
                    message = "No incoming friend requests right now.",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        } else {
            items(state.incomingRequests, key = { it.name }) { person ->
                PersonCard(
                    person = person,
                    actionLabel = "Accept",
                    isPrimaryAction = true,
                    onActionClick = { onAcceptRequest(person.name) },
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Sent requests",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (state.sentRequests.isNotEmpty()) {
                        state.sentRequests.joinToString(", ")
                    } else {
                        "No requests sent yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
        }
    }
}
