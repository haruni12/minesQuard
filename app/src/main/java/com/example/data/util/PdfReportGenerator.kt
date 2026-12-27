package com.example.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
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
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val colorPrimary = Color.rgb(217, 119, 6) // Safety Amber
    private val colorDark = Color.rgb(17, 24, 39)
    private val colorSlate = Color.rgb(71, 85, 105)
    private val colorBorder = Color.rgb(226, 232, 240)
    private val colorSurface = Color.rgb(248, 250, 252)
    private val colorSafe = Color.rgb(5, 150, 105)
    private val colorDanger = Color.rgb(220, 38, 38)

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, EvidenceStorage.authority(context), file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = android.content.ClipData.newRawUri(subject, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun exportAndShareCsv(context: Context, filename: String, csvContent: String, subject: String) {
        val file = File(exportDir(context), filename)
        file.writeText(csvContent, Charsets.UTF_8)
        shareFile(context, file, "text/csv", subject)
    }

    fun exportAndShareInspectionPdf(
        context: Context,
        data: InspectionWithItems,
        settings: UserSettings,
    ) {
        val i = data.inspection
        val doc = PdfDocument()
        val writer = PdfWriter(doc)
        val site = settings.mineSiteName.ifBlank { "MineQuard Alter Site" }

        writer.drawHeader(
            title = "Underground Safety Inspection",
            subtitle = "$site • Ref ${i.referenceCode}",
            badgeText = i.overallStatus,
            badgeColor = statusColor(i.overallStatus),
        )

        writer.drawKeyValueGrid(
            listOf(
                "Zone" to i.zoneName,
                "Inspector" to i.inspectorName,
                "Shift" to ShiftType.from(i.shift).label,
                "Date" to ReportFormatter.formatDateTime(i.createdAt),
                "Air Quality" to i.airQualityStatus,
                "Checklist Score" to "${data.passedCount}/${data.applicableCount} Passed",
            ),
        )

        writer.drawSectionTitle("Gas & Environmental Readings")
        writer.drawKeyValueGrid(
            listOf(
                "Oxygen (O₂)" to "${String.format(Locale.US, "%.1f", i.oxygenPercent)}% (min ${settings.minOxygenPercent}%)",
                "Methane (CH₄)" to "${i.methanePpm} ppm (max ${settings.maxMethanePpm} ppm)",
                "Carbon Monoxide (CO)" to "${i.coPpm} ppm (max ${settings.maxCoPpm} ppm)",
                "Temp / Humidity" to "${String.format(Locale.US, "%.1f", i.temperatureC)}°C / ${i.humidityPercent}% RH",
            ),
        )

        writer.drawSectionTitle("Inspection Checklist")
        data.sortedItems.forEachIndexed { idx, item ->
            val res = CheckResult.from(item.result)
            val badge = when (res) {
                CheckResult.PASS -> "PASS"
                CheckResult.FAIL -> "FAIL"
                CheckResult.NA -> "N/A"
            }
            val color = when (res) {
                CheckResult.PASS -> colorSafe
                CheckResult.FAIL -> colorDanger
                CheckResult.NA -> colorSlate
            }
            writer.drawChecklistRow(
                "${idx + 1}. [${item.category}] ${item.title}",
                item.comment,
                badge,
                color,
            )
        }

        if (i.summaryNotes.isNotBlank()) {
            writer.drawSectionTitle("Inspector Summary Notes")
            writer.drawParagraph(i.summaryNotes)
        }

        drawOptionalPhoto(writer, i.photoUri)
        writer.finishPage()

        val safeRef = i.referenceCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(exportDir(context), "Inspection_$safeRef.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf", "Inspection PDF — ${i.referenceCode}")
    }

    fun exportAndShareIncidentPdf(
        context: Context,
        incident: IncidentEntity,
        settings: UserSettings,
    ) {
        val doc = PdfDocument()
        val writer = PdfWriter(doc)
        val site = settings.mineSiteName.ifBlank { "MineQuard Alter Site" }

        writer.drawHeader(
            title = "Underground Incident Report",
            subtitle = "$site • Ref ${incident.referenceCode}",
            badgeText = IncidentSeverity.from(incident.severity).label.uppercase(),
            badgeColor = statusColor(incident.severity),
        )

        writer.drawSectionTitle(incident.title)
        writer.drawKeyValueGrid(
            listOf(
                "Status" to IncidentStatus.from(incident.status).label,
                "Category" to IncidentCategory.from(incident.category).label,
                "Zone" to incident.zoneName,
                "Depth" to "${incident.depthMeters}m",
                "Reported By" to incident.reportedBy,
                "Reported At" to ReportFormatter.formatDateTime(incident.reportedAt),
            ),
        )

        writer.drawSectionTitle("Hazard Description")
        writer.drawParagraph(incident.description)

        if (incident.immediateAction.isNotBlank()) {
            writer.drawSectionTitle("Immediate Corrective Action")
            writer.drawParagraph(incident.immediateAction)
        }

        if (incident.status == IncidentStatus.RESOLVED.name || incident.resolutionNote.isNotBlank()) {
            writer.drawSectionTitle("Resolution Verification")
            val resolvedTime = incident.resolvedAt?.let { ReportFormatter.formatDateTime(it) } ?: "Pending date"
            writer.drawParagraph("Resolved: $resolvedTime\n${incident.resolutionNote}".trim())
        }

        drawOptionalPhoto(writer, incident.photoUri)
        writer.finishPage()

        val safeRef = incident.referenceCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(exportDir(context), "Incident_$safeRef.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf", "Incident PDF — ${incident.referenceCode}")
    }

    fun exportAndShareFullSitePdf(
        context: Context,
        zones: List<ZoneEntity>,
        inspections: List<InspectionWithItems>,
        incidents: List<IncidentEntity>,
        logs: List<ShiftLogEntity>,
        settings: UserSettings,
    ) {
        val doc = PdfDocument()
        val writer = PdfWriter(doc)
        val site = settings.mineSiteName.ifBlank { "MineQuard Alter Site" }

        writer.drawHeader(
            title = "MineQuard Alter Safety Report",
            subtitle = "$site • Generated ${ReportFormatter.formatDateTime(System.currentTimeMillis())}",
            badgeText = "FULL EXPORT",
            badgeColor = colorPrimary,
        )

        writer.drawKeyValueGrid(
            listOf(
                "Inspector" to settings.inspectorName.ifBlank { "—" },
                "Site / Reg. ID" to settings.badgeId.ifBlank { "—" },
                "Zones" to "${zones.size}",
                "Inspections" to "${inspections.size}",
                "Incidents" to "${incidents.size}",
                "Shift Notes" to "${logs.size}",
            ),
        )

        writer.drawSectionTitle("Underground Zones (${zones.size})")
        if (zones.isEmpty()) {
            writer.drawParagraph("No zones recorded.")
        } else {
            zones.forEach { z ->
                writer.drawCompactItem(
                    "${z.code} — ${z.name}",
                    "${z.sector} • ${z.depthMeters}m depth • ${z.activeCrewCount} crew • Risk: ${z.riskLevel}",
                )
            }
        }

        writer.drawSectionTitle("Safety Inspections (${inspections.size})")
        if (inspections.isEmpty()) {
            writer.drawParagraph("No inspections recorded.")
        } else {
            inspections.forEach { data ->
                val i = data.inspection
                writer.drawCompactItem(
                    "${i.referenceCode} • ${i.zoneName} (${i.overallStatus})",
                    "${ReportFormatter.formatShortDate(i.createdAt)} • ${i.inspectorName} • O₂ ${String.format(Locale.US, "%.1f", i.oxygenPercent)}% • CH₄ ${i.methanePpm}ppm • CO ${i.coPpm}ppm • ${data.passedCount}/${data.applicableCount} Pass",
                )
            }
        }

        writer.drawSectionTitle("Incidents & Hazards (${incidents.size})")
        if (incidents.isEmpty()) {
            writer.drawParagraph("No incidents recorded.")
        } else {
            incidents.forEach { inc ->
                writer.drawCompactItem(
                    "${inc.referenceCode} • ${inc.title} [${inc.severity} / ${inc.status}]",
                    "${inc.zoneName} (${inc.depthMeters}m) • ${ReportFormatter.formatShortDate(inc.reportedAt)} • ${inc.description}",
                )
            }
        }

        writer.drawSectionTitle("Shift Handover Log (${logs.size})")
        if (logs.isEmpty()) {
            writer.drawParagraph("No shift notes recorded.")
        } else {
            logs.forEach { l ->
                val ack = if (l.acknowledged) "Acknowledged" else "Pending"
                writer.drawCompactItem(
                    "[${LogPriority.from(l.priority).label}] ${l.zoneName} — $ack",
                    "${l.authorName} (${l.role}) • ${ShiftType.from(l.shift).label} • ${ReportFormatter.formatShortDate(l.createdAt)}: ${l.message}",
                )
            }
        }

        writer.finishPage()

        val file = File(exportDir(context), "MineQuard_Alter_Full_Report.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf", "MineQuard Alter PDF Safety Report")
    }

    private fun drawOptionalPhoto(writer: PdfWriter, photoPath: String?) {
        if (photoPath.isNullOrBlank() || !photoPath.startsWith("/")) return
        val file = File(photoPath)
        if (!file.exists()) return
        val bitmap = decodeSampledBitmap(file, 900, 560) ?: return
        writer.drawSectionTitle("Attached Photo Evidence")
        writer.drawBitmap(bitmap)
        bitmap.recycle()
    }

    private fun decodeSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > reqWidth || bounds.outHeight / sample > reqHeight) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun statusColor(status: String): Int = when (status.uppercase()) {
        "PASS", "SAFE", "LOW", "RESOLVED" -> colorSafe
        "CAUTION", "MEDIUM", "HIGH" -> colorPrimary
        "FAIL", "DANGER", "CRITICAL", "OPEN" -> colorDanger
        else -> colorSlate
    }

    private class PdfWriter(private val doc: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN

        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            textSize = 10f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorDark
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorDark
            textSize = 10f
        }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorSlate
            textSize = 9f
        }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorSlate
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorDark
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorBorder
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        private fun ensureSpace(neededHeight: Float) {
            if (page == null) {
                startNewPage()
                return
            }
            if (y + neededHeight > PAGE_HEIGHT - MARGIN - 16f) {
                finishPage()
                startNewPage()
            }
        }

        private fun startNewPage() {
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = doc.startPage(info)
            canvas = page?.canvas
            y = MARGIN
        }

        fun finishPage() {
            val c = canvas ?: return
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorSlate
                textSize = 8f
            }
            c.drawText("MineQuard Alter • Local Safety Record • Page $pageNumber", MARGIN, PAGE_HEIGHT - 16f, footerPaint)
            page?.let { doc.finishPage(it) }
            page = null
            canvas = null
        }

        fun drawHeader(title: String, subtitle: String, badgeText: String, badgeColor: Int) {
            ensureSpace(78f)
            val c = canvas ?: return
            fillPaint.color = colorDark
            c.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, fillPaint)
            c.drawText(title, MARGIN + 16f, y + 29f, titlePaint)
            c.drawText(subtitle, MARGIN + 16f, y + 48f, subtitlePaint)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bw = badgePaint.measureText(badgeText) + 18f
            val bx = PAGE_WIDTH - MARGIN - 16f - bw
            fillPaint.color = badgeColor
            c.drawRoundRect(RectF(bx, y + 20f, bx + bw, y + 42f), 6f, 6f, fillPaint)
            c.drawText(badgeText, bx + 9f, y + 34.5f, badgePaint)
            y += 80f
        }

        fun drawSectionTitle(text: String) {
            ensureSpace(28f)
            val c = canvas ?: return
            y += 6f
            c.drawText(text, MARGIN, y + 12f, sectionPaint)
            fillPaint.color = colorPrimary
            c.drawRect(MARGIN, y + 17f, MARGIN + 44f, y + 19.5f, fillPaint)
            y += 27f
        }

        fun drawKeyValueGrid(pairs: List<Pair<String, String>>) {
            val colWidth = (CONTENT_WIDTH - 12f) / 2f
            pairs.chunked(2).forEach { rowPairs ->
                ensureSpace(40f)
                val c = canvas ?: return@forEach
                rowPairs.forEachIndexed { idx, (k, v) ->
                    val x = MARGIN + idx * (colWidth + 12f)
                    val rect = RectF(x, y, x + colWidth, y + 34f)
                    fillPaint.color = colorSurface
                    c.drawRoundRect(rect, 5f, 5f, fillPaint)
                    c.drawRoundRect(rect, 5f, 5f, strokePaint)
                    c.drawText(k.uppercase(), x + 10f, y + 13f, labelPaint)
                    val clipped = clipToWidth(v, colWidth - 20f, valuePaint)
                    c.drawText(clipped, x + 10f, y + 27f, valuePaint)
                }
                y += 40f
            }
            y += 4f
        }

        fun drawChecklistRow(title: String, comment: String, badge: String, badgeColor: Int) {
            val titleLines = wrapText(title, CONTENT_WIDTH - 76f, bodyPaint)
            val commentLines = if (comment.isNotBlank()) wrapText("Note: $comment", CONTENT_WIDTH - 76f, mutedPaint) else emptyList()
            val height = 14f + titleLines.size * 13f + commentLines.size * 12f
            ensureSpace(height + 6f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + height)
            fillPaint.color = Color.WHITE
            c.drawRoundRect(rect, 4f, 4f, fillPaint)
            c.drawRoundRect(rect, 4f, 4f, strokePaint)

            var ty = y + 16f
            titleLines.forEach {
                c.drawText(it, MARGIN + 10f, ty, bodyPaint)
                ty += 13f
            }
            commentLines.forEach {
                c.drawText(it, MARGIN + 10f, ty, mutedPaint)
                ty += 12f
            }

            val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bw = 46f
            val bx = PAGE_WIDTH - MARGIN - 10f - bw
            fillPaint.color = badgeColor
            c.drawRoundRect(RectF(bx, y + 8f, bx + bw, y + 24f), 4f, 4f, fillPaint)
            val tw = bPaint.measureText(badge)
            c.drawText(badge, bx + (bw - tw) / 2f, y + 19f, bPaint)
            y += height + 5f
        }

        fun drawCompactItem(title: String, detail: String) {
            val tLines = wrapText(title, CONTENT_WIDTH - 20f, valuePaint)
            val dLines = wrapText(detail, CONTENT_WIDTH - 20f, mutedPaint)
            val height = 14f + tLines.size * 13f + dLines.size * 11.5f
            ensureSpace(height + 5f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + height)
            fillPaint.color = colorSurface
            c.drawRoundRect(rect, 4f, 4f, fillPaint)
            c.drawRoundRect(rect, 4f, 4f, strokePaint)

            var ty = y + 16f
            tLines.forEach {
                c.drawText(it, MARGIN + 10f, ty, valuePaint)
                ty += 13f
            }
            dLines.forEach {
                c.drawText(it, MARGIN + 10f, ty, mutedPaint)
                ty += 11.5f
            }
            y += height + 5f
        }

        fun drawParagraph(text: String) {
            val lines = wrapText(text, CONTENT_WIDTH - 20f, bodyPaint)
            val height = 14f + lines.size * 13.5f
            ensureSpace(height + 8f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + height)
            fillPaint.color = colorSurface
            c.drawRoundRect(rect, 5f, 5f, fillPaint)
            c.drawRoundRect(rect, 5f, 5f, strokePaint)
            var ty = y + 17f
            lines.forEach {
                c.drawText(it, MARGIN + 10f, ty, bodyPaint)
                ty += 13.5f
            }
            y += height + 8f
        }

        fun drawBitmap(bitmap: Bitmap) {
            val scale = minOf(CONTENT_WIDTH / bitmap.width.toFloat(), 260f / bitmap.height.toFloat(), 1f)
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            ensureSpace(drawH + 16f)
            val c = canvas ?: return
            val left = MARGIN + (CONTENT_WIDTH - drawW) / 2f
            c.drawBitmap(
                bitmap,
                Rect(0, 0, bitmap.width, bitmap.height),
                RectF(left, y, left + drawW, y + drawH),
                null,
            )
            y += drawH + 12f
        }

        private fun clipToWidth(text: String, maxWidth: Float, paint: Paint): String {
            if (paint.measureText(text) <= maxWidth) return text
            var end = text.length
            while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
                end--
            }
            return text.substring(0, end) + "…"
        }

        private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
            val result = mutableListOf<String>()
            text.split("\n").forEach { paragraph ->
                val words = paragraph.split(" ")
                val current = StringBuilder()
                words.forEach { word ->
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current.clear()
                        current.append(candidate)
                    } else {
                        if (current.isNotEmpty()) result.add(current.toString())
                        current.clear()
                        current.append(word)
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
            return result.ifEmpty { listOf("") }
        }
    }
}
