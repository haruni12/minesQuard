package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CheckResult
import com.example.data.local.InspectionEntity
import com.example.data.local.InspectionStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.ShiftType
import com.example.data.local.UserSettings
import com.example.data.util.PdfReportGenerator
import com.example.data.util.ReportFormatter
import com.example.ui.components.AirQualityBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DetailActionToolbar
import com.example.ui.components.GasGaugesRow
import com.example.ui.components.InspectionStatusBadge
import com.example.ui.components.OfflineEmptyState
import com.example.ui.components.PhotoEvidenceDisplayCard
import com.example.ui.components.RefCodePill
import com.example.ui.components.ReviewStatusPill
import com.example.ui.components.SafetyCard
import com.example.ui.components.SupervisorReviewCard
import com.example.ui.theme.MineQuardThemeExtras
import java.util.Locale

@Composable
fun InspectionsScreen(
    inspections: List<InspectionWithItems>,
    settings: UserSettings,
    isCurrentUserSupervisor: Boolean,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (InspectionWithItems) -> Unit,
    onReviewInspection: (InspectionEntity, String) -> Unit,
    onDelete: (Long) -> Unit,
    onEscalateFailedItem: (zoneId: Long, zoneName: String, title: String, detail: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<InspectionStatus?>(null) }
    var onlyPendingReview by remember { mutableStateOf(false) }

    val filtered = remember(inspections, query, statusFilter, onlyPendingReview) {
        inspections.filter { data ->
            val i = data.inspection
            val matchesFilter = statusFilter == null || i.overallStatus == statusFilter?.name
            val matchesReview = !onlyPendingReview || !i.reviewedBySupervisor
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                i.zoneName.lowercase().contains(q) ||
                i.referenceCode.lowercase().contains(q) ||
                i.inspectorName.lowercase().contains(q) ||
                i.summaryNotes.lowercase().contains(q)
            matchesFilter && matchesReview && matchesQuery
        }
    }

    val selected = remember(inspections, selectedId) {
        inspections.find { it.inspection.id == selectedId }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 720.dp

        if (!isTwoPane && selected != null) {
            BackHandler { onSelect(null) }
            InspectionDetailPane(
                data = selected,
                settings = settings,
                isCurrentUserSupervisor = isCurrentUserSupervisor,
                showBackButton = true,
                onBack = { onSelect(null) },
                onEdit = { onEdit(selected) },
                onReview = { comment -> onReviewInspection(selected.inspection, comment) },
                onDelete = {
                    onDelete(selected.inspection.id)
                    onSelect(null)
                },
                onEscalate = onEscalateFailedItem,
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
                            placeholder = { Text("Search zone, ref code, inspector") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inspections_search_input"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = statusFilter == null && !onlyPendingReview,
                                onClick = {
                                    statusFilter = null
                                    onlyPendingReview = false
                                },
                                label = { Text("All (${inspections.size})") },
                            )
                            val unreviewedCount = inspections.count { !it.inspection.reviewedBySupervisor }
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
                            InspectionStatus.entries.forEach { st ->
                                val count = inspections.count { it.inspection.overallStatus == st.name }
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = if (statusFilter == st) null else st },
                                    label = { Text("${st.label} ($count)") },
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        OfflineEmptyState(
                            title = if (inspections.isEmpty()) "No Inspections Yet" else "No Matches Found",
                            subtitle = if (inspections.isEmpty()) {
                                "Record your first underground safety inspection with gas readings and checklist verification."
                            } else {
                                "Try clearing your search or status filter."
                            },
                            actionLabel = if (inspections.isEmpty()) "Start Inspection" else null,
                            onAction = if (inspections.isEmpty()) onCreateNew else null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filtered, key = { it.inspection.id }) { item ->
                                val isSelected = isTwoPane && item.inspection.id == selectedId
                                InspectionListCard(
                                    data = item,
                                    selected = isSelected,
                                    onClick = { onSelect(item.inspection.id) },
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
                            InspectionDetailPane(
                                data = toShow,
                                settings = settings,
                                isCurrentUserSupervisor = isCurrentUserSupervisor,
                                showBackButton = false,
                                onBack = {},
                                onEdit = { onEdit(toShow) },
                                onReview = { comment -> onReviewInspection(toShow.inspection, comment) },
                                onDelete = {
                                    onDelete(toShow.inspection.id)
                                    onSelect(null)
                                },
                                onEscalate = onEscalateFailedItem,
                            )
                        } else {
                            OfflineEmptyState(
                                title = "Select an Inspection",
                                subtitle = "Pick a safety check from the list or start a new underground inspection.",
                                actionLabel = "New Inspection",
                                onAction = onCreateNew,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectionListCard(
    data: InspectionWithItems,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val i = data.inspection
    val safety = MineQuardThemeExtras.safety
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else safety.borderSubtle
    SafetyCard(
        onClick = onClick,
        borderColor = borderColor,
        containerColor = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inspection_card_${i.referenceCode}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    RefCodePill(i.referenceCode)
                    Text(
                        text = ShiftType.from(i.shift).label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                InspectionStatusBadge(i.overallStatus)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = i.zoneName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetricChip("O₂ ${String.format(Locale.US, "%.1f", i.oxygenPercent)}%")
                MetricChip("CH₄ ${i.methanePpm}ppm")
                MetricChip("CO ${i.coPpm}ppm")
            }
            Spacer(Modifier.height(6.dp))
            ReviewStatusPill(i.reviewedBySupervisor)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${i.inspectorName} • ${ReportFormatter.formatShortDate(i.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${data.passedCount}/${data.applicableCount} Pass",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (data.failedCount > 0) safety.danger else safety.safe,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun MetricChip(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun InspectionDetailPane(
    data: InspectionWithItems,
    settings: UserSettings,
    isCurrentUserSupervisor: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onReview: (String) -> Unit,
    onDelete: () -> Unit,
    onEscalate: (zoneId: Long, zoneName: String, title: String, detail: String) -> Unit,
) {
    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val i = data.inspection
    val canModify = isCurrentUserSupervisor || !i.reviewedBySupervisor
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && canModify) {
        ConfirmDeleteDialog(
            title = "Delete Inspection?",
            message = "Remove ${i.referenceCode} for ${i.zoneName} from site records? This cannot be undone.",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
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
            referenceCode = i.referenceCode,
            showBackButton = showBackButton,
            onBack = onBack,
            onPdfExport = {
                runCatching { PdfReportGenerator.exportAndShareInspectionPdf(context, data, settings) }
            },
            onShareText = {
                ReportFormatter.shareText(
                    context,
                    "Inspection ${i.referenceCode} — ${i.zoneName}",
                    ReportFormatter.formatInspectionReport(data, settings),
                )
            },
            onEdit = onEdit,
            onDelete = { confirmDelete = true },
            canEdit = canModify,
            canDelete = canModify,
            backTag = "inspection_detail_back",
            pdfTag = "pdf_inspection_button",
            shareTag = "share_inspection_button",
            editTag = "edit_inspection_button",
            deleteTag = "delete_inspection_button",
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(i.zoneName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(
                text = "${i.inspectorName} • ${ShiftType.from(i.shift).label} Shift • ${ReportFormatter.formatDateTime(i.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InspectionStatusBadge(i.overallStatus)
                AirQualityBadge(i.airQualityStatus)
            }
        }

        SupervisorReviewCard(
            submittedByRole = i.submittedByRole,
            reviewed = i.reviewedBySupervisor,
            supervisorName = i.supervisorName,
            supervisorComment = i.supervisorComment,
            reviewedAt = i.reviewedAt,
            isCurrentUserSupervisor = isCurrentUserSupervisor,
            onSubmitReview = onReview,
        )

        // Gas gauges card
        SafetyCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Atmospheric & Gas Readings", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                GasGaugesRow(
                    oxygenPercent = i.oxygenPercent,
                    methanePpm = i.methanePpm,
                    coPpm = i.coPpm,
                    temperatureC = i.temperatureC,
                    humidityPercent = i.humidityPercent,
                    minOxygenPercent = settings.minOxygenPercent,
                    maxMethanePpm = settings.maxMethanePpm,
                    maxCoPpm = settings.maxCoPpm,
                    showThresholds = true,
                    gaugeSize = 70.dp,
                )
            }
        }

        PhotoEvidenceDisplayCard(
            title = "Attached Evidence Photo",
            photoPath = i.photoUri,
            contentDescription = "Inspection evidence photo",
        )

        if (i.summaryNotes.isNotBlank()) {
            SafetyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Inspector Summary", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(i.summaryNotes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Checklist items
        Text(
            text = "Safety Checklist (${data.passedCount}/${data.applicableCount} Passed)",
            style = MaterialTheme.typography.titleMedium,
        )
        data.sortedItems.forEach { item ->
            val result = CheckResult.from(item.result)
            val (icon, tint) = when (result) {
                CheckResult.PASS -> Icons.Filled.CheckCircle to safety.safe
                CheckResult.FAIL -> Icons.Filled.Cancel to safety.danger
                CheckResult.NA -> Icons.Filled.RemoveCircleOutline to MaterialTheme.colorScheme.onSurfaceVariant
            }
            SafetyCard(
                borderColor = if (result == CheckResult.FAIL) safety.danger.copy(alpha = 0.4f) else safety.borderSubtle,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(icon, contentDescription = result.label, tint = tint, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (item.comment.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tint,
                                )
                            }
                        }
                    }
                    if (result == CheckResult.FAIL) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onEscalate(
                                    i.zoneId,
                                    i.zoneName,
                                    "Failed Check: ${item.title}",
                                    "Identified during ${i.referenceCode}. ${item.comment}".trim(),
                                )
                            },
                            border = BorderStroke(1.dp, safety.danger.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = safety.danger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Escalate to Incident", color = safety.danger, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(36.dp))
    }
}
