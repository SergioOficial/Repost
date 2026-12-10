package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.ui.RpostAuthenticatedApp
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

            val user = currentUser
            if (user == null) {
                RpostTheme {
                    WelcomeAuthScreen(
                        onAuthSuccess = {
                            // AuthStateListener updates currentUser reactively
                        }
                    )
                }
            } else {
                key(user.uid) {
                    RpostAuthenticatedApp(currentUserId = user.uid)
                }
            }
        }
    }
}
