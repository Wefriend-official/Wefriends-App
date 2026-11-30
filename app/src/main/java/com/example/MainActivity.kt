package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutWithCleanup
import com.example.data.WeFriendMediaHelper
import com.example.data.WeFriendPreferences
import com.example.data.WeFriendRepository
import com.example.model.AppThemeMode
import com.example.ui.WeFriendRoot
import com.example.ui.screens.AuthGateScreen
import com.example.ui.theme.LocalWeFriendColors
import com.example.ui.theme.WeFriendTheme
import com.example.viewmodel.WeFriendViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = WeFriendPreferences(applicationContext)

        setContent {
            val themeMode by preferences.themeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.DARK)
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            var isCheckingSession by remember { mutableStateOf(Firebase.auth.currentUser == null) }
            var isSigningIn by remember { mutableStateOf(false) }
            var authErrorMessage by remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isCheckingSession = false
                            authErrorMessage = ""
                        },
                        onUnauthenticated = {
                            isCheckingSession = false
                        },
                        scope = scope
                    )
                } else {
                    isCheckingSession = false
                }
            }

            WeFriendTheme(themeMode = themeMode) {
                if (isCheckingSession && currentUser == null) {
                    val palette = LocalWeFriendColors.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.mint)
                    }
                } else if (currentUser == null) {
                    AuthGateScreen(
                        isSigningIn = isSigningIn,
                        statusMessage = authErrorMessage,
                        onGoogleSignInClick = {
                            if (isSigningIn) return@AuthGateScreen
                            isSigningIn = true
                            authErrorMessage = ""
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    authErrorMessage = ""
                                },
                                onAuthError = { err ->
                                    isSigningIn = false
                                    authErrorMessage = err
                                },
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                                scope = scope
                            )
                        }
                    )
                } else {
                    val signedInUser = currentUser!!
                    key(signedInUser.uid) {
                        AuthenticatedWeFriendHost(
                            user = signedInUser,
                            preferences = preferences,
                            onLogout = {
                                signOutWithCleanup(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = {
                                        isSigningIn = false
                                        authErrorMessage = ""
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedWeFriendHost(
    user: FirebaseUser,
    preferences: WeFriendPreferences,
    onLogout: () -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val repository = remember(appContext) { WeFriendRepository(appContext) }
    val viewModel: WeFriendViewModel = viewModel(
        key = user.uid,
        factory = WeFriendViewModel.factory(
            repository = repository,
            preferences = preferences,
            currentUserId = user.uid,
            initialDisplayName = user.displayName,
            initialEmail = user.email,
            encodeMedia = { uri -> WeFriendMediaHelper.encodeUriToBoundedDataUri(appContext, uri) }
        )
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    WeFriendRoot(
        viewModel = viewModel,
        state = state,
        onLogout = onLogout
    )
}
