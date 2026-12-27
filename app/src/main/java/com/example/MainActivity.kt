package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.remote.AccountRegistrationDraft
import com.example.data.remote.MineQuardFirestoreRepository
import com.example.data.remote.signOutUser
import com.example.data.util.EvidenceStorage
import com.example.ui.MineQuardApp
import com.example.ui.MineQuardViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MineQuardTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val appContext = LocalContext.current.applicationContext
    val preferences = remember(appContext) { UserPreferencesRepository(appContext) }
    val localSettings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingDraft by remember { mutableStateOf<AccountRegistrationDraft?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    MineQuardTheme(themeMode = localSettings.themeMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onSignedIn = { draft ->
                    pendingDraft = draft
                    currentUser = Firebase.auth.currentUser
                },
            )
        } else {
            key(user.uid) {
                val vm: MineQuardViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(
                                app.getString(R.string.firestore_database_id),
                            )
                            MineQuardViewModel(
                                repository = MineQuardFirestoreRepository(db),
                                preferences = UserPreferencesRepository(app),
                                currentUserId = user.uid,
                                onDeleteLocalPhoto = { path ->
                                    EvidenceStorage.deleteIfPrivateFile(path, app)
                                },
                            )
                        }
                    },
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                MineQuardApp(
                    uiState = uiState,
                    events = vm.events,
                    viewModel = vm,
                    userEmail = user.email,
                    initialDisplayName = user.displayName ?: "",
                    pendingDraft = pendingDraft,
                    onClearPendingDraft = { pendingDraft = null },
                    onSignOut = {
                        pendingDraft = null
                        signOutUser()
                    },
                )
            }
        }
    }
}
