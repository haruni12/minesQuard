package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class UserRole(val label: String, val description: String) {
    WORKER("Mine Worker", "Report underground conditions, hazards, and shift updates"),
    SUPERVISOR("Supervisor", "Receive, review, and act on underground worker reports");

    companion object {
        fun from(value: String): UserRole = entries.find { it.name == value } ?: WORKER
    }
}

enum class ShiftType(val label: String, val hours: String) {
    MORNING("Morning", "06:00–14:00"),
    AFTERNOON("Afternoon", "14:00–22:00"),
    NIGHT("Night", "22:00–06:00");

    companion object {
        fun from(value: String): ShiftType = entries.find { it.name == value } ?: MORNING
    }
}

enum class RiskLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun from(value: String): RiskLevel = entries.find { it.name == value } ?: LOW
    }
}

enum class InspectionStatus(val label: String) {
    PASS("Pass"),
    CAUTION("Caution"),
    FAIL("Fail");

    companion object {
        fun from(value: String): InspectionStatus = entries.find { it.name == value } ?: PASS
    }
}

enum class AirQualityStatus(val label: String) {
    SAFE("Safe"),
    CAUTION("Caution"),
    DANGER("Danger");

    companion object {
        fun from(value: String): AirQualityStatus = entries.find { it.name == value } ?: SAFE
    }
}

enum class CheckResult(val label: String) {
    PASS("Pass"),
    FAIL("Fail"),
    NA("N/A");

    companion object {
        fun from(value: String): CheckResult = entries.find { it.name == value } ?: PASS
    }
}

enum class IncidentCategory(val label: String) {
    ROCKFALL("Rockfall / Ground"),
    GAS_LEAK("Gas Detection"),
    VENTILATION("Ventilation"),
    EQUIPMENT("Equipment Failure"),
    ELECTRICAL("Electrical Hazard"),
    WATER_INGRESS("Water Ingress"),
    INJURY("Worker Injury"),
    OTHER("Other Hazard");

    companion object {
        fun from(value: String): IncidentCategory = entries.find { it.name == value } ?: OTHER
    }
}

enum class IncidentSeverity(val label: String, val rank: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4);

    companion object {
        fun from(value: String): IncidentSeverity = entries.find { it.name == value } ?: MEDIUM
    }
}

enum class IncidentStatus(val label: String) {
    OPEN("Open"),
    INVESTIGATING("Investigating"),
    RESOLVED("Resolved");

    companion object {
        fun from(value: String): IncidentStatus = entries.find { it.name == value } ?: OPEN
    }
}

enum class LogPriority(val label: String) {
    INFO("Info"),
    WARNING("Warning"),
    URGENT("Urgent");

    companion object {
        fun from(value: String): LogPriority = entries.find { it.name == value } ?: INFO
    }
}

@Entity(tableName = "zones")
data class ZoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val sector: String,
    val depthMeters: Int,
    val activeCrewCount: Int,
    val riskLevel: String = RiskLevel.LOW.name,
    val lastInspectedAt: Long? = null,
    val notes: String = "",
)

@Entity(
    tableName = "inspections",
    indices = [Index("zoneId"), Index("createdAt")],
)
data class InspectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referenceCode: String,
    val zoneId: Long,
    val zoneName: String,
    val inspectorName: String,
    val shift: String = ShiftType.MORNING.name,
    val overallStatus: String = InspectionStatus.PASS.name,
    val airQualityStatus: String = AirQualityStatus.SAFE.name,
    val oxygenPercent: Float = 20.9f,
    val methanePpm: Int = 120,
    val coPpm: Int = 4,
    val temperatureC: Float = 24.5f,
    val humidityPercent: Int = 62,
    val summaryNotes: String = "",
    val photoUri: String? = null,
    val submittedByRole: String = UserRole.WORKER.name,
    val reviewedBySupervisor: Boolean = false,
    val supervisorName: String = "",
    val supervisorComment: String = "",
    val reviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "inspection_check_items",
    foreignKeys = [
        ForeignKey(
            entity = InspectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["inspectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("inspectionId")],
)
data class InspectionCheckItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inspectionId: Long,
    val category: String,
    val title: String,
    val result: String = CheckResult.PASS.name,
    val comment: String = "",
    val sortOrder: Int = 0,
)

data class InspectionWithItems(
    @Embedded val inspection: InspectionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "inspectionId",
    )
    val items: List<InspectionCheckItemEntity>,
) {
    val sortedItems: List<InspectionCheckItemEntity>
        get() = items.sortedBy { it.sortOrder }

    val passedCount: Int
        get() = items.count { it.result == CheckResult.PASS.name }

    val failedCount: Int
        get() = items.count { it.result == CheckResult.FAIL.name }

    val applicableCount: Int
        get() = items.count { it.result != CheckResult.NA.name }
}

@Entity(
    tableName = "incidents",
    indices = [Index("zoneId"), Index("reportedAt"), Index("status")],
)
data class IncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referenceCode: String,
    val title: String,
    val category: String = IncidentCategory.OTHER.name,
    val severity: String = IncidentSeverity.MEDIUM.name,
    val status: String = IncidentStatus.OPEN.name,
    val zoneId: Long? = null,
    val zoneName: String,
    val depthMeters: Int = 0,
    val reportedBy: String,
    val description: String,
    val immediateAction: String = "",
    val photoUri: String? = null,
    val submittedByRole: String = UserRole.WORKER.name,
    val reviewedBySupervisor: Boolean = false,
    val supervisorName: String = "",
    val supervisorComment: String = "",
    val reviewedAt: Long? = null,
    val reportedAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val resolutionNote: String = "",
)

@Entity(
    tableName = "shift_logs",
    indices = [Index("createdAt"), Index("shift")],
)
data class ShiftLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorName: String,
    val role: String,
    val authorRoleType: String = UserRole.WORKER.name,
    val shift: String = ShiftType.MORNING.name,
    val zoneName: String = "All Zones",
    val message: String,
    val priority: String = LogPriority.INFO.name,
    val acknowledged: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
