package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.remote.UserAccountDoc
import com.example.ui.AccountGateState
import com.example.ui.DashboardSummary
import com.example.ui.MainTab
import com.example.ui.MineQuardUiState
import com.example.ui.screens.CrewScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HandoverScreen
import com.example.ui.screens.IncidentsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ZonesScreen
import com.example.ui.theme.MineQuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoleDifferentiationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleZones = listOf(
        ZoneEntity(
            id = 1L,
            code = "LVL-3W",
            name = "Level 3 West Drift",
            sector = "Extraction",
            depthMeters = 320,
            activeCrewCount = 12,
            riskLevel = "MEDIUM",
            notes = "Monitor ventilation flow.",
        ),
    )

    private val sampleIncidentUnreviewed = IncidentEntity(
        id = 10L,
        referenceCode = "INC-10",
        title = "Loose hanging wall",
        category = "ROCKFALL",
        severity = IncidentSeverity.HIGH.name,
        status = IncidentStatus.OPEN.name,
        zoneId = 1L,
        zoneName = "Level 3 West Drift",
        depthMeters = 320,
        reportedBy = "Worker Asha",
        description = "Loose slab spotted near drift entrance",
        submittedByRole = UserRole.WORKER.name,
        reviewedBySupervisor = false,
    )

    private val sampleIncidentReviewed = sampleIncidentUnreviewed.copy(
        id = 11L,
        referenceCode = "INC-11",
        reviewedBySupervisor = true,
        supervisorName = "Chief Juma",
        supervisorComment = "Barricade drift until scaled.",
    )

    private val sampleTeam = listOf(
        UserAccountDoc(
            id = "sup-1",
            userId = "sup-1",
            displayName = "Chief Juma",
            role = UserRole.SUPERVISOR.name,
            siteCode = "GOLD01",
            supervisorUid = "sup-1",
            badgeId = "SUP-01",
            jobTitle = "Shift Supervisor",
            defaultShift = ShiftType.MORNING.name,
        ),
        UserAccountDoc(
            id = "wrk-1",
            userId = "wrk-1",
            displayName = "Worker Asha",
            role = UserRole.WORKER.name,
            siteCode = "GOLD01",
            supervisorUid = "sup-1",
            badgeId = "WRK-22",
            jobTitle = "Drill Operator",
            defaultShift = ShiftType.MORNING.name,
        ),
    )

    private fun uiStateFor(role: UserRole) = MineQuardUiState(
        accountState = AccountGateState.Ready(
            sampleTeam.first { it.role == role.name },
        ),
        currentUserId = if (role == UserRole.SUPERVISOR) "sup-1" else "wrk-1",
        supervisorName = "Chief Juma",
        zones = sampleZones,
        incidents = listOf(sampleIncidentReviewed),
        shiftLogs = listOf(
            ShiftLogEntity(
                id = 20L,
                authorName = "Chief Juma",
                role = "Supervisor",
                authorRoleType = UserRole.SUPERVISOR.name,
                shift = ShiftType.MORNING.name,
                zoneName = "All Zones",
                message = "Check O2 sensors before blasting.",
                priority = "URGENT",
                acknowledged = false,
            ),
            ShiftLogEntity(
                id = 21L,
                authorName = "Worker Asha",
                role = "Drill Operator",
                authorRoleType = UserRole.WORKER.name,
                shift = ShiftType.MORNING.name,
                zoneName = "Level 3 West Drift",
                message = "Completed scaling at heading B.",
                priority = "INFO",
                acknowledged = false,
            ),
        ),
        shiftLogAuthorIds = mapOf(20L to "sup-1", 21L to "wrk-1"),
        siteTeam = if (role == UserRole.SUPERVISOR) sampleTeam else emptyList(),
        settings = UserSettings(
            inspectorName = if (role == UserRole.SUPERVISOR) "Chief Juma" else "Worker Asha",
            mineSiteName = "Geita North Pit",
            userRole = role,
            siteCode = "GOLD01",
        ),
        summary = DashboardSummary(
            totalCrewUnderground = 12,
            openIncidentsCount = 1,
            unreviewedIncidentsCount = if (role == UserRole.SUPERVISOR) 1 else 0,
            unacknowledgedLogsCount = 2,
        ),
    )

    @Test
    fun `main tabs expose distinct role labels and titles`() {
        assertNotEquals(
            MainTab.OVERVIEW.labelFor(UserRole.SUPERVISOR),
            MainTab.OVERVIEW.labelFor(UserRole.WORKER),
        )
        assertEquals("Supervisor Command", MainTab.OVERVIEW.titleFor(UserRole.SUPERVISOR))
        assertEquals("Field Operations", MainTab.OVERVIEW.titleFor(UserRole.WORKER))
        assertEquals("Zone Control", MainTab.ZONES.titleFor(UserRole.SUPERVISOR))
        assertEquals("Mine Zones", MainTab.ZONES.titleFor(UserRole.WORKER))
    }

    @Test
    fun `supervisor dashboard renders command inbox and crew button while worker renders shift card`() {
        composeRule.setContent {
            MineQuardTheme {
                DashboardScreen(
                    uiState = uiStateFor(UserRole.SUPERVISOR),
                    onNewInspection = {},
                    onReportIncident = {},
                    onOpenInspections = {},
                    onOpenIncidents = {},
                    onOpenZones = {},
                    onOpenHandover = {},
                    onOpenCrew = {},
                    onSelectInspection = {},
                    onSelectIncident = {},
                    onAcknowledgeLog = {},
                    onOpenEmergencyGuide = {},
                )
            }
        }
        composeRule.onNodeWithTag("supervisor_inbox_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_crew_button").assertIsDisplayed()
        composeRule.onNodeWithTag("worker_shift_card").assertDoesNotExist()
    }

    @Test
    fun `worker dashboard shows worker shift card and hides supervisor command controls`() {
        composeRule.setContent {
            MineQuardTheme {
                DashboardScreen(
                    uiState = uiStateFor(UserRole.WORKER),
                    onNewInspection = {},
                    onReportIncident = {},
                    onOpenInspections = {},
                    onOpenIncidents = {},
                    onOpenZones = {},
                    onOpenHandover = {},
                    onOpenCrew = {},
                    onSelectInspection = {},
                    onSelectIncident = {},
                    onAcknowledgeLog = {},
                    onOpenEmergencyGuide = {},
                )
            }
        }
        composeRule.onNodeWithTag("worker_shift_card").assertIsDisplayed()
        composeRule.onNodeWithTag("supervisor_inbox_card").assertDoesNotExist()
        composeRule.onNodeWithTag("hero_crew_button").assertDoesNotExist()
    }

    @Test
    fun `zones detail hides edit and delete buttons for worker`() {
        composeRule.setContent {
            MineQuardTheme {
                ZonesScreen(
                    zones = sampleZones,
                    inspections = emptyList(),
                    incidents = emptyList(),
                    isCurrentUserSupervisor = false,
                    supervisorName = "Chief Juma",
                    siteCode = "GOLD01",
                    selectedZoneId = 1L,
                    onSelectZone = {},
                    onSaveZone = {},
                    onDeleteZone = {},
                    onInspectZone = {},
                    onReportIncidentInZone = {},
                    onOpenInspection = {},
                    onOpenIncident = {},
                    showEditorFor = null,
                    showNewZoneDialog = false,
                    onNewZoneRequest = {},
                    onDismissDialog = {},
                    onEditZoneRequest = {},
                )
            }
        }
        composeRule.onNodeWithTag("edit_zone_button").assertDoesNotExist()
        composeRule.onNodeWithTag("delete_zone_button").assertDoesNotExist()
    }

    @Test
    fun `incidents detail hides supervisor status controls and edit after review for worker`() {
        composeRule.setContent {
            MineQuardTheme {
                IncidentsScreen(
                    incidents = listOf(sampleIncidentReviewed),
                    settings = uiStateFor(UserRole.WORKER).settings,
                    isCurrentUserSupervisor = false,
                    selectedId = sampleIncidentReviewed.id,
                    onSelect = {},
                    onCreateNew = {},
                    onEdit = {},
                    onStatusChange = { _, _, _ -> },
                    onReviewIncident = { _, _ -> },
                    onDelete = {},
                )
            }
        }
        composeRule.onNodeWithTag("supervisor_status_control_card").assertDoesNotExist()
        composeRule.onNodeWithTag("worker_investigation_progress_card").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_incident_button").assertDoesNotExist()
        composeRule.onNodeWithTag("delete_incident_button").assertDoesNotExist()
    }

    @Test
    fun `handover screen hides edit and delete on supervisor directive for worker`() {
        val state = uiStateFor(UserRole.WORKER)
        composeRule.setContent {
            MineQuardTheme {
                HandoverScreen(
                    logs = state.shiftLogs,
                    zones = state.zones,
                    settings = state.settings,
                    currentUserId = "wrk-1",
                    authorUidsById = state.shiftLogAuthorIds,
                    showAddDialog = false,
                    onDismissAddDialog = {},
                    onAddLog = {},
                    onUpdateLog = {},
                    onToggleAck = {},
                    onDeleteLog = {},
                    onOpenEmergencyGuide = {},
                )
            }
        }
        // Worker cannot edit/delete Supervisor directive (id=20L), but can edit/delete own note (id=21L)
        composeRule.onNodeWithTag("edit_shift_log_20").assertDoesNotExist()
        composeRule.onNodeWithTag("delete_shift_log_20").assertDoesNotExist()
        composeRule.onNodeWithTag("edit_shift_log_21").assertIsDisplayed()
    }

    @Test
    fun `settings hides threshold update button and displays linked supervisor for worker`() {
        val state = uiStateFor(UserRole.WORKER)
        composeRule.setContent {
            MineQuardTheme {
                SettingsScreen(
                    uiState = state,
                    userEmail = "asha@mine.com",
                    onUpdateProfile = { _, _, _, _, _, _, _, _ -> },
                    onUpdateThemeMode = {},
                    onUpdateThresholds = { _, _, _ -> },
                    onOpenCrew = null,
                    onSignOut = {},
                    onShowMessage = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("settings_linked_supervisor").assertIsDisplayed()
        composeRule.onNodeWithTag("update_thresholds_button").assertDoesNotExist()
    }

    @Test
    fun `crew screen renders supervisor and worker members`() {
        composeRule.setContent {
            MineQuardTheme {
                CrewScreen(
                    uiState = uiStateFor(UserRole.SUPERVISOR),
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("crew_site_invite_card").assertIsDisplayed()
        composeRule.onNodeWithText("Chief Juma").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_list").performScrollToNode(hasTestTag("crew_member_wrk-1"))
        composeRule.onNodeWithText("Worker Asha").assertIsDisplayed()
    }
}
