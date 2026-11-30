package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReportSeverity
import com.example.data.ReportStatus
import com.example.data.TelegramLinkParser
import com.example.data.TelegramReport
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVerified
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun TrackerScreen(
    reportsState: UiState<List<TelegramReport>>,
    filterStatus: ReportStatus?,
    searchQuery: String,
    onFilterStatusChanged: (ReportStatus?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onUpdateReportStatus: (TelegramReport, ReportStatus, String?, Boolean) -> Unit,
    onDeleteReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (reportsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = CrimsonAlert.copy(alpha = 0.16f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = reportsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CrimsonAlert,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                val allReports = reportsState.data
                val totalCount = allReports.size
                val resolvedCount = allReports.count { it.parsedStatus == ReportStatus.RESOLVED }
                val totalEscalations = allReports.sumOf { it.reportCount }

                // Dashboard Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        title = "إجمالي البلاغات",
                        value = totalCount.toString(),
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        title = "مرات التصعيد",
                        value = totalEscalations.toString(),
                        accentColor = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        title = "تم حظرها",
                        value = resolvedCount.toString(),
                        accentColor = EmeraldVerified,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Search & Status Filter Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracker_search_input"),
                    placeholder = {
                        Text("ابحث بالرابط أو المعرّف (@handle) أو نوع المخالفة...")
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { onFilterStatusChanged(null) },
                        label = { Text("الكل ($totalCount)") }
                    )
                    ReportStatus.entries.forEach { st ->
                        val count = allReports.count { it.parsedStatus == st }
                        FilterChip(
                            selected = filterStatus == st,
                            onClick = { onFilterStatusChanged(if (filterStatus == st) null else st) },
                            label = { Text("${st.arabicLabel} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                val filteredReports = remember(allReports, filterStatus, searchQuery) {
                    allReports.filter { report ->
                        val matchesStatus = filterStatus == null || report.parsedStatus == filterStatus
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            report.targetUrl.contains(q, ignoreCase = true) ||
                            report.entityHandle.contains(q, ignoreCase = true) ||
                            report.parsedCategory.arabicTitle.contains(q, ignoreCase = true) ||
                            report.evidenceNotes.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }
                }

                if (filteredReports.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = "لا توجد بلاغات مسجلة مطابقة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "شارك أي رابط مخالف من تيليجرام أو أضفه من تبويب (فاحص وبلاغ) لتوثيقه ومتابعة حالته هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredReports, key = { it.id }) { report ->
                            ReportHistoryCard(
                                report = report,
                                onReReportTelegram = {
                                    onUpdateReportStatus(
                                        report,
                                        ReportStatus.SUBMITTED,
                                        "IN_APP_FOLLOWUP",
                                        true
                                    )
                                    val parsed = TelegramLinkParser.parseSharedTextOrUrl(report.targetUrl)
                                    TelegramIntentDispatcher.openTargetInTelegramAndCopyReport(
                                        context = context,
                                        parsedTarget = parsed,
                                        statement = report.generatedStatement
                                    )
                                },
                                onReReportEmail = {
                                    onUpdateReportStatus(
                                        report,
                                        ReportStatus.SUBMITTED,
                                        "EMAIL_FOLLOWUP",
                                        true
                                    )
                                    val parsed = TelegramLinkParser.parseSharedTextOrUrl(report.targetUrl)
                                    TelegramIntentDispatcher.dispatchOfficialAbuseEmail(
                                        context = context,
                                        category = report.parsedCategory,
                                        parsedTarget = parsed,
                                        statement = report.generatedStatement
                                    )
                                },
                                onToggleResolved = {
                                    val nextStatus = if (report.parsedStatus == ReportStatus.RESOLVED) {
                                        ReportStatus.SUBMITTED
                                    } else {
                                        ReportStatus.RESOLVED
                                    }
                                    onUpdateReportStatus(report, nextStatus, null, false)
                                },
                                onCopyStatement = {
                                    TelegramIntentDispatcher.copyTextToClipboard(
                                        context = context,
                                        label = "Telegram Report",
                                        text = report.generatedStatement
                                    )
                                },
                                onDelete = { onDeleteReport(report.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportHistoryCard(
    report: TelegramReport,
    onReReportTelegram: () -> Unit,
    onReReportEmail: () -> Unit,
    onToggleResolved: () -> Unit,
    onCopyStatement: () -> Unit,
    onDelete: () -> Unit
) {
    val category = report.parsedCategory
    val severity = report.parsedSeverity
    val status = report.parsedStatus

    val statusColor = when (status) {
        ReportStatus.RESOLVED -> EmeraldVerified
        ReportStatus.SUBMITTED -> MaterialTheme.colorScheme.primary
        ReportStatus.DRAFT -> AmberWarning
    }

    val severityColor = when (severity) {
        ReportSeverity.CRITICAL -> CrimsonAlert
        ReportSeverity.HIGH -> AmberWarning
        ReportSeverity.MEDIUM -> MaterialTheme.colorScheme.secondary
    }

    val formattedDate = remember(report.updatedAt, report.createdAt) {
        val ts = report.updatedAt ?: report.createdAt ?: Timestamp.now()
        SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale.getDefault()).format(ts.toDate())
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = statusColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("report_item_card_${report.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: Category + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = severityColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = category.arabicTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = status.arabicLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Target Handle & Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.entityHandle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.targetUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "بلاغات: ${report.reportCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (report.evidenceNotes.isNotBlank()) {
                Text(
                    text = report.evidenceNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "القنوات: ${report.submissionChannels}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action Buttons Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onReReportTelegram,
                    label = { Text("تكرار البلاغ في تيليجرام") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = onReReportEmail,
                    label = { Text("تصعيد بالبريد") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = onToggleResolved,
                    label = {
                        Text(
                            if (status == ReportStatus.RESOLVED) "إعادة فتح البلاغ" else "تحديد كمحظور"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (status == ReportStatus.RESOLVED) Icons.Default.Repeat else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                IconButton(onClick = onCopyStatement) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ النص",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "حذف السجل",
                        tint = CrimsonAlert
                    )
                }
            }
        }
    }
}
