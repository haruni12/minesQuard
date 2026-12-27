package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.EvidencePhotoPickerCard
import com.example.data.local.IncidentCategory
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.ui.components.SafetyCard
import com.example.ui.components.incidentCategoryIcon

data class IncidentDraftPrefill(
    val zoneId: Long? = null,
    val zoneName: String? = null,
    val title: String = "",
    val description: String = "",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IncidentFormScreen(
    zones: List<ZoneEntity>,
    settings: UserSettings,
    isCurrentUserSupervisor: Boolean = true,
    existing: IncidentEntity? = null,
    prefill: IncidentDraftPrefill? = null,
    onSave: (IncidentEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler { onCancel() }

    val initialZone = remember(zones, existing, prefill) {
        existing?.zoneId?.let { id -> zones.find { it.id == id } }
            ?: prefill?.zoneId?.let { id -> zones.find { it.id == id } }
            ?: zones.firstOrNull()
    }

    var title by remember { mutableStateOf(existing?.title ?: prefill?.title ?: "") }
    var category by remember { mutableStateOf(IncidentCategory.from(existing?.category ?: IncidentCategory.ROCKFALL.name)) }
    var severity by remember { mutableStateOf(IncidentSeverity.from(existing?.severity ?: IncidentSeverity.HIGH.name)) }
    var status by remember { mutableStateOf(IncidentStatus.from(existing?.status ?: IncidentStatus.OPEN.name)) }
    var selectedZoneId by remember { mutableStateOf(initialZone?.id) }
    var zoneNameText by remember { mutableStateOf(existing?.zoneName ?: prefill?.zoneName ?: initialZone?.name ?: "") }
    var depthText by remember { mutableStateOf((existing?.depthMeters ?: initialZone?.depthMeters ?: 0).toString()) }
    var reportedBy by remember { mutableStateOf(existing?.reportedBy ?: settings.inspectorName) }
    var description by remember { mutableStateOf(existing?.description ?: prefill?.description ?: "") }
    var immediateAction by remember { mutableStateOf(existing?.immediateAction ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existing == null) {
                            if (isCurrentUserSupervisor) "Report Safety Incident" else "Report Underground Hazard"
                        } else {
                            "Edit ${existing.referenceCode}"
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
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
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Incident Details", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                validationError = null
                            },
                            label = { Text("Hazard / Incident Title *") },
                            placeholder = { Text("e.g., Loose rock slab at north face") },
                            isError = validationError != null && title.isBlank(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_incident_title"),
                        )
                        Text("Severity Level", style = MaterialTheme.typography.labelLarge)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            IncidentSeverity.entries.forEachIndexed { idx, s ->
                                SegmentedButton(
                                    selected = severity == s,
                                    onClick = { severity = s },
                                    shape = SegmentedButtonDefaults.itemShape(idx, IncidentSeverity.entries.size),
                                ) {
                                    Text(s.label, maxLines = 1)
                                }
                            }
                        }
                        if (existing != null && isCurrentUserSupervisor) {
                            Text("Status", style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                IncidentStatus.entries.forEachIndexed { idx, st ->
                                    SegmentedButton(
                                        selected = status == st,
                                        onClick = { status = st },
                                        shape = SegmentedButtonDefaults.itemShape(idx, IncidentStatus.entries.size),
                                    ) {
                                        Text(st.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Hazard Category", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IncidentCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = incidentCategoryIcon(cat.name),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(cat.label) },
                                )
                            }
                        }
                    }
                }

                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Underground Location", style = MaterialTheme.typography.titleMedium)
                        if (zones.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                zones.forEach { zone ->
                                    FilterChip(
                                        selected = selectedZoneId == zone.id,
                                        onClick = {
                                            selectedZoneId = zone.id
                                            zoneNameText = zone.name
                                            depthText = zone.depthMeters.toString()
                                        },
                                        label = { Text("${zone.code} (${zone.depthMeters}m)") },
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = zoneNameText,
                                onValueChange = { zoneNameText = it },
                                label = { Text("Zone / Level") },
                                singleLine = true,
                                modifier = Modifier.weight(1.6f),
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
                            value = reportedBy,
                            onValueChange = { reportedBy = it },
                            label = { Text("Reported By") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Observation & Action Taken", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                validationError = null
                            },
                            label = { Text("Describe the hazard / incident *") },
                            minLines = 3,
                            maxLines = 6,
                            isError = validationError != null && description.isBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_incident_description"),
                        )
                        OutlinedTextField(
                            value = immediateAction,
                            onValueChange = { immediateAction = it },
                            label = { Text("Immediate Action Taken") },
                            placeholder = { Text("Barricaded area, evacuated crew, isolated power...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                EvidencePhotoPickerCard(
                    title = "Photo Evidence (Optional)",
                    photoPath = photoUri,
                    onPhotoChanged = { photoUri = it },
                    onError = onShowMessage,
                )

                validationError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (title.isBlank() || description.isBlank()) {
                                validationError = "Please enter both an incident title and description."
                                return@Button
                            }
                            onSave(
                                IncidentEntity(
                                    id = existing?.id ?: 0L,
                                    referenceCode = existing?.referenceCode ?: "",
                                    title = title.trim(),
                                    category = category.name,
                                    severity = severity.name,
                                    status = status.name,
                                    zoneId = selectedZoneId,
                                    zoneName = zoneNameText.trim().ifEmpty { "Underground Zone" },
                                    depthMeters = depthText.toIntOrNull() ?: 0,
                                    reportedBy = reportedBy.trim().ifEmpty {
                                        settings.inspectorName.ifBlank { settings.userRole.label }
                                    },
                                    description = description.trim(),
                                    immediateAction = immediateAction.trim(),
                                    photoUri = photoUri,
                                    reportedAt = existing?.reportedAt ?: System.currentTimeMillis(),
                                    resolvedAt = existing?.resolvedAt,
                                    resolutionNote = existing?.resolutionNote ?: "",
                                    submittedByRole = existing?.submittedByRole ?: settings.userRole.name,
                                    reviewedBySupervisor = existing?.reviewedBySupervisor ?: false,
                                    supervisorName = existing?.supervisorName ?: "",
                                    supervisorComment = existing?.supervisorComment ?: "",
                                    reviewedAt = existing?.reviewedAt,
                                ),
                            )
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("save_incident_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Log Incident")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
