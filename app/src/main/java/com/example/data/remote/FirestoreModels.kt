package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "WORKER",
    val siteCode: String = "",
    val supervisorUid: String = "",
    val mineSiteName: String = "",
    val badgeId: String = "",
    val contactEmail: String = "",
    val phoneNumber: String = "",
    val jobTitle: String = "",
    val emergencyContact: String = "",
    val defaultShift: String = "MORNING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MineSiteDoc(
    @DocumentId val id: String = "",
    val siteCode: String = "",
    val mineSiteName: String = "",
    val supervisorUid: String = "",
    val supervisorName: String = "",
    val minOxygenPercent: Double = 19.5,
    val maxMethanePpm: Long = 1000L,
    val maxCoPpm: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ZoneDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val supervisorUid: String = "",
    val siteCode: String = "",
    val code: String = "",
    val name: String = "",
    val sector: String = "General",
    val depthMeters: Long = 0L,
    val activeCrewCount: Long = 0L,
    val riskLevel: String = "LOW",
    val lastInspectedAt: Timestamp? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InspectionCheckItemMap(
    val category: String = "",
    val title: String = "",
    val result: String = "PASS",
    val comment: String = "",
    val sortOrder: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class InspectionDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val supervisorUid: String = "",
    val siteCode: String = "",
    val referenceCode: String = "",
    val zoneDocId: String? = null,
    val zoneName: String = "",
    val inspectorName: String = "",
    val shift: String = "MORNING",
    val overallStatus: String = "PASS",
    val airQualityStatus: String = "SAFE",
    val oxygenPercent: Double = 20.9,
    val methanePpm: Long = 0L,
    val coPpm: Long = 0L,
    val temperatureC: Double = 24.0,
    val humidityPercent: Long = 60L,
    val summaryNotes: String = "",
    val photoUri: String? = null,
    val items: List<Map<String, Any?>> = emptyList(),
    val submittedByRole: String = "WORKER",
    val reviewedBySupervisor: Boolean = false,
    val supervisorName: String = "",
    val supervisorComment: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IncidentDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val supervisorUid: String = "",
    val siteCode: String = "",
    val referenceCode: String = "",
    val title: String = "",
    val category: String = "OTHER",
    val severity: String = "MEDIUM",
    val status: String = "OPEN",
    val zoneDocId: String? = null,
    val zoneName: String = "",
    val depthMeters: Long = 0L,
    val reportedBy: String = "",
    val description: String = "",
    val immediateAction: String = "",
    val photoUri: String? = null,
    val submittedByRole: String = "WORKER",
    val reviewedBySupervisor: Boolean = false,
    val supervisorName: String = "",
    val supervisorComment: String = "",
    val reviewedAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null,
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShiftLogDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val supervisorUid: String = "",
    val siteCode: String = "",
    val authorName: String = "",
    val role: String = "",
    val authorRoleType: String = "WORKER",
    val shift: String = "MORNING",
    val zoneName: String = "All Zones",
    val message: String = "",
    val priority: String = "INFO",
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
