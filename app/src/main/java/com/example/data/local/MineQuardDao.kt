package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoneDao {
    @Query("SELECT * FROM zones ORDER BY depthMeters ASC, code ASC")
    fun observeAllZones(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones WHERE id = :id")
    fun observeZone(id: Long): Flow<ZoneEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZone(zone: ZoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZones(zones: List<ZoneEntity>)

    @Update
    suspend fun updateZone(zone: ZoneEntity)

    @Delete
    suspend fun deleteZone(zone: ZoneEntity)

    @Query("UPDATE zones SET lastInspectedAt = :timestamp WHERE id = :zoneId")
    suspend fun updateLastInspected(zoneId: Long, timestamp: Long)

    @Query("DELETE FROM zones")
    suspend fun deleteAll()
}

@Dao
interface InspectionDao {
    @Transaction
    @Query("SELECT * FROM inspections ORDER BY createdAt DESC")
    fun observeAllInspectionsWithItems(): Flow<List<InspectionWithItems>>

    @Transaction
    @Query("SELECT * FROM inspections WHERE id = :id")
    fun observeInspectionWithItems(id: Long): Flow<InspectionWithItems?>

    @Transaction
    @Query("SELECT * FROM inspections WHERE zoneId = :zoneId ORDER BY createdAt DESC")
    fun observeInspectionsForZone(zoneId: Long): Flow<List<InspectionWithItems>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInspection(inspection: InspectionEntity): Long

    @Update
    suspend fun updateInspection(inspection: InspectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckItems(items: List<InspectionCheckItemEntity>)

    @Query("DELETE FROM inspection_check_items WHERE inspectionId = :inspectionId")
    suspend fun deleteCheckItemsForInspection(inspectionId: Long)

    @Query("DELETE FROM inspections WHERE id = :id")
    suspend fun deleteInspectionById(id: Long)

    @Query("DELETE FROM inspections")
    suspend fun deleteAll()

    @Transaction
    suspend fun saveInspectionWithItems(
        inspection: InspectionEntity,
        items: List<InspectionCheckItemEntity>,
    ): Long {
        val id = if (inspection.id == 0L) {
            insertInspection(inspection)
        } else {
            updateInspection(inspection)
            deleteCheckItemsForInspection(inspection.id)
            inspection.id
        }
        val boundItems = items.mapIndexed { idx, item ->
            item.copy(id = 0, inspectionId = id, sortOrder = idx)
        }
        insertCheckItems(boundItems)
        return id
    }
}

@Dao
interface IncidentDao {
    @Query("SELECT * FROM incidents ORDER BY reportedAt DESC")
    fun observeAllIncidents(): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE id = :id")
    fun observeIncident(id: Long): Flow<IncidentEntity?>

    @Query("SELECT * FROM incidents WHERE zoneId = :zoneId ORDER BY reportedAt DESC")
    fun observeIncidentsForZone(zoneId: Long): Flow<List<IncidentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(incident: IncidentEntity): Long

    @Update
    suspend fun updateIncident(incident: IncidentEntity)

    @Query("DELETE FROM incidents WHERE id = :id")
    suspend fun deleteIncidentById(id: Long)

    @Query("DELETE FROM incidents")
    suspend fun deleteAll()
}

@Dao
interface ShiftLogDao {
    @Query("SELECT * FROM shift_logs ORDER BY createdAt DESC")
    fun observeAllLogs(): Flow<List<ShiftLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ShiftLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ShiftLogEntity>)

    @Update
    suspend fun updateLog(log: ShiftLogEntity)

    @Query("UPDATE shift_logs SET acknowledged = :acknowledged WHERE id = :id")
    suspend fun setAcknowledged(id: Long, acknowledged: Boolean)

    @Query("DELETE FROM shift_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM shift_logs")
    suspend fun deleteAll()
}
