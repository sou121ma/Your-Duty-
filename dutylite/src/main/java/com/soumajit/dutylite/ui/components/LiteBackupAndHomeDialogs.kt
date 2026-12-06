package com.soumajit.dutylite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soumajit.dutylite.data.LiteBackupPreview
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.domain.LiteMonthSummary
import com.soumajit.dutylite.ui.theme.DangerRed
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.GreenSoftContainer
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted
import java.io.File

@Composable
fun LiteHomeAddWorkDialog(
    summaries: List<LiteMonthSummary>,
    entries: List<LiteWorkEntryEntity>,
    onDismiss: () -> Unit,
    onSave: (LiteWorkEntryEntity) -> Unit
) {
    if (summaries.isEmpty()) {
        onDismiss()
        return
    }

    val sortedSummaries = remember(summaries) {
        summaries.sortedWith(
            compareByDescending<LiteMonthSummary> { it.month.year }
                .thenByDescending { it.month.month }
        )
    }

    val defaultMonthId = remember(sortedSummaries) {
        val (ty, tm, _) = LiteCalculations.todayTriple()
        sortedSummaries.firstOrNull { it.month.year == ty && it.month.month == tm }?.month?.id
            ?: sortedSummaries.first().month.id
    }

    var selectedMonthId by remember(sortedSummaries) { mutableLongStateOf(defaultMonthId) }
    val selectedSummary = sortedSummaries.firstOrNull { it.month.id == selectedMonthId }
        ?: sortedSummaries.first()
    val monthEntries = remember(entries, selectedSummary.month.id) {
        entries.filter { it.monthId == selectedSummary.month.id }
    }

    WorkEntryDialog(
        year = selectedSummary.month.year,
        month = selectedSummary.month.month,
        monthId = selectedSummary.month.id,
        applicableDailyWage = selectedSummary.dailyWageRate,
        existingEntries = monthEntries,
        editingEntry = null,
        onDismiss = onDismiss,
        onSave = onSave,
        monthSelectorHeader = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Select Monthly Record",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = GreenDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortedSummaries.forEach { summary ->
                        val isSelected = summary.month.id == selectedSummary.month.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) GreenPrimary else GreenSoftContainer,
                            border = BorderStroke(1.dp, if (isSelected) GreenPrimary else SoftGreenBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMonthId = summary.month.id }
                                .testTag("lite_home_work_month_${summary.month.year}_${summary.month.month}")
                        ) {
                            Text(
                                text = summary.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) PureWhite else GreenDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun LiteClearCacheDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        icon = { Icon(Icons.Default.Delete, contentDescription = "Clear Cache", tint = GreenPrimary) },
        title = { Text("Clear Cache") },
        text = {
            Text(
                text = "Are you sure you want to clear temporary application files? Your monthly duty records, profile information, financial details and PDF reports will remain safe.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("lite_confirm_clear_cache")
            ) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LiteRestorePreviewDialog(
    preview: LiteBackupPreview,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        icon = { Icon(Icons.Default.Refresh, contentDescription = "Restore Backup", tint = GreenPrimary) },
        title = { Text("Confirm Backup Restore") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GreenSoftContainer,
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LitePreviewRow("Application", preview.appName)
                        LitePreviewRow("Created Date", preview.createdAtDisplay)
                        HorizontalDivider(color = SoftGreenBorder)
                        LitePreviewRow("Monthly Records", "${preview.monthCount}")
                        LitePreviewRow("Work Entries", "${preview.workEntryCount}")
                    }
                }
                Text(
                    text = "Restoring this backup may replace existing application data. Do you want to continue?",
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                modifier = Modifier.testTag("lite_confirm_restore_button")
            ) {
                Text("Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LiteBackupReadyDialog(
    backupFile: File,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        icon = { Icon(Icons.Default.Check, contentDescription = "Backup Created", tint = GreenPrimary) },
        title = { Text("JSON Backup Created") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your Duty Lite backup file has been saved. You can also share it via WhatsApp or Gmail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GreenSoftContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = backupFile.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = GreenDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onShare()
                    onDismiss()
                },
                modifier = Modifier.testTag("lite_share_backup_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Backup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun LitePreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = GreenDark
        )
    }
}
