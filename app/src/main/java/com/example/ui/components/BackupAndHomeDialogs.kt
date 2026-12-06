package com.example.ui.components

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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entity.DailyDutyEntity
import com.example.data.storage.BackupPreview
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue
import java.io.File

@Composable
fun HomeAddWorkDialog(
    summaries: List<MonthlyFinancialSummary>,
    dutiesByMonth: Map<Long, List<DailyDutyEntity>>,
    defaultDailyWage: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (DailyDutyEntity) -> Unit
) {
    if (summaries.isEmpty()) {
        onDismiss()
        return
    }

    val sortedSummaries = remember(summaries) {
        summaries.sortedWith(
            compareByDescending<MonthlyFinancialSummary> { it.month.year }
                .thenByDescending { it.month.month }
        )
    }

    val initialMonthId = remember(sortedSummaries) {
        val (todayY, todayM, _) = DutyCalculations.todayTriple()
        sortedSummaries.firstOrNull { it.month.year == todayY && it.month.month == todayM }?.month?.id
            ?: sortedSummaries.first().month.id
    }

    var selectedMonthId by remember(sortedSummaries) { mutableLongStateOf(initialMonthId) }
    val selectedSummary = sortedSummaries.firstOrNull { it.month.id == selectedMonthId }
        ?: sortedSummaries.first()
    val monthEntity = selectedSummary.month
    val existingDuties = remember(dutiesByMonth, monthEntity.id) {
        dutiesByMonth[monthEntity.id].orEmpty().filter { it.isWorked }
    }

    WorkEntryFormDialog(
        monthId = monthEntity.id,
        year = monthEntity.year,
        month = monthEntity.month,
        totalDaysInMonth = monthEntity.totalDaysInMonth,
        existingDuties = existingDuties,
        existingEntry = null,
        applicableDailyWage = monthEntity.dailyWageRate.takeIf { it > 0.0 } ?: defaultDailyWage,
        currencySymbol = currencySymbol,
        onDismiss = onDismiss,
        onSave = onSave,
        monthSelectorHeader = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Select Monthly Record",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepNavyBlue
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortedSummaries.forEach { summary ->
                        val isSelected = summary.month.id == monthEntity.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) RoyalBlue else SoftIceBlue,
                            border = BorderStroke(1.dp, if (isSelected) RoyalBlue else SoftBorderBlue),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMonthId = summary.month.id }
                                .testTag("home_work_month_chip_${summary.month.year}_${summary.month.month}")
                        ) {
                            Text(
                                text = "${DutyCalculations.monthName(summary.month.month)} ${summary.month.year}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) Color.White else DeepNavyBlue,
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
fun ClearCacheConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirmClearCache: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.CleaningServices,
                contentDescription = "Clear Cache",
                tint = RoyalBlue
            )
        },
        title = { Text("Clear Cache", style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                text = "Are you sure you want to clear temporary application files? Your monthly duty records, profile information, financial details and PDF reports will remain safe.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmClearCache,
                modifier = Modifier.testTag("confirm_clear_cache_button")
            ) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BackupRestorePreviewDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Restore,
                contentDescription = "Restore Backup",
                tint = RoyalBlue
            )
        },
        title = { Text("Confirm Backup Restore", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, SoftBorderBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PreviewRow("Application", preview.appName)
                        PreviewRow("Created Date", preview.createdAtDisplay)
                        HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.7f))
                        PreviewRow("Monthly Records", "${preview.monthCount}")
                        PreviewRow("Work Entries", "${preview.workEntryCount}")
                    }
                }
                Text(
                    text = "Restoring this backup may replace existing application data. Do you want to continue?",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonDue
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("confirm_restore_backup_button")
            ) {
                Text("Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BackupExportedShareDialog(
    backupFile: File,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Backup Created",
                tint = EmeraldGreen
            )
        },
        title = { Text("JSON Backup Created", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your backup file has been saved successfully. You can also share it via WhatsApp, Gmail, or Drive for safekeeping.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftIceBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = backupFile.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = DeepNavyBlue,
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
                modifier = Modifier.testTag("share_backup_json_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Backup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = DeepNavyBlue
        )
    }
}
