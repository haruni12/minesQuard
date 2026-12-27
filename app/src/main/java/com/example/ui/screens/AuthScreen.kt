package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.remote.AccountRegistrationDraft
import com.example.data.remote.MineQuardFirestoreRepository
import com.example.data.remote.registerWithEmail
import com.example.data.remote.sendPasswordReset
import com.example.data.remote.signInWithEmail
import com.example.ui.theme.MineQuardThemeExtras
import kotlinx.coroutines.launch

private enum class AuthMode(val label: String) {
    SIGN_IN("Sign In"),
    CREATE_ACCOUNT("Create Account"),
}

@Composable
fun AuthScreen(
    onSignedIn: (pendingDraft: AccountRegistrationDraft?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val safety = MineQuardThemeExtras.safety

    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Sign-In fields
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Create Account fields
    val suggestedCode = remember { "MQ-${(1000..9999).random()}" }
    var selectedRole by remember { mutableStateOf(UserRole.WORKER) }
    var fullName by remember { mutableStateOf("") }
    var registerEmail by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var badgeId by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var mineSiteName by remember { mutableStateOf("") }
    var supervisorSiteCode by remember { mutableStateOf(suggestedCode) }
    var workerSiteCode by remember { mutableStateOf("") }
    var defaultShift by remember { mutableStateOf(ShiftType.MORNING) }
    var registerPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showRegisterPassword by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_mine_hero_1798364351023),
                        contentDescription = "Underground mine safety operations",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f),
                                    ),
                                ),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "MineQuard Alter",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "Underground Field Safety Reporting",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AuthMode.entries.forEachIndexed { idx, authMode ->
                        SegmentedButton(
                            selected = mode == authMode,
                            onClick = {
                                if (!isBusy) {
                                    mode = authMode
                                    errorMessage = null
                                    infoMessage = null
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, AuthMode.entries.size),
                            modifier = Modifier.testTag("auth_mode_${authMode.name.lowercase()}"),
                        ) {
                            Text(authMode.label, maxLines = 1)
                        }
                    }
                }

                if (infoMessage != null) {
                    Surface(
                        color = safety.safeContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = safety.safe,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = infoMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = safety.safe,
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = safety.dangerContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Authentication error",
                                tint = safety.danger,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = safety.danger,
                            )
                        }
                    }
                }

                if (mode == AuthMode.SIGN_IN) {
                    OutlinedTextField(
                        value = loginEmail,
                        onValueChange = {
                            errorMessage = null
                            loginEmail = it
                        },
                        label = { Text("Email Address") },
                        placeholder = { Text("name@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                    )

                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = {
                            errorMessage = null
                            loginPassword = it
                        },
                        label = { Text("Password") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                Icon(
                                    imageVector = if (showLoginPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showLoginPassword) "Hide password" else "Show password",
                                )
                            }
                        },
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                    )

                    Button(
                        onClick = {
                            val email = loginEmail.trim()
                            if (email.isEmpty() || !email.contains("@")) {
                                errorMessage = "Please enter a valid email address."
                                return@Button
                            }
                            if (loginPassword.isEmpty()) {
                                errorMessage = "Please enter your password."
                                return@Button
                            }
                            errorMessage = null
                            infoMessage = null
                            isBusy = true
                            scope.launch {
                                val res = signInWithEmail(email, loginPassword)
                                isBusy = false
                                res.onSuccess {
                                    onSignedIn(null)
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Sign in failed."
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_in_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Signing in...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sign In", fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick = {
                            val email = loginEmail.trim()
                            if (email.isEmpty() || !email.contains("@")) {
                                errorMessage = "Enter your email address above first to reset your password."
                                return@TextButton
                            }
                            errorMessage = null
                            infoMessage = null
                            isBusy = true
                            scope.launch {
                                val res = sendPasswordReset(email)
                                isBusy = false
                                res.onSuccess {
                                    infoMessage = "Password reset link sent to $email."
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Could not send reset email."
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("forgot_password_button"),
                    ) {
                        Text("Forgot password?")
                    }
                } else {
                    Text(
                        text = "Choose your role and enter your account details to register with Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    AuthRoleCard(
                        title = "Mine Worker",
                        subtitle = "Report underground inspections, gas readings, hazards, and shift notes to your Supervisor.",
                        icon = Icons.Filled.Engineering,
                        selected = selectedRole == UserRole.WORKER,
                        enabled = !isBusy,
                        onClick = {
                            errorMessage = null
                            selectedRole = UserRole.WORKER
                        },
                        modifier = Modifier.testTag("auth_role_worker"),
                    )

                    AuthRoleCard(
                        title = "Supervisor",
                        subtitle = "Create a mine site code, view your crew directory, and review all worker reports.",
                        icon = Icons.Filled.SupervisorAccount,
                        selected = selectedRole == UserRole.SUPERVISOR,
                        enabled = !isBusy,
                        onClick = {
                            errorMessage = null
                            selectedRole = UserRole.SUPERVISOR
                        },
                        modifier = Modifier.testTag("auth_role_supervisor"),
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            errorMessage = null
                            fullName = it
                        },
                        label = { Text("Full Name *") },
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_name_input"),
                    )

                    OutlinedTextField(
                        value = registerEmail,
                        onValueChange = {
                            errorMessage = null
                            registerEmail = it
                        },
                        label = { Text("Email Address *") },
                        placeholder = { Text("name@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_email_input"),
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            errorMessage = null
                            phoneNumber = it
                        },
                        label = { Text("Phone Number *") },
                        placeholder = { Text("+255 7XX XXX XXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_phone_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = jobTitle,
                            onValueChange = { jobTitle = it },
                            label = { Text("Job Title") },
                            placeholder = {
                                Text(if (selectedRole == UserRole.SUPERVISOR) "Shift Boss" else "Operator")
                            },
                            enabled = !isBusy,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("register_job_title_input"),
                        )
                        OutlinedTextField(
                            value = badgeId,
                            onValueChange = { badgeId = it },
                            label = { Text("Badge / ID") },
                            placeholder = { Text("Optional") },
                            enabled = !isBusy,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("register_badge_id_input"),
                        )
                    }

                    OutlinedTextField(
                        value = emergencyContact,
                        onValueChange = { emergencyContact = it },
                        label = { Text("Emergency Contact (Name & Phone)") },
                        placeholder = { Text("Optional ICE contact") },
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_emergency_input"),
                    )

                    if (selectedRole == UserRole.SUPERVISOR) {
                        OutlinedTextField(
                            value = mineSiteName,
                            onValueChange = {
                                errorMessage = null
                                mineSiteName = it
                            },
                            label = { Text("Mine Site Name *") },
                            placeholder = { Text("e.g., North Shaft Operations") },
                            enabled = !isBusy,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_site_name_input"),
                        )
                        OutlinedTextField(
                            value = supervisorSiteCode,
                            onValueChange = {
                                errorMessage = null
                                supervisorSiteCode = MineQuardFirestoreRepository.normalizeSiteCode(it).take(24)
                            },
                            label = { Text("Create Site Code *") },
                            supportingText = {
                                Text("Share this code with your Mine Workers so their reports sync to you.")
                            },
                            enabled = !isBusy,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_site_code_input"),
                        )
                    } else {
                        OutlinedTextField(
                            value = workerSiteCode,
                            onValueChange = {
                                errorMessage = null
                                workerSiteCode = MineQuardFirestoreRepository.normalizeSiteCode(it).take(24)
                            },
                            label = { Text("Supervisor's Site Code *") },
                            placeholder = { Text("e.g., MQ-4821") },
                            supportingText = {
                                Text("Enter the site code provided by your Supervisor.")
                            },
                            enabled = !isBusy,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_site_code_input"),
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Default Shift",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ShiftType.entries.forEachIndexed { idx, shift ->
                                SegmentedButton(
                                    selected = defaultShift == shift,
                                    onClick = { defaultShift = shift },
                                    enabled = !isBusy,
                                    shape = SegmentedButtonDefaults.itemShape(idx, ShiftType.entries.size),
                                ) {
                                    Text(shift.label, maxLines = 1)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = registerPassword,
                        onValueChange = {
                            errorMessage = null
                            registerPassword = it
                        },
                        label = { Text("Password * (min 6 characters)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showRegisterPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showRegisterPassword = !showRegisterPassword }) {
                                Icon(
                                    imageVector = if (showRegisterPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showRegisterPassword) "Hide password" else "Show password",
                                )
                            }
                        },
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_password_input"),
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            errorMessage = null
                            confirmPassword = it
                        },
                        label = { Text("Confirm Password *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showRegisterPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        enabled = !isBusy,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_confirm_password_input"),
                    )

                    Button(
                        onClick = {
                            val cleanName = fullName.trim()
                            val cleanEmail = registerEmail.trim()
                            val cleanPhone = phoneNumber.trim()
                            val normalizedCode = MineQuardFirestoreRepository.normalizeSiteCode(
                                if (selectedRole == UserRole.SUPERVISOR) supervisorSiteCode else workerSiteCode,
                            )
                            when {
                                cleanName.isEmpty() -> {
                                    errorMessage = "Please enter your full name."
                                    return@Button
                                }
                                cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".") -> {
                                    errorMessage = "Please enter a valid email address."
                                    return@Button
                                }
                                cleanPhone.length < 6 -> {
                                    errorMessage = "Please enter your phone number."
                                    return@Button
                                }
                                selectedRole == UserRole.SUPERVISOR && mineSiteName.trim().isEmpty() -> {
                                    errorMessage = "Please enter your mine site name."
                                    return@Button
                                }
                                !MineQuardFirestoreRepository.isValidSiteCode(normalizedCode) -> {
                                    errorMessage = "Site code must be 3–24 characters (letters, numbers, '-' or '_')."
                                    return@Button
                                }
                                registerPassword.length < 6 -> {
                                    errorMessage = "Password must be at least 6 characters."
                                    return@Button
                                }
                                registerPassword != confirmPassword -> {
                                    errorMessage = "Passwords do not match."
                                    return@Button
                                }
                            }

                            val draft = AccountRegistrationDraft(
                                role = selectedRole,
                                displayName = cleanName,
                                contactEmail = cleanEmail,
                                phoneNumber = cleanPhone,
                                jobTitle = jobTitle.trim(),
                                badgeId = badgeId.trim(),
                                emergencyContact = emergencyContact.trim(),
                                mineSiteName = mineSiteName.trim(),
                                siteCode = normalizedCode,
                                defaultShift = defaultShift,
                            )
                            errorMessage = null
                            infoMessage = null
                            isBusy = true
                            scope.launch {
                                val res = registerWithEmail(cleanEmail, registerPassword)
                                isBusy = false
                                res.onSuccess {
                                    onSignedIn(draft)
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Account creation failed."
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_account_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Creating account...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Create ${selectedRole.label} Account", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuthRoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safety = MineQuardThemeExtras.safety
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else safety.borderSubtle,
        ),
        tonalElevation = if (selected) 3.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
