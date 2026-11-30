package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.WeFriendRoot
import com.example.ui.theme.WeFriendTheme
import com.example.viewmodel.WeFriendViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WeFriendViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            WeFriendTheme(themeMode = state.themeMode) {
                WeFriendRoot(
                    viewModel = viewModel,
                    state = state
                )
            }
        }
    }
}
