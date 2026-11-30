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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.WeFriendBrandLogo
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.theme.LocalWeFriendColors

@Composable
fun AuthGateScreen(
    isSigningIn: Boolean,
    statusMessage: String,
    onGoogleSignInClick: () -> Unit
) {
    val palette = LocalWeFriendColors.current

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WeFriendBrandLogo()
            Text(
                text = "Sign in to WeFriend",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text
            )
            Text(
                text = "Continue with your Google account to sync your profile, friends, chats, stories, and plans in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (isSigningIn) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = palette.mint,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                WeFriendPrimaryButton(
                    text = "Continue with Google",
                    onClick = onGoogleSignInClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_google_signin_button")
                )
            }

            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.igRed
                )
            }

            Text(
                text = "Your account and privacy controls are protected by Firebase Authentication and Cloud Firestore.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}
