package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ShiftType
import com.example.data.util.PdfReportGenerator
import com.example.data.util.ReportFormatter
import com.example.ui.MineQuardUiState
import com.example.ui.components.SafetyCard
import com.example.ui.theme.MineQuardThemeExtras
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MineQuardUiState,
    onUpdateProfile: (String, String, String, ShiftType) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateThresholds: (Float, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val settings = uiState.settings

    var inspectorName by remember(settings.inspectorName) { mutableStateOf(settings.inspectorName) }
    var badgeId by remember(settings.badgeId) { mutableStateOf(settings.badgeId) }
    var mineSiteName by remember(settings.mineSiteName) { mutableStateOf(settings.mineSiteName) }
    var defaultShift by remember(settings.defaultShift) { mutableStateOf(settings.defaultShift) }

    var minO2Text by remember(settings.minOxygenPercent) { mutableStateOf(settings.minOxygenPercent.toString()) }
    var maxCh4Text by remember(settings.maxMethanePpm) { mutableStateOf(settings.maxMethanePpm.toString()) }
    var maxCoText by remember(settings.maxCoPpm) { mutableStateOf(settings.maxCoPpm.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Site Profile & Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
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
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Appearance
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Display Theme", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Dark mode reduces glare in dim underground headings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val modes = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Profile
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Inspector & Mine Site", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = mineSiteName,
                            onValueChange = { mineSiteName = it },
                            label = { Text("Mine Site Name") },
                            placeholder = { Text("Enter your mine site name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = inspectorName,
                                onValueChange = { inspectorName = it },
                                label = { Text("Inspector Name") },
                                placeholder = { Text("Full name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = badgeId,
                                onValueChange = { badgeId = it },
                                label = { Text("Site / Reg. ID") },
                                placeholder = { Text("Optional ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text("Default Shift", style = MaterialTheme.typography.labelLarge)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ShiftType.entries.forEachIndexed { idx, s ->
                                SegmentedButton(
                                    selected = defaultShift == s,
                                    onClick = { defaultShift = s },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ShiftType.entries.size),
                                ) {
                                    Text(s.label, maxLines = 1)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onUpdateProfile(inspectorName, badgeId, mineSiteName, defaultShift)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Profile")
                        }
                    }
                }

                // Gas thresholds
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Gas Alert Thresholds", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Inspections exceeding these limits are automatically flagged Danger / Fail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = minO2Text,
                                onValueChange = { minO2Text = it },
                                label = { Text("O₂ Min %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = maxCh4Text,
                                onValueChange = { maxCh4Text = it },
                                label = { Text("CH₄ Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = maxCoText,
                                onValueChange = { maxCoText = it },
                                label = { Text("CO Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val o2 = minO2Text.toFloatOrNull() ?: settings.minOxygenPercent
                                val ch4 = maxCh4Text.toIntOrNull() ?: settings.maxMethanePpm
                                val co = maxCoText.toIntOrNull() ?: settings.maxCoPpm
                                onUpdateThresholds(o2, ch4, co)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Update Thresholds")
                        }
                    }
                }

                // Local DB & Exports (PDF + CSV, no "(Room)", no Sample Data / Clear All)
                SafetyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = safety.safe, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Local Database Storage", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${uiState.zones.size} zones • ${uiState.inspections.size} inspections • ${uiState.incidents.size} incidents • ${uiState.shiftLogs.size} shift notes",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                runCatching {
                                    PdfReportGenerator.exportAndShareFullSitePdf(
                                        context = context,
                                        zones = uiState.zones,
                                        inspections = uiState.inspections,
                                        incidents = uiState.incidents,
                                        logs = uiState.shiftLogs,
                                        settings = settings,
                                    )
                                }.onFailure {
                                    onShowMessage("Could not generate PDF report")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export Full Report (PDF)")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val csv = ReportFormatter.formatFullCsvExport(
                                        zones = uiState.zones,
                                        inspections = uiState.inspections,
                                        incidents = uiState.incidents,
                                        logs = uiState.shiftLogs,
                                        settings = settings,
                                    )
                                    val siteLabel = settings.mineSiteName.ifBlank { "MineQuard Alter" }
                                    PdfReportGenerator.exportAndShareCsv(
                                        context = context,
                                        filename = "MineQuard_Alter_Records.csv",
                                        csvContent = csv,
                                        subject = "MineQuard Alter CSV Export — $siteLabel",
                                    )
                                }.onFailure {
                                    onShowMessage("Could not export CSV file")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export All Records (CSV)")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "MineQuard Alter v1.0",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Underground Safety Inspections & Incident Logging",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
