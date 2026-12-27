package com.example.ui

import androidx.lifecycle.ViewModel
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
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserRole
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.remote.MineQuardFirestoreRepository
import com.example.data.remote.MineSiteDoc
import com.example.data.remote.UserAccountDoc
import com.example.data.remote.extractFirestoreError
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AccountGateState {
    data object Loading : AccountGateState
    data object NeedsSetup : AccountGateState
    data class Ready(val account: UserAccountDoc) : AccountGateState
    data class Error(val message: String) : AccountGateState
}

data class DashboardSummary(
    val overallMineStatus: MineSafetyState = MineSafetyState.SAFE,
    val openIncidentsCount: Int = 0,
    val criticalOpenCount: Int = 0,
    val inspectionsTodayCount: Int = 0,
    val totalZonesCount: Int = 0,
    val totalCrewUnderground: Int = 0,
    val unacknowledgedLogsCount: Int = 0,
    val unreviewedInspectionsCount: Int = 0,
    val unreviewedIncidentsCount: Int = 0,
    val failedInspectionsCount: Int = 0,
    val latestAirReading: InspectionEntity? = null,
    val urgentUnackedLog: ShiftLogEntity? = null,
) {
    val pendingWorkerReportsCount: Int
        get() = unreviewedInspectionsCount + unreviewedIncidentsCount
}

enum class MineSafetyState(val label: String, val subtitle: String) {
    SAFE("All Systems Clear", "No critical open hazards or gas alerts"),
    CAUTION("Caution Active", "Review open warnings & elevated readings"),
    CRITICAL("Critical Alert", "Immediate attention required underground"),
}

data class MineQuardUiState(
    val isLoading: Boolean = true,
    val currentUserId: String = "",
    val accountState: AccountGateState = AccountGateState.Loading,
    val isSubmittingAccount: Boolean = false,
    val accountError: String? = null,
    val accountProfile: UserAccountDoc? = null,
    val siteInfo: MineSiteDoc? = null,
    val supervisorName: String = "",
    val siteTeam: List<UserAccountDoc> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val zones: List<ZoneEntity> = emptyList(),
    val inspections: List<InspectionWithItems> = emptyList(),
    val incidents: List<IncidentEntity> = emptyList(),
    val shiftLogs: List<ShiftLogEntity> = emptyList(),
    val shiftLogAuthorIds: Map<Long, String> = emptyMap(),
    val summary: DashboardSummary = DashboardSummary(),
)

private data class SiteDataSnapshot(
    val zones: List<ZoneEntity> = emptyList(),
    val inspections: List<InspectionWithItems> = emptyList(),
    val incidents: List<IncidentEntity> = emptyList(),
    val shiftLogFeed: MineQuardFirestoreRepository.ShiftLogFeed = MineQuardFirestoreRepository.ShiftLogFeed(),
    val siteTeam: List<UserAccountDoc> = emptyList(),
    val siteInfo: MineSiteDoc? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MineQuardViewModel(
    private val repository: MineQuardFirestoreRepository,
    private val preferences: UserPreferencesRepository,
    private val currentUserId: String,
    private val onDeleteLocalPhoto: (String?) -> Unit = {},
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isSubmittingAccount = MutableStateFlow(false)
    private val _accountError = MutableStateFlow<String?>(null)
    private val _retryTick = MutableStateFlow(0)

    private val accountFlow: Flow<AccountGateState> = _retryTick.flatMapLatest {
        repository.observeAccount(currentUserId)
            .map<UserAccountDoc?, AccountGateState> { account ->
                if (account == null) AccountGateState.NeedsSetup else AccountGateState.Ready(account)
            }
            .catch { error ->
                val fsError = extractFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(AccountGateState.Error((fsError ?: error).localizedMessage ?: "Failed to load account"))
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountGateState.Loading,
    )

    private val siteDataFlow: Flow<SiteDataSnapshot> = accountFlow.flatMapLatest { gate ->
        if (gate !is AccountGateState.Ready) {
            flowOf(SiteDataSnapshot())
        } else {
            val account = gate.account
            val role = UserRole.from(account.role)
            val siteMetaFlow = combine(
                if (role == UserRole.SUPERVISOR) {
                    repository.observeSiteTeam(currentUserId).catch { error ->
                        handleStreamException(error, "team roster")
                        emit(emptyList())
                    }
                } else {
                    flowOf(emptyList())
                },
                repository.observeSite(account.siteCode).catch { error ->
                    handleStreamException(error, "site info")
                    emit(null)
                },
            ) { team, site -> team to site }

            combine(
                repository.observeZones(account).catch { error ->
                    handleStreamException(error, "zones")
                    emit(emptyList())
                },
                repository.observeInspections(currentUserId, role).catch { error ->
                    handleStreamException(error, "inspections")
                    emit(emptyList())
                },
                repository.observeIncidents(currentUserId, role).catch { error ->
                    handleStreamException(error, "incidents")
                    emit(emptyList())
                },
                repository.observeShiftLogs(account).catch { error ->
                    handleStreamException(error, "shift notes")
                    emit(MineQuardFirestoreRepository.ShiftLogFeed())
                },
                siteMetaFlow,
            ) { zones, inspections, incidents, logFeed, (team, siteInfo) ->
                SiteDataSnapshot(
                    zones = zones,
                    inspections = inspections,
                    incidents = incidents,
                    shiftLogFeed = logFeed,
                    siteTeam = team,
                    siteInfo = siteInfo,
                )
            }
        }
    }

    val uiState: StateFlow<MineQuardUiState> = combine(
        accountFlow,
        preferences.settingsFlow,
        siteDataFlow,
        _isSubmittingAccount,
        _accountError,
    ) { gate, localSettings, data, submitting, errorMsg ->
        val readyAccount = (gate as? AccountGateState.Ready)?.account
        val siteInfo = data.siteInfo
        val mergedSettings = if (readyAccount != null) {
            localSettings.copy(
                userRole = UserRole.from(readyAccount.role),
                hasSelectedRole = true,
                siteCode = readyAccount.siteCode,
                supervisorUid = readyAccount.supervisorUid,
                inspectorName = readyAccount.displayName,
                badgeId = readyAccount.badgeId,
                mineSiteName = siteInfo?.mineSiteName?.takeIf { it.isNotBlank() } ?: readyAccount.mineSiteName,
                defaultShift = ShiftType.from(readyAccount.defaultShift),
                minOxygenPercent = siteInfo?.minOxygenPercent?.toFloat() ?: localSettings.minOxygenPercent,
                maxMethanePpm = siteInfo?.maxMethanePpm?.toInt() ?: localSettings.maxMethanePpm,
                maxCoPpm = siteInfo?.maxCoPpm?.toInt() ?: localSettings.maxCoPpm,
            )
        } else {
            localSettings.copy(hasSelectedRole = false)
        }

        val resolvedSupervisorName = when {
            readyAccount != null && UserRole.from(readyAccount.role) == UserRole.SUPERVISOR ->
                readyAccount.displayName
            !siteInfo?.supervisorName.isNullOrBlank() -> siteInfo?.supervisorName ?: "Site Supervisor"
            else -> "Site Supervisor"
        }

        val logs = data.shiftLogFeed.logs
        val summary = computeSummary(data.zones, data.inspections, data.incidents, logs)
        MineQuardUiState(
            isLoading = gate is AccountGateState.Loading,
            currentUserId = currentUserId,
            accountState = gate,
            isSubmittingAccount = submitting,
            accountError = errorMsg,
            accountProfile = readyAccount,
            siteInfo = siteInfo,
            supervisorName = resolvedSupervisorName,
            siteTeam = data.siteTeam,
            settings = mergedSettings,
            zones = data.zones,
            inspections = data.inspections,
            incidents = data.incidents,
            shiftLogs = logs,
            shiftLogAuthorIds = data.shiftLogFeed.authorUidsById,
            summary = summary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MineQuardUiState(),
    )

    private fun handleStreamException(error: Throwable, label: String) {
        val fsError = extractFirestoreError(error)
        if (fsError == null && error is CancellationException) throw error
        _events.tryEmit("Unable to sync $label: ${(fsError ?: error).localizedMessage ?: "Permission or network error"}")
    }

    private fun currentAccount(): UserAccountDoc? =
        (uiState.value.accountState as? AccountGateState.Ready)?.account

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
        val unreviewedInspections = inspections.count { !it.inspection.reviewedBySupervisor }
        val unreviewedIncidents = incidents.count { !it.reviewedBySupervisor }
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
            unreviewedInspectionsCount = unreviewedInspections,
            unreviewedIncidentsCount = unreviewedIncidents,
            failedInspectionsCount = failedInspections.size,
            latestAirReading = latestInspection,
            urgentUnackedLog = urgentUnacked,
        )
    }

    fun retryLoadAccount() {
        _accountError.value = null
        _retryTick.value += 1
    }

    fun createSupervisorAccount(
        displayName: String,
        mineSiteName: String,
        siteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) {
        viewModelScope.launch {
            _isSubmittingAccount.value = true
            _accountError.value = null
            val result = repository.createSupervisorAccount(
                displayName = displayName,
                mineSiteName = mineSiteName,
                rawSiteCode = siteCode,
                badgeId = badgeId,
                contactEmail = contactEmail,
                phoneNumber = phoneNumber,
                jobTitle = jobTitle,
                emergencyContact = emergencyContact,
                defaultShift = defaultShift,
            )
            _isSubmittingAccount.value = false
            result.onSuccess {
                _events.emit("Supervisor site ${it.siteCode} created")
            }.onFailure { err ->
                _accountError.value = err.localizedMessage ?: "Failed to create Supervisor account"
            }
        }
    }

    fun createWorkerAccount(
        displayName: String,
        siteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) {
        viewModelScope.launch {
            _isSubmittingAccount.value = true
            _accountError.value = null
            val result = repository.createWorkerAccount(
                displayName = displayName,
                rawSiteCode = siteCode,
                badgeId = badgeId,
                contactEmail = contactEmail,
                phoneNumber = phoneNumber,
                jobTitle = jobTitle,
                emergencyContact = emergencyContact,
                defaultShift = defaultShift,
            )
            _isSubmittingAccount.value = false
            result.onSuccess {
                _events.emit("Joined site ${it.siteCode} as Mine Worker")
            }.onFailure { err ->
                _accountError.value = err.localizedMessage ?: "Failed to join mine site"
            }
        }
    }

    fun saveZone(zone: ZoneEntity, onDone: (Long) -> Unit = {}) {
        val account = currentAccount() ?: run {
            emitMessage("Please finish setting up your account first.")
            return
        }
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only Supervisors can create or edit underground zones.")
            return
        }
        viewModelScope.launch {
            val result = repository.saveZone(account, zone)
            result.onSuccess { id ->
                _events.emit(if (zone.id == 0L) "Zone synced to site" else "Zone updated")
                onDone(id)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not save zone")
            }
        }
    }

    fun deleteZone(zone: ZoneEntity, onDone: () -> Unit = {}) {
        val account = currentAccount() ?: return
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only Supervisors can delete underground zones.")
            return
        }
        viewModelScope.launch {
            val result = repository.deleteZone(account, zone)
            result.onSuccess {
                _events.emit("Zone deleted")
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not delete zone")
            }
        }
    }

    fun saveInspection(
        inspection: InspectionEntity,
        items: List<InspectionCheckItemEntity>,
        onDone: (Long) -> Unit = {},
    ) {
        val account = currentAccount() ?: run {
            emitMessage("Please finish setting up your account first.")
            return
        }
        viewModelScope.launch {
            val previousPhoto = uiState.value.inspections
                .find { it.inspection.id == inspection.id }
                ?.inspection
                ?.photoUri
            val result = repository.saveInspection(account, inspection, items, uiState.value.settings)
            result.onSuccess { id ->
                if (previousPhoto != null && previousPhoto != inspection.photoUri) {
                    onDeleteLocalPhoto(previousPhoto)
                }
                _events.emit("Inspection sent to site")
                onDone(id)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not save inspection")
            }
        }
    }

    fun deleteInspection(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.inspections
                .find { it.inspection.id == id }
                ?.inspection
                ?.photoUri
            val result = repository.deleteInspection(id)
            result.onSuccess {
                onDeleteLocalPhoto(previousPhoto)
                _events.emit("Inspection removed")
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not delete inspection")
            }
        }
    }

    fun saveIncident(incident: IncidentEntity, onDone: (Long) -> Unit = {}) {
        val account = currentAccount() ?: run {
            emitMessage("Please finish setting up your account first.")
            return
        }
        viewModelScope.launch {
            val previousPhoto = uiState.value.incidents
                .find { it.id == incident.id }
                ?.photoUri
            val result = repository.saveIncident(account, incident)
            result.onSuccess { id ->
                if (previousPhoto != null && previousPhoto != incident.photoUri) {
                    onDeleteLocalPhoto(previousPhoto)
                }
                _events.emit(if (incident.id == 0L) "Incident reported to supervisor" else "Incident updated")
                onDone(id)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not save incident")
            }
        }
    }

    fun updateIncidentStatus(
        incident: IncidentEntity,
        newStatus: IncidentStatus,
        resolutionNote: String = incident.resolutionNote,
    ) {
        val account = currentAccount() ?: return
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only Supervisors can change investigation status.")
            return
        }
        viewModelScope.launch {
            val result = repository.updateIncidentStatus(account, incident, newStatus, resolutionNote)
            result.onSuccess {
                _events.emit("Status updated to ${newStatus.label}")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not update incident status")
            }
        }
    }

    fun deleteIncident(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val previousPhoto = uiState.value.incidents
                .find { it.id == id }
                ?.photoUri
            val result = repository.deleteIncident(id)
            result.onSuccess {
                onDeleteLocalPhoto(previousPhoto)
                _events.emit("Incident deleted")
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not delete incident")
            }
        }
    }

    fun addShiftLog(log: ShiftLogEntity, onDone: () -> Unit = {}) {
        val account = currentAccount() ?: run {
            emitMessage("Please finish setting up your account first.")
            return
        }
        viewModelScope.launch {
            val result = repository.saveShiftLog(account, log.copy(id = 0L))
            result.onSuccess {
                _events.emit("Shift handover note sent")
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not send shift note")
            }
        }
    }

    fun updateShiftLog(log: ShiftLogEntity, onDone: () -> Unit = {}) {
        val account = currentAccount() ?: run {
            emitMessage("Please finish setting up your account first.")
            return
        }
        viewModelScope.launch {
            val result = repository.saveShiftLog(account, log)
            result.onSuccess {
                _events.emit("Shift handover note updated")
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not update shift note")
            }
        }
    }

    fun toggleShiftLogAcknowledged(log: ShiftLogEntity) {
        viewModelScope.launch {
            val result = repository.setShiftLogAcknowledged(log.id, !log.acknowledged)
            result.onSuccess {
                _events.emit(if (!log.acknowledged) "Note acknowledged" else "Marked pending")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not update note acknowledgement")
            }
        }
    }

    fun deleteShiftLog(id: Long) {
        viewModelScope.launch {
            val result = repository.deleteShiftLog(id)
            result.onSuccess {
                _events.emit("Shift note removed")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not remove shift note")
            }
        }
    }

    fun markInspectionReviewed(inspection: InspectionEntity, comment: String) {
        val account = currentAccount() ?: return
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only Supervisors can review safety inspections.")
            return
        }
        viewModelScope.launch {
            val result = repository.markInspectionReviewed(account, inspection, comment)
            result.onSuccess {
                _events.emit("Inspection marked reviewed")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not mark inspection reviewed")
            }
        }
    }

    fun markIncidentReviewed(incident: IncidentEntity, comment: String) {
        val account = currentAccount() ?: return
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only Supervisors can review incidents.")
            return
        }
        viewModelScope.launch {
            val result = repository.markIncidentReviewed(account, incident, comment)
            result.onSuccess {
                _events.emit("Incident reviewed & feedback sent")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not save supervisor review")
            }
        }
    }

    fun updateProfile(
        inspectorName: String,
        badgeId: String,
        mineSiteName: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ) {
        val account = currentAccount() ?: return
        viewModelScope.launch {
            val result = repository.updateAccountProfile(
                account = account,
                displayName = inspectorName,
                badgeId = badgeId,
                mineSiteName = mineSiteName,
                contactEmail = contactEmail,
                phoneNumber = phoneNumber,
                jobTitle = jobTitle,
                emergencyContact = emergencyContact,
                defaultShift = defaultShift,
            )
            result.onSuccess {
                _events.emit("Profile updated")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not update profile")
            }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.updateThemeMode(mode)
        }
    }

    fun updateThresholds(minOxygen: Float, maxMethane: Int, maxCo: Int) {
        val account = currentAccount() ?: return
        if (UserRole.from(account.role) != UserRole.SUPERVISOR) {
            emitMessage("Only your Supervisor can modify site gas alert thresholds.")
            return
        }
        viewModelScope.launch {
            val result = repository.updateSiteThresholds(account, minOxygen, maxMethane, maxCo)
            preferences.updateThresholds(minOxygen, maxMethane, maxCo)
            result.onSuccess {
                _events.emit("Site gas alert thresholds updated")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Could not sync gas alert thresholds")
            }
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(message)
        }
    }
}
