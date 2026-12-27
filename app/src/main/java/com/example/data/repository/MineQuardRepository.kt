package com.example.data.repository

import com.example.data.local.AirQualityStatus
import com.example.data.local.CheckResult
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionCheckItemEntity
import com.example.data.local.InspectionEntity
import com.example.data.local.InspectionStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.MineQuardDatabase
import com.example.data.local.ShiftLogEntity
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import kotlinx.coroutines.flow.Flow

class MineQuardRepository(private val database: MineQuardDatabase) {
    private val zoneDao = database.zoneDao()
    private val inspectionDao = database.inspectionDao()
    private val incidentDao = database.incidentDao()
    private val shiftLogDao = database.shiftLogDao()

    val zones: Flow<List<ZoneEntity>> = zoneDao.observeAllZones()
    val inspections: Flow<List<InspectionWithItems>> = inspectionDao.observeAllInspectionsWithItems()
    val incidents: Flow<List<IncidentEntity>> = incidentDao.observeAllIncidents()
    val shiftLogs: Flow<List<ShiftLogEntity>> = shiftLogDao.observeAllLogs()

    fun observeZone(id: Long): Flow<ZoneEntity?> = zoneDao.observeZone(id)
    fun observeInspection(id: Long): Flow<InspectionWithItems?> = inspectionDao.observeInspectionWithItems(id)
    fun observeIncident(id: Long): Flow<IncidentEntity?> = incidentDao.observeIncident(id)

    suspend fun saveZone(zone: ZoneEntity): Long {
        return if (zone.id == 0L) {
            zoneDao.insertZone(zone)
        } else {
            zoneDao.updateZone(zone)
            zone.id
        }
    }

    suspend fun deleteZone(zone: ZoneEntity) = zoneDao.deleteZone(zone)

    suspend fun saveInspection(
        inspection: InspectionEntity,
        items: List<InspectionCheckItemEntity>,
        settings: UserSettings,
    ): Long {
        val airQuality = evaluateAirQuality(
            oxygenPercent = inspection.oxygenPercent,
            methanePpm = inspection.methanePpm,
            coPpm = inspection.coPpm,
            settings = settings,
        )
        val overall = evaluateOverallStatus(airQuality, items)
        val now = System.currentTimeMillis()
        val refCode = inspection.referenceCode.ifBlank {
            "INS-${(now / 1000L) % 10000L}"
        }
        val finalized = inspection.copy(
            referenceCode = refCode,
            airQualityStatus = airQuality.name,
            overallStatus = overall.name,
            updatedAt = now,
        )
        val savedId = inspectionDao.saveInspectionWithItems(finalized, items)
        zoneDao.updateLastInspected(finalized.zoneId, finalized.createdAt)
        return savedId
    }

    suspend fun deleteInspection(id: Long) = inspectionDao.deleteInspectionById(id)

    suspend fun markInspectionReviewed(
        inspection: InspectionEntity,
        supervisorName: String,
        comment: String,
    ) {
        inspectionDao.updateInspection(
            inspection.copy(
                reviewedBySupervisor = true,
                supervisorName = supervisorName.ifBlank { "Supervisor" },
                supervisorComment = comment.trim(),
                reviewedAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun saveIncident(incident: IncidentEntity): Long {
        val now = System.currentTimeMillis()
        val refCode = incident.referenceCode.ifBlank {
            "INC-${(now / 1000L) % 1000L}"
        }
        val resolvedAt = when {
            incident.status == IncidentStatus.RESOLVED.name -> incident.resolvedAt ?: now
            else -> null
        }
        val toSave = incident.copy(referenceCode = refCode, resolvedAt = resolvedAt)
        return if (toSave.id == 0L) {
            incidentDao.insertIncident(toSave)
        } else {
            incidentDao.updateIncident(toSave)
            toSave.id
        }
    }

    suspend fun markIncidentReviewed(
        incident: IncidentEntity,
        supervisorName: String,
        comment: String,
    ) {
        incidentDao.updateIncident(
            incident.copy(
                reviewedBySupervisor = true,
                supervisorName = supervisorName.ifBlank { "Supervisor" },
                supervisorComment = comment.trim(),
                reviewedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updateIncidentStatus(
        incident: IncidentEntity,
        newStatus: IncidentStatus,
        resolutionNote: String = incident.resolutionNote,
    ) {
        val resolvedAt = if (newStatus == IncidentStatus.RESOLVED) System.currentTimeMillis() else null
        incidentDao.updateIncident(
            incident.copy(
                status = newStatus.name,
                resolvedAt = resolvedAt,
                resolutionNote = resolutionNote,
            ),
        )
    }

    suspend fun deleteIncident(id: Long) = incidentDao.deleteIncidentById(id)

    suspend fun addShiftLog(log: ShiftLogEntity): Long = shiftLogDao.insertLog(log)

    suspend fun updateShiftLog(log: ShiftLogEntity) = shiftLogDao.updateLog(log)

    suspend fun setShiftLogAcknowledged(id: Long, acknowledged: Boolean) =
        shiftLogDao.setAcknowledged(id, acknowledged)

    suspend fun deleteShiftLog(id: Long) = shiftLogDao.deleteLogById(id)

    companion object {
        fun evaluateAirQuality(
            oxygenPercent: Float,
            methanePpm: Int,
            coPpm: Int,
            settings: UserSettings,
        ): AirQualityStatus {
            val danger = oxygenPercent < settings.minOxygenPercent ||
                methanePpm >= settings.maxMethanePpm ||
                coPpm >= settings.maxCoPpm
            if (danger) return AirQualityStatus.DANGER

            val caution = oxygenPercent < (settings.minOxygenPercent + 0.6f) ||
                methanePpm >= (settings.maxMethanePpm * 0.5f) ||
                coPpm >= (settings.maxCoPpm * 0.5f)
            return if (caution) AirQualityStatus.CAUTION else AirQualityStatus.SAFE
        }

        fun evaluateOverallStatus(
            airQuality: AirQualityStatus,
            items: List<InspectionCheckItemEntity>,
        ): InspectionStatus {
            val failCount = items.count { it.result == CheckResult.FAIL.name }
            return when {
                airQuality == AirQualityStatus.DANGER || failCount >= 2 -> InspectionStatus.FAIL
                airQuality == AirQualityStatus.CAUTION || failCount == 1 -> InspectionStatus.CAUTION
                else -> InspectionStatus.PASS
            }
        }
    }
}

object EmergencyGuideData {
    data class GuideSection(val title: String, val badge: String, val points: List<String>)

    val sections = listOf(
        GuideSection(
            title = "Gas Detection Action Levels",
            badge = "AIR QUALITY",
            points = listOf(
                "Oxygen (O₂): Normal 20.9%. Caution below 20.1%. Evacuate immediately below 19.5%.",
                "Methane (CH₄): Safe under 500 ppm. Stop hot work at 500 ppm. Evacuate at 1,000+ ppm.",
                "Carbon Monoxide (CO): Safe under 12 ppm. Ventilate immediately above 25 ppm.",
                "Never re-enter a suspended heading alone after a gas alarm.",
            ),
        ),
        GuideSection(
            title = "Rockfall / Ground Instability",
            badge = "GROUND",
            points = listOf(
                "Listen for popping timbers, dust sifting, or sudden drips from roof fractures.",
                "Withdraw all crew straight back toward the nearest steel-supported drift.",
                "Barricade entry at least 8m from the hazard line and hang red danger tape.",
                "Do not attempt scaling alone; log a Critical incident for the ground support team.",
            ),
        ),
        GuideSection(
            title = "Evacuation Signals",
            badge = "EMERGENCY",
            points = listOf(
                "3 Rapid Horn Blasts / Pipe Strikes: Immediate evacuation to Shaft A refuge.",
                "Continuous Air Horn: Underground fire or severe gas leak — deploy self-rescuers.",
                "Account for all active zone crew counts at the surface muster board.",
                "Keep primary and secondary escape routes clear of ore carts and cables at all times.",
            ),
        ),
        GuideSection(
            title = "Surface Emergency Protocol",
            badge = "COMMS",
            points = listOf(
                "When exiting underground with logged incidents, share reports from this app immediately.",
                "State: Mine Zone Code, Depth (m), Crew Count, Hazard Type, and Time Observed.",
                "Keep spare flashlights, water, and calibrated gas meter at Shaft A station.",
            ),
        ),
    )
}
