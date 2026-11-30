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
import com.example.model.WeFriendUiState
import com.example.ui.components.WeFriendBadge
import com.example.ui.components.WeFriendHeroCard
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun FamilyScreen(
    state: WeFriendUiState,
    onAddFamilyNumber: (String) -> Boolean,
    onRemoveFamilyNumber: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var phoneInput by remember { mutableStateOf("") }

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
                subtitle = "Added contacts are matched privately. Matching accounts are hidden from each other across Explore, Plans, Companion and search.",
                isFamilyPriority = true,
                modifier = Modifier.widthIn(max = 600.dp)
            )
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
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = "Phone number",
                    placeholder = "Enter number with country code",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (onAddFamilyNumber(phoneInput)) phoneInput = ""
                        }
                    ),
                    modifier = Modifier.testTag("family_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendPrimaryButton(
                    text = "Add number",
                    onClick = {
                        if (onAddFamilyNumber(phoneInput)) {
                            phoneInput = ""
                        }
                    },
                    modifier = Modifier.testTag("add_family_number_button")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Prototype only. Real app will verify numbers securely and match registered accounts without exposing the number.",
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
                    text = "Matching accounts should be mutually hidden from discovery permanently while this safety rule is active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (state.familyNumbers.isEmpty()) {
                    Text(
                        text = "No family contacts added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                } else {
                    state.familyNumbers.forEach { number ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = number,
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
                                    onClick = { onRemoveFamilyNumber(number) }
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
