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
    onShowToast: (String) -> Unit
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
                            text = "Opt in to discovery",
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
                            text = "Hide from discovery lists",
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
                    text = "Exact location is not shown to other profiles. This demo uses fake distances only; real location features require permission and a protected backend.",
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
                    text = "Add family numbers in the Family tab to set mutual profile-hide rules for matching accounts. Family hiding should apply across discovery, plans, companion and chat suggestions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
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
                    text = "Location access is optional and controlled by you. This demo requests device location only when you tap “Use my location”. Coordinates are sent to the selected map provider (Esri or OpenStreetMap) to display the map, but not uploaded to WeFriend servers or saved by this demo. Nearby matching and live location sharing are not connected. In the real app, permissions can be revoked at any time, location use must be limited to selected features, exact coordinates must never be exposed to other users, and retention/deletion rules must be disclosed. These terms do not eliminate the developer’s legal responsibilities or guarantee that location features are risk-free.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendGhostButton(
                    text = "Clear session location",
                    onClick = onClearSessionLocation,
                    small = true,
                    modifier = Modifier.testTag("clear_session_location_button")
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Safety controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Blocking, reporting, and account deletion are planned for the backend version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendSecondaryButton(
                    text = "Safety tools",
                    onClick = { onShowToast("Safety controls planned for next build") },
                    small = true,
                    modifier = Modifier.testTag("safety_tools_button")
                )
            }
        }
    }
}
