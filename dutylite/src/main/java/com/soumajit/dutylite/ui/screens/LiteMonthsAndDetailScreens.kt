package com.soumajit.dutylite.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soumajit.dutylite.R
import com.soumajit.dutylite.data.LiteMonthEntity
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.domain.LiteMonthSummary
import com.soumajit.dutylite.ui.components.ConfirmDeleteDialog
import com.soumajit.dutylite.ui.components.LiteFooter
import com.soumajit.dutylite.ui.components.WorkEntryDialog
import com.soumajit.dutylite.ui.components.sanitizeDecimal
import com.soumajit.dutylite.ui.theme.DangerRed
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.GreenSoftContainer
import com.soumajit.dutylite.ui.theme.MintBackground
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted
import com.soumajit.dutylite.ui.viewmodel.LiteUiState

@Composable
fun LiteMonthsScreen(
    state: LiteUiState,
    onAddNewMonthClick: () -> Unit,
    onOpenMonth: (Long) -> Unit,
    onDeleteMonth: (LiteMonthEntity) -> Unit,
    contentPadding: PaddingValues
) {
    var pendingDelete by remember { mutableStateOf<LiteMonthEntity?>(null) }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete ${LiteCalculations.monthName(target.month)} ${target.year}?",
            message = "Are you sure you want to delete this entire month's duty record? All work entries and financial details associated with this month will be permanently deleted.",
            confirmLabel = "Delete Month",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onDeleteMonth(target)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenPrimary)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Records",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    Text(
                        text = "${state.summaries.size} month${if (state.summaries.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.85f)
                    )
                }
                Button(
                    onClick = onAddNewMonthClick,
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = GreenPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("lite_months_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Month", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (state.summaries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No Months Created Yet", style = MaterialTheme.typography.titleMedium, color = GreenDark)
                        Text(
                            text = "Tap New Month to create an empty monthly record and start adding work entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Button(onClick = onAddNewMonthClick) {
                            Text(stringResource(R.string.action_add_new_month))
                        }
                    }
                }
            }
        } else {
            items(state.summaries, key = { it.month.id }) { summary ->
                MonthListItemCard(
                    summary = summary,
                    onClick = { onOpenMonth(summary.month.id) },
                    onDeleteClick = { pendingDelete = summary.month }
                )
            }
        }

        item { LiteFooter() }
    }
}

@Composable
private fun MonthListItemCard(
    summary: LiteMonthSummary,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftGreenBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GreenDark
                )
                Text(
                    text = "${summary.totalWorkEntries} entries • Wage ${LiteCalculations.formatCurrency(summary.dailyWageRate)} • Due ${LiteCalculations.formatCurrency(summary.totalOutstandingAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "Delete month", tint = DangerRed)
            }
        }
    }
}

@Composable
fun LiteMonthDetailScreen(
    summary: LiteMonthSummary,
    entries: List<LiteWorkEntryEntity>,
    onBack: () -> Unit,
    onSaveWork: (LiteWorkEntryEntity, () -> Unit) -> Unit,
    onDeleteWork: (Long) -> Unit,
    onUpdateAdvance: (Double) -> Unit,
    onExportPdf: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showWorkDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LiteWorkEntryEntity?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<LiteWorkEntryEntity?>(null) }
    var showAdvanceDialog by remember { mutableStateOf(false) }

    if (showWorkDialog) {
        WorkEntryDialog(
            year = summary.month.year,
            month = summary.month.month,
            monthId = summary.month.id,
            applicableDailyWage = summary.dailyWageRate,
            existingEntries = entries,
            editingEntry = editingEntry,
            onDismiss = {
                showWorkDialog = false
                editingEntry = null
            },
            onSave = { entry ->
                onSaveWork(entry) {
                    showWorkDialog = false
                    editingEntry = null
                }
            }
        )
    }

    pendingDeleteEntry?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Work Entry",
            message = "Are you sure you want to delete this work entry?",
            confirmLabel = "Delete",
            onDismiss = { pendingDeleteEntry = null },
            onConfirm = {
                onDeleteWork(target.id)
                pendingDeleteEntry = null
            }
        )
    }

    if (showAdvanceDialog) {
        var advInput by remember(summary.advanceReceived) {
            mutableStateOf(if (summary.advanceReceived > 0.0) LiteCalculations.formatPlainNumber(summary.advanceReceived) else "")
        }
        AlertDialog(
            onDismissRequest = { showAdvanceDialog = false },
            containerColor = PureWhite,
            title = { Text("Advance Received (₹)") },
            text = {
                OutlinedTextField(
                    value = advInput,
                    onValueChange = { advInput = sanitizeDecimal(it) },
                    label = { Text("Advance Amount") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAdvance(advInput.toDoubleOrNull() ?: 0.0)
                    showAdvanceDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAdvanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenPrimary)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    Text(
                        text = "${summary.totalWorkEntries} work entries • ${LiteCalculations.formatCurrency(summary.dailyWageRate)}/entry",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Action Bar: + Add Work & Export PDF
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        editingEntry = null
                        showWorkDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lite_add_work_button")
                ) {
                    Text(stringResource(R.string.action_add_work), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GreenPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lite_export_pdf_button")
                ) {
                    Text(stringResource(R.string.action_export_pdf), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Work Entries List
        if (entries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No work entries yet", style = MaterialTheme.typography.titleSmall, color = GreenDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap \"+ Add Work\" to add your first entry for ${summary.title}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            itemsIndexed(entries, key = { _, e -> e.id }) { idx, entry ->
                val serial = idx + 1
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GreenSoftContainer
                                ) {
                                    Text(
                                        text = "#$serial",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = GreenDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = entry.place.ifBlank { "Work Entry" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GreenDark
                                    )
                                    Text(
                                        text = LiteCalculations.formatDate(summary.month.year, summary.month.month, entry.dayOfMonth),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = TextMuted
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingEntry = entry
                                        showWorkDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit work", tint = GreenPrimary)
                                }
                                IconButton(onClick = { pendingDeleteEntry = entry }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete work", tint = DangerRed)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Wage: ${LiteCalculations.formatCurrency(entry.dailyWage)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = GreenPrimary
                            )
                            Text(
                                text = "Expense: ${LiteCalculations.formatCurrency(entry.totalExpense)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = GreenDark
                            )
                        }
                        if (entry.remarks.isNotBlank()) {
                            Text(
                                text = "Remarks: ${entry.remarks}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Financial Summary Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Financial Summary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GreenDark
                        )
                        TextButton(onClick = { showAdvanceDialog = true }) {
                            Text("Edit Advance")
                        }
                    }
                    HorizontalDivider(color = SoftGreenBorder)
                    DetailSummaryRow("Total Working Entries", "${summary.totalWorkEntries}")
                    DetailSummaryRow("Daily Wage Rate", LiteCalculations.formatCurrency(summary.dailyWageRate))
                    DetailSummaryRow("Working Earnings", LiteCalculations.formatCurrency(summary.workingEarnings))
                    DetailSummaryRow("Total Journey Expenses", LiteCalculations.formatCurrency(summary.totalJourneyExpenses))
                    DetailSummaryRow("Other Expenses", LiteCalculations.formatCurrency(summary.totalOtherExpenses))
                    DetailSummaryRow("Advance Received", "- ${LiteCalculations.formatCurrency(summary.advanceReceived)}")
                    DetailSummaryRow("Previous Month Due", LiteCalculations.formatCurrency(summary.previousMonthDue))
                    DetailSummaryRow("Current Month Due", LiteCalculations.formatCurrency(summary.currentMonthDue))
                    HorizontalDivider(color = SoftGreenBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GreenSoftContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Outstanding", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GreenDark)
                        Text(
                            text = LiteCalculations.formatCurrency(summary.totalOutstandingAmount),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GreenPrimary
                        )
                    }
                }
            }
        }

        item {
            LiteFooter(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun DetailSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            ),
            color = GreenDark
        )
    }
}
