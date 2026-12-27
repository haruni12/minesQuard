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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.IncidentEntity
import com.example.data.local.InspectionWithItems
import com.example.data.local.ZoneEntity
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmergencyGuideDialog
import com.example.ui.screens.HandoverScreen
import com.example.ui.screens.IncidentDraftPrefill
import com.example.ui.screens.IncidentFormScreen
import com.example.ui.screens.IncidentsScreen
import com.example.ui.screens.InspectionFormScreen
import com.example.ui.screens.InspectionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ZonesScreen
import com.example.ui.theme.MineQuardThemeExtras
import kotlinx.coroutines.flow.SharedFlow

enum class MainTab(
    val label: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW("Overview", "MineQuard Alter", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    INSPECTIONS("Inspect", "Safety Inspections", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    INCIDENTS("Incidents", "Incidents & Hazards", Icons.Filled.ReportProblem, Icons.Outlined.ReportProblem),
    ZONES("Zones", "Underground Zones", Icons.Filled.Layers, Icons.Outlined.Layers),
    HANDOVER("Handover", "Shift Handover", Icons.Filled.Forum, Icons.Outlined.Forum),
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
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

    if (showEmergencyGuide) {
        EmergencyGuideDialog(onDismiss = { showEmergencyGuide = false })
    }

    when (val currentOverlay = overlay) {
        is ActiveOverlay.Settings -> {
            SettingsScreen(
                uiState = uiState,
                onUpdateProfile = viewModel::updateProfile,
                onUpdateThemeMode = viewModel::updateThemeMode,
                onUpdateThresholds = viewModel::updateThresholds,
                onShowMessage = viewModel::emitMessage,
                onBack = { overlay = ActiveOverlay.None },
            )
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
            MainTab.INSPECTIONS -> "Inspect"
            MainTab.INCIDENTS -> "Report"
            MainTab.ZONES -> "Add Zone"
            MainTab.HANDOVER -> "Shift Note"
        }

        val onFabClick: () -> Unit = {
            when (currentTab) {
                MainTab.OVERVIEW -> Unit
                MainTab.INSPECTIONS -> overlay = ActiveOverlay.InspectionForm()
                MainTab.INCIDENTS -> overlay = ActiveOverlay.IncidentForm()
                MainTab.ZONES -> {
                    editingZone = null
                    showNewZoneDialog = true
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
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = currentTab.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showEmergencyGuide = true },
                            modifier = Modifier.testTag("topbar_emergency_guide"),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = "Emergency Safety Guide")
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
                            val badgeCount = badgeFor(tab, uiState.summary)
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
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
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
                            val badgeCount = badgeFor(tab, uiState.summary)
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
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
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
                            selectedId = selectedInspectionId,
                            onSelect = { selectedInspectionId = it },
                            onCreateNew = { overlay = ActiveOverlay.InspectionForm() },
                            onEdit = { overlay = ActiveOverlay.InspectionForm(existing = it) },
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
                            selectedId = selectedIncidentId,
                            onSelect = { selectedIncidentId = it },
                            onCreateNew = { overlay = ActiveOverlay.IncidentForm() },
                            onEdit = { overlay = ActiveOverlay.IncidentForm(existing = it) },
                            onStatusChange = viewModel::updateIncidentStatus,
                            onDelete = { viewModel.deleteIncident(it) },
                        )

                        MainTab.ZONES -> ZonesScreen(
                            zones = uiState.zones,
                            inspections = uiState.inspections,
                            incidents = uiState.incidents,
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
                            onDismissDialog = {
                                showNewZoneDialog = false
                                editingZone = null
                            },
                            onEditZoneRequest = { zone -> editingZone = zone },
                        )

                        MainTab.HANDOVER -> HandoverScreen(
                            logs = uiState.shiftLogs,
                            zones = uiState.zones,
                            settings = uiState.settings,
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

private fun badgeFor(tab: MainTab, summary: DashboardSummary): Int = when (tab) {
    MainTab.INCIDENTS -> summary.openIncidentsCount
    MainTab.HANDOVER -> summary.unacknowledgedLogsCount
    else -> 0
}
