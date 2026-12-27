package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LogPriority
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.repository.EmergencyGuideData
import com.example.data.util.ReportFormatter
import com.example.ui.components.OfflineEmptyState
import com.example.ui.components.PriorityBadge
import com.example.ui.components.RoleBadge
import com.example.ui.components.SafetyCard
import com.example.ui.theme.MineQuardThemeExtras

@Composable
fun HandoverScreen(
    logs: List<ShiftLogEntity>,
    zones: List<ZoneEntity>,
    settings: UserSettings,
    currentUserId: String = "",
    authorUidsById: Map<Long, String> = emptyMap(),
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onAddLog: (ShiftLogEntity) -> Unit,
    onUpdateLog: (ShiftLogEntity) -> Unit,
    onToggleAck: (ShiftLogEntity) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onOpenEmergencyGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val isSupervisor = settings.userRole == UserRole.SUPERVISOR
    var shiftFilter by remember { mutableStateOf<ShiftType?>(null) }
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var onlyPending by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<ShiftLogEntity?>(null) }

    val filtered = remember(logs, shiftFilter, roleFilter, onlyPending) {
        logs.filter { log ->
            val matchesShift = shiftFilter == null || log.shift == shiftFilter?.name
            val matchesRole = roleFilter == null || log.authorRoleType == roleFilter?.name
            val matchesPending = !onlyPending || !log.acknowledged
            matchesShift && matchesRole && matchesPending
        }
    }

    if (showAddDialog || editingLog != null) {
        ShiftLogEditorDialog(
            existing = editingLog,
            zones = zones,
            settings = settings,
            onSave = { saved ->
                if (editingLog != null) {
                    onUpdateLog(saved)
                } else {
                    onAddLog(saved)
                }
                editingLog = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingLog = null
                onDismissAddDialog()
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Action strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenEmergencyGuide,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Safety Guide", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    ReportFormatter.shareText(
                        context,
                        "Shift Handover — ${settings.mineSiteName}",
                        ReportFormatter.formatHandoverSummary(logs, settings),
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_handover_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Log", maxLines = 1)
            }
        }

        // Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !onlyPending && shiftFilter == null && roleFilter == null,
                onClick = {
                    onlyPending = false
                    shiftFilter = null
                    roleFilter = null
                },
                label = { Text("All (${logs.size})") },
            )
            FilterChip(
                selected = onlyPending,
                onClick = { onlyPending = !onlyPending },
                label = { Text("Pending (${logs.count { !it.acknowledged }})") },
            )
            FilterChip(
                selected = roleFilter == UserRole.SUPERVISOR,
                onClick = {
                    roleFilter = if (roleFilter == UserRole.SUPERVISOR) null else UserRole.SUPERVISOR
                },
                label = { Text("Directives (${logs.count { it.authorRoleType == UserRole.SUPERVISOR.name }})") },
            )
            FilterChip(
                selected = roleFilter == UserRole.WORKER,
                onClick = {
                    roleFilter = if (roleFilter == UserRole.WORKER) null else UserRole.WORKER
                },
                label = { Text("Crew Notes (${logs.count { it.authorRoleType != UserRole.SUPERVISOR.name }})") },
            )
            ShiftType.entries.forEach { shift ->
                FilterChip(
                    selected = shiftFilter == shift,
                    onClick = { shiftFilter = if (shiftFilter == shift) null else shift },
                    label = { Text(shift.label) },
                )
            }
        }

        if (filtered.isEmpty()) {
            OfflineEmptyState(
                title = "No Handover Notes",
                subtitle = if (isSupervisor) {
                    "Post safety directives, blasting schedules, and shift briefings for underground crew."
                } else {
                    "View Supervisor directives or log shift observations so incoming crew stay informed."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { log ->
                    val isDirective = log.authorRoleType == UserRole.SUPERVISOR.name
                    val canModify = isSupervisor ||
                        (currentUserId.isNotBlank() && authorUidsById[log.id] == currentUserId)
                    val border = when {
                        !log.acknowledged && log.priority == LogPriority.URGENT.name -> safety.danger.copy(alpha = 0.55f)
                        !log.acknowledged && log.priority == LogPriority.WARNING.name -> safety.caution.copy(alpha = 0.5f)
                        isDirective -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else -> safety.borderSubtle
                    }
                    SafetyCard(
                        borderColor = border,
                        containerColor = if (isDirective) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shift_log_card_${log.id}"),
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
                                    modifier = Modifier.weight(1f),
                                ) {
                                    PriorityBadge(log.priority)
                                    RoleBadge(log.authorRoleType)
                                    Text(
                                        text = log.zoneName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                if (canModify) {
                                    Row {
                                        IconButton(
                                            onClick = { editingLog = log },
                                            modifier = Modifier.testTag("edit_shift_log_${log.id}"),
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = "Edit note",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteLog(log.id) },
                                            modifier = Modifier.testTag("delete_shift_log_${log.id}"),
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Delete note",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (isDirective) {
                                Text(
                                    text = "SUPERVISOR DIRECTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = log.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${log.authorName} • ${log.role}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "${ShiftType.from(log.shift).label} • ${ReportFormatter.formatShortDate(log.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (log.acknowledged) {
                                    OutlinedButton(
                                        onClick = { onToggleAck(log) },
                                        border = BorderStroke(1.dp, safety.safe.copy(alpha = 0.5f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = safety.safe, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Seen", color = safety.safe)
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = { onToggleAck(log) },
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
                }
            }
        }
    }
}

@Composable
private fun ShiftLogEditorDialog(
    existing: ShiftLogEntity?,
    zones: List<ZoneEntity>,
    settings: UserSettings,
    onSave: (ShiftLogEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val isSupervisor = settings.userRole == UserRole.SUPERVISOR
    var author by remember(existing) { mutableStateOf(existing?.authorName ?: settings.inspectorName) }
    var shift by remember(existing) { mutableStateOf(ShiftType.from(existing?.shift ?: settings.defaultShift.name)) }
    var zoneName by remember(existing) { mutableStateOf(existing?.zoneName ?: "All Zones") }
    var priority by remember(existing) { mutableStateOf(LogPriority.from(existing?.priority ?: LogPriority.WARNING.name)) }
    var message by remember(existing) { mutableStateOf(existing?.message ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val lockedRoleLabel = existing?.role ?: settings.userRole.label

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    existing != null -> "Edit Shift Note"
                    isSupervisor -> "Post Supervisor Directive"
                    else -> "New Worker Shift Note"
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    RoleBadge(existing?.authorRoleType ?: settings.userRole.name)
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LogPriority.entries.forEachIndexed { idx, p ->
                        SegmentedButton(
                            selected = priority == p,
                            onClick = { priority = p },
                            shape = SegmentedButtonDefaults.itemShape(idx, LogPriority.entries.size),
                        ) {
                            Text(p.label, maxLines = 1)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = zoneName == "All Zones",
                        onClick = { zoneName = "All Zones" },
                        label = { Text("All Zones") },
                    )
                    zones.forEach { z ->
                        FilterChip(
                            selected = zoneName == z.name,
                            onClick = { zoneName = z.name },
                            label = { Text(z.code) },
                        )
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ShiftType.entries.forEachIndexed { idx, s ->
                        SegmentedButton(
                            selected = shift == s,
                            onClick = { shift = s },
                            shape = SegmentedButtonDefaults.itemShape(idx, ShiftType.entries.size),
                        ) {
                            Text(s.label, maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        message = it
                        error = null
                    },
                    label = { Text("Briefing / Warning Message *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (message.isBlank()) {
                        error = "Please enter a shift handover message."
                        return@Button
                    }
                    onSave(
                        ShiftLogEntity(
                            id = existing?.id ?: 0L,
                            authorName = author.trim().ifEmpty { settings.inspectorName.ifBlank { settings.userRole.label } },
                            role = lockedRoleLabel,
                            authorRoleType = existing?.authorRoleType ?: settings.userRole.name,
                            shift = shift.name,
                            zoneName = zoneName,
                            message = message.trim(),
                            priority = priority.name,
                            acknowledged = existing?.acknowledged ?: false,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        ),
                    )
                },
            ) { Text(if (existing == null) "Post Note" else "Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun EmergencyGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Emergency Safety Guide")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EmergencyGuideData.sections.forEach { section ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = section.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(section.title, style = MaterialTheme.typography.titleSmall)
                            section.points.forEach { point ->
                                Text("• $point", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}
