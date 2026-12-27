package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AirQualityStatus
import com.example.data.local.IncidentCategory
import com.example.data.local.IncidentSeverity
import com.example.data.local.IncidentStatus
import com.example.data.local.InspectionStatus
import com.example.data.local.LogPriority
import com.example.data.local.RiskLevel
import com.example.data.local.UserRole
import com.example.data.util.ReportFormatter
import com.example.ui.theme.MineQuardThemeExtras

@Composable
fun StatusBadge(
    text: String,
    contentColor: Color,
    containerColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = contentColor,
                )
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InspectionStatusBadge(status: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = InspectionStatus.from(status)
    val (fg, bg, icon) = when (parsed) {
        InspectionStatus.PASS -> Triple(safety.safe, safety.safeContainer, Icons.Filled.CheckCircle)
        InspectionStatus.CAUTION -> Triple(safety.caution, safety.cautionContainer, Icons.Filled.Warning)
        InspectionStatus.FAIL -> Triple(safety.danger, safety.dangerContainer, Icons.Filled.Error)
    }
    StatusBadge(parsed.label, fg, bg, icon, modifier)
}

@Composable
fun AirQualityBadge(status: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = AirQualityStatus.from(status)
    val (fg, bg) = when (parsed) {
        AirQualityStatus.SAFE -> safety.safe to safety.safeContainer
        AirQualityStatus.CAUTION -> safety.caution to safety.cautionContainer
        AirQualityStatus.DANGER -> safety.danger to safety.dangerContainer
    }
    StatusBadge("Air: ${parsed.label}", fg, bg, Icons.Filled.Air, modifier)
}

@Composable
fun SeverityBadge(severity: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = IncidentSeverity.from(severity)
    val (fg, bg) = when (parsed) {
        IncidentSeverity.LOW -> safety.info to safety.infoContainer
        IncidentSeverity.MEDIUM -> safety.caution to safety.cautionContainer
        IncidentSeverity.HIGH -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        IncidentSeverity.CRITICAL -> safety.danger to safety.dangerContainer
    }
    StatusBadge(parsed.label, fg, bg, modifier = modifier)
}

@Composable
fun IncidentStatusBadge(status: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = IncidentStatus.from(status)
    val (fg, bg) = when (parsed) {
        IncidentStatus.OPEN -> safety.danger to safety.dangerContainer
        IncidentStatus.INVESTIGATING -> safety.caution to safety.cautionContainer
        IncidentStatus.RESOLVED -> safety.safe to safety.safeContainer
    }
    StatusBadge(parsed.label, fg, bg, modifier = modifier)
}

@Composable
fun RiskLevelBadge(risk: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = RiskLevel.from(risk)
    val (fg, bg) = when (parsed) {
        RiskLevel.LOW -> safety.safe to safety.safeContainer
        RiskLevel.MEDIUM -> safety.caution to safety.cautionContainer
        RiskLevel.HIGH -> safety.danger to safety.dangerContainer
    }
    StatusBadge("${parsed.label} Risk", fg, bg, modifier = modifier)
}

@Composable
fun PriorityBadge(priority: String, modifier: Modifier = Modifier) {
    val safety = MineQuardThemeExtras.safety
    val parsed = LogPriority.from(priority)
    val (fg, bg) = when (parsed) {
        LogPriority.INFO -> safety.info to safety.infoContainer
        LogPriority.WARNING -> safety.caution to safety.cautionContainer
        LogPriority.URGENT -> safety.danger to safety.dangerContainer
    }
    StatusBadge(parsed.label, fg, bg, modifier = modifier)
}

fun incidentCategoryIcon(category: String): ImageVector {
    return when (IncidentCategory.from(category)) {
        IncidentCategory.ROCKFALL -> Icons.Filled.Terrain
        IncidentCategory.GAS_LEAK -> Icons.Filled.Air
        IncidentCategory.VENTILATION -> Icons.Filled.Air
        IncidentCategory.EQUIPMENT -> Icons.Filled.Build
        IncidentCategory.ELECTRICAL -> Icons.Filled.ElectricBolt
        IncidentCategory.WATER_INGRESS -> Icons.Filled.Waves
        IncidentCategory.INJURY -> Icons.Filled.LocalHospital
        IncidentCategory.OTHER -> Icons.Filled.ReportProblem
    }
}

@Composable
fun SafetyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = MineQuardThemeExtras.safety.borderSubtle,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
        ) {
            content()
        }
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
        ) {
            content()
        }
    }
}

@Composable
fun GasGaugeMini(
    label: String,
    valueText: String,
    unit: String,
    fraction: Float,
    statusColor: Color,
    subtitle: String,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 74.dp,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(gaugeSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 7.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = trackColor,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawArc(
                    color = statusColor,
                    startAngle = 140f,
                    sweepAngle = (260f * fraction.coerceIn(0.03f, 1f)),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            maxLines = 1,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun OfflineEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_safety_1798364350947)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .aspectRatio(4f / 3f)
                .clip(MaterialTheme.shapes.large)
                .background(Color(0xFFF6F7F9)),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_safety_1798364350947,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun RefCodePill(code: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun OnlineDotBadge(text: String, dotColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun GasGaugesRow(
    oxygenPercent: Float,
    methanePpm: Int,
    coPpm: Int,
    temperatureC: Float,
    humidityPercent: Int,
    minOxygenPercent: Float,
    maxMethanePpm: Int,
    maxCoPpm: Int,
    showThresholds: Boolean = false,
    gaugeSize: Dp = 74.dp,
) {
    val safety = MineQuardThemeExtras.safety
    val o2Color = when {
        oxygenPercent < minOxygenPercent -> safety.danger
        oxygenPercent < minOxygenPercent + 0.6f -> safety.caution
        else -> safety.safe
    }
    val ch4Color = when {
        methanePpm >= maxMethanePpm -> safety.danger
        methanePpm >= maxMethanePpm * 0.5f -> safety.caution
        else -> safety.safe
    }
    val coColor = when {
        coPpm >= maxCoPpm -> safety.danger
        coPpm >= maxCoPpm * 0.5f -> safety.caution
        else -> safety.safe
    }
    val tempColor = if (temperatureC >= 30f) safety.caution else safety.info

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        GasGaugeMini(
            label = "O₂",
            valueText = String.format(java.util.Locale.US, "%.1f", oxygenPercent),
            unit = "%",
            fraction = (oxygenPercent / 23f).coerceIn(0f, 1f),
            statusColor = o2Color,
            subtitle = if (showThresholds) "Min $minOxygenPercent%" else if (oxygenPercent < minOxygenPercent) "LOW" else "OK",
            modifier = Modifier.weight(1f),
            gaugeSize = gaugeSize,
        )
        GasGaugeMini(
            label = "CH₄",
            valueText = methanePpm.toString(),
            unit = "ppm",
            fraction = (methanePpm.toFloat() / (maxMethanePpm * 1.4f)).coerceIn(0f, 1f),
            statusColor = ch4Color,
            subtitle = if (showThresholds) "Max $maxMethanePpm" else if (methanePpm >= maxMethanePpm) "ALERT" else "OK",
            modifier = Modifier.weight(1f),
            gaugeSize = gaugeSize,
        )
        GasGaugeMini(
            label = "CO",
            valueText = coPpm.toString(),
            unit = "ppm",
            fraction = (coPpm.toFloat() / (maxCoPpm * 1.4f)).coerceIn(0f, 1f),
            statusColor = coColor,
            subtitle = if (showThresholds) "Max $maxCoPpm" else if (coPpm >= maxCoPpm) "HIGH" else "OK",
            modifier = Modifier.weight(1f),
            gaugeSize = gaugeSize,
        )
        GasGaugeMini(
            label = "Temp",
            valueText = String.format(java.util.Locale.US, "%.0f", temperatureC),
            unit = "°C",
            fraction = (temperatureC / 40f).coerceIn(0f, 1f),
            statusColor = tempColor,
            subtitle = "$humidityPercent% RH",
            modifier = Modifier.weight(1f),
            gaugeSize = gaugeSize,
        )
    }
}

@Composable
fun DetailActionToolbar(
    referenceCode: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onPdfExport: (() -> Unit)? = null,
    onShareText: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    backTag: String = "detail_back_button",
    editTag: String = "detail_edit_button",
    deleteTag: String = "detail_delete_button",
    pdfTag: String = "detail_pdf_button",
    shareTag: String = "detail_share_button",
) {
    val safety = MineQuardThemeExtras.safety
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag(backTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            }
            RefCodePill(referenceCode)
        }
        Row {
            if (onPdfExport != null) {
                IconButton(
                    onClick = onPdfExport,
                    modifier = Modifier.testTag(pdfTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Export PDF report",
                    )
                }
            }
            if (onShareText != null) {
                IconButton(
                    onClick = onShareText,
                    modifier = Modifier.testTag(shareTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share text report",
                    )
                }
            }
            if (canEdit) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag(editTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit",
                    )
                }
            }
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag(deleteTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = safety.danger,
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val safety = MineQuardThemeExtras.safety
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = safety.danger),
            ) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PhotoEvidenceDisplayCard(
    title: String,
    photoPath: String?,
    contentDescription: String,
) {
    val model = com.example.data.util.EvidenceStorage.toImageModel(photoPath) ?: return
    SafetyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.small),
            )
        }
    }
}

@Composable
fun RoleBadge(
    role: String,
    modifier: Modifier = Modifier,
) {
    val safety = MineQuardThemeExtras.safety
    val isSupervisor = role == UserRole.SUPERVISOR.name
    StatusBadge(
        text = if (isSupervisor) "Supervisor" else "Worker",
        contentColor = if (isSupervisor) MaterialTheme.colorScheme.primary else safety.info,
        containerColor = if (isSupervisor) MaterialTheme.colorScheme.primaryContainer else safety.infoContainer,
        modifier = modifier,
    )
}

@Composable
fun ReviewStatusPill(
    reviewed: Boolean,
    modifier: Modifier = Modifier,
) {
    val safety = MineQuardThemeExtras.safety
    StatusBadge(
        text = if (reviewed) "Reviewed" else "Pending Review",
        contentColor = if (reviewed) safety.safe else safety.caution,
        containerColor = if (reviewed) safety.safeContainer else safety.cautionContainer,
        icon = if (reviewed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
        modifier = modifier,
    )
}

@Composable
fun SupervisorReviewCard(
    submittedByRole: String,
    reviewed: Boolean,
    supervisorName: String,
    supervisorComment: String,
    reviewedAt: Long?,
    isCurrentUserSupervisor: Boolean,
    onSubmitReview: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safety = MineQuardThemeExtras.safety
    var showReviewDialog by remember { mutableStateOf(false) }
    var commentDraft by remember(supervisorComment) { mutableStateOf(supervisorComment) }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(if (reviewed) "Update Supervisor Note" else "Review Worker Report") },
            text = {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    label = { Text("Instruction / Feedback to Workers (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReviewDialog = false
                        onSubmitReview(commentDraft)
                    },
                ) { Text("Mark Reviewed") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            },
        )
    }

    SafetyCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (reviewed) safety.safe.copy(alpha = 0.4f) else safety.caution.copy(alpha = 0.45f),
        containerColor = if (reviewed) safety.safeContainer.copy(alpha = 0.35f) else safety.cautionContainer.copy(alpha = 0.35f),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Supervisor Review",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                RoleBadge(submittedByRole)
            }
            if (reviewed) {
                val timeLabel = reviewedAt?.let { ReportFormatter.formatShortDate(it) } ?: ""
                Text(
                    text = "Reviewed by ${supervisorName.ifBlank { "Supervisor" }}${if (timeLabel.isNotBlank()) " • $timeLabel" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = safety.safe,
                    fontWeight = FontWeight.Medium,
                )
                if (supervisorComment.isNotBlank()) {
                    Text(
                        text = supervisorComment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (isCurrentUserSupervisor) {
                    TextButton(
                        onClick = { showReviewDialog = true },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Edit Feedback")
                    }
                }
            } else {
                Text(
                    text = if (isCurrentUserSupervisor) {
                        "Submitted from underground. Review and add instructions for the crew."
                    } else {
                        "Waiting for Supervisor to review and confirm this report."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isCurrentUserSupervisor) {
                    Button(
                        onClick = { showReviewDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mark_reviewed_button"),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Reviewed & Send Feedback")
                    }
                }
            }
        }
    }
}


