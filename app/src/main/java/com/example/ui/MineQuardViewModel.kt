package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AirQualityStatus
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionCheckItemEntity
import com.example.data.local.InspectionEntity
import com.example.data.local.InspectionStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.LogPriority
import com.example.data.local.MineQuardDatabase
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.repository.MineQuardRepository
import com.example.data.util.EvidenceStorage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardSummary(
    val overallMineStatus: MineSafetyState = MineSafetyState.SAFE,
    val openIncidentsCount: Int = 0,
    val criticalOpenCount: Int = 0,
    val inspectionsTodayCount: Int = 0,
    val totalZonesCount: Int = 0,
    val totalCrewUnderground: Int = 0,
    val unacknowledgedLogsCount: Int = 0,
    val failedInspectionsCount: Int = 0,
    val latestAirReading: InspectionEntity? = null,
    val urgentUnackedLog: ShiftLogEntity? = null,
)

enum class MineSafetyState(val label: String, val subtitle: String) {
    SAFE("All Systems Clear", "No critical open hazards or gas alerts"),
    CAUTION("Caution Active", "Review open warnings & elevated readings"),
    CRITICAL("Critical Alert", "Immediate attention required underground"),
}

data class MineQuardUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val zones: List<ZoneEntity> = emptyList(),
    val inspections: List<InspectionWithItems> = emptyList(),
    val incidents: List<IncidentEntity> = emptyList(),
    val shiftLogs: List<ShiftLogEntity> = emptyList(),
    val summary: DashboardSummary = DashboardSummary(),
)

class MineQuardViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MineQuardDatabase.getInstance(application)
    private val repository = MineQuardRepository(database)
    private val preferences = UserPreferencesRepository(application)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<MineQuardUiState> = combine(
        preferences.settingsFlow,
        repository.zones,
        repository.inspections,
        repository.incidents,
        repository.shiftLogs,
    ) { settings, zones, inspections, incidents, logs ->
        val summary = computeSummary(zones, inspections, incidents, logs)
        MineQuardUiState(
            isLoading = false,
            settings = settings,
            zones = zones,
            inspections = inspections,
            incidents = incidents,
            shiftLogs = logs,
            summary = summary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MineQuardUiState(),
    )

    private fun computeSummary(
        zones: List<ZoneEntity>,
        inspections: List<InspectionWithItems>,
        incidents: List<IncidentEntity>,
        logs: List<ShiftLogEntity>,
    ): DashboardSummary {
        val openIncidents = incidents.filter { it.status != IncidentStatus.RESOLVED.name }
        val criticalOpen = openIncidents.filter { it.severity == IncidentSeverity.CRITICAL.name }
        val highOpen = openIncidents.filter { it.severity == IncidentSeverity.HIGH.name }
        val failedInspections = inspections.filter {
            it.inspection.overallStatus == InspectionStatus.FAIL.name
        }
        val dayAgo = System.currentTimeMillis() - 86_400_000L
        val inspectionsToday = inspections.count { it.inspection.createdAt >= dayAgo }
        val latestInspection = inspections.firstOrNull()?.inspection
        val unackedLogs = logs.filter { !it.acknowledged }
        val urgentUnacked = unackedLogs.firstOrNull { it.priority == LogPriority.URGENT.name }
            ?: unackedLogs.firstOrNull { it.priority == LogPriority.WARNING.name }

        val safetyState = when {
            criticalOpen.isNotEmpty() || latestInspection?.airQualityStatus == AirQualityStatus.DANGER.name ->
                MineSafetyState.CRITICAL
            highOpen.isNotEmpty() ||
                failedInspections.isNotEmpty() ||
                latestInspection?.airQualityStatus == AirQualityStatus.CAUTION.name ->
                MineSafetyState.CAUTION
            else -> MineSafetyState.SAFE
        }

        return DashboardSummary(
            overallMineStatus = safetyState,
            openIncidentsCount = openIncidents.size,
            criticalOpenCount = criticalOpen.size,
            inspectionsTodayCount = inspectionsToday,
            totalZonesCount = zones.size,
            totalCrewUnderground = zones.sumOf { it.activeCrewCount },
            unacknowledgedLogsCount = unackedLogs.size,
            failedInspectionsCount = failedInspections.size,
            latestAirReading = latestInspection,
            urgentUnackedLog = urgentUnacked,
        )
    }

    fun saveZone(zone: ZoneEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveZone(zone)
            _events.emit(if (zone.id == 0L) "Zone added locally" else "Zone updated")
            onDone(id)
        }
    }

    fun deleteZone(zone: ZoneEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteZone(zone)
            _events.emit("Zone deleted")
            onDone()
        }
    }

    fun saveInspection(
        inspection: InspectionEntity,
        items: List<InspectionCheckItemEntity>,
        onDone: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.inspections
                .find { it.inspection.id == inspection.id }
                ?.inspection
                ?.photoUri
            val id = repository.saveInspection(inspection, items, uiState.value.settings)
            if (previousPhoto != null && previousPhoto != inspection.photoUri) {
                EvidenceStorage.deleteIfPrivateFile(previousPhoto, getApplication())
            }
            _events.emit("Inspection saved")
            onDone(id)
        }
    }

    fun deleteInspection(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.inspections
                .find { it.inspection.id == id }
                ?.inspection
                ?.photoUri
            repository.deleteInspection(id)
            EvidenceStorage.deleteIfPrivateFile(previousPhoto, getApplication())
            _events.emit("Inspection removed")
            onDone()
        }
    }

    fun saveIncident(incident: IncidentEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.incidents
                .find { it.id == incident.id }
                ?.photoUri
            val id = repository.saveIncident(incident)
            if (previousPhoto != null && previousPhoto != incident.photoUri) {
                EvidenceStorage.deleteIfPrivateFile(previousPhoto, getApplication())
            }
            _events.emit(if (incident.id == 0L) "Incident logged" else "Incident updated")
            onDone(id)
        }
    }

    fun updateIncidentStatus(
        incident: IncidentEntity,
        newStatus: IncidentStatus,
        resolutionNote: String = incident.resolutionNote,
    ) {
        viewModelScope.launch {
            repository.updateIncidentStatus(incident, newStatus, resolutionNote)
            _events.emit("Status updated to ${newStatus.label}")
        }
    }

    fun deleteIncident(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.incidents
                .find { it.id == id }
                ?.photoUri
            repository.deleteIncident(id)
            EvidenceStorage.deleteIfPrivateFile(previousPhoto, getApplication())
            _events.emit("Incident deleted")
            onDone()
        }
    }

    fun addShiftLog(log: ShiftLogEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addShiftLog(log)
            _events.emit("Shift handover note saved")
            onDone()
        }
    }

    fun updateShiftLog(log: ShiftLogEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateShiftLog(log)
            _events.emit("Shift handover note updated")
            onDone()
        }
    }

    fun toggleShiftLogAcknowledged(log: ShiftLogEntity) {
        viewModelScope.launch {
            repository.setShiftLogAcknowledged(log.id, !log.acknowledged)
            _events.emit(if (!log.acknowledged) "Note acknowledged" else "Marked pending")
        }
    }

    fun deleteShiftLog(id: Long) {
        viewModelScope.launch {
            repository.deleteShiftLog(id)
            _events.emit("Shift note removed")
        }
    }

    fun updateProfile(
        inspectorName: String,
        badgeId: String,
        mineSiteName: String,
        defaultShift: ShiftType,
    ) {
        viewModelScope.launch {
            preferences.updateProfile(inspectorName, badgeId, mineSiteName, defaultShift)
            _events.emit("Inspector profile updated")
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.updateThemeMode(mode)
        }
    }

    fun updateThresholds(minOxygen: Float, maxMethane: Int, maxCo: Int) {
        viewModelScope.launch {
            preferences.updateThresholds(minOxygen, maxMethane, maxCo)
            _events.emit("Gas alert thresholds updated")
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(message)
        }
    }
}
