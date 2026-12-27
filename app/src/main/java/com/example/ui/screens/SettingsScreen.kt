package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.util.PdfReportGenerator
import com.example.data.util.ReportFormatter
import com.example.ui.MineQuardUiState
import com.example.ui.components.RefCodePill
import com.example.ui.components.RoleBadge
import com.example.ui.components.SafetyCard
import com.example.ui.theme.MineQuardThemeExtras
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MineQuardUiState,
    userEmail: String? = null,
    onUpdateProfile: (
        inspectorName: String,
        badgeId: String,
        mineSiteName: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateThresholds: (Float, Int, Int) -> Unit,
    onOpenCrew: (() -> Unit)? = null,
    onSignOut: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val settings = uiState.settings
    val profile = uiState.accountProfile
    val isSupervisor = settings.userRole == UserRole.SUPERVISOR

    var inspectorName by remember(settings.inspectorName) { mutableStateOf(settings.inspectorName) }
    var badgeId by remember(settings.badgeId) { mutableStateOf(settings.badgeId) }
    var mineSiteName by remember(settings.mineSiteName) { mutableStateOf(settings.mineSiteName) }
    var contactEmail by remember(profile?.contactEmail, userEmail) {
        mutableStateOf(profile?.contactEmail?.ifBlank { userEmail ?: "" } ?: (userEmail ?: ""))
    }
    var phoneNumber by remember(profile?.phoneNumber) { mutableStateOf(profile?.phoneNumber ?: "") }
    var jobTitle by remember(profile?.jobTitle) { mutableStateOf(profile?.jobTitle ?: "") }
    var emergencyContact by remember(profile?.emergencyContact) { mutableStateOf(profile?.emergencyContact ?: "") }
    var defaultShift by remember(settings.defaultShift) { mutableStateOf(settings.defaultShift) }

    var minO2Text by remember(settings.minOxygenPercent) { mutableStateOf(settings.minOxygenPercent.toString()) }
    var maxCh4Text by remember(settings.maxMethanePpm) { mutableStateOf(settings.maxMethanePpm.toString()) }
    var maxCoText by remember(settings.maxCoPpm) { mutableStateOf(settings.maxCoPpm.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Site Profile & Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Account & Mine Site Code
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Account & Mine Site", style = MaterialTheme.typography.titleMedium)
                            RoleBadge(settings.userRole.name)
                        }
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = "Verified account: $userEmail",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isSupervisor) "Site Code (share with workers)" else "Connected Site Code",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    RefCodePill(settings.siteCode.ifBlank { "—" })
                                }
                                if (settings.siteCode.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val siteLabel = settings.mineSiteName.ifBlank { "MineQuard Alter Site" }
                                            ReportFormatter.shareText(
                                                context = context,
                                                subject = "MineQuard Alter Site Code",
                                                body = "Join $siteLabel on MineQuard Alter using Site Code: ${settings.siteCode}",
                                            )
                                        },
                                        modifier = Modifier.testTag("share_site_code_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Share site code",
                                        )
                                    }
                                }
                            }
                        }
                        if (!isSupervisor) {
                            Text(
                                text = "Linked Supervisor: ${uiState.supervisorName.ifBlank { "Site Supervisor" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("settings_linked_supervisor"),
                            )
                        }
                        Text(
                            text = if (isSupervisor) {
                                "Workers who join with this code report all inspections, gas readings, incidents, and shift notes directly to you."
                            } else {
                                "All reports and your contact details are securely shared with your linked Supervisor. Role cannot be changed after registration."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }

                // Supervisor-only Mine Crew Directory
                if (isSupervisor) {
                    SafetyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Crew Directory (${uiState.siteTeam.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                if (onOpenCrew != null) {
                                    OutlinedButton(
                                        onClick = onOpenCrew,
                                        modifier = Modifier.testTag("settings_open_crew_button"),
                                    ) {
                                        Text("Open Roster")
                                    }
                                }
                            }
                            if (uiState.siteTeam.isEmpty()) {
                                Text(
                                    text = "Share your site code so workers can register and appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                uiState.siteTeam.forEachIndexed { idx, member ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = safety.borderSubtle)
                                    }
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = member.displayName.ifBlank { "Unnamed Member" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            RoleBadge(member.role)
                                        }
                                        val meta = listOfNotNull(
                                            member.jobTitle.takeIf { it.isNotBlank() },
                                            member.badgeId.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                                            "${ShiftType.from(member.defaultShift).label} Shift",
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (member.phoneNumber.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Call,
                                                    contentDescription = "Phone",
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(member.phoneNumber, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        if (member.contactEmail.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Email,
                                                    contentDescription = "Email",
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(member.contactEmail, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        if (member.emergencyContact.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Emergency,
                                                    contentDescription = "Emergency contact",
                                                    modifier = Modifier.size(14.dp),
                                                    tint = safety.danger,
                                                )
                                                Text(
                                                    text = "ICE: ${member.emergencyContact}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Appearance
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Display Theme", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Dark mode reduces glare in dim underground headings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val modes = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Profile & Contact Details
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Profile & Contact Info", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = mineSiteName,
                            onValueChange = { if (isSupervisor) mineSiteName = it },
                            readOnly = !isSupervisor,
                            label = { Text("Mine Site Name") },
                            placeholder = { Text("Enter your mine site name") },
                            supportingText = if (!isSupervisor) {
                                { Text("Managed by your Supervisor.") }
                            } else {
                                null
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = inspectorName,
                                onValueChange = { inspectorName = it },
                                label = { Text("Full Name") },
                                placeholder = { Text("Full name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = badgeId,
                                onValueChange = { badgeId = it },
                                label = { Text("Badge / ID") },
                                placeholder = { Text("Optional ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it },
                            label = { Text("Contact Email") },
                            placeholder = { Text("name@example.com") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { phoneNumber = it },
                                label = { Text("Phone Number") },
                                placeholder = { Text("+255 7XX...") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = jobTitle,
                                onValueChange = { jobTitle = it },
                                label = { Text("Job Title") },
                                placeholder = { Text("e.g., Operator") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = emergencyContact,
                            onValueChange = { emergencyContact = it },
                            label = { Text("Emergency Contact (Name & Phone)") },
                            placeholder = { Text("Optional ICE contact") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Default Shift", style = MaterialTheme.typography.labelLarge)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ShiftType.entries.forEachIndexed { idx, s ->
                                SegmentedButton(
                                    selected = defaultShift == s,
                                    onClick = { defaultShift = s },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ShiftType.entries.size),
                                ) {
                                    Text(s.label, maxLines = 1)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onUpdateProfile(
                                    inspectorName,
                                    badgeId,
                                    mineSiteName,
                                    contactEmail,
                                    phoneNumber,
                                    jobTitle,
                                    emergencyContact,
                                    defaultShift,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Profile")
                        }
                    }
                }

                // Gas thresholds
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isSupervisor) "Site Gas Alert Thresholds" else "Gas Alert Thresholds",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (isSupervisor) {
                                "Site-wide gas limits applied to all crew inspections."
                            } else {
                                "Configured by ${uiState.supervisorName.ifBlank { "your Supervisor" }}. Inspections exceeding these limits are flagged Danger / Fail."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = minO2Text,
                                onValueChange = { if (isSupervisor) minO2Text = it },
                                readOnly = !isSupervisor,
                                label = { Text("O₂ Min %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = maxCh4Text,
                                onValueChange = { if (isSupervisor) maxCh4Text = it },
                                readOnly = !isSupervisor,
                                label = { Text("CH₄ Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = maxCoText,
                                onValueChange = { if (isSupervisor) maxCoText = it },
                                readOnly = !isSupervisor,
                                label = { Text("CO Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (isSupervisor) {
                            OutlinedButton(
                                onClick = {
                                    val o2 = minO2Text.toFloatOrNull() ?: settings.minOxygenPercent
                                    val ch4 = maxCh4Text.toIntOrNull() ?: settings.maxMethanePpm
                                    val co = maxCoText.toIntOrNull() ?: settings.maxCoPpm
                                    onUpdateThresholds(o2, ch4, co)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_thresholds_button"),
                            ) {
                                Text("Update Site Gas Thresholds")
                            }
                        }
                    }
                }

                // Exports (PDF + CSV)
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = safety.safe, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Site Records & Exports", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${uiState.zones.size} zones • ${uiState.inspections.size} inspections • ${uiState.incidents.size} incidents • ${uiState.shiftLogs.size} shift notes",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                runCatching {
                                    PdfReportGenerator.exportAndShareFullSitePdf(
                                        context = context,
                                        zones = uiState.zones,
                                        inspections = uiState.inspections,
                                        incidents = uiState.incidents,
                                        logs = uiState.shiftLogs,
                                        settings = settings,
                                    )
                                }.onFailure {
                                    onShowMessage("Could not generate PDF report")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export Full Report (PDF)")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val csv = ReportFormatter.formatFullCsvExport(
                                        zones = uiState.zones,
                                        inspections = uiState.inspections,
                                        incidents = uiState.incidents,
                                        logs = uiState.shiftLogs,
                                        settings = settings,
                                    )
                                    val siteLabel = settings.mineSiteName.ifBlank { "MineQuard Alter" }
                                    PdfReportGenerator.exportAndShareCsv(
                                        context = context,
                                        filename = "MineQuard_Alter_Records.csv",
                                        csvContent = csv,
                                        subject = "MineQuard Alter CSV Export — $siteLabel",
                                    )
                                }.onFailure {
                                    onShowMessage("Could not export CSV file")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export All Records (CSV)")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "MineQuard Alter v1.0",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Underground Safety Inspections & Incident Logging",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
