package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WeFriendUiState
import com.example.ui.components.WeFriendGhostButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun PrivacyScreen(
    state: WeFriendUiState,
    onToggleVisibility: () -> Unit,
    onToggleInvisible: () -> Unit,
    onClearSessionLocation: () -> Unit,
    onOpenFamilyCentre: () -> Unit
) {
    val palette = LocalWeFriendColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = "Privacy & safety",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text
                )
                Text(
                    text = "Your visibility is always your choice.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Nearby visibility",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                        Text(
                            text = "Opt in to appear in nearby discovery",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Switch(
                        checked = state.locationOn,
                        onCheckedChange = { onToggleVisibility() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.buttonTextOnMint,
                            checkedTrackColor = palette.mint,
                            uncheckedTrackColor = palette.surface3
                        ),
                        modifier = Modifier.testTag("privacy_visibility_switch")
                    )
                }
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Invisible mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                        Text(
                            text = "Hide from all nearby discovery lists",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Switch(
                        checked = state.invisibleMode,
                        onCheckedChange = { onToggleInvisible() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.buttonTextOnMint,
                            checkedTrackColor = palette.mint,
                            uncheckedTrackColor = palette.surface3
                        ),
                        modifier = Modifier.testTag("privacy_invisible_switch")
                    )
                }
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Location safety",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Exact coordinates are never displayed to other members. When location is shared, WeFriend rounds coordinates to an approximate ~1 km area for distance calculation inside your selected radius.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
        }

        item {
            WeFriendSectionCard(
                isFamilyPriority = true,
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Text(
                    text = "Family Centre",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add family phone numbers in the Family tab to enforce mutual profile-hiding across Explore discovery, Companion listings, and friend suggestions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendSecondaryButton(
                    text = "Open Family Centre",
                    onClick = onOpenFamilyCentre,
                    small = true,
                    modifier = Modifier.testTag("open_family_centre_button")
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Location Terms & Consent",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Location access is optional and requested only when you tap “Use my location”. Approximate coordinates (~1 km precision) are stored in your discovery profile while Nearby visibility is active and you can clear your saved location at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendGhostButton(
                    text = "Clear saved location",
                    onClick = onClearSessionLocation,
                    small = true,
                    modifier = Modifier.testTag("clear_session_location_button")
                )
            }
        }
    }
}
