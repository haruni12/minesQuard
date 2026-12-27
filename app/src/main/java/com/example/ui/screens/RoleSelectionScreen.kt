package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.remote.AccountRegistrationDraft
import com.example.data.remote.MineQuardFirestoreRepository
import com.example.ui.theme.MineQuardThemeExtras

@Composable
fun RoleSelectionScreen(
    initialName: String,
    initialRole: UserRole = UserRole.WORKER,
    userEmail: String? = null,
    prefill: AccountRegistrationDraft? = null,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onCreateSupervisor: (
        displayName: String,
        mineSiteName: String,
        siteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) -> Unit,
    onCreateWorker: (
        displayName: String,
        siteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) -> Unit,
    onSignOut: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    val suggestedCode = remember { "MQ-${(1000..9999).random()}" }

    var selectedRole by remember(prefill) { mutableStateOf(prefill?.role ?: initialRole) }
    var nameInput by remember(prefill, initialName) { mutableStateOf(prefill?.displayName ?: initialName) }
    var contactEmailInput by remember(prefill, userEmail) { mutableStateOf(prefill?.contactEmail ?: (userEmail ?: "")) }
    var phoneInput by remember(prefill) { mutableStateOf(prefill?.phoneNumber ?: "") }
    var jobTitleInput by remember(prefill) { mutableStateOf(prefill?.jobTitle ?: "") }
    var emergencyContactInput by remember(prefill) { mutableStateOf(prefill?.emergencyContact ?: "") }
    var badgeIdInput by remember(prefill) { mutableStateOf(prefill?.badgeId ?: "") }
    var mineSiteNameInput by remember(prefill) { mutableStateOf(prefill?.mineSiteName ?: "") }
    var supervisorSiteCodeInput by remember(prefill) {
        mutableStateOf(prefill?.takeIf { it.role == UserRole.SUPERVISOR }?.siteCode ?: suggestedCode)
    }
    var workerSiteCodeInput by remember(prefill) {
        mutableStateOf(prefill?.takeIf { it.role == UserRole.WORKER }?.siteCode ?: "")
    }
    var defaultShift by remember(prefill) { mutableStateOf(prefill?.defaultShift ?: ShiftType.MORNING) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: errorMessage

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
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "MineQuard Alter",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Create Your Account",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Enter your personal details and contact info to store your profile in Firebase and connect your mine site.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                RoleOptionCard(
                    title = "Mine Worker",
                    subtitle = "Underground team — report inspections, gas readings, hazards, and shift notes to your Supervisor.",
                    icon = Icons.Filled.Engineering,
                    selected = selectedRole == UserRole.WORKER,
                    enabled = !isSubmitting,
                    onClick = {
                        localError = null
                        selectedRole = UserRole.WORKER
                    },
                    modifier = Modifier.testTag("select_role_worker"),
                )

                RoleOptionCard(
                    title = "Supervisor",
                    subtitle = "Surface oversight — create a mine site code, view your crew directory, and review all worker reports.",
                    icon = Icons.Filled.SupervisorAccount,
                    selected = selectedRole == UserRole.SUPERVISOR,
                    enabled = !isSubmitting,
                    onClick = {
                        localError = null
                        selectedRole = UserRole.SUPERVISOR
                    },
                    modifier = Modifier.testTag("select_role_supervisor"),
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        localError = null
                        nameInput = it
                    },
                    label = { Text("Full Name *") },
                    placeholder = {
                        Text(if (selectedRole == UserRole.SUPERVISOR) "Supervisor full name" else "Worker full name")
                    },
                    enabled = !isSubmitting,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("role_name_input"),
                )

                OutlinedTextField(
                    value = contactEmailInput,
                    onValueChange = {
                        localError = null
                        contactEmailInput = it
                    },
                    label = { Text("Email Address (Contact Info) *") },
                    placeholder = { Text("name@example.com") },
                    supportingText = { Text("Saved to Firebase for crew contact (not password login).") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !isSubmitting,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_email_input"),
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        localError = null
                        phoneInput = it
                    },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("e.g., +255 7XX XXX XXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    enabled = !isSubmitting,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_number_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jobTitleInput,
                        onValueChange = { jobTitleInput = it },
                        label = { Text("Job Title") },
                        placeholder = {
                            Text(if (selectedRole == UserRole.SUPERVISOR) "Shift Boss" else "Drill Operator")
                        },
                        enabled = !isSubmitting,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("job_title_input"),
                    )
                    OutlinedTextField(
                        value = badgeIdInput,
                        onValueChange = { badgeIdInput = it },
                        label = { Text("Badge / ID") },
                        placeholder = { Text("e.g., WK-104") },
                        enabled = !isSubmitting,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("badge_id_input"),
                    )
                }

                OutlinedTextField(
                    value = emergencyContactInput,
                    onValueChange = { emergencyContactInput = it },
                    label = { Text("Emergency Contact (Name & Phone)") },
                    placeholder = { Text("e.g., John Doe • +255 7XX XXX XXX") },
                    enabled = !isSubmitting,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_contact_input"),
                )

                if (selectedRole == UserRole.SUPERVISOR) {
                    OutlinedTextField(
                        value = mineSiteNameInput,
                        onValueChange = {
                            localError = null
                            mineSiteNameInput = it
                        },
                        label = { Text("Mine Site Name *") },
                        placeholder = { Text("e.g., North Shaft Operations") },
                        enabled = !isSubmitting,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_name_input"),
                    )
                    OutlinedTextField(
                        value = supervisorSiteCodeInput,
                        onValueChange = {
                            localError = null
                            supervisorSiteCodeInput = MineQuardFirestoreRepository.normalizeSiteCode(it).take(24)
                        },
                        label = { Text("Create Site Code *") },
                        supportingText = {
                            Text("Share this code with your underground Mine Workers so their reports sync to you.")
                        },
                        enabled = !isSubmitting,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_code_input"),
                    )
                } else {
                    OutlinedTextField(
                        value = workerSiteCodeInput,
                        onValueChange = {
                            localError = null
                            workerSiteCodeInput = MineQuardFirestoreRepository.normalizeSiteCode(it).take(24)
                        },
                        label = { Text("Supervisor's Site Code *") },
                        placeholder = { Text("e.g., MQ-4821") },
                        supportingText = {
                            Text("Ask your Supervisor for the site code created when they registered.")
                        },
                        enabled = !isSubmitting,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_code_input"),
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
                                enabled = !isSubmitting,
                                shape = SegmentedButtonDefaults.itemShape(idx, ShiftType.entries.size),
                            ) {
                                Text(shift.label, maxLines = 1)
                            }
                        }
                    }
                }

                if (!displayedError.isNullOrBlank()) {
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
                                contentDescription = "Account setup error",
                                tint = safety.danger,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = displayedError,
                                style = MaterialTheme.typography.bodySmall,
                                color = safety.danger,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = nameInput.trim()
                        val trimmedEmail = contactEmailInput.trim()
                        val trimmedPhone = phoneInput.trim()
                        if (trimmedName.isEmpty()) {
                            localError = "Please enter your full name."
                            return@Button
                        }
                        if (trimmedEmail.isEmpty() || !trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                            localError = "Please enter a valid contact email address."
                            return@Button
                        }
                        if (trimmedPhone.length < 6) {
                            localError = "Please enter your phone number."
                            return@Button
                        }
                        if (selectedRole == UserRole.SUPERVISOR) {
                            val trimmedSite = mineSiteNameInput.trim()
                            val normalizedCode = MineQuardFirestoreRepository.normalizeSiteCode(supervisorSiteCodeInput)
                            if (trimmedSite.isEmpty()) {
                                localError = "Please enter your mine site name."
                                return@Button
                            }
                            if (!MineQuardFirestoreRepository.isValidSiteCode(normalizedCode)) {
                                localError = "Site code must be 3–24 characters (letters, numbers, '-' or '_')."
                                return@Button
                            }
                            localError = null
                            onCreateSupervisor(
                                trimmedName,
                                trimmedSite,
                                normalizedCode,
                                badgeIdInput.trim(),
                                trimmedEmail,
                                trimmedPhone,
                                jobTitleInput.trim(),
                                emergencyContactInput.trim(),
                                defaultShift,
                            )
                        } else {
                            val normalizedCode = MineQuardFirestoreRepository.normalizeSiteCode(workerSiteCodeInput)
                            if (!MineQuardFirestoreRepository.isValidSiteCode(normalizedCode)) {
                                localError = "Enter the valid site code provided by your Supervisor."
                                return@Button
                            }
                            localError = null
                            onCreateWorker(
                                trimmedName,
                                normalizedCode,
                                badgeIdInput.trim(),
                                trimmedEmail,
                                trimmedPhone,
                                jobTitleInput.trim(),
                                emergencyContactInput.trim(),
                                defaultShift,
                            )
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("role_continue_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Saving account...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (selectedRole == UserRole.SUPERVISOR) {
                                "Create Supervisor Account"
                            } else {
                                "Join Site as Mine Worker"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("setup_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out / Use Another Account")
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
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
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
