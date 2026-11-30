package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.WeFriendBrandLogo
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun AuthGateScreen(
    initialEmail: String,
    statusMessage: String,
    linkSentPendingVerify: Boolean,
    onSendMagicLink: (String) -> Unit,
    onVerifyDemoLogin: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var email by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.surface)
                .border(1.dp, palette.mint.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WeFriendBrandLogo()
            Text(
                text = "Login with email",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text
            )
            Text(
                text = "Enter your email. We will prepare a login link for this device to open your WeFriend session.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )

            Spacer(modifier = Modifier.height(4.dp))

            WeFriendTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email address",
                placeholder = "you@example.com",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onSendMagicLink(email) }
                ),
                modifier = Modifier.testTag("auth_email_input")
            )

            WeFriendPrimaryButton(
                text = if (linkSentPendingVerify) "Link sent" else "Send login link",
                onClick = { onSendMagicLink(email) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_send_link_button")
            )

            if (linkSentPendingVerify) {
                WeFriendSecondaryButton(
                    text = "Verify & open WeFriend",
                    onClick = { onVerifyDemoLogin(email) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_verify_button")
                )
            }

            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mint2
                )
            }

            Text(
                text = "Prototype note: Email verification is simulated locally in this Android rewrite. App features use local/demo data.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}
