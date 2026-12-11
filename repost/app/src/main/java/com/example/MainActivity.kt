package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.model.PendingRegistrationDraft
import com.example.ui.RpostAuthenticatedApp
import com.example.ui.UnconfirmedGuestScreen
import com.example.ui.WelcomeAuthScreen
import com.example.ui.theme.RpostTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val auth = Firebase.auth
            val currentUser by auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = auth.currentUser)

            var pendingDraft by remember { mutableStateOf<PendingRegistrationDraft?>(null) }
            var isUnconfirmedMode by remember { mutableStateOf(false) }

            val user = currentUser
            LaunchedEffect(user) {
                if (user != null) {
                    isUnconfirmedMode = false
                }
            }

            if (user == null) {
                if (isUnconfirmedMode) {
                    UnconfirmedGuestScreen(
                        onExitToAuth = { isUnconfirmedMode = false }
                    )
                } else {
                    RpostTheme {
                        WelcomeAuthScreen(
                            onPrepareRegistrationDraft = { draft ->
                                pendingDraft = draft
                            },
                            onEnterUnconfirmedMode = {
                                isUnconfirmedMode = true
                            },
                            onAuthSuccess = {
                                isUnconfirmedMode = false
                            }
                        )
                    }
                }
            } else {
                key(user.uid) {
                    RpostAuthenticatedApp(
                        currentUserId = user.uid,
                        googleEmailHint = user.email.orEmpty(),
                        googleDisplayNameHint = user.displayName.orEmpty(),
                        pendingDraft = pendingDraft,
                        onConsumePendingDraft = { pendingDraft = null }
                    )
                }
            }
        }
    }
}
