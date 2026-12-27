package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.IncidentCategory
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.UserSettings
import com.example.data.util.PdfReportGenerator
import com.example.data.util.ReportFormatter
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DetailActionToolbar
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.OfflineEmptyState
import com.example.ui.components.PhotoEvidenceDisplayCard
import com.example.ui.components.RefCodePill
import com.example.ui.components.ReviewStatusPill
import com.example.ui.components.SafetyCard
import com.example.ui.components.SeverityBadge
import com.example.ui.components.SupervisorReviewCard
import com.example.ui.components.incidentCategoryIcon
import com.example.ui.theme.MineQuardThemeExtras

@Composable
fun IncidentsScreen(
    incidents: List<IncidentEntity>,
    settings: UserSettings,
    isCurrentUserSupervisor: Boolean,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (IncidentEntity) -> Unit,
    onStatusChange: (IncidentEntity, IncidentStatus, String) -> Unit,
    onReviewIncident: (IncidentEntity, String) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<IncidentStatus?>(null) }
    var severityFilter by remember { mutableStateOf<IncidentSeverity?>(null) }
    var onlyPendingReview by remember { mutableStateOf(false) }

    val filtered = remember(incidents, query, statusFilter, severityFilter, onlyPendingReview) {
        incidents.filter { inc ->
            val matchesStatus = statusFilter == null || inc.status == statusFilter?.name
            val matchesSeverity = severityFilter == null || inc.severity == severityFilter?.name
            val matchesReview = !onlyPendingReview || !inc.reviewedBySupervisor
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inc.title.lowercase().contains(q) ||
                inc.referenceCode.lowercase().contains(q) ||
                inc.zoneName.lowercase().contains(q) ||
                inc.description.lowercase().contains(q)
            matchesStatus && matchesSeverity && matchesReview && matchesQuery
        }
    }

    val selected = remember(incidents, selectedId) {
        incidents.find { it.id == selectedId }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 720.dp

        if (!isTwoPane && selected != null) {
            BackHandler { onSelect(null) }
            IncidentDetailPane(
                incident = selected,
                settings = settings,
                isCurrentUserSupervisor = isCurrentUserSupervisor,
                showBackButton = true,
                onBack = { onSelect(null) },
                onEdit = { onEdit(selected) },
                onStatusChange = { status, note -> onStatusChange(selected, status, note) },
                onReview = { comment -> onReviewIncident(selected, comment) },
                onDelete = {
                    onDelete(selected.id)
                    onSelect(null)
                },
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(if (isTwoPane) 0.44f else 1f)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search incidents, zones, ref code") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("incidents_search_input"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = statusFilter == null && severityFilter == null && !onlyPendingReview,
                                onClick = {
                                    statusFilter = null
                                    severityFilter = null
                                    onlyPendingReview = false
                                },
                                label = { Text("All (${incidents.size})") },
                            )
                            val unreviewedCount = incidents.count { !it.reviewedBySupervisor }
                            if (isCurrentUserSupervisor || unreviewedCount > 0) {
                                FilterChip(
                                    selected = onlyPendingReview,
                                    onClick = { onlyPendingReview = !onlyPendingReview },
                                    label = {
                                        Text(
                                            if (isCurrentUserSupervisor) {
                                                "Pending Review ($unreviewedCount)"
                                            } else {
                                                "Awaiting Sign-off ($unreviewedCount)"
                                            },
                                        )
                                    },
                                )
                            }
                            IncidentStatus.entries.forEach { st ->
                                val c = incidents.count { it.status == st.name }
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = if (statusFilter == st) null else st },
                                    label = { Text("${st.label} ($c)") },
                                )
                            }
                            IncidentSeverity.entries.forEach { sev ->
                                FilterChip(
                                    selected = severityFilter == sev,
                                    onClick = { severityFilter = if (severityFilter == sev) null else sev },
                                    label = { Text(sev.label) },
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        OfflineEmptyState(
                            title = if (incidents.isEmpty()) "No Incidents Logged" else "No Matches Found",
                            subtitle = if (incidents.isEmpty()) {
                                "Stay safe! Report underground hazards, rockfalls, gas spikes, or equipment faults here."
                            } else {
                                "Try resetting your filters or search query."
                            },
                            actionLabel = if (incidents.isEmpty()) "Report Incident" else null,
                            onAction = if (incidents.isEmpty()) onCreateNew else null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filtered, key = { it.id }) { inc ->
                                IncidentListCard(
                                    incident = inc,
                                    selected = isTwoPane && inc.id == selectedId,
                                    onClick = { onSelect(inc.id) },
                                )
                            }
                        }
                    }
                }

                if (isTwoPane) {
                    HorizontalDivider(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(),
                        color = MineQuardThemeExtras.safety.borderSubtle,
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                    ) {
                        val toShow = selected ?: filtered.firstOrNull()
                        if (toShow != null) {
                            IncidentDetailPane(
                                incident = toShow,
                                settings = settings,
                                isCurrentUserSupervisor = isCurrentUserSupervisor,
                                showBackButton = false,
                                onBack = {},
                                onEdit = { onEdit(toShow) },
                                onStatusChange = { status, note -> onStatusChange(toShow, status, note) },
                                onReview = { comment -> onReviewIncident(toShow, comment) },
                                onDelete = {
                                    onDelete(toShow.id)
                                    onSelect(null)
                                },
                            )
                        } else {
                            OfflineEmptyState(
                                title = "Select an Incident",
                                subtitle = "View hazard details, update investigation status, or share reports.",
                                actionLabel = "Report Incident",
                                onAction = onCreateNew,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IncidentListCard(
    incident: IncidentEntity,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    val accent = when (IncidentSeverity.from(incident.severity)) {
        IncidentSeverity.CRITICAL -> safety.danger
        IncidentSeverity.HIGH -> MaterialTheme.colorScheme.primary
        IncidentSeverity.MEDIUM -> safety.caution
        IncidentSeverity.LOW -> safety.info
    }
    SafetyCard(
        onClick = onClick,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else safety.borderSubtle,
        containerColor = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("incident_card_${incident.referenceCode}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = incidentCategoryIcon(incident.category),
                    contentDescription = IncidentCategory.from(incident.category).label,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RefCodePill(incident.referenceCode)
                    Text(
                        text = ReportFormatter.formatRelativeTime(incident.reportedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = incident.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${incident.zoneName} • ${incident.depthMeters}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
private fun IncidentDetailPane(
    incident: IncidentEntity,
    settings: UserSettings,
    isCurrentUserSupervisor: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStatusChange: (IncidentStatus, String) -> Unit,
    onReview: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val canModify = isCurrentUserSupervisor ||
        (!incident.reviewedBySupervisor && incident.status == IncidentStatus.OPEN.name)
    var confirmDelete by remember { mutableStateOf(false) }
    var resolutionDialogOpen by remember { mutableStateOf(false) }
    var resolutionInput by remember(incident.id) { mutableStateOf(incident.resolutionNote) }

    if (confirmDelete && canModify) {
        ConfirmDeleteDialog(
            title = "Delete Incident?",
            message = "Permanently remove ${incident.referenceCode} from site records?",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (resolutionDialogOpen && isCurrentUserSupervisor) {
        AlertDialog(
            onDismissRequest = { resolutionDialogOpen = false },
            title = { Text("Mark Incident Resolved") },
            text = {
                OutlinedTextField(
                    value = resolutionInput,
                    onValueChange = { resolutionInput = it },
                    label = { Text("Corrective / Verification Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        resolutionDialogOpen = false
                        onStatusChange(IncidentStatus.RESOLVED, resolutionInput.trim())
                    },
                ) { Text("Resolve") }
            },
            dismissButton = {
                TextButton(onClick = { resolutionDialogOpen = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DetailActionToolbar(
            referenceCode = incident.referenceCode,
            showBackButton = showBackButton,
            onBack = onBack,
            onPdfExport = {
                runCatching { PdfReportGenerator.exportAndShareIncidentPdf(context, incident, settings) }
            },
            onShareText = {
                ReportFormatter.shareText(
                    context,
                    "Incident ${incident.referenceCode} — ${incident.title}",
                    ReportFormatter.formatIncidentReport(incident, settings),
                )
            },
            onEdit = onEdit,
            onDelete = { confirmDelete = true },
            canEdit = canModify,
            canDelete = canModify,
            backTag = "incident_detail_back",
            pdfTag = "pdf_incident_button",
            shareTag = "share_incident_button",
            editTag = "edit_incident_button",
            deleteTag = "delete_incident_button",
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(incident.title, style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeverityBadge(incident.severity)
                IncidentStatusBadge(incident.status)
            }
            Text(
                text = "${IncidentCategory.from(incident.category).label} • ${incident.zoneName} (${incident.depthMeters}m)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Reported by ${incident.reportedBy} • ${ReportFormatter.formatDateTime(incident.reportedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SupervisorReviewCard(
            submittedByRole = incident.submittedByRole,
            reviewed = incident.reviewedBySupervisor,
            supervisorName = incident.supervisorName,
            supervisorComment = incident.supervisorComment,
            reviewedAt = incident.reviewedAt,
            isCurrentUserSupervisor = isCurrentUserSupervisor,
            onSubmitReview = onReview,
        )

        // Workflow status stepper (Supervisor-only control, Worker read-only progress)
        if (isCurrentUserSupervisor) {
            SafetyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supervisor_status_control_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Update Investigation Status", style = MaterialTheme.typography.titleSmall)
                    val current = IncidentStatus.from(incident.status)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        IncidentStatus.entries.forEachIndexed { idx, st ->
                            SegmentedButton(
                                selected = current == st,
                                onClick = {
                                    if (st == IncidentStatus.RESOLVED) {
                                        resolutionDialogOpen = true
                                    } else {
                                        onStatusChange(st, incident.resolutionNote)
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, IncidentStatus.entries.size),
                            ) {
                                Text(st.label, maxLines = 1)
                            }
                        }
                    }
                }
            }
        } else {
            SafetyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_investigation_progress_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Investigation Progress", style = MaterialTheme.typography.titleSmall)
                        IncidentStatusBadge(incident.status)
                    }
                    Text(
                        text = if (canModify) {
                            "Status updates and hazard sign-off are managed by your Supervisor. You may edit until reviewed."
                        } else {
                            "This hazard has been reviewed or updated by your Supervisor and is now locked from editing."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        PhotoEvidenceDisplayCard(
            title = "Hazard Photo Evidence",
            photoPath = incident.photoUri,
            contentDescription = "Incident evidence photo",
        )

        SafetyCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Hazard Description", style = MaterialTheme.typography.titleSmall)
                Text(incident.description, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (incident.immediateAction.isNotBlank()) {
            SafetyCard(
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Immediate Corrective Action", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(incident.immediateAction, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (incident.status == IncidentStatus.RESOLVED.name) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = safety.safeContainer,
                border = BorderStroke(1.dp, safety.safe.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = safety.safe, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resolved", style = MaterialTheme.typography.titleSmall, color = safety.safe)
                    }
                    incident.resolvedAt?.let {
                        Text(ReportFormatter.formatDateTime(it), style = MaterialTheme.typography.bodySmall)
                    }
                    if (incident.resolutionNote.isNotBlank()) {
                        Text(incident.resolutionNote, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(36.dp))
    }
}
