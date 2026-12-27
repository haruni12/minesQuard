package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ZoneEntity::class,
        InspectionEntity::class,
        InspectionCheckItemEntity::class,
        IncidentEntity::class,
        ShiftLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MineQuardDatabase : RoomDatabase() {
    abstract fun zoneDao(): ZoneDao
    abstract fun inspectionDao(): InspectionDao
    abstract fun incidentDao(): IncidentDao
    abstract fun shiftLogDao(): ShiftLogDao

    companion object {
        @Volatile
        private var INSTANCE: MineQuardDatabase? = null

        fun getInstance(context: Context): MineQuardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MineQuardDatabase::class.java,
                    "minequard_alter.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object ChecklistTemplates {
    data class TemplateItem(val category: String, val title: String)

    val defaultUndergroundChecks = listOf(
        TemplateItem("Ground Control", "Roof & wall scaling completed — no loose rock"),
        TemplateItem("Ground Control", "Timber props / steel arches & roof bolts secure"),
        TemplateItem("Ventilation & Gas", "Auxiliary ventilation ducts intact & unobstructed"),
        TemplateItem("Ventilation & Gas", "Gas detector calibrated & readings within safe limits"),
        TemplateItem("Electrical & Lighting", "Cables insulated, elevated, and clear of standing water"),
        TemplateItem("Electrical & Lighting", "Zone LED / flood lighting fully functional"),
        TemplateItem("Emergency & Egress", "Primary & secondary escape routes clear & marked"),
        TemplateItem("Emergency & Egress", "Fire extinguisher & first-aid kit accessible & in date"),
        TemplateItem("PPE & Equipment", "All crew wearing helmets, headlamps, boots & respirators"),
        TemplateItem("PPE & Equipment", "Hand tools, drills & haulage brakes inspected"),
    )

    fun buildDefaultItems(): List<InspectionCheckItemEntity> {
        return defaultUndergroundChecks.mapIndexed { index, template ->
            InspectionCheckItemEntity(
                inspectionId = 0,
                category = template.category,
                title = template.title,
                result = CheckResult.PASS.name,
                comment = "",
                sortOrder = index,
            )
        }
    }
}
