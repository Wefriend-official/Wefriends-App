package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FamilyContactItem
import com.example.model.WeFriendUiState
import com.example.ui.components.WeFriendBadge
import com.example.ui.components.WeFriendHeroCard
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun FamilyScreen(
    state: WeFriendUiState,
    onSaveOwnPhone: (String) -> Boolean,
    onAddFamilyNumber: (String) -> Boolean,
    onRemoveFamilyNumber: (FamilyContactItem) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var ownPhoneInput by remember(state.ownPhoneNumber) { mutableStateOf(state.ownPhoneNumber) }
    var familyPhoneInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            WeFriendHeroCard(
                eyebrow = "High-priority privacy · Always on match block",
                title = "Family Centre 🛡️",
                subtitle = "Numbers are hashed with SHA-256 before matching. Matching accounts are mutually hidden across Explore, Plans, and Companion.",
                isFamilyPriority = true,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Your phone number (private)",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Saved privately on your account so family members who add your number will not see your profile either.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendTextField(
                    value = ownPhoneInput,
                    onValueChange = { ownPhoneInput = it },
                    label = "Your phone number",
                    placeholder = "Enter number with country code",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSaveOwnPhone(ownPhoneInput) }
                    ),
                    modifier = Modifier.testTag("own_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendSecondaryButton(
                    text = "Save my number",
                    onClick = { onSaveOwnPhone(ownPhoneInput) },
                    modifier = Modifier.testTag("save_own_phone_button")
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Add family contact number",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendTextField(
                    value = familyPhoneInput,
                    onValueChange = { familyPhoneInput = it },
                    label = "Family phone number",
                    placeholder = "Enter number with country code",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (onAddFamilyNumber(familyPhoneInput)) familyPhoneInput = ""
                        }
                    ),
                    modifier = Modifier.testTag("family_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendPrimaryButton(
                    text = "Add number",
                    onClick = {
                        if (onAddFamilyNumber(familyPhoneInput)) {
                            familyPhoneInput = ""
                        }
                    },
                    modifier = Modifier.testTag("add_family_number_button")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Only one-way cryptographic hashes are shared for discovery filtering; raw phone numbers remain private to your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Added family numbers",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Matching accounts are mutually hidden across discovery and companion listings while this rule is active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (state.familyContacts.isEmpty()) {
                    Text(
                        text = "No family contacts added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                } else {
                    state.familyContacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = contact.phoneNumber,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.text,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WeFriendBadge(text = "Hide rule")
                                IconButton(
                                    onClick = { onRemoveFamilyNumber(contact) },
                                    modifier = Modifier.testTag("remove_family_${contact.docId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove family number",
                                        tint = palette.muted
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
