package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import com.example.ui.components.ClearCacheConfirmationDialog
import com.example.ui.components.FooterCredit
import com.example.ui.components.HelpsMeSupportCard
import com.example.ui.components.SocialMediaButtonsRow
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VibrantSkyBlue
import com.example.util.DeveloperSupportActions
import kotlin.math.abs

private data class PendingWageUpdate(
    val newDailyWage: Double,
    val documentWorkRate: Double,
    val currencySymbol: String
)

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    monthlyRecords: List<MonthlyRecordEntity>,
    lastBackupDate: String?,
    onUpdateSettings: (AppSettingsEntity, String) -> Unit,
    onUpdateDailyWageFutureOnly: (newRate: Double, docRate: Double, currencySymbol: String) -> Unit,
    onUpdateDailyWageForEntireMonth: (monthId: Long, newRate: Double, docRate: Double, currencySymbol: String) -> Unit,
    onExportBackupClick: () -> Unit,
    onRestoreBackupClick: () -> Unit,
    onClearCacheClick: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf(settings.fullName) }
    var mobileNumber by remember { mutableStateOf(settings.mobileNumber) }
    var dailyRateText by remember { mutableStateOf(DutyCalculations.formatPlainAmount(settings.dailyWorkingRate)) }
    var docRateText by remember { mutableStateOf(DutyCalculations.formatPlainAmount(settings.documentWorkRate)) }
    var currencySymbol by remember { mutableStateOf(settings.currencySymbol.ifBlank { "₹" }) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var rateError by remember { mutableStateOf<String?>(null) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var pendingWageUpdate by remember { mutableStateOf<PendingWageUpdate?>(null) }

    LaunchedEffect(settings) {
        fullName = settings.fullName
        mobileNumber = settings.mobileNumber
        dailyRateText = DutyCalculations.formatPlainAmount(settings.dailyWorkingRate)
        docRateText = DutyCalculations.formatPlainAmount(settings.documentWorkRate)
        currencySymbol = settings.currencySymbol.ifBlank { "₹" }
    }

    pendingWageUpdate?.let { pending ->
        DailyWageScopeConfirmationDialog(
            oldDailyWage = settings.dailyWorkingRate,
            newDailyWage = pending.newDailyWage,
            currencySymbol = pending.currencySymbol,
            months = monthlyRecords,
            onDismiss = { pendingWageUpdate = null },
            onApplyFutureOnly = {
                onUpdateDailyWageFutureOnly(
                    pending.newDailyWage,
                    pending.documentWorkRate,
                    pending.currencySymbol
                )
                pendingWageUpdate = null
            },
            onApplyToSelectedMonth = { selectedMonthId ->
                onUpdateDailyWageForEntireMonth(
                    selectedMonthId,
                    pending.newDailyWage,
                    pending.documentWorkRate,
                    pending.currencySymbol
                )
                pendingWageUpdate = null
            }
        )
    }

    if (showClearCacheConfirm) {
        ClearCacheConfirmationDialog(
            onDismiss = { showClearCacheConfirm = false },
            onConfirmClearCache = {
                showClearCacheConfirm = false
                onClearCacheClick()
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp)
    ) {
        // Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(colors = listOf(DeepNavyBlue, RoyalBlue, VibrantSkyBlue)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Manage profile, daily wages, PDF options, and offline backups",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
        }

        // 1. User Profile Card
        item {
            SettingsSectionCard(
                title = stringResource(R.string.settings_profile),
                icon = Icons.Default.Person
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        profileError = null
                    },
                    label = { Text(stringResource(R.string.label_full_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { input ->
                        mobileNumber = input.filter { it.isDigit() }.take(13)
                        profileError = null
                    },
                    label = { Text(stringResource(R.string.label_mobile_number)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_mobile_input")
                )
                if (profileError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(profileError ?: "", style = MaterialTheme.typography.bodySmall, color = CrimsonDue)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val cleanName = fullName.trim()
                        val digits = mobileNumber.filter { it.isDigit() }
                        if (cleanName.length < 2) {
                            profileError = "Full name must be at least 2 characters."
                        } else if (digits.length < 10) {
                            profileError = "Please enter a valid 10-digit mobile number."
                        } else {
                            onUpdateSettings(
                                settings.copy(fullName = cleanName, mobileNumber = digits),
                                "Profile updated."
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_profile_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Profile")
                }
            }
        }

        // 2. Daily Wages & Rates Card
        item {
            SettingsSectionCard(
                title = "Daily Wages & Rates",
                icon = Icons.Default.CurrencyRupee
            ) {
                OutlinedTextField(
                    value = dailyRateText,
                    onValueChange = {
                        dailyRateText = sanitizeDecimalInput(it)
                        rateError = null
                    },
                    label = { Text("Daily Wages ($currencySymbol)") },
                    supportingText = {
                        Text("Default ₹700. Changing this will ask whether to apply only to future entries or a selected month.")
                    },
                    prefix = { Text("$currencySymbol ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_daily_rate_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = docRateText,
                    onValueChange = {
                        docRateText = sanitizeDecimalInput(it)
                        rateError = null
                    },
                    label = { Text("Aadhar / PAN / Voter Rate (Default ₹30)") },
                    prefix = { Text("$currencySymbol ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_doc_rate_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it.take(3) },
                    label = { Text("Currency Symbol") },
                    supportingText = { Text("Default: Indian Rupee (₹)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (rateError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rateError ?: "", style = MaterialTheme.typography.bodySmall, color = CrimsonDue)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val daily = dailyRateText.toDoubleOrNull()
                        val docRate = docRateText.toDoubleOrNull()
                        val cleanSym = currencySymbol.trim().ifBlank { "₹" }
                        if (daily == null || daily <= 0.0) {
                            rateError = "Enter a valid daily wage amount greater than 0."
                        } else if (docRate == null || docRate < 0.0) {
                            rateError = "Enter a valid document work rate."
                        } else {
                            val wageChanged = abs(daily - settings.dailyWorkingRate) > 0.001
                            if (wageChanged && monthlyRecords.isNotEmpty()) {
                                pendingWageUpdate = PendingWageUpdate(
                                    newDailyWage = daily,
                                    documentWorkRate = docRate,
                                    currencySymbol = cleanSym
                                )
                            } else {
                                onUpdateSettings(
                                    settings.copy(
                                        dailyWorkingRate = daily,
                                        documentWorkRate = docRate,
                                        currencySymbol = cleanSym
                                    ),
                                    "Daily wages & rates saved."
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_rates_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Daily Wages & Rates")
                }
            }
        }

        // 3. PDF Export Settings Card
        item {
            SettingsSectionCard(
                title = stringResource(R.string.settings_pdf),
                icon = Icons.Default.PictureAsPdf
            ) {
                SettingsToggleRow(
                    title = "Include From / Remarks Column",
                    subtitle = "Display daily route & remarks column in PDF reports",
                    checked = settings.pdfIncludeRemarks,
                    onCheckedChange = { checked ->
                        onUpdateSettings(
                            settings.copy(pdfIncludeRemarks = checked),
                            "PDF preference updated."
                        )
                    }
                )
                HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.6f))
                SettingsToggleRow(
                    title = "Include Footer Credit on PDF",
                    subtitle = "Show \"Created by Soumajit Maity\" in PDF page footer",
                    checked = settings.pdfIncludeFooterCredit,
                    onCheckedChange = { checked ->
                        onUpdateSettings(
                            settings.copy(pdfIncludeFooterCredit = checked),
                            "PDF preference updated."
                        )
                    }
                )
            }
        }

        // 4. Backup & Restore Card
        item {
            SettingsSectionCard(
                title = "Backup & Restore",
                icon = Icons.Default.Backup
            ) {
                Text(
                    text = "Export all profile details, daily wages, monthly records, work entries, and financial details into a JSON backup file, or restore a previous Your Duty List backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftIceBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val lastBackupLine = if (!lastBackupDate.isNullOrBlank()) {
                        "\nLast Backup: $lastBackupDate"
                    } else {
                        "\nLast Backup: Not yet created"
                    }
                    Text(
                        text = "Stored Months: ${monthlyRecords.size}$lastBackupLine",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = DeepNavyBlue,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onExportBackupClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_export_backup_button")
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create JSON Backup")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestoreBackupClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_restore_backup_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from JSON Backup")
                }
            }
        }

        // 5. Storage & Clear Cache Card
        item {
            SettingsSectionCard(
                title = "Storage & Cache",
                icon = Icons.Default.CleaningServices
            ) {
                Text(
                    text = "Remove temporary cached files to free up space without affecting your monthly duty records, profile, financial details, PDF reports, or JSON backups.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showClearCacheConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear Cache")
                }
            }
        }

        // 5. Dedicated "Helps Me ❤️" Support Section
        item {
            HelpsMeSupportCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // 6. Application Information (About) Card with Developer Social Media Links
        item {
            SettingsSectionCard(
                title = stringResource(R.string.settings_about),
                icon = Icons.Default.Info
            ) {
                InfoKeyValueRow("Application", stringResource(R.string.app_name))
                InfoKeyValueRow("Version", "1.0")
                InfoKeyValueRow("Storage Engine", "Room SQLite (100% Offline)")
                InfoKeyValueRow("Date Format", "DD-MM-YYYY")
                InfoKeyValueRow("PDF Format", "A4 Multi-Page Report")
                InfoKeyValueRow("Developer", DeveloperSupportActions.DEVELOPER_NAME)
                InfoKeyValueRow("Mobile", DeveloperSupportActions.DEVELOPER_MOBILE)
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Connect with Developer",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = DeepNavyBlue
                )
                Spacer(modifier = Modifier.height(8.dp))
                SocialMediaButtonsRow(
                    compact = false,
                    onPlatformClick = { platform ->
                        DeveloperSupportActions.openSocialLink(context, platform)
                    }
                )
            }
        }

        item {
            FooterCredit()
        }
    }
}

@Composable
private fun DailyWageScopeConfirmationDialog(
    oldDailyWage: Double,
    newDailyWage: Double,
    currencySymbol: String,
    months: List<MonthlyRecordEntity>,
    onDismiss: () -> Unit,
    onApplyFutureOnly: () -> Unit,
    onApplyToSelectedMonth: (monthId: Long) -> Unit
) {
    // 0 = Future duty entries only, 1 = Entire selected month including existing entries
    var applyToEntireMonth by remember { mutableStateOf(false) }
    val sortedDesc = remember(months) {
        months.sortedWith(compareByDescending<MonthlyRecordEntity> { it.year }.thenByDescending { it.month })
    }
    var selectedMonthId by remember(sortedDesc) {
        mutableLongStateOf(sortedDesc.firstOrNull()?.id ?: -1L)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text("Apply Daily Wage Change?", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${DutyCalculations.formatCurrency(oldDailyWage, currencySymbol)}/day  →  ${DutyCalculations.formatCurrency(newDailyWage, currencySymbol)}/day",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = RoyalBlue
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Previously saved monthly calculations are protected and will not change without your confirmation. Choose how to apply the new rate:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                // Option 1: Only to future duty entries
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!applyToEntireMonth) SoftIceBlue else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (!applyToEntireMonth) 1.5.dp else 1.dp,
                        color = if (!applyToEntireMonth) RoyalBlue else SoftBorderBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { applyToEntireMonth = false }
                        .testTag("wage_scope_future_only_option")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = !applyToEntireMonth,
                            onClick = { applyToEntireMonth = false }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Only to future duty entries",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Keep all existing worked days and past monthly records unchanged. New duty entries and future months will use ${DutyCalculations.formatCurrency(newDailyWage, currencySymbol)}/day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }

                // Option 2: To the entire selected month, including existing entries
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (applyToEntireMonth) SoftIceBlue else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (applyToEntireMonth) 1.5.dp else 1.dp,
                        color = if (applyToEntireMonth) RoyalBlue else SoftBorderBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { applyToEntireMonth = true }
                        .testTag("wage_scope_entire_month_option")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            RadioButton(
                                selected = applyToEntireMonth,
                                onClick = { applyToEntireMonth = true }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "To the entire selected month (including existing entries)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Recalculate all existing worked days in the chosen month below at ${DutyCalculations.formatCurrency(newDailyWage, currencySymbol)}/day. Other saved months remain untouched.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }

                        if (applyToEntireMonth) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Select Month to Update:",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepNavyBlue
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                sortedDesc.forEach { m ->
                                    val isChosen = m.id == selectedMonthId
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isChosen) RoyalBlue else Color.White,
                                        border = BorderStroke(1.dp, if (isChosen) RoyalBlue else SoftBorderBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedMonthId = m.id }
                                            .testTag("wage_scope_month_${m.year}_${m.month}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${DutyCalculations.monthName(m.month)} ${m.year}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isChosen) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Current: ${DutyCalculations.formatCurrency(m.dailyWageRate, currencySymbol)}/day",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = if (isChosen) Color.White.copy(alpha = 0.9f) else MutedSlate
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (applyToEntireMonth && selectedMonthId > 0L) {
                        onApplyToSelectedMonth(selectedMonthId)
                    } else {
                        onApplyFutureOnly()
                    }
                },
                modifier = Modifier.testTag("confirm_wage_scope_button")
            ) {
                Text("Confirm & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorderBlue)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoftIceBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
