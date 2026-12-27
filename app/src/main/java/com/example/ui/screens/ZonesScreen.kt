package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.RiskLevel
import com.example.data.local.ZoneEntity
import com.example.data.util.ReportFormatter
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DetailActionToolbar
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.InspectionStatusBadge
import com.example.ui.components.OfflineEmptyState
import com.example.ui.components.RefCodePill
import com.example.ui.components.RiskLevelBadge
import com.example.ui.components.SafetyCard
import com.example.ui.components.SeverityBadge
import com.example.ui.theme.MineQuardThemeExtras

@Composable
fun ZonesScreen(
    zones: List<ZoneEntity>,
    inspections: List<InspectionWithItems>,
    incidents: List<IncidentEntity>,
    isCurrentUserSupervisor: Boolean,
    supervisorName: String,
    siteCode: String,
    selectedZoneId: Long?,
    onSelectZone: (Long?) -> Unit,
    onSaveZone: (ZoneEntity) -> Unit,
    onDeleteZone: (ZoneEntity) -> Unit,
    onInspectZone: (Long) -> Unit,
    onReportIncidentInZone: (ZoneEntity) -> Unit,
    onOpenInspection: (Long) -> Unit,
    onOpenIncident: (Long) -> Unit,
    showEditorFor: ZoneEntity?,
    showNewZoneDialog: Boolean,
    onNewZoneRequest: () -> Unit,
    onDismissDialog: () -> Unit,
    onEditZoneRequest: (ZoneEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxDepth = remember(zones) { (zones.maxOfOrNull { it.depthMeters } ?: 100).coerceAtLeast(1) }
    val selectedZone = remember(zones, selectedZoneId) { zones.find { it.id == selectedZoneId } }

    if (isCurrentUserSupervisor && (showNewZoneDialog || showEditorFor != null)) {
        ZoneEditorDialog(
            existing = showEditorFor,
            onSave = {
                onSaveZone(it)
                onDismissDialog()
            },
            onDismiss = onDismissDialog,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 720.dp

        if (!isTwoPane && selectedZone != null) {
            BackHandler { onSelectZone(null) }
            ZoneDetailPane(
                zone = selectedZone,
                zoneInspections = inspections.filter { it.inspection.zoneId == selectedZone.id },
                zoneIncidents = incidents.filter { it.zoneId == selectedZone.id },
                isCurrentUserSupervisor = isCurrentUserSupervisor,
                supervisorName = supervisorName,
                showBack = true,
                onBack = { onSelectZone(null) },
                onEdit = { onEditZoneRequest(selectedZone) },
                onDelete = {
                    onDeleteZone(selectedZone)
                    onSelectZone(null)
                },
                onInspect = { onInspectZone(selectedZone.id) },
                onReportIncident = { onReportIncidentInZone(selectedZone) },
                onOpenInspection = onOpenInspection,
                onOpenIncident = onOpenIncident,
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(if (isTwoPane) 0.44f else 1f)
                        .fillMaxHeight(),
                ) {
                    if (zones.isEmpty()) {
                        OfflineEmptyState(
                            title = if (isCurrentUserSupervisor) "No Mine Zones Defined" else "No Zones Configured Yet",
                            subtitle = if (isCurrentUserSupervisor) {
                                "Add shafts, drifts, stopes, and pump stations to track depth, crew count, and risk levels."
                            } else {
                                "Your Supervisor (${supervisorName.ifBlank { "Site Supervisor" }}) hasn't configured underground zones for ${siteCode.ifBlank { "this site" }} yet."
                            },
                            actionLabel = if (isCurrentUserSupervisor) "Add First Zone" else null,
                            onAction = if (isCurrentUserSupervisor) onNewZoneRequest else null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                ZonesSummaryStrip(zones = zones, incidents = incidents)
                            }
                            if (!isCurrentUserSupervisor) {
                                item {
                                    SafetyCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("worker_zones_readonly_notice"),
                                    ) {
                                        Text(
                                            text = "Zone layout is managed by ${supervisorName.ifBlank { "your Supervisor" }}. Select any zone to run a gas check or report a hazard.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }
                            items(zones, key = { it.id }) { zone ->
                                val openInc = incidents.count {
                                    it.zoneId == zone.id && it.status != IncidentStatus.RESOLVED.name
                                }
                                val latestInsp = inspections.firstOrNull { it.inspection.zoneId == zone.id }
                                ZoneListCard(
                                    zone = zone,
                                    depthFraction = zone.depthMeters.toFloat() / maxDepth.toFloat(),
                                    openIncidents = openInc,
                                    latestInspection = latestInsp,
                                    selected = isTwoPane && zone.id == selectedZoneId,
                                    onClick = { onSelectZone(zone.id) },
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
                        val toShow = selectedZone ?: zones.firstOrNull()
                        if (toShow != null) {
                            ZoneDetailPane(
                                zone = toShow,
                                zoneInspections = inspections.filter { it.inspection.zoneId == toShow.id },
                                zoneIncidents = incidents.filter { it.zoneId == toShow.id },
                                isCurrentUserSupervisor = isCurrentUserSupervisor,
                                supervisorName = supervisorName,
                                showBack = false,
                                onBack = {},
                                onEdit = { onEditZoneRequest(toShow) },
                                onDelete = {
                                    onDeleteZone(toShow)
                                    onSelectZone(null)
                                },
                                onInspect = { onInspectZone(toShow.id) },
                                onReportIncident = { onReportIncidentInZone(toShow) },
                                onOpenInspection = onOpenInspection,
                                onOpenIncident = onOpenIncident,
                            )
                        } else {
                            OfflineEmptyState(
                                title = "Select a Zone",
                                subtitle = "View zone depth, crew assignments, inspection history, and open hazards.",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZonesSummaryStrip(zones: List<ZoneEntity>, incidents: List<IncidentEntity>) {
    val safety = MineQuardThemeExtras.safety
    val totalCrew = zones.sumOf { it.activeCrewCount }
    val highRisk = zones.count { it.riskLevel == RiskLevel.HIGH.name }
    val maxDepth = zones.maxOfOrNull { it.depthMeters } ?: 0

    SafetyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SummaryStat("Zones", "${zones.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            SummaryStat("Crew", "$totalCrew", safety.info, Modifier.weight(1f))
            SummaryStat("High Risk", "$highRisk", if (highRisk > 0) safety.danger else safety.safe, Modifier.weight(1f))
            SummaryStat("Max Depth", "${maxDepth}m", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ZoneListCard(
    zone: ZoneEntity,
    depthFraction: Float,
    openIncidents: Int,
    latestInspection: InspectionWithItems?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    SafetyCard(
        onClick = onClick,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else safety.borderSubtle,
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("zone_card_${zone.code}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RefCodePill(zone.code)
                    Text(zone.sector, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RiskLevelBadge(zone.riskLevel)
            }
            Text(
                text = zone.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Depth: ${zone.depthMeters}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${zone.activeCrewCount} crew active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { depthFraction.coerceIn(0.08f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (openIncidents > 0) "$openIncidents open hazard(s)" else "No open hazards",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (openIncidents > 0) safety.danger else safety.safe,
                    fontWeight = FontWeight.Medium,
                )
                if (latestInspection != null) {
                    InspectionStatusBadge(latestInspection.inspection.overallStatus)
                } else {
                    Text("Not inspected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ZoneDetailPane(
    zone: ZoneEntity,
    zoneInspections: List<InspectionWithItems>,
    zoneIncidents: List<IncidentEntity>,
    isCurrentUserSupervisor: Boolean,
    supervisorName: String,
    showBack: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit,
    onReportIncident: () -> Unit,
    onOpenInspection: (Long) -> Unit,
    onOpenIncident: (Long) -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && isCurrentUserSupervisor) {
        ConfirmDeleteDialog(
            title = "Delete Zone?",
            message = "Remove ${zone.name} (${zone.code})? Historical inspections and incidents will remain readable.",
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
            referenceCode = zone.code,
            showBackButton = showBack,
            onBack = onBack,
            onEdit = onEdit,
            onDelete = { confirmDelete = true },
            canEdit = isCurrentUserSupervisor,
            canDelete = isCurrentUserSupervisor,
            editTag = "edit_zone_button",
            deleteTag = "delete_zone_button",
        )
        if (!isCurrentUserSupervisor) {
            Text(
                text = "Configured by Supervisor (${supervisorName.ifBlank { "Site Supervisor" }})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(zone.name, style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RiskLevelBadge(zone.riskLevel)
                Text(zone.sector, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("${zone.depthMeters}m depth", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp), tint = safety.info)
                    Spacer(Modifier.width(4.dp))
                    Text("${zone.activeCrewCount} active crew", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (zone.notes.isNotBlank()) {
            SafetyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Zone Safety Notes", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(zone.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onInspect, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AddModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Inspect Zone", maxLines = 1)
            }
            OutlinedButton(onClick = onReportIncident, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Hazard", maxLines = 1)
            }
        }

        Text("Incidents (${zoneIncidents.size})", style = MaterialTheme.typography.titleMedium)
        if (zoneIncidents.isEmpty()) {
            Text("No incidents logged in this zone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            zoneIncidents.forEach { inc ->
                SafetyCard(onClick = { onOpenIncident(inc.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(inc.title, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SeverityBadge(inc.severity)
                            IncidentStatusBadge(inc.status)
                        }
                    }
                }
            }
        }

        Text("Inspections (${zoneInspections.size})", style = MaterialTheme.typography.titleMedium)
        if (zoneInspections.isEmpty()) {
            Text("No inspections completed in this zone yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            zoneInspections.forEach { insp ->
                val i = insp.inspection
                SafetyCard(onClick = { onOpenInspection(i.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${i.referenceCode} • ${i.inspectorName}", style = MaterialTheme.typography.titleSmall)
                            Text(ReportFormatter.formatShortDate(i.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        InspectionStatusBadge(i.overallStatus)
                    }
                }
            }
        }
        Spacer(Modifier.height(36.dp))
    }
}

@Composable
private fun ZoneEditorDialog(
    existing: ZoneEntity?,
    onSave: (ZoneEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var sector by remember(existing) { mutableStateOf(existing?.sector ?: "Extraction") }
    var depthText by remember(existing) { mutableStateOf((existing?.depthMeters ?: 50).toString()) }
    var crewText by remember(existing) { mutableStateOf((existing?.activeCrewCount ?: 4).toString()) }
    var risk by remember(existing) { mutableStateOf(RiskLevel.from(existing?.riskLevel ?: RiskLevel.LOW.name)) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Underground Zone" else "Edit Zone") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it; error = null },
                        label = { Text("Code *") },
                        placeholder = { Text("LVL-3W") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = depthText,
                        onValueChange = { depthText = it },
                        label = { Text("Depth (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Zone Name *") },
                    placeholder = { Text("Level 3 — West Drift") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sector,
                        onValueChange = { sector = it },
                        label = { Text("Sector") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = crewText,
                        onValueChange = { crewText = it },
                        label = { Text("Crew") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RiskLevel.entries.forEachIndexed { idx, level ->
                        SegmentedButton(
                            selected = risk == level,
                            onClick = { risk = level },
                            shape = SegmentedButtonDefaults.itemShape(idx, RiskLevel.entries.size),
                        ) {
                            Text(level.label, maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Safety Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isBlank() || name.isBlank()) {
                        error = "Code and zone name are required."
                        return@Button
                    }
                    onSave(
                        ZoneEntity(
                            id = existing?.id ?: 0L,
                            code = code.trim().uppercase(),
                            name = name.trim(),
                            sector = sector.trim().ifEmpty { "General" },
                            depthMeters = depthText.toIntOrNull() ?: 0,
                            activeCrewCount = crewText.toIntOrNull() ?: 0,
                            riskLevel = risk.name,
                            lastInspectedAt = existing?.lastInspectedAt,
                            notes = notes.trim(),
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
