package com.soumajit.dutylite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soumajit.dutylite.data.LitePdfReportItem
import com.soumajit.dutylite.data.LiteProfileEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.ui.components.ConfirmDeleteDialog
import com.soumajit.dutylite.ui.components.LiteClearCacheDialog
import com.soumajit.dutylite.ui.components.LiteFooter
import com.soumajit.dutylite.ui.components.LiteHelpsMeCard
import com.soumajit.dutylite.ui.components.sanitizeDecimal
import com.soumajit.dutylite.ui.theme.DangerContainer
import com.soumajit.dutylite.ui.theme.DangerRed
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.GreenSoftContainer
import com.soumajit.dutylite.ui.theme.MintBackground
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted
import java.io.File

@Composable
fun LiteReportsScreen(
    pdfs: List<LitePdfReportItem>,
    onViewPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onSavePdf: (File) -> Unit,
    onDeletePdf: (File) -> Unit,
    contentPadding: PaddingValues
) {
    var pendingDelete by remember { mutableStateOf<LitePdfReportItem?>(null) }
    val grouped = remember(pdfs) { pdfs.groupBy { it.monthYearLabel } }

    pendingDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete PDF Report",
            message = "Are you sure you want to permanently delete this PDF report? Your original monthly duty records will not be affected.",
            confirmLabel = "Delete",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onDeletePdf(item.file)
                pendingDelete = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenPrimary)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "PDF Reports",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = "${pdfs.size} saved report${if (pdfs.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.85f)
                )
            }
        }

        if (pdfs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("No PDF Reports Yet", style = MaterialTheme.typography.titleSmall, color = GreenDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Open any monthly record and tap Export PDF to generate a clean A4 report.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            grouped.forEach { (monthLabel, list) ->
                item(key = "hdr_$monthLabel") {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = GreenDark,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(list, key = { it.file.absolutePath }) { report ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SoftGreenBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = report.file.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GreenDark
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onViewPdf(report.file) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("View", style = MaterialTheme.typography.labelMedium) }
                                OutlinedButton(
                                    onClick = { onSharePdf(report.file) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Share", style = MaterialTheme.typography.labelMedium) }
                                OutlinedButton(
                                    onClick = { onSavePdf(report.file) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Save", style = MaterialTheme.typography.labelMedium) }
                                Button(
                                    onClick = { pendingDelete = report },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DangerContainer,
                                        contentColor = DangerRed
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Delete", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            }
        }

        item { LiteFooter() }
    }
}

@Composable
fun LiteSettingsScreen(
    profile: LiteProfileEntity,
    monthCount: Int,
    lastBackupDate: String?,
    onSaveProfile: (String, String, Double) -> Unit,
    onExportBackupClick: () -> Unit,
    onRestoreBackupClick: () -> Unit,
    onClearCacheClick: () -> Unit,
    contentPadding: PaddingValues
) {
    var name by remember { mutableStateOf(profile.fullName) }
    var mobile by remember { mutableStateOf(profile.mobileNumber) }
    var wage by remember { mutableStateOf(LiteCalculations.formatPlainNumber(profile.dailyWage)) }
    var error by remember { mutableStateOf<String?>(null) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        name = profile.fullName
        mobile = profile.mobileNumber
        wage = LiteCalculations.formatPlainNumber(profile.dailyWage)
    }

    if (showClearCacheConfirm) {
        LiteClearCacheDialog(
            onDismiss = { showClearCacheConfirm = false },
            onConfirm = {
                showClearCacheConfirm = false
                onClearCacheClick()
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenPrimary)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = "Edit profile, daily wages, and developer support",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.85f)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Profile & Daily Wages",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GreenDark
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Full Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().testTag("lite_settings_name")
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(13); error = null },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("lite_settings_mobile")
                    )
                    OutlinedTextField(
                        value = wage,
                        onValueChange = { wage = sanitizeDecimal(it); error = null },
                        label = { Text("Daily Wages (₹)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("lite_settings_wage")
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                    }
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val digits = mobile.filter(Char::isDigit)
                            val wageVal = wage.toDoubleOrNull()
                            when {
                                cleanName.length < 2 -> error = "Please enter your full name."
                                digits.length < 10 -> error = "Please enter a valid 10-digit mobile number."
                                wageVal == null || wageVal <= 0.0 -> error = "Enter a valid daily wage amount."
                                else -> onSaveProfile(cleanName, digits, wageVal)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lite_settings_save")
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Backup & Restore Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GreenDark
                    )
                    Text(
                        text = "Save all Duty Lite records, daily wages, and entries into a JSON backup file, or restore an existing Duty Lite backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GreenSoftContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val lastBackupLine = if (!lastBackupDate.isNullOrBlank()) {
                            "\nLast Backup: $lastBackupDate"
                        } else {
                            "\nLast Backup: Not yet created"
                        }
                        Text(
                            text = "Stored Months: $monthCount$lastBackupLine",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = GreenDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    FilledTonalButton(
                        onClick = onExportBackupClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lite_settings_create_backup")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create JSON Backup", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onRestoreBackupClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GreenPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lite_settings_restore_backup")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore from JSON Backup", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Clear Cache Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Clear Cache",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GreenDark
                    )
                    Text(
                        text = "Clear temporary files without affecting your profile, monthly records, financial details, PDF reports, or JSON backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    OutlinedButton(
                        onClick = { showClearCacheConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lite_settings_clear_cache")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Cache", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            LiteHelpsMeCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        item { LiteFooter() }
    }
}
