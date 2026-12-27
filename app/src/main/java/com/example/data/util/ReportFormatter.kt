package com.example.data.util

import android.content.Context
import android.content.Intent
import com.example.data.local.CheckResult
import com.example.data.local.IncidentCategory
import com.example.data.local.IncidentEntity
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionWithItems
import com.example.data.local.LogPriority
import com.example.data.local.ShiftLogEntity
import com.example.data.local.ShiftType
import com.example.data.local.UserSettings
import com.example.data.local.ZoneEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportFormatter {
    fun formatDateTime(timestamp: Long): String =
        SimpleDateFormat("EEE, MMM d yyyy • HH:mm", Locale.getDefault()).format(Date(timestamp))

    fun formatShortDate(timestamp: Long): String =
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))

    fun formatRelativeTime(timestamp: Long): String {
        val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7 -> "${days}d ago"
            else -> formatShortDate(timestamp)
        }
    }

    private fun siteLabel(settings: UserSettings): String =
        settings.mineSiteName.ifBlank { "MineQuard Alter Site" }

    fun formatInspectionReport(data: InspectionWithItems, settings: UserSettings): String {
        val i = data.inspection
        return buildString {
            appendLine("=== MINEQUARD ALTER SAFETY INSPECTION ===")
            appendLine("Mine Site: ${siteLabel(settings)}")
            appendLine("Ref Code : ${i.referenceCode}")
            appendLine("Zone     : ${i.zoneName}")
            appendLine("Inspector: ${i.inspectorName} (${ShiftType.from(i.shift).label} Shift)")
            appendLine("Date     : ${formatDateTime(i.createdAt)}")
            appendLine("Overall  : ${i.overallStatus} (Air: ${i.airQualityStatus})")
            appendLine()
            appendLine("--- GAS & ENVIRONMENTAL READINGS ---")
            appendLine("O₂ Oxygen  : ${String.format(Locale.US, "%.1f", i.oxygenPercent)}% (min ${settings.minOxygenPercent}%)")
            appendLine("CH₄ Methane: ${i.methanePpm} ppm (max ${settings.maxMethanePpm} ppm)")
            appendLine("CO Carbon M: ${i.coPpm} ppm (max ${settings.maxCoPpm} ppm)")
            appendLine("Temp / Hum : ${String.format(Locale.US, "%.1f", i.temperatureC)}°C / ${i.humidityPercent}%")
            appendLine()
            appendLine("--- CHECKLIST (${data.passedCount}/${data.applicableCount} PASSED) ---")
            data.sortedItems.forEach { item ->
                val mark = when (CheckResult.from(item.result)) {
                    CheckResult.PASS -> "[PASS]"
                    CheckResult.FAIL -> "[FAIL]"
                    CheckResult.NA -> "[N/A ]"
                }
                appendLine("$mark ${item.category}: ${item.title}")
                if (item.comment.isNotBlank()) {
                    appendLine("       Note: ${item.comment}")
                }
            }
            if (i.summaryNotes.isNotBlank()) {
                appendLine()
                appendLine("--- SUMMARY NOTES ---")
                appendLine(i.summaryNotes)
            }
        }
    }

    fun formatIncidentReport(incident: IncidentEntity, settings: UserSettings): String {
        return buildString {
            appendLine("=== MINEQUARD ALTER INCIDENT REPORT ===")
            appendLine("Mine Site: ${siteLabel(settings)}")
            appendLine("Ref Code : ${incident.referenceCode}")
            appendLine("Title    : ${incident.title}")
            appendLine("Category : ${IncidentCategory.from(incident.category).label}")
            appendLine("Severity : ${IncidentSeverity.from(incident.severity).label.uppercase()}")
            appendLine("Status   : ${IncidentStatus.from(incident.status).label}")
            appendLine("Zone     : ${incident.zoneName} (${incident.depthMeters}m depth)")
            appendLine("Reported : ${incident.reportedBy} • ${formatDateTime(incident.reportedAt)}")
            appendLine()
            appendLine("--- DESCRIPTION ---")
            appendLine(incident.description)
            if (incident.immediateAction.isNotBlank()) {
                appendLine()
                appendLine("--- IMMEDIATE ACTION ---")
                appendLine(incident.immediateAction)
            }
            if (incident.resolutionNote.isNotBlank()) {
                appendLine()
                appendLine("--- RESOLUTION ---")
                appendLine(incident.resolutionNote)
            }
        }
    }

    fun formatHandoverSummary(logs: List<ShiftLogEntity>, settings: UserSettings): String {
        return buildString {
            appendLine("=== MINEQUARD ALTER SHIFT HANDOVER ===")
            appendLine("Mine Site: ${siteLabel(settings)}")
            appendLine("Generated: ${formatDateTime(System.currentTimeMillis())}")
            appendLine("Total Notes: ${logs.size} (${logs.count { !it.acknowledged }} unacknowledged)")
            appendLine()
            logs.forEach { log ->
                val ack = if (log.acknowledged) "ACK" else "PENDING"
                appendLine("[${LogPriority.from(log.priority).label.uppercase()}] [$ack] ${log.zoneName}")
                appendLine("${log.authorName} (${log.role}) • ${ShiftType.from(log.shift).label} • ${formatShortDate(log.createdAt)}")
                appendLine(log.message)
                appendLine()
            }
        }
    }

    fun formatFullCsvExport(
        zones: List<ZoneEntity>,
        inspections: List<InspectionWithItems>,
        incidents: List<IncidentEntity>,
        logs: List<ShiftLogEntity>,
        settings: UserSettings,
    ): String {
        fun esc(s: String) = "\"${s.replace("\"", "\"\"").replace("\n", " ")}\""
        return buildString {
            appendLine("MINEQUARD ALTER EXPORT,${esc(siteLabel(settings))},${esc(formatDateTime(System.currentTimeMillis()))}")
            appendLine()
            appendLine("ZONES")
            appendLine("Code,Name,Sector,Depth(m),Crew,Risk")
            zones.forEach {
                appendLine("${esc(it.code)},${esc(it.name)},${esc(it.sector)},${it.depthMeters},${it.activeCrewCount},${it.riskLevel}")
            }
            appendLine()
            appendLine("INSPECTIONS")
            appendLine("Ref,Date,Zone,Shift,Inspector,Status,Air,O2%,CH4(ppm),CO(ppm),TempC,Hum%,PassCount,TotalApplicable,Notes")
            inspections.forEach { data ->
                val i = data.inspection
                appendLine("${esc(i.referenceCode)},${esc(formatShortDate(i.createdAt))},${esc(i.zoneName)},${i.shift},${esc(i.inspectorName)},${i.overallStatus},${i.airQualityStatus},${i.oxygenPercent},${i.methanePpm},${i.coPpm},${i.temperatureC},${i.humidityPercent},${data.passedCount},${data.applicableCount},${esc(i.summaryNotes)}")
            }
            appendLine()
            appendLine("INCIDENTS")
            appendLine("Ref,Date,Title,Category,Severity,Status,Zone,Depth(m),ReportedBy,Description,ImmediateAction")
            incidents.forEach { inc ->
                appendLine("${esc(inc.referenceCode)},${esc(formatShortDate(inc.reportedAt))},${esc(inc.title)},${inc.category},${inc.severity},${inc.status},${esc(inc.zoneName)},${inc.depthMeters},${esc(inc.reportedBy)},${esc(inc.description)},${esc(inc.immediateAction)}")
            }
            appendLine()
            appendLine("SHIFT_LOGS")
            appendLine("Date,Shift,Priority,Zone,Author,Role,Acknowledged,Message")
            logs.forEach { l ->
                appendLine("${esc(formatShortDate(l.createdAt))},${l.shift},${l.priority},${esc(l.zoneName)},${esc(l.authorName)},${esc(l.role)},${l.acknowledged},${esc(l.message)}")
            }
        }
    }

    fun shareText(context: Context, subject: String, body: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(Intent.createChooser(intent, subject))
        }.isSuccess
    }
}
