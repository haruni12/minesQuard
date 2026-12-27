package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.IncidentEntity
import com.example.data.local.InspectionWithItems
import com.example.data.local.UserRole
import com.example.data.local.ZoneEntity
import com.example.data.remote.AccountRegistrationDraft
import com.example.ui.components.RoleBadge
import com.example.ui.screens.CrewScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmergencyGuideDialog
import com.example.ui.screens.HandoverScreen
import com.example.ui.screens.IncidentDraftPrefill
import com.example.ui.screens.IncidentFormScreen
import com.example.ui.screens.IncidentsScreen
import com.example.ui.screens.InspectionFormScreen
import com.example.ui.screens.InspectionsScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ZonesScreen
import com.example.ui.theme.MineQuardThemeExtras
import kotlinx.coroutines.flow.SharedFlow

enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW(Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    INSPECTIONS(Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    INCIDENTS(Icons.Filled.ReportProblem, Icons.Outlined.ReportProblem),
    ZONES(Icons.Filled.Layers, Icons.Outlined.Layers),
    HANDOVER(Icons.Filled.Forum, Icons.Outlined.Forum),
    ;

    fun labelFor(role: UserRole): String = when (this) {
        OVERVIEW -> if (role == UserRole.SUPERVISOR) "Command" else "Field"
        INSPECTIONS -> if (role == UserRole.SUPERVISOR) "Reviews" else "Inspect"
        INCIDENTS -> if (role == UserRole.SUPERVISOR) "Incidents" else "Hazards"
        ZONES -> "Zones"
        HANDOVER -> if (role == UserRole.SUPERVISOR) "Briefings" else "Handover"
    }

    fun titleFor(role: UserRole): String = when (this) {
        OVERVIEW -> if (role == UserRole.SUPERVISOR) "Supervisor Command" else "Field Operations"
        INSPECTIONS -> if (role == UserRole.SUPERVISOR) "Crew Inspections" else "My Gas Checks"
        INCIDENTS -> if (role == UserRole.SUPERVISOR) "Incident Dispatch" else "Hazard Reports"
        ZONES -> if (role == UserRole.SUPERVISOR) "Zone Control" else "Mine Zones"
        HANDOVER -> if (role == UserRole.SUPERVISOR) "Crew Briefings" else "Shift Handover"
    }
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
    data object Crew : ActiveOverlay
    data class InspectionForm(
        val existing: InspectionWithItems? = null,
        val preselectedZoneId: Long? = null,
    ) : ActiveOverlay
    data class IncidentForm(
        val existing: IncidentEntity? = null,
        val prefill: IncidentDraftPrefill? = null,
    ) : ActiveOverlay
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineQuardApp(
    uiState: MineQuardUiState,
    events: SharedFlow<String>,
    viewModel: MineQuardViewModel,
    userEmail: String? = null,
    initialDisplayName: String = "",
    pendingDraft: AccountRegistrationDraft? = null,
    onClearPendingDraft: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    var currentTab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }
    var selectedInspectionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedIncidentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedZoneId by rememberSaveable { mutableStateOf<Long?>(null) }

    var overlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }
    var showEmergencyGuide by remember { mutableStateOf(false) }
    var showNewZoneDialog by remember { mutableStateOf(false) }
    var editingZone by remember { mutableStateOf<ZoneEntity?>(null) }
    var showAddShiftLogDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(events) {
        events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val gate = uiState.accountState) {
        AccountGateState.Loading -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Loading your mine site...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            return
        }

        is AccountGateState.Error -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Account load error",
                            tint = MineQuardThemeExtras.safety.danger,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "Could not load your account",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = gate.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { viewModel.retryLoadAccount() },
                            modifier = Modifier.testTag("retry_account_button"),
                        ) {
                            Text("Retry")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("error_sign_out_button"),
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
            return
        }

        AccountGateState.NeedsSetup -> {
            var draftSubmitted by remember(pendingDraft) { mutableStateOf(false) }
            LaunchedEffect(pendingDraft) {
                if (pendingDraft != null && !draftSubmitted) {
                    draftSubmitted = true
                    if (pendingDraft.role == UserRole.SUPERVISOR) {
                        viewModel.createSupervisorAccount(
                            displayName = pendingDraft.displayName,
                            mineSiteName = pendingDraft.mineSiteName,
                            siteCode = pendingDraft.siteCode,
                            badgeId = pendingDraft.badgeId,
                            contactEmail = pendingDraft.contactEmail,
                            phoneNumber = pendingDraft.phoneNumber,
                            jobTitle = pendingDraft.jobTitle,
                            emergencyContact = pendingDraft.emergencyContact,
                            defaultShift = pendingDraft.defaultShift,
                        )
                    } else {
                        viewModel.createWorkerAccount(
                            displayName = pendingDraft.displayName,
                            siteCode = pendingDraft.siteCode,
                            badgeId = pendingDraft.badgeId,
                            contactEmail = pendingDraft.contactEmail,
                            phoneNumber = pendingDraft.phoneNumber,
                            jobTitle = pendingDraft.jobTitle,
                            emergencyContact = pendingDraft.emergencyContact,
                            defaultShift = pendingDraft.defaultShift,
                        )
                    }
                }
            }
            RoleSelectionScreen(
                initialName = uiState.settings.inspectorName.ifBlank { initialDisplayName },
                initialRole = uiState.settings.userRole,
                userEmail = userEmail,
                prefill = pendingDraft,
                isSubmitting = uiState.isSubmittingAccount,
                errorMessage = uiState.accountError,
                onCreateSupervisor = { name, site, code, badge, email, phone, title, ice, shift ->
                    onClearPendingDraft()
                    viewModel.createSupervisorAccount(name, site, code, badge, email, phone, title, ice, shift)
                },
                onCreateWorker = { name, code, badge, email, phone, title, ice, shift ->
                    onClearPendingDraft()
                    viewModel.createWorkerAccount(name, code, badge, email, phone, title, ice, shift)
                },
                onSignOut = onSignOut,
            )
            return
        }

        is AccountGateState.Ready -> {
            LaunchedEffect(pendingDraft) {
                if (pendingDraft != null) onClearPendingDraft()
            }
        }
    }

    val currentRole = uiState.settings.userRole
    val isCurrentUserSupervisor = currentRole == UserRole.SUPERVISOR

    if (showEmergencyGuide) {
        EmergencyGuideDialog(onDismiss = { showEmergencyGuide = false })
    }

    when (val currentOverlay = overlay) {
        is ActiveOverlay.Settings -> {
            SettingsScreen(
                uiState = uiState,
                userEmail = userEmail,
                onUpdateProfile = viewModel::updateProfile,
                onUpdateThemeMode = viewModel::updateThemeMode,
                onUpdateThresholds = viewModel::updateThresholds,
                onOpenCrew = if (isCurrentUserSupervisor) {
                    { overlay = ActiveOverlay.Crew }
                } else {
                    null
                },
                onSignOut = onSignOut,
                onShowMessage = viewModel::emitMessage,
                onBack = { overlay = ActiveOverlay.None },
            )
            return
        }
        is ActiveOverlay.Crew -> {
            if (isCurrentUserSupervisor) {
                CrewScreen(
                    uiState = uiState,
                    onBack = { overlay = ActiveOverlay.None },
                )
            } else {
                overlay = ActiveOverlay.None
            }
            return
        }
        is ActiveOverlay.InspectionForm -> {
            InspectionFormScreen(
                zones = uiState.zones,
                settings = uiState.settings,
                existing = currentOverlay.existing,
                preselectedZoneId = currentOverlay.preselectedZoneId,
                onSave = { entity, items ->
                    viewModel.saveInspection(entity, items) { savedId ->
                        selectedInspectionId = savedId
                        currentTab = MainTab.INSPECTIONS
                        overlay = ActiveOverlay.None
                    }
                },
                onShowMessage = viewModel::emitMessage,
                onCancel = { overlay = ActiveOverlay.None },
            )
            return
        }
        is ActiveOverlay.IncidentForm -> {
            IncidentFormScreen(
                zones = uiState.zones,
                settings = uiState.settings,
                isCurrentUserSupervisor = isCurrentUserSupervisor,
                existing = currentOverlay.existing,
                prefill = currentOverlay.prefill,
                onSave = { incident ->
                    viewModel.saveIncident(incident) { savedId ->
                        selectedIncidentId = savedId
                        currentTab = MainTab.INCIDENTS
                        overlay = ActiveOverlay.None
                    }
                },
                onShowMessage = viewModel::emitMessage,
                onCancel = { overlay = ActiveOverlay.None },
            )
            return
        }
        ActiveOverlay.None -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val fabLabel = when (currentTab) {
            MainTab.OVERVIEW -> null
            MainTab.INSPECTIONS -> if (isCurrentUserSupervisor) "Site Check" else "Gas Check"
            MainTab.INCIDENTS -> if (isCurrentUserSupervisor) "Log Incident" else "Report Hazard"
            MainTab.ZONES -> if (isCurrentUserSupervisor) "Add Zone" else null
            MainTab.HANDOVER -> if (isCurrentUserSupervisor) "Post Briefing" else "Shift Note"
        }

        val onFabClick: () -> Unit = {
            when (currentTab) {
                MainTab.OVERVIEW -> Unit
                MainTab.INSPECTIONS -> overlay = ActiveOverlay.InspectionForm()
                MainTab.INCIDENTS -> overlay = ActiveOverlay.IncidentForm()
                MainTab.ZONES -> {
                    if (isCurrentUserSupervisor) {
                        editingZone = null
                        showNewZoneDialog = true
                    }
                }
                MainTab.HANDOVER -> showAddShiftLogDialog = true
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isCurrentUserSupervisor) {
                                    Icons.Filled.SupervisorAccount
                                } else {
                                    Icons.Filled.Engineering
                                },
                                contentDescription = null,
                                tint = if (isCurrentUserSupervisor) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MineQuardThemeExtras.safety.info
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = currentTab.titleFor(currentRole),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val siteMeta = listOfNotNull(
                                    uiState.settings.siteCode.takeIf { it.isNotBlank() }?.let { "Site $it" },
                                    if (!isCurrentUserSupervisor && uiState.supervisorName.isNotBlank()) {
                                        "Sup: ${uiState.supervisorName}"
                                    } else {
                                        null
                                    },
                                ).joinToString(" • ")
                                if (siteMeta.isNotBlank()) {
                                    Text(
                                        text = siteMeta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        RoleBadge(
                            role = currentRole.name,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("topbar_role_badge"),
                        )
                        if (isCurrentUserSupervisor) {
                            IconButton(
                                onClick = { overlay = ActiveOverlay.Crew },
                                modifier = Modifier.testTag("topbar_crew_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.siteTeam.isNotEmpty()) {
                                            Badge { Text(uiState.siteTeam.size.toString()) }
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = "Crew Roster")
                                }
                            }
                        }
                        IconButton(
                            onClick = { overlay = ActiveOverlay.Settings },
                            modifier = Modifier.testTag("topbar_settings_button"),
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = badgeFor(tab, uiState.summary, currentRole)
                            val label = tab.labelFor(currentRole)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.toString()) }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (fabLabel != null) {
                    if (useNavRail) {
                        ExtendedFloatingActionButton(
                            onClick = onFabClick,
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(fabLabel) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("primary_fab"),
                        )
                    } else {
                        FloatingActionButton(
                            onClick = onFabClick,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("primary_fab"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = fabLabel)
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.size(8.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = badgeFor(tab, uiState.summary, currentRole)
                            val label = tab.labelFor(currentRole)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.toString()) }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(),
                        color = MineQuardThemeExtras.safety.borderSubtle,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        MainTab.OVERVIEW -> DashboardScreen(
                            uiState = uiState,
                            onNewInspection = { overlay = ActiveOverlay.InspectionForm() },
                            onReportIncident = { overlay = ActiveOverlay.IncidentForm() },
                            onOpenInspections = { currentTab = MainTab.INSPECTIONS },
                            onOpenIncidents = { currentTab = MainTab.INCIDENTS },
                            onOpenZones = { currentTab = MainTab.ZONES },
                            onOpenHandover = { currentTab = MainTab.HANDOVER },
                            onOpenCrew = {
                                if (isCurrentUserSupervisor) overlay = ActiveOverlay.Crew
                            },
                            onSelectInspection = { id ->
                                selectedInspectionId = id
                                currentTab = MainTab.INSPECTIONS
                            },
                            onSelectIncident = { id ->
                                selectedIncidentId = id
                                currentTab = MainTab.INCIDENTS
                            },
                            onAcknowledgeLog = viewModel::toggleShiftLogAcknowledged,
                            onOpenEmergencyGuide = { showEmergencyGuide = true },
                        )

                        MainTab.INSPECTIONS -> InspectionsScreen(
                            inspections = uiState.inspections,
                            settings = uiState.settings,
                            isCurrentUserSupervisor = isCurrentUserSupervisor,
                            selectedId = selectedInspectionId,
                            onSelect = { selectedInspectionId = it },
                            onCreateNew = { overlay = ActiveOverlay.InspectionForm() },
                            onEdit = { overlay = ActiveOverlay.InspectionForm(existing = it) },
                            onReviewInspection = viewModel::markInspectionReviewed,
                            onDelete = { viewModel.deleteInspection(it) },
                            onEscalateFailedItem = { zoneId, zoneName, title, detail ->
                                overlay = ActiveOverlay.IncidentForm(
                                    prefill = IncidentDraftPrefill(
                                        zoneId = zoneId,
                                        zoneName = zoneName,
                                        title = title,
                                        description = detail,
                                    ),
                                )
                            },
                        )

                        MainTab.INCIDENTS -> IncidentsScreen(
                            incidents = uiState.incidents,
                            settings = uiState.settings,
                            isCurrentUserSupervisor = isCurrentUserSupervisor,
                            selectedId = selectedIncidentId,
                            onSelect = { selectedIncidentId = it },
                            onCreateNew = { overlay = ActiveOverlay.IncidentForm() },
                            onEdit = { overlay = ActiveOverlay.IncidentForm(existing = it) },
                            onStatusChange = viewModel::updateIncidentStatus,
                            onReviewIncident = viewModel::markIncidentReviewed,
                            onDelete = { viewModel.deleteIncident(it) },
                        )

                        MainTab.ZONES -> ZonesScreen(
                            zones = uiState.zones,
                            inspections = uiState.inspections,
                            incidents = uiState.incidents,
                            isCurrentUserSupervisor = isCurrentUserSupervisor,
                            supervisorName = uiState.supervisorName,
                            siteCode = uiState.settings.siteCode,
                            selectedZoneId = selectedZoneId,
                            onSelectZone = { selectedZoneId = it },
                            onSaveZone = viewModel::saveZone,
                            onDeleteZone = viewModel::deleteZone,
                            onInspectZone = { zoneId ->
                                overlay = ActiveOverlay.InspectionForm(preselectedZoneId = zoneId)
                            },
                            onReportIncidentInZone = { zone ->
                                overlay = ActiveOverlay.IncidentForm(
                                    prefill = IncidentDraftPrefill(
                                        zoneId = zone.id,
                                        zoneName = zone.name,
                                    ),
                                )
                            },
                            onOpenInspection = { id ->
                                selectedInspectionId = id
                                currentTab = MainTab.INSPECTIONS
                            },
                            onOpenIncident = { id ->
                                selectedIncidentId = id
                                currentTab = MainTab.INCIDENTS
                            },
                            showEditorFor = editingZone,
                            showNewZoneDialog = showNewZoneDialog,
                            onNewZoneRequest = {
                                if (isCurrentUserSupervisor) {
                                    editingZone = null
                                    showNewZoneDialog = true
                                }
                            },
                            onDismissDialog = {
                                showNewZoneDialog = false
                                editingZone = null
                            },
                            onEditZoneRequest = { zone ->
                                if (isCurrentUserSupervisor) editingZone = zone
                            },
                        )

                        MainTab.HANDOVER -> HandoverScreen(
                            logs = uiState.shiftLogs,
                            zones = uiState.zones,
                            settings = uiState.settings,
                            currentUserId = uiState.currentUserId,
                            authorUidsById = uiState.shiftLogAuthorIds,
                            showAddDialog = showAddShiftLogDialog,
                            onDismissAddDialog = { showAddShiftLogDialog = false },
                            onAddLog = viewModel::addShiftLog,
                            onUpdateLog = viewModel::updateShiftLog,
                            onToggleAck = viewModel::toggleShiftLogAcknowledged,
                            onDeleteLog = viewModel::deleteShiftLog,
                            onOpenEmergencyGuide = { showEmergencyGuide = true },
                        )
                    }
                }
            }
        }
    }
}

private fun badgeFor(tab: MainTab, summary: DashboardSummary, role: UserRole): Int = when (tab) {
    MainTab.INSPECTIONS -> if (role == UserRole.SUPERVISOR) summary.unreviewedInspectionsCount else 0
    MainTab.INCIDENTS -> if (role == UserRole.SUPERVISOR) summary.unreviewedIncidentsCount else summary.openIncidentsCount
    MainTab.HANDOVER -> summary.unacknowledgedLogsCount
    else -> 0
}
