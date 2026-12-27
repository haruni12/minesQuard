package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val STARTUP_TAG = "MineQuardStartup"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

private sealed interface FirebaseBootstrapState {
    data class Ready(val auth: FirebaseAuth) : FirebaseBootstrapState
    data class Failed(val title: String, val details: String) : FirebaseBootstrapState
}

private fun initializeFirebaseAuth(context: Context): FirebaseBootstrapState {
    return try {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getInstance()
        }
        if (app == null) {
            FirebaseBootstrapState.Failed(
                title = "Firebase configuration missing",
                details = "FirebaseApp.initializeApp returned null. Verify app/google-services.json matches package ${context.packageName} and rebuild the APK.",
            )
        } else {
            FirebaseBootstrapState.Ready(Firebase.auth)
        }
    } catch (t: Throwable) {
        Log.e(STARTUP_TAG, "Firebase initialization failed", t)
        FirebaseBootstrapState.Failed(
            title = "Could not start Firebase",
            details = "${t::class.java.simpleName}: ${t.localizedMessage ?: "Unknown initialization error"}",
        )
    }
}

@Composable
private fun AppContent() {
    val appContext = LocalContext.current.applicationContext
    val preferences = remember(appContext) { UserPreferencesRepository(appContext) }
    val localSettings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())

    var retryTick by remember { mutableIntStateOf(0) }
    val bootstrap = remember(appContext, retryTick) { initializeFirebaseAuth(appContext) }

    MineQuardTheme(themeMode = localSettings.themeMode) {
        when (bootstrap) {
            is FirebaseBootstrapState.Failed -> {
                StartupErrorScreen(
                    title = bootstrap.title,
                    details = bootstrap.details,
                    onRetry = { retryTick++ },
                )
            }

            is FirebaseBootstrapState.Ready -> {
                val firebaseAuth = bootstrap.auth
                var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth.currentUser) }
                var pendingDraft by remember { mutableStateOf<AccountRegistrationDraft?>(null) }

                DisposableEffect(firebaseAuth) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    firebaseAuth.addAuthStateListener(listener)
                    onDispose { firebaseAuth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onSignedIn = { draft ->
                            pendingDraft = draft
                            currentUser = firebaseAuth.currentUser
                        },
                    )
                } else {
                    val dbResult = remember(appContext, user.uid) {
                        runCatching {
                            val dbId = appContext.getString(R.string.firestore_database_id).trim()
                            if (dbId.isEmpty() || dbId == "(default)") {
                                FirebaseFirestore.getInstance()
                            } else {
                                FirebaseFirestore.getInstance(dbId)
                            }
                        }
                    }

                    val firestore = dbResult.getOrNull()
                    if (firestore == null) {
                        val err = dbResult.exceptionOrNull()
                        StartupErrorScreen(
                            title = "Could not connect to Firestore",
                            details = "${err?.javaClass?.simpleName ?: "Error"}: ${err?.localizedMessage ?: "Failed to open database."}",
                            onRetry = { retryTick++ },
                        )
                    } else {
                        key(user.uid) {
                            val vm: MineQuardViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        MineQuardViewModel(
                                            repository = MineQuardFirestoreRepository(firestore, firebaseAuth),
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
        }
    }
}

@Composable
private fun StartupErrorScreen(
    title: String,
    details: String,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Startup error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "MineQuard Alter could not finish starting. Copy the error details below if you need help fixing it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("startup_retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("Retry", modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("MineQuard Alter Error", "$title\n$details"))
                        Toast.makeText(context, "Error details copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("startup_copy_error_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("Copy Error Details", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
