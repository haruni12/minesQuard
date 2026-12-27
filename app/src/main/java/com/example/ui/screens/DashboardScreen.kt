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
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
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
    onSelectInspection: (Long) -> Unit,
    onSelectIncident: (Long) -> Unit,
    onAcknowledgeLog: (ShiftLogEntity) -> Unit,
    onOpenEmergencyGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.summary
    val safety = MineQuardThemeExtras.safety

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
                    inspectorName = uiState.settings.inspectorName,
                    userRole = uiState.settings.userRole,
                    defaultShift = uiState.settings.defaultShift.label,
                    totalCrew = summary.totalCrewUnderground,
                    onNewInspection = onNewInspection,
                    onReportIncident = onReportIncident,
                    isWide = isWide,
                )
            }

            item {
                MineStatusBanner(
                    state = summary.overallMineStatus,
                    onOpenEmergencyGuide = onOpenEmergencyGuide,
                )
            }

            if (uiState.settings.userRole == UserRole.SUPERVISOR &&
                (summary.pendingWorkerReportsCount > 0 || summary.unacknowledgedLogsCount > 0)
            ) {
                item {
                    SupervisorInboxCard(
                        unreviewedInspections = summary.unreviewedInspectionsCount,
                        unreviewedIncidents = summary.unreviewedIncidentsCount,
                        unackedLogs = summary.unacknowledgedLogsCount,
                        onOpenInspections = onOpenInspections,
                        onOpenIncidents = onOpenIncidents,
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
                            SectionHeader("Recent Incidents", "See all", onOpenIncidents)
                            uiState.incidents.take(3).forEach { incident ->
                                CompactIncidentRow(incident, onClick = { onSelectIncident(incident.id) })
                            }
                            if (uiState.incidents.isEmpty()) {
                                EmptyInlineHint("No incidents logged yet.")
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionHeader("Recent Inspections", "See all", onOpenInspections)
                            uiState.inspections.take(3).forEach { data ->
                                CompactInspectionRow(data, onClick = { onSelectInspection(data.inspection.id) })
                            }
                            if (uiState.inspections.isEmpty()) {
                                EmptyInlineHint("No safety inspections logged yet.")
                            }
                        }
                    }
                }
            } else {
                item {
                    KpiGrid(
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
                    SectionHeader("Recent Incidents", "View all", onOpenIncidents)
                }
                if (uiState.incidents.isEmpty()) {
                    item { EmptyInlineHint("No underground incidents reported yet.") }
                } else {
                    items(count = minOf(3, uiState.incidents.size)) { idx ->
                        val incident = uiState.incidents[idx]
                        CompactIncidentRow(incident, onClick = { onSelectIncident(incident.id) })
                    }
                }

                item {
                    SectionHeader("Recent Inspections", "View all", onOpenInspections)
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
                        imageVector = Icons.Filled.OfflinePin,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = safety.safe,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${uiState.zones.size} zones • ${uiState.inspections.size} inspections • ${uiState.incidents.size} incidents stored locally",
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
    inspectorName: String,
    userRole: UserRole,
    defaultShift: String,
    totalCrew: Int,
    onNewInspection: () -> Unit,
    onReportIncident: () -> Unit,
    isWide: Boolean,
) {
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
                .height(if (isWide) 196.dp else 218.dp),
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
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                                text = "$totalCrew underground",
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
                        text = if (inspectorName.isNotBlank()) {
                            "$defaultShift Shift • ${userRole.label} • $inspectorName"
                        } else {
                            "$defaultShift Shift • ${userRole.label}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                        Text("Inspect", maxLines = 1, fontWeight = FontWeight.Bold)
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
                        Text("Incident", maxLines = 1, fontWeight = FontWeight.Bold)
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
    unreviewedInspections: Int,
    unreviewedIncidents: Int,
    unackedLogs: Int,
    onOpenInspections: () -> Unit,
    onOpenIncidents: () -> Unit,
    onOpenHandover: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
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
                    text = "Supervisor Inbox",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Underground updates waiting for your review and feedback.",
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
                label = "Open Incidents",
                value = openIncidents.toString(),
                accentColor = if (openIncidents > 0) safety.caution else safety.safe,
                icon = Icons.Filled.ReportProblem,
                onClick = onOpenIncidents,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_open_incidents"),
            )
            KpiStatCard(
                label = "Critical Hazards",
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
                label = "Checks (24h)",
                value = inspectionsToday.toString(),
                accentColor = safety.info,
                icon = Icons.AutoMirrored.Filled.Assignment,
                onClick = onOpenInspections,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_inspections_today"),
            )
            KpiStatCard(
                label = "Active Zones",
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
