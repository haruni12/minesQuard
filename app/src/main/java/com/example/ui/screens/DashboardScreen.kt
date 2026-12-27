package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.ShiftLogEntity
import com.example.data.local.UserRole
import com.example.data.util.ReportFormatter
import com.example.ui.MineQuardUiState
import com.example.ui.MineSafetyState
import com.example.ui.components.GasGaugesRow
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.InspectionStatusBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.RefCodePill
import com.example.ui.components.ReviewStatusPill
import com.example.ui.components.SafetyCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.incidentCategoryIcon
import com.example.ui.theme.MineQuardThemeExtras
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: MineQuardUiState,
    onNewInspection: () -> Unit,
    onReportIncident: () -> Unit,
    onOpenInspections: () -> Unit,
    onOpenIncidents: () -> Unit,
    onOpenZones: () -> Unit,
    onOpenHandover: () -> Unit,
    onOpenCrew: () -> Unit,
    onSelectInspection: (Long) -> Unit,
    onSelectIncident: (Long) -> Unit,
    onAcknowledgeLog: (ShiftLogEntity) -> Unit,
    onOpenEmergencyGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.summary
    val safety = MineQuardThemeExtras.safety
    val isSupervisor = uiState.settings.userRole == UserRole.SUPERVISOR
    val latestFeedbackComment = uiState.incidents.firstOrNull {
        it.reviewedBySupervisor && it.supervisorComment.isNotBlank()
    }?.supervisorComment ?: uiState.inspections.firstOrNull {
        it.inspection.reviewedBySupervisor && it.inspection.supervisorComment.isNotBlank()
    }?.inspection?.supervisorComment

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroBannerCard(
                    mineSiteName = uiState.settings.mineSiteName,
                    siteCode = uiState.settings.siteCode,
                    inspectorName = uiState.settings.inspectorName,
                    supervisorName = uiState.supervisorName,
                    userRole = uiState.settings.userRole,
                    defaultShift = uiState.settings.defaultShift.label,
                    totalCrew = summary.totalCrewUnderground,
                    registeredCrewCount = uiState.siteTeam.size,
                    onNewInspection = onNewInspection,
                    onReportIncident = onReportIncident,
                    onOpenCrew = onOpenCrew,
                    isWide = isWide,
                )
            }

            item {
                MineStatusBanner(
                    state = summary.overallMineStatus,
                    onOpenEmergencyGuide = onOpenEmergencyGuide,
                )
            }

            item {
                if (isSupervisor) {
                    SupervisorInboxCard(
                        siteCode = uiState.settings.siteCode,
                        crewCount = uiState.siteTeam.size,
                        unreviewedInspections = summary.unreviewedInspectionsCount,
                        unreviewedIncidents = summary.unreviewedIncidentsCount,
                        unackedLogs = summary.unacknowledgedLogsCount,
                        onOpenInspections = onOpenInspections,
                        onOpenIncidents = onOpenIncidents,
                        onOpenHandover = onOpenHandover,
                        onOpenCrew = onOpenCrew,
                    )
                } else {
                    WorkerShiftCard(
                        supervisorName = uiState.supervisorName,
                        siteCode = uiState.settings.siteCode,
                        pendingReviewCount = summary.pendingWorkerReportsCount,
                        reviewedCount = uiState.inspections.count { it.inspection.reviewedBySupervisor } +
                            uiState.incidents.count { it.reviewedBySupervisor },
                        latestSupervisorComment = latestFeedbackComment,
                        onOpenInspections = onOpenInspections,
                        onOpenHandover = onOpenHandover,
                    )
                }
            }

            if (summary.urgentUnackedLog != null) {
                item {
                    AnimatedVisibility(visible = true) {
                        UrgentHandoverCard(
                            log = summary.urgentUnackedLog,
                            onAcknowledge = { onAcknowledgeLog(summary.urgentUnackedLog) },
                            onViewAll = onOpenHandover,
                        )
                    }
                }
            }

            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KpiGrid(
                                isSupervisor = isSupervisor,
                                openIncidents = summary.openIncidentsCount,
                                criticalOpen = summary.criticalOpenCount,
                                inspectionsToday = summary.inspectionsTodayCount,
                                activeZones = summary.totalZonesCount,
                                onOpenIncidents = onOpenIncidents,
                                onOpenInspections = onOpenInspections,
                                onOpenZones = onOpenZones,
                            )
                        }
                        Box(modifier = Modifier.weight(1.1f)) {
                            AtmosphericSnapshotCard(
                                latest = summary.latestAirReading,
                                minO2 = uiState.settings.minOxygenPercent,
                                maxCh4 = uiState.settings.maxMethanePpm,
                                maxCo = uiState.settings.maxCoPpm,
                                onInspectNow = onNewInspection,
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionHeader(
                                title = if (isSupervisor) "Site Incident Queue" else "My Reported Hazards",
                                actionLabel = "See all",
                                onAction = onOpenIncidents,
                            )
                            uiState.incidents.take(3).forEach { incident ->
                                CompactIncidentRow(incident, onClick = { onSelectIncident(incident.id) })
                            }
                            if (uiState.incidents.isEmpty()) {
                                EmptyInlineHint(
                                    if (isSupervisor) "No crew incidents logged on this site." else "No underground hazards reported by you yet.",
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionHeader(
                                title = if (isSupervisor) "Recent Crew Checks" else "My Recent Checks",
                                actionLabel = "See all",
                                onAction = onOpenInspections,
                            )
                            uiState.inspections.take(3).forEach { data ->
                                CompactInspectionRow(data, onClick = { onSelectInspection(data.inspection.id) })
                            }
                            if (uiState.inspections.isEmpty()) {
                                EmptyInlineHint(
                                    if (isSupervisor) "No crew inspections logged yet." else "No safety inspections logged by you yet.",
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    KpiGrid(
                        isSupervisor = isSupervisor,
                        openIncidents = summary.openIncidentsCount,
                        criticalOpen = summary.criticalOpenCount,
                        inspectionsToday = summary.inspectionsTodayCount,
                        activeZones = summary.totalZonesCount,
                        onOpenIncidents = onOpenIncidents,
                        onOpenInspections = onOpenInspections,
                        onOpenZones = onOpenZones,
                    )
                }

                item {
                    AtmosphericSnapshotCard(
                        latest = summary.latestAirReading,
                        minO2 = uiState.settings.minOxygenPercent,
                        maxCh4 = uiState.settings.maxMethanePpm,
                        maxCo = uiState.settings.maxCoPpm,
                        onInspectNow = onNewInspection,
                    )
                }

                item {
                    SectionHeader(
                        title = if (isSupervisor) "Site Incident Queue" else "My Reported Hazards",
                        actionLabel = "View all",
                        onAction = onOpenIncidents,
                    )
                }
                if (uiState.incidents.isEmpty()) {
                    item {
                        EmptyInlineHint(
                            if (isSupervisor) "No crew incidents reported yet." else "No underground hazards reported by you yet.",
                        )
                    }
                } else {
                    items(count = minOf(3, uiState.incidents.size)) { idx ->
                        val incident = uiState.incidents[idx]
                        CompactIncidentRow(incident, onClick = { onSelectIncident(incident.id) })
                    }
                }

                item {
                    SectionHeader(
                        title = if (isSupervisor) "Recent Crew Checks" else "My Recent Checks",
                        actionLabel = "View all",
                        onAction = onOpenInspections,
                    )
                }
                if (uiState.inspections.isEmpty()) {
                    item { EmptyInlineHint("Start a safety inspection to track gas & ground conditions.") }
                } else {
                    items(count = minOf(3, uiState.inspections.size)) { idx ->
                        val data = uiState.inspections[idx]
                        CompactInspectionRow(data, onClick = { onSelectInspection(data.inspection.id) })
                    }
                }
            }

            // Bottom spacing for navigation bar / FAB comfort
            item {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = safety.safe,
                    )
                    Spacer(Modifier.width(6.dp))
                    val siteTag = uiState.settings.siteCode.ifBlank { "Site" }
                    Text(
                        text = "$siteTag • ${uiState.zones.size} zones • ${uiState.inspections.size} checks • ${uiState.incidents.size} incidents",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    mineSiteName: String,
    siteCode: String,
    inspectorName: String,
    supervisorName: String,
    userRole: UserRole,
    defaultShift: String,
    totalCrew: Int,
    registeredCrewCount: Int,
    onNewInspection: () -> Unit,
    onReportIncident: () -> Unit,
    onOpenCrew: () -> Unit,
    isWide: Boolean,
) {
    val isSupervisor = userRole == UserRole.SUPERVISOR
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mine_hero_1798364351023)
    } else {
        null
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF0F172A),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isWide) 202.dp else 224.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_mine_hero_1798364351023,
                contentDescription = "Underground mine tunnel hero illustration",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xAA0B111B),
                                Color(0xCC0B111B),
                                Color(0xF00B111B),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(
                        text = if (isSupervisor) "Supervisor Command" else "Field Worker",
                        contentColor = if (isSupervisor) Color(0xFFFEF3C7) else Color(0xFFBAE6FD),
                        containerColor = if (isSupervisor) Color(0x66B45309) else Color(0x660369A1),
                        icon = if (isSupervisor) Icons.Filled.SupervisorAccount else Icons.Filled.Engineering,
                    )
                    Surface(
                        color = Color(0x661E293B),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isSupervisor) {
                                    "$registeredCrewCount crew • $totalCrew active"
                                } else {
                                    if (siteCode.isNotBlank()) "Site $siteCode" else "$totalCrew underground"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC),
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = mineSiteName.ifBlank { "MineQuard Alter" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isSupervisor) {
                            val namePart = inspectorName.ifBlank { "Site Supervisor" }
                            "$namePart • $defaultShift Shift • Site ${siteCode.ifBlank { "—" }}"
                        } else {
                            val supLabel = supervisorName.ifBlank { "Site Supervisor" }
                            "${inspectorName.ifBlank { "Worker" }} • Reporting to $supLabel"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isSupervisor) {
                        Button(
                            onClick = onOpenCrew,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_crew_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF0F172A),
                            ),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Crew ($registeredCrewCount)", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = onNewInspection,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_new_inspection_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0x3338BDF8),
                                contentColor = Color(0xFFE0F2FE),
                            ),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Filled.AddModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Site Check", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onNewInspection,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_new_inspection_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF0F172A),
                            ),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Filled.AddModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Gas Check", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = onReportIncident,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_report_incident_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0x33EF4444),
                                contentColor = Color(0xFFFECACA),
                            ),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Report Hazard", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MineStatusBanner(
    state: MineSafetyState,
    onOpenEmergencyGuide: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    val (fg, bg, icon) = when (state) {
        MineSafetyState.SAFE -> Triple(safety.safe, safety.safeContainer, Icons.Filled.CheckCircle)
        MineSafetyState.CAUTION -> Triple(safety.caution, safety.cautionContainer, Icons.Filled.Warning)
        MineSafetyState.CRITICAL -> Triple(safety.danger, safety.dangerContainer, Icons.Filled.Error)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
            }
            OutlinedButton(
                onClick = onOpenEmergencyGuide,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("emergency_guide_button"),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Guide", color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SupervisorInboxCard(
    siteCode: String,
    crewCount: Int,
    unreviewedInspections: Int,
    unreviewedIncidents: Int,
    unackedLogs: Int,
    onOpenInspections: () -> Unit,
    onOpenIncidents: () -> Unit,
    onOpenHandover: () -> Unit,
    onOpenCrew: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    val totalPending = unreviewedInspections + unreviewedIncidents + unackedLogs
    SafetyCard(
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        modifier = Modifier.testTag("supervisor_inbox_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupervisorAccount,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Supervisor Command Inbox",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (siteCode.isNotBlank()) {
                    RefCodePill(siteCode)
                }
            }
            Text(
                text = if (totalPending > 0) {
                    "$totalPending crew submissions awaiting your sign-off and feedback."
                } else {
                    "All crew submissions reviewed. Manage your roster ($crewCount) or post a shift briefing."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (unreviewedInspections > 0) {
                    FilledTonalButton(
                        onClick = onOpenInspections,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_inspections_button"),
                    ) {
                        Text("$unreviewedInspections Checks", maxLines = 1)
                    }
                }
                if (unreviewedIncidents > 0) {
                    FilledTonalButton(
                        onClick = onOpenIncidents,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = safety.cautionContainer,
                            contentColor = safety.caution,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_incidents_button"),
                    ) {
                        Text("$unreviewedIncidents Incidents", maxLines = 1)
                    }
                }
                if (unackedLogs > 0) {
                    FilledTonalButton(
                        onClick = onOpenHandover,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_handover_button"),
                    ) {
                        Text("$unackedLogs Notes", maxLines = 1)
                    }
                }
                if (totalPending == 0) {
                    FilledTonalButton(
                        onClick = onOpenCrew,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_crew_button"),
                    ) {
                        Text("Crew Roster ($crewCount)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenHandover,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_briefing_button"),
                    ) {
                        Text("Post Briefing", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkerShiftCard(
    supervisorName: String,
    siteCode: String,
    pendingReviewCount: Int,
    reviewedCount: Int,
    latestSupervisorComment: String?,
    onOpenInspections: () -> Unit,
    onOpenHandover: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    SafetyCard(
        borderColor = safety.info.copy(alpha = 0.45f),
        containerColor = safety.infoContainer.copy(alpha = 0.35f),
        modifier = Modifier.testTag("worker_shift_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Engineering,
                        contentDescription = null,
                        tint = safety.info,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Field Worker Assignment",
                        style = MaterialTheme.typography.titleSmall,
                        color = safety.info,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (siteCode.isNotBlank()) {
                    RefCodePill(siteCode)
                }
            }
            Text(
                text = "Supervisor: ${supervisorName.ifBlank { "Site Supervisor" }} • $pendingReviewCount awaiting review • $reviewedCount signed off",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!latestSupervisorComment.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Latest Supervisor note: \"$latestSupervisorComment\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenInspections,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("worker_my_checks_button"),
                ) {
                    Text("My Checks ($reviewedCount/${reviewedCount + pendingReviewCount})", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenHandover,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("worker_briefings_button"),
                ) {
                    Text("Shift Briefings", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun UrgentHandoverCard(
    log: ShiftLogEntity,
    onAcknowledge: () -> Unit,
    onViewAll: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    SafetyCard(
        borderColor = safety.danger.copy(alpha = 0.45f),
        containerColor = MaterialTheme.colorScheme.surface,
        onClick = onViewAll,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = safety.danger,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Shift Handover Alert",
                        style = MaterialTheme.typography.titleSmall,
                        color = safety.danger,
                    )
                }
                PriorityBadge(log.priority)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = log.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${log.authorName} • ${log.zoneName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = onAcknowledge,
                    modifier = Modifier.testTag("ack_urgent_log_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Acknowledge")
                }
            }
        }
    }
}

@Composable
private fun KpiGrid(
    isSupervisor: Boolean,
    openIncidents: Int,
    criticalOpen: Int,
    inspectionsToday: Int,
    activeZones: Int,
    onOpenIncidents: () -> Unit,
    onOpenInspections: () -> Unit,
    onOpenZones: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KpiStatCard(
                label = if (isSupervisor) "Site Open Incidents" else "My Open Hazards",
                value = openIncidents.toString(),
                accentColor = if (openIncidents > 0) safety.caution else safety.safe,
                icon = Icons.Filled.ReportProblem,
                onClick = onOpenIncidents,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_open_incidents"),
            )
            KpiStatCard(
                label = if (isSupervisor) "Critical Site Risks" else "My Critical Hazards",
                value = criticalOpen.toString(),
                accentColor = if (criticalOpen > 0) safety.danger else safety.safe,
                icon = Icons.Filled.Error,
                onClick = onOpenIncidents,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_critical_hazards"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KpiStatCard(
                label = if (isSupervisor) "Site Checks (24h)" else "My Checks (24h)",
                value = inspectionsToday.toString(),
                accentColor = safety.info,
                icon = Icons.AutoMirrored.Filled.Assignment,
                onClick = onOpenInspections,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_inspections_today"),
            )
            KpiStatCard(
                label = if (isSupervisor) "Managed Zones" else "Site Zones",
                value = activeZones.toString(),
                accentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Filled.Layers,
                onClick = onOpenZones,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_active_zones"),
            )
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SafetyCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun AtmosphericSnapshotCard(
    latest: com.example.data.local.InspectionEntity?,
    minO2: Float,
    maxCh4: Int,
    maxCo: Int,
    onInspectNow: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    SafetyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Underground Air Snapshot",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = latest?.let { "${it.zoneName} • ${ReportFormatter.formatRelativeTime(it.createdAt)}" }
                            ?: "No gas readings recorded yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (latest != null) {
                    InspectionStatusBadge(latest.overallStatus)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (latest == null) {
                OutlinedButton(onClick = onInspectNow, modifier = Modifier.fillMaxWidth()) {
                    Text("Record First Gas Check")
                }
            } else {
                GasGaugesRow(
                    oxygenPercent = latest.oxygenPercent,
                    methanePpm = latest.methanePpm,
                    coPpm = latest.coPpm,
                    temperatureC = latest.temperatureC,
                    humidityPercent = latest.humidityPercent,
                    minOxygenPercent = minO2,
                    maxMethanePpm = maxCh4,
                    maxCoPpm = maxCo,
                    showThresholds = false,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactIncidentRow(incident: IncidentEntity, onClick: () -> Unit) {
    val safety = MineQuardThemeExtras.safety
    val iconColor = when (incident.severity) {
        "CRITICAL" -> safety.danger
        "HIGH" -> MaterialTheme.colorScheme.primary
        "MEDIUM" -> safety.caution
        else -> safety.info
    }
    SafetyCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = incidentCategoryIcon(incident.category),
                    contentDescription = incident.category,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = incident.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${incident.zoneName} • ${ReportFormatter.formatRelativeTime(incident.reportedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SeverityBadge(incident.severity)
                    IncidentStatusBadge(incident.status)
                    ReviewStatusPill(incident.reviewedBySupervisor)
                }
            }
        }
    }
}

@Composable
private fun CompactInspectionRow(data: InspectionWithItems, onClick: () -> Unit) {
    val i = data.inspection
    SafetyCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RefCodePill(i.referenceCode)
                    Text(
                        text = i.zoneName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "O₂ ${String.format(Locale.US, "%.1f", i.oxygenPercent)}% • CH₄ ${i.methanePpm}ppm • ${data.passedCount}/${data.applicableCount} pass",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReviewStatusPill(i.reviewedBySupervisor)
                    Text(
                        text = "${i.inspectorName} • ${ReportFormatter.formatRelativeTime(i.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            InspectionStatusBadge(i.overallStatus)
        }
    }
}

@Composable
private fun EmptyInlineHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
        )
    }
}
