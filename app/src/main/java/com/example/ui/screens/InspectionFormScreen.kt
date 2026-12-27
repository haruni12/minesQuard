package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.EvidencePhotoPickerCard
import com.example.data.local.AirQualityStatus
import com.example.data.local.CheckResult
import com.example.data.local.ChecklistTemplates
import com.example.data.local.InspectionCheckItemEntity
import com.example.data.local.InspectionEntity
import com.example.data.local.InspectionWithItems
import com.example.data.local.ShiftType
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.repository.MineQuardRepository
import com.example.ui.components.InspectionStatusBadge
import com.example.ui.components.SafetyCard
import com.example.ui.theme.MineQuardThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectionFormScreen(
    zones: List<ZoneEntity>,
    settings: UserSettings,
    existing: InspectionWithItems? = null,
    preselectedZoneId: Long? = null,
    onSave: (InspectionEntity, List<InspectionCheckItemEntity>) -> Unit,
    onShowMessage: (String) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler { onCancel() }

    val safety = MineQuardThemeExtras.safety
    val defaultZone = remember(zones, existing, preselectedZoneId) {
        existing?.let { ex -> zones.find { it.id == ex.inspection.zoneId } }
            ?: preselectedZoneId?.let { id -> zones.find { it.id == id } }
            ?: zones.firstOrNull()
    }

    var selectedZoneId by remember { mutableStateOf(defaultZone?.id ?: 0L) }
    var zoneNameFallback by remember { mutableStateOf(existing?.inspection?.zoneName ?: defaultZone?.name ?: "") }
    var inspectorName by remember { mutableStateOf(existing?.inspection?.inspectorName ?: settings.inspectorName) }
    var shift by remember { mutableStateOf(ShiftType.from(existing?.inspection?.shift ?: settings.defaultShift.name)) }

    var oxygenText by remember { mutableStateOf(existing?.inspection?.oxygenPercent?.toString() ?: "20.8") }
    var methaneText by remember { mutableStateOf(existing?.inspection?.methanePpm?.toString() ?: "0") }
    var coText by remember { mutableStateOf(existing?.inspection?.coPpm?.toString() ?: "0") }
    var tempText by remember { mutableStateOf(existing?.inspection?.temperatureC?.toString() ?: "24.0") }
    var humidityText by remember { mutableStateOf(existing?.inspection?.humidityPercent?.toString() ?: "60") }
    var summaryNotes by remember { mutableStateOf(existing?.inspection?.summaryNotes ?: "") }
    var photoUri by remember { mutableStateOf(existing?.inspection?.photoUri) }

    val checkItems = remember(existing) {
        mutableStateListOf<InspectionCheckItemEntity>().apply {
            if (existing != null && existing.items.isNotEmpty()) {
                addAll(existing.sortedItems)
            } else {
                addAll(ChecklistTemplates.buildDefaultItems())
            }
        }
    }

    val parsedO2 = oxygenText.toFloatOrNull() ?: 20.9f
    val parsedCh4 = methaneText.toIntOrNull() ?: 0
    val parsedCo = coText.toIntOrNull() ?: 0
    val parsedTemp = tempText.toFloatOrNull() ?: 24.0f
    val parsedHum = humidityText.toIntOrNull() ?: 60

    val liveAirQuality = MineQuardRepository.evaluateAirQuality(parsedO2, parsedCh4, parsedCo, settings)
    val liveOverall = MineQuardRepository.evaluateOverallStatus(liveAirQuality, checkItems)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Safety Inspection" else "Edit ${existing.inspection.referenceCode}") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        InspectionStatusBadge(liveOverall.name)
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
                // Zone & Shift
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Location & Shift", style = MaterialTheme.typography.titleMedium)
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
                                            zoneNameFallback = zone.name
                                        },
                                        label = { Text("${zone.code} • ${zone.depthMeters}m") },
                                    )
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = zoneNameFallback,
                                onValueChange = { zoneNameFallback = it },
                                label = { Text("Mine Zone Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        OutlinedTextField(
                            value = inspectorName,
                            onValueChange = { inspectorName = it },
                            label = { Text("Inspector Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                    }
                }

                // Gas & Environment
                SafetyCard(
                    borderColor = when (liveAirQuality) {
                        AirQualityStatus.DANGER -> safety.danger.copy(alpha = 0.6f)
                        AirQualityStatus.CAUTION -> safety.caution.copy(alpha = 0.6f)
                        AirQualityStatus.SAFE -> safety.borderSubtle
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Gas & Air Readings", style = MaterialTheme.typography.titleMedium)
                            if (liveAirQuality != AirQualityStatus.SAFE) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (liveAirQuality == AirQualityStatus.DANGER) safety.danger else safety.caution,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (liveAirQuality == AirQualityStatus.DANGER) "THRESHOLD BREACH" else "ELEVATED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (liveAirQuality == AirQualityStatus.DANGER) safety.danger else safety.caution,
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = oxygenText,
                                onValueChange = { oxygenText = it },
                                label = { Text("O₂ (%)") },
                                supportingText = { Text("Min ${settings.minOxygenPercent}%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_oxygen"),
                            )
                            OutlinedTextField(
                                value = methaneText,
                                onValueChange = { methaneText = it },
                                label = { Text("CH₄ (ppm)") },
                                supportingText = { Text("Max ${settings.maxMethanePpm}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_methane"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = coText,
                                onValueChange = { coText = it },
                                label = { Text("CO (ppm)") },
                                supportingText = { Text("Max ${settings.maxCoPpm}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = tempText,
                                onValueChange = { tempText = it },
                                label = { Text("Temp (°C)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = humidityText,
                                onValueChange = { humidityText = it },
                                label = { Text("RH (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 10-point safety checklist
                Text("Underground Safety Checklist", style = MaterialTheme.typography.titleMedium)
                checkItems.forEachIndexed { index, item ->
                    val current = CheckResult.from(item.result)
                    SafetyCard(
                        borderColor = if (current == CheckResult.FAIL) safety.danger.copy(alpha = 0.5f) else safety.borderSubtle,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${index + 1}. ${item.category.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                CheckResult.entries.forEachIndexed { rIdx, option ->
                                    SegmentedButton(
                                        selected = current == option,
                                        onClick = {
                                            checkItems[index] = item.copy(result = option.name)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(rIdx, CheckResult.entries.size),
                                    ) {
                                        Text(option.label)
                                    }
                                }
                            }
                            if (current == CheckResult.FAIL || item.comment.isNotBlank()) {
                                OutlinedTextField(
                                    value = item.comment,
                                    onValueChange = { note ->
                                        checkItems[index] = item.copy(comment = note)
                                    },
                                    label = { Text("Finding / Action Required") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                EvidencePhotoPickerCard(
                    title = "Photo Evidence (Optional)",
                    photoPath = photoUri,
                    onPhotoChanged = { photoUri = it },
                    onError = onShowMessage,
                )

                OutlinedTextField(
                    value = summaryNotes,
                    onValueChange = { summaryNotes = it },
                    label = { Text("Summary Notes & Recommendations") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_inspection_notes"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val selectedZoneName = zones.find { it.id == selectedZoneId }?.name
                                ?: zoneNameFallback.trim().ifEmpty { "Underground Zone" }
                            val entity = InspectionEntity(
                                id = existing?.inspection?.id ?: 0L,
                                referenceCode = existing?.inspection?.referenceCode ?: "",
                                zoneId = selectedZoneId,
                                zoneName = selectedZoneName,
                                inspectorName = inspectorName.trim().ifEmpty {
                                    settings.inspectorName.ifBlank { settings.userRole.label }
                                },
                                shift = shift.name,
                                oxygenPercent = parsedO2,
                                methanePpm = parsedCh4,
                                coPpm = parsedCo,
                                temperatureC = parsedTemp,
                                humidityPercent = parsedHum,
                                summaryNotes = summaryNotes.trim(),
                                photoUri = photoUri,
                                createdAt = existing?.inspection?.createdAt ?: System.currentTimeMillis(),
                                submittedByRole = existing?.inspection?.submittedByRole ?: settings.userRole.name,
                                reviewedBySupervisor = existing?.inspection?.reviewedBySupervisor ?: false,
                                supervisorName = existing?.inspection?.supervisorName ?: "",
                                supervisorComment = existing?.inspection?.supervisorComment ?: "",
                                reviewedAt = existing?.inspection?.reviewedAt,
                            )
                            onSave(entity, checkItems.toList())
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("save_inspection_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Inspection")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
