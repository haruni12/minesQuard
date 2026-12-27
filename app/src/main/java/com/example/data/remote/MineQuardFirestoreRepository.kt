package com.example.data.remote

import com.example.data.local.CheckResult
import com.example.data.local.IncidentCategory
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionCheckItemEntity
import com.example.data.local.InspectionEntity
import com.example.data.local.InspectionStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.LogPriority
import com.example.data.local.RiskLevel
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import com.example.data.repository.MineQuardRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class MineQuardFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val nextLocalId = AtomicLong(1L)
    private val docToLocalId = ConcurrentHashMap<String, Long>()
    private val localToDocId = ConcurrentHashMap<Long, String>()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun idFor(docId: String): Long {
        if (docId.isBlank()) return 0L
        return docToLocalId.computeIfAbsent(docId) {
            val assigned = nextLocalId.getAndIncrement()
            localToDocId[assigned] = docId
            assigned
        }
    }

    private fun docIdFor(localId: Long?): String? {
        if (localId == null || localId <= 0L) return null
        return localToDocId[localId]
    }

    private fun filterFieldFor(role: UserRole): String {
        return if (role == UserRole.SUPERVISOR) "supervisorUid" else "authorUid"
    }

    fun observeAccount(uid: String): Flow<UserAccountDoc?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        null
                    } else {
                        snap.toObject(
                            UserAccountDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                },
        )
    }

    data class ShiftLogFeed(
        val logs: List<ShiftLogEntity> = emptyList(),
        val authorUidsById: Map<Long, String> = emptyMap(),
    )

    fun observeSite(siteCode: String): Flow<MineSiteDoc?> = flow {
        if (siteCode.isBlank()) {
            emit(null)
            return@flow
        }
        val docRef = db.collection("sites").document(siteCode)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        null
                    } else {
                        snap.toObject(
                            MineSiteDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    throw error
                },
        )
    }

    fun observeSiteTeam(supervisorUid: String): Flow<List<UserAccountDoc>> = flow {
        require(supervisorUid.isNotBlank()) { "Supervisor ID must not be blank." }
        val path = "users"
        emitAll(
            db.collection(path)
                .whereEqualTo("supervisorUid", supervisorUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserAccountDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<UserAccountDoc>({ it.role != UserRole.SUPERVISOR.name }, { it.displayName.lowercase() }))
                }
                .catch { error ->
                    logStreamErrorIfActive(supervisorUid, path, error)
                    throw error
                },
        )
    }

    suspend fun createSupervisorAccount(
        displayName: String,
        mineSiteName: String,
        rawSiteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ): Result<UserAccountDoc> {
        val siteCode = normalizeSiteCode(rawSiteCode)
        var docPath = "sites/$siteCode"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            val cleanSiteName = mineSiteName.trim().take(100)
            val cleanBadge = badgeId.trim().take(40)
            val cleanEmail = contactEmail.trim().take(120)
            val cleanPhone = phoneNumber.trim().take(30)
            val cleanJobTitle = jobTitle.trim().take(80)
            val cleanEmergency = emergencyContact.trim().take(120)
            require(cleanName.isNotEmpty()) { "Please enter your full name." }
            require(cleanSiteName.isNotEmpty()) { "Please enter your mine site name." }
            require(isValidSiteCode(siteCode)) {
                "Site code must be 3–24 characters using letters, numbers, '-' or '_'."
            }

            val siteRef = db.collection("sites").document(siteCode)
            val existingSite = siteRef.get().await()
            if (existingSite.exists()) {
                return Result.failure(IllegalArgumentException("Site code $siteCode is already taken. Choose a different code."))
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val batch = db.batch()
            batch.set(
                siteRef,
                mapOf(
                    "siteCode" to siteCode,
                    "mineSiteName" to cleanSiteName,
                    "supervisorUid" to uid,
                    "supervisorName" to cleanName,
                    "minOxygenPercent" to 19.5,
                    "maxMethanePpm" to 1000,
                    "maxCoPpm" to 25,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                userRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "role" to UserRole.SUPERVISOR.name,
                    "siteCode" to siteCode,
                    "supervisorUid" to uid,
                    "mineSiteName" to cleanSiteName,
                    "badgeId" to cleanBadge,
                    "contactEmail" to cleanEmail,
                    "phoneNumber" to cleanPhone,
                    "jobTitle" to cleanJobTitle,
                    "emergencyContact" to cleanEmergency,
                    "defaultShift" to defaultShift.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()

            Result.success(
                UserAccountDoc(
                    id = uid,
                    userId = uid,
                    displayName = cleanName,
                    role = UserRole.SUPERVISOR.name,
                    siteCode = siteCode,
                    supervisorUid = uid,
                    mineSiteName = cleanSiteName,
                    badgeId = cleanBadge,
                    contactEmail = cleanEmail,
                    phoneNumber = cleanPhone,
                    jobTitle = cleanJobTitle,
                    emergencyContact = cleanEmergency,
                    defaultShift = defaultShift.name,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createWorkerAccount(
        displayName: String,
        rawSiteCode: String,
        badgeId: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ): Result<UserAccountDoc> {
        val siteCode = normalizeSiteCode(rawSiteCode)
        var docPath = "sites/$siteCode"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            val cleanBadge = badgeId.trim().take(40)
            val cleanEmail = contactEmail.trim().take(120)
            val cleanPhone = phoneNumber.trim().take(30)
            val cleanJobTitle = jobTitle.trim().take(80)
            val cleanEmergency = emergencyContact.trim().take(120)
            require(cleanName.isNotEmpty()) { "Please enter your full name." }
            require(isValidSiteCode(siteCode)) {
                "Enter a valid site code from your supervisor (3–24 chars: A–Z, 0–9, '-', '_')."
            }

            val siteSnap = db.collection("sites").document(siteCode).get().await()
            if (!siteSnap.exists()) {
                return Result.failure(
                    IllegalArgumentException("No mine site found for code $siteCode. Check the code with your Supervisor."),
                )
            }
            val site = siteSnap.toObject(MineSiteDoc::class.java)
                ?: return Result.failure(IllegalArgumentException("Could not read site details for $siteCode."))
            require(site.supervisorUid.isNotBlank()) { "Mine site $siteCode has no supervisor assigned." }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "role" to UserRole.WORKER.name,
                    "siteCode" to site.siteCode,
                    "supervisorUid" to site.supervisorUid,
                    "mineSiteName" to site.mineSiteName,
                    "badgeId" to cleanBadge,
                    "contactEmail" to cleanEmail,
                    "phoneNumber" to cleanPhone,
                    "jobTitle" to cleanJobTitle,
                    "emergencyContact" to cleanEmergency,
                    "defaultShift" to defaultShift.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            Result.success(
                UserAccountDoc(
                    id = uid,
                    userId = uid,
                    displayName = cleanName,
                    role = UserRole.WORKER.name,
                    siteCode = site.siteCode,
                    supervisorUid = site.supervisorUid,
                    mineSiteName = site.mineSiteName,
                    badgeId = cleanBadge,
                    contactEmail = cleanEmail,
                    phoneNumber = cleanPhone,
                    jobTitle = cleanJobTitle,
                    emergencyContact = cleanEmergency,
                    defaultShift = defaultShift.name,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAccountProfile(
        account: UserAccountDoc,
        displayName: String,
        badgeId: String,
        mineSiteName: String,
        contactEmail: String,
        phoneNumber: String,
        jobTitle: String,
        emergencyContact: String,
        defaultShift: ShiftType,
    ): Result<Unit> {
        var docPath = "users/${account.userId}"
        return try {
            val uid = requireUserId()
            check(uid == account.userId) { "Signed-in user changed; refusing cross-user update." }
            val cleanName = displayName.trim().take(80).ifEmpty { account.displayName }
            val cleanBadge = badgeId.trim().take(40)
            val cleanSiteName = mineSiteName.trim().take(100).ifEmpty { account.mineSiteName }
            val cleanEmail = contactEmail.trim().take(120)
            val cleanPhone = phoneNumber.trim().take(30)
            val cleanJobTitle = jobTitle.trim().take(80)
            val cleanEmergency = emergencyContact.trim().take(120)

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            batch.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "badgeId" to cleanBadge,
                    "mineSiteName" to cleanSiteName,
                    "contactEmail" to cleanEmail,
                    "phoneNumber" to cleanPhone,
                    "jobTitle" to cleanJobTitle,
                    "emergencyContact" to cleanEmergency,
                    "defaultShift" to defaultShift.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (UserRole.from(account.role) == UserRole.SUPERVISOR && account.siteCode.isNotBlank()) {
                val siteRef = db.collection("sites").document(account.siteCode)
                batch.update(
                    siteRef,
                    mapOf(
                        "mineSiteName" to cleanSiteName.ifEmpty { "MineQuard Site" },
                        "supervisorName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSiteThresholds(
        account: UserAccountDoc,
        minOxygen: Float,
        maxMethane: Int,
        maxCo: Int,
    ): Result<Unit> {
        val siteCode = account.siteCode
        val docPath = "sites/$siteCode"
        return try {
            val uid = requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can change site gas alert thresholds."
            }
            check(uid == account.supervisorUid && siteCode.isNotBlank()) {
                "Site supervisor credentials mismatch."
            }
            val safeO2 = minOxygen.toDouble().coerceIn(16.0, 20.9)
            val safeCh4 = maxMethane.coerceIn(100, 10000)
            val safeCo = maxCo.coerceIn(5, 200)
            db.collection("sites").document(siteCode).update(
                mapOf(
                    "minOxygenPercent" to safeO2,
                    "maxMethanePpm" to safeCh4,
                    "maxCoPpm" to safeCo,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeZones(account: UserAccountDoc): Flow<List<ZoneEntity>> = flow {
        val path = "zones"
        emitAll(
            db.collection(path)
                .whereEqualTo("supervisorUid", account.supervisorUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ZoneDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toEntity() }
                        .sortedBy { it.code }
                }
                .catch { error ->
                    logStreamErrorIfActive(account.userId, path, error)
                    throw error
                },
        )
    }

    fun observeInspections(uid: String, role: UserRole): Flow<List<InspectionWithItems>> = flow {
        val field = filterFieldFor(role)
        val path = "inspections"
        emitAll(
            db.collection(path)
                .whereEqualTo(field, uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(InspectionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toWithItems() }
                        .sortedByDescending { it.inspection.createdAt }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, path, error)
                    throw error
                },
        )
    }

    fun observeIncidents(uid: String, role: UserRole): Flow<List<IncidentEntity>> = flow {
        val field = filterFieldFor(role)
        val path = "incidents"
        emitAll(
            db.collection(path)
                .whereEqualTo(field, uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(IncidentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toEntity() }
                        .sortedByDescending { it.reportedAt }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, path, error)
                    throw error
                },
        )
    }

    fun observeShiftLogs(account: UserAccountDoc): Flow<ShiftLogFeed> = flow {
        val path = "shift_logs"
        emitAll(
            db.collection(path)
                .whereEqualTo("supervisorUid", account.supervisorUid)
                .snapshots()
                .map { snap ->
                    val docs = snap.toObjects(ShiftLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val authorMap = mutableMapOf<Long, String>()
                    val entities = docs.map { doc ->
                        val entity = doc.toEntity()
                        authorMap[entity.id] = doc.authorUid
                        entity
                    }.sortedByDescending { it.createdAt }
                    ShiftLogFeed(logs = entities, authorUidsById = authorMap)
                }
                .catch { error ->
                    logStreamErrorIfActive(account.userId, path, error)
                    throw error
                },
        )
    }

    suspend fun saveZone(account: UserAccountDoc, zone: ZoneEntity): Result<Long> {
        var docPath = "zones"
        return try {
            val uid = requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can create or modify underground zones."
            }
            val cleanCode = zone.code.trim().uppercase().take(24)
            val cleanName = zone.name.trim().take(120)
            require(cleanCode.isNotEmpty() && cleanName.isNotEmpty()) { "Zone code and name are required." }
            val existingDocId = docIdFor(zone.id)
            val docRef = if (existingDocId != null) {
                db.collection("zones").document(existingDocId)
            } else {
                db.collection("zones").document()
            }
            docPath = docRef.path

            val safeDepth = zone.depthMeters.coerceIn(0, 10000)
            val safeCrew = zone.activeCrewCount.coerceIn(0, 5000)
            val safeSector = zone.sector.trim().take(80)
            val safeNotes = zone.notes.trim().take(2000)
            val safeRisk = RiskLevel.from(zone.riskLevel).name

            if (existingDocId == null) {
                docRef.set(
                    mapOf(
                        "authorUid" to uid,
                        "supervisorUid" to account.supervisorUid,
                        "siteCode" to account.siteCode,
                        "code" to cleanCode,
                        "name" to cleanName,
                        "sector" to safeSector,
                        "depthMeters" to safeDepth,
                        "activeCrewCount" to safeCrew,
                        "riskLevel" to safeRisk,
                        "notes" to safeNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "code" to cleanCode,
                        "name" to cleanName,
                        "sector" to safeSector,
                        "depthMeters" to safeDepth,
                        "activeCrewCount" to safeCrew,
                        "riskLevel" to safeRisk,
                        "notes" to safeNotes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(idFor(docRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteZone(account: UserAccountDoc, zone: ZoneEntity): Result<Unit> {
        val docId = docIdFor(zone.id) ?: return Result.failure(IllegalArgumentException("Zone not found."))
        val path = "zones/$docId"
        return try {
            requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can delete underground zones."
            }
            db.collection("zones").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveInspection(
        account: UserAccountDoc,
        inspection: InspectionEntity,
        items: List<InspectionCheckItemEntity>,
        settings: UserSettings,
    ): Result<Long> {
        var docPath = "inspections"
        return try {
            val uid = requireUserId()
            val airQuality = MineQuardRepository.evaluateAirQuality(
                oxygenPercent = inspection.oxygenPercent,
                methanePpm = inspection.methanePpm,
                coPpm = inspection.coPpm,
                settings = settings,
            )
            val overall = MineQuardRepository.evaluateOverallStatus(airQuality, items)
            val refCode = inspection.referenceCode.ifBlank {
                "INS-${(System.currentTimeMillis() / 1000L) % 10000L}"
            }.take(32)
            val zoneDocId = docIdFor(inspection.zoneId)
            val safeItems = items.take(20).mapIndexed { idx, item ->
                mapOf(
                    "category" to item.category.take(60),
                    "title" to item.title.take(160),
                    "result" to CheckResult.from(item.result).name,
                    "comment" to item.comment.take(500),
                    "sortOrder" to idx,
                )
            }
            val safePhoto = inspection.photoUri?.takeIf { it.isNotBlank() && it.length <= 500 }

            val existingDocId = docIdFor(inspection.id)
            val docRef = if (existingDocId != null) {
                db.collection("inspections").document(existingDocId)
            } else {
                db.collection("inspections").document()
            }
            docPath = docRef.path

            val baseFields = mutableMapOf<String, Any?>(
                "zoneDocId" to zoneDocId,
                "zoneName" to inspection.zoneName.trim().ifEmpty { "Underground Zone" }.take(120),
                "inspectorName" to inspection.inspectorName.trim().ifEmpty { account.displayName }.take(80),
                "shift" to ShiftType.from(inspection.shift).name,
                "overallStatus" to overall.name,
                "airQualityStatus" to airQuality.name,
                "oxygenPercent" to inspection.oxygenPercent.toDouble().coerceIn(0.0, 100.0),
                "methanePpm" to inspection.methanePpm.coerceIn(0, 1000000),
                "coPpm" to inspection.coPpm.coerceIn(0, 100000),
                "temperatureC" to inspection.temperatureC.toDouble().coerceIn(-50.0, 120.0),
                "humidityPercent" to inspection.humidityPercent.coerceIn(0, 100),
                "summaryNotes" to inspection.summaryNotes.trim().take(4000),
                "photoUri" to safePhoto,
                "items" to safeItems,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (existingDocId == null) {
                baseFields["authorUid"] = uid
                baseFields["supervisorUid"] = account.supervisorUid
                baseFields["siteCode"] = account.siteCode
                baseFields["referenceCode"] = refCode
                baseFields["submittedByRole"] = UserRole.from(account.role).name
                baseFields["reviewedBySupervisor"] = false
                baseFields["supervisorName"] = ""
                baseFields["supervisorComment"] = ""
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields.filterValues { it != null }).await()
            } else {
                docRef.update(baseFields.filterValues { it != null }).await()
            }
            Result.success(idFor(docRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markInspectionReviewed(
        account: UserAccountDoc,
        inspection: InspectionEntity,
        comment: String,
    ): Result<Unit> {
        val docId = docIdFor(inspection.id) ?: return Result.failure(IllegalArgumentException("Inspection not found."))
        val path = "inspections/$docId"
        return try {
            requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can review inspections."
            }
            db.collection("inspections").document(docId).update(
                mapOf(
                    "reviewedBySupervisor" to true,
                    "supervisorName" to account.displayName.ifBlank { "Supervisor" }.take(80),
                    "supervisorComment" to comment.trim().take(2000),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInspection(id: Long): Result<Unit> {
        val docId = docIdFor(id) ?: return Result.failure(IllegalArgumentException("Inspection not found."))
        val path = "inspections/$docId"
        return try {
            requireUserId()
            db.collection("inspections").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveIncident(account: UserAccountDoc, incident: IncidentEntity): Result<Long> {
        var docPath = "incidents"
        return try {
            val uid = requireUserId()
            val isSupervisor = UserRole.from(account.role) == UserRole.SUPERVISOR
            val cleanTitle = incident.title.trim().take(160)
            val cleanDesc = incident.description.trim().take(4000)
            require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty()) { "Title and description are required." }

            val refCode = incident.referenceCode.ifBlank {
                "INC-${(System.currentTimeMillis() / 1000L) % 10000L}"
            }.take(32)
            val zoneDocId = docIdFor(incident.zoneId)
            val safePhoto = incident.photoUri?.takeIf { it.isNotBlank() && it.length <= 500 }
            val safeStatus = if (isSupervisor) {
                IncidentStatus.from(incident.status).name
            } else {
                IncidentStatus.OPEN.name
            }

            val existingDocId = docIdFor(incident.id)
            val docRef = if (existingDocId != null) {
                db.collection("incidents").document(existingDocId)
            } else {
                db.collection("incidents").document()
            }
            docPath = docRef.path

            val baseFields = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to IncidentCategory.from(incident.category).name,
                "severity" to IncidentSeverity.from(incident.severity).name,
                "zoneDocId" to zoneDocId,
                "zoneName" to incident.zoneName.trim().ifEmpty { "Underground Zone" }.take(120),
                "depthMeters" to incident.depthMeters.coerceIn(0, 10000),
                "reportedBy" to incident.reportedBy.trim().ifEmpty { account.displayName }.take(80),
                "description" to cleanDesc,
                "immediateAction" to incident.immediateAction.trim().take(2000),
                "photoUri" to safePhoto,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isSupervisor || existingDocId == null) {
                baseFields["status"] = safeStatus
            }
            if (isSupervisor) {
                baseFields["resolutionNote"] = incident.resolutionNote.trim().take(2000)
                if (safeStatus == IncidentStatus.RESOLVED.name) {
                    baseFields["resolvedAt"] = FieldValue.serverTimestamp()
                }
            }

            if (existingDocId == null) {
                baseFields["authorUid"] = uid
                baseFields["supervisorUid"] = account.supervisorUid
                baseFields["siteCode"] = account.siteCode
                baseFields["referenceCode"] = refCode
                baseFields["submittedByRole"] = UserRole.from(account.role).name
                baseFields["reviewedBySupervisor"] = false
                baseFields["supervisorName"] = ""
                baseFields["supervisorComment"] = ""
                baseFields["resolutionNote"] = if (isSupervisor) incident.resolutionNote.trim().take(2000) else ""
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields.filterValues { it != null }).await()
            } else {
                docRef.update(baseFields.filterValues { it != null }).await()
            }
            Result.success(idFor(docRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markIncidentReviewed(
        account: UserAccountDoc,
        incident: IncidentEntity,
        comment: String,
    ): Result<Unit> {
        val docId = docIdFor(incident.id) ?: return Result.failure(IllegalArgumentException("Incident not found."))
        val path = "incidents/$docId"
        return try {
            requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can review incidents."
            }
            db.collection("incidents").document(docId).update(
                mapOf(
                    "reviewedBySupervisor" to true,
                    "supervisorName" to account.displayName.ifBlank { "Supervisor" }.take(80),
                    "supervisorComment" to comment.trim().take(2000),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateIncidentStatus(
        account: UserAccountDoc,
        incident: IncidentEntity,
        newStatus: IncidentStatus,
        resolutionNote: String,
    ): Result<Unit> {
        val docId = docIdFor(incident.id) ?: return Result.failure(IllegalArgumentException("Incident not found."))
        val path = "incidents/$docId"
        return try {
            requireUserId()
            require(UserRole.from(account.role) == UserRole.SUPERVISOR) {
                "Only Supervisors can update investigation status."
            }
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "resolutionNote" to resolutionNote.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (newStatus == IncidentStatus.RESOLVED) {
                payload["resolvedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("incidents").document(docId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteIncident(id: Long): Result<Unit> {
        val docId = docIdFor(id) ?: return Result.failure(IllegalArgumentException("Incident not found."))
        val path = "incidents/$docId"
        return try {
            requireUserId()
            db.collection("incidents").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveShiftLog(account: UserAccountDoc, log: ShiftLogEntity): Result<Unit> {
        var docPath = "shift_logs"
        return try {
            val uid = requireUserId()
            val cleanMessage = log.message.trim().take(3000)
            require(cleanMessage.isNotEmpty()) { "Message is required." }
            val roleType = UserRole.from(account.role)
            val lockedRoleLabel = if (roleType == UserRole.SUPERVISOR) {
                "Supervisor"
            } else {
                account.jobTitle.trim().ifEmpty { UserRole.WORKER.label }
            }.take(60)

            val existingDocId = docIdFor(log.id)
            val docRef = if (existingDocId != null) {
                db.collection("shift_logs").document(existingDocId)
            } else {
                db.collection("shift_logs").document()
            }
            docPath = docRef.path

            if (existingDocId == null) {
                docRef.set(
                    mapOf(
                        "authorUid" to uid,
                        "supervisorUid" to account.supervisorUid,
                        "siteCode" to account.siteCode,
                        "authorName" to log.authorName.trim().ifEmpty { account.displayName }.take(80),
                        "role" to lockedRoleLabel,
                        "authorRoleType" to roleType.name,
                        "shift" to ShiftType.from(log.shift).name,
                        "zoneName" to log.zoneName.trim().ifEmpty { "All Zones" }.take(120),
                        "message" to cleanMessage,
                        "priority" to LogPriority.from(log.priority).name,
                        "acknowledged" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "authorName" to log.authorName.trim().ifEmpty { account.displayName }.take(80),
                        "role" to lockedRoleLabel,
                        "shift" to ShiftType.from(log.shift).name,
                        "zoneName" to log.zoneName.trim().ifEmpty { "All Zones" }.take(120),
                        "message" to cleanMessage,
                        "priority" to LogPriority.from(log.priority).name,
                        "acknowledged" to log.acknowledged,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setShiftLogAcknowledged(id: Long, acknowledged: Boolean): Result<Unit> {
        val docId = docIdFor(id) ?: return Result.failure(IllegalArgumentException("Shift note not found."))
        val path = "shift_logs/$docId"
        return try {
            requireUserId()
            db.collection("shift_logs").document(docId).update(
                mapOf(
                    "acknowledged" to acknowledged,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShiftLog(id: Long): Result<Unit> {
        val docId = docIdFor(id) ?: return Result.failure(IllegalArgumentException("Shift note not found."))
        val path = "shift_logs/$docId"
        return try {
            requireUserId()
            db.collection("shift_logs").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(uid: String, path: String, error: Throwable) {
        val fsError = extractFirestoreError(error)
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fsError ?: error, OperationType.LIST, path)
        }
    }

    private fun ZoneDoc.toEntity(): ZoneEntity = ZoneEntity(
        id = idFor(id),
        code = code,
        name = name,
        sector = sector,
        depthMeters = depthMeters.toInt(),
        activeCrewCount = activeCrewCount.toInt(),
        riskLevel = RiskLevel.from(riskLevel).name,
        lastInspectedAt = lastInspectedAt?.toDate()?.time,
        notes = notes,
    )

    private fun InspectionDoc.toWithItems(): InspectionWithItems {
        val localInspectionId = idFor(id)
        val entity = InspectionEntity(
            id = localInspectionId,
            referenceCode = referenceCode,
            zoneId = zoneDocId?.let { idFor(it) } ?: 0L,
            zoneName = zoneName,
            inspectorName = inspectorName,
            shift = ShiftType.from(shift).name,
            overallStatus = InspectionStatus.from(overallStatus).name,
            airQualityStatus = com.example.data.local.AirQualityStatus.from(airQualityStatus).name,
            oxygenPercent = oxygenPercent.toFloat(),
            methanePpm = methanePpm.toInt(),
            coPpm = coPpm.toInt(),
            temperatureC = temperatureC.toFloat(),
            humidityPercent = humidityPercent.toInt(),
            summaryNotes = summaryNotes,
            photoUri = photoUri,
            submittedByRole = UserRole.from(submittedByRole).name,
            reviewedBySupervisor = reviewedBySupervisor,
            supervisorName = supervisorName,
            supervisorComment = supervisorComment,
            reviewedAt = reviewedAt?.toDate()?.time,
            createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        )
        val mappedItems = items.mapIndexed { idx, raw ->
            InspectionCheckItemEntity(
                id = (idx + 1).toLong(),
                inspectionId = localInspectionId,
                category = raw["category"] as? String ?: "",
                title = raw["title"] as? String ?: "",
                result = CheckResult.from(raw["result"] as? String ?: CheckResult.PASS.name).name,
                comment = raw["comment"] as? String ?: "",
                sortOrder = (raw["sortOrder"] as? Number)?.toInt() ?: idx,
            )
        }
        return InspectionWithItems(inspection = entity, items = mappedItems)
    }

    private fun IncidentDoc.toEntity(): IncidentEntity = IncidentEntity(
        id = idFor(id),
        referenceCode = referenceCode,
        title = title,
        category = IncidentCategory.from(category).name,
        severity = IncidentSeverity.from(severity).name,
        status = IncidentStatus.from(status).name,
        zoneId = zoneDocId?.let { idFor(it) },
        zoneName = zoneName,
        depthMeters = depthMeters.toInt(),
        reportedBy = reportedBy,
        description = description,
        immediateAction = immediateAction,
        photoUri = photoUri,
        submittedByRole = UserRole.from(submittedByRole).name,
        reviewedBySupervisor = reviewedBySupervisor,
        supervisorName = supervisorName,
        supervisorComment = supervisorComment,
        reviewedAt = reviewedAt?.toDate()?.time,
        reportedAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        resolvedAt = resolvedAt?.toDate()?.time,
        resolutionNote = resolutionNote,
    )

    private fun ShiftLogDoc.toEntity(): ShiftLogEntity = ShiftLogEntity(
        id = idFor(id),
        authorName = authorName,
        role = role,
        authorRoleType = UserRole.from(authorRoleType).name,
        shift = ShiftType.from(shift).name,
        zoneName = zoneName,
        message = message,
        priority = LogPriority.from(priority).name,
        acknowledged = acknowledged,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    companion object {
        fun normalizeSiteCode(input: String): String =
            input.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")

        fun isValidSiteCode(code: String): Boolean =
            code.length in 3..24 && Regex("^[A-Z0-9_\\-]+$").matches(code)
    }
}
