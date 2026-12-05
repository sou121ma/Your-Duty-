package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import com.example.ui.components.DeleteWorkConfirmationDialog
import com.example.ui.components.DocumentWorkFormDialog
import com.example.ui.components.FooterCredit
import com.example.ui.components.SingleAmountInputDialog
import com.example.ui.components.WorkEntryFormDialog
import com.example.ui.theme.AmberExpense
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.SubtleSlate
import com.example.ui.theme.VibrantSkyBlue
import com.example.ui.viewmodel.DutyAppUiState

@Composable
fun MonthlyDutyListScreen(
    monthId: Long,
    uiState: DutyAppUiState,
    isGeneratingPdf: Boolean,
    onNavigateBack: () -> Unit,
    onSaveWorkEntry: (DailyDutyEntity) -> Unit,
    onDeleteWorkEntry: (monthId: Long, dutyId: Long) -> Unit,
    onUpdateAdvance: (monthId: Long, advance: Double) -> Unit,
    onUpdateOpeningPreviousDue: (monthId: Long, due: Double?) -> Unit,
    onSaveDocumentWork: (DocumentWorkEntity) -> Unit,
    onDeleteDocumentWork: (DocumentWorkEntity) -> Unit,
    onExportPdf: (Long) -> Unit
) {
    val summary = uiState.summaryForMonth(monthId)
    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Monthly record not found.", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onNavigateBack) { Text("Go Back") }
            }
        }
        return
    }

    val month = summary.month
    val workEntries = uiState.dutiesForMonth(monthId)
    val documentWorks = uiState.docsForMonth(monthId)
    val settings = uiState.settings
    val sym = settings.currencySymbol.ifBlank { "₹" }
    val monthTitle = "${DutyCalculations.monthName(month.month)} ${month.year}"
    val isEarliestMonth = uiState.monthlySummaries.firstOrNull()?.month?.id == monthId
    val isLatestMonth = uiState.monthlySummaries.lastOrNull()?.month?.id == monthId
    val applicableNewWorkWage = if (isLatestMonth) settings.dailyWorkingRate else month.dailyWageRate

    var useTableView by rememberSaveable { mutableStateOf(true) }

    // Dialog states
    var showWorkFormDialog by remember { mutableStateOf(false) }
    var editingWorkEntry by remember { mutableStateOf<DailyDutyEntity?>(null) }
    var pendingDeleteWorkEntry by remember { mutableStateOf<DailyDutyEntity?>(null) }

    var showDocDialog by remember { mutableStateOf(false) }
    var editingDocEntry by remember { mutableStateOf<DocumentWorkEntity?>(null) }

    var showAdvanceDialog by remember { mutableStateOf(false) }
    var showPrevDueDialog by remember { mutableStateOf(false) }

    val tableHorizontalScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header with Month, User Info, KPI Strip, and PDF Shortcut
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(colors = listOf(DeepNavyBlue, RoyalBlue, VibrantSkyBlue))
                )
                .statusBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("duty_list_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${settings.fullName.ifBlank { "User" }}  •  ${settings.mobileNumber.ifBlank { "No mobile" }}  •  ${DutyCalculations.formatCurrency(summary.dailyWorkingRate, sym)}/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isGeneratingPdf) { onExportPdf(monthId) }
                            .testTag("header_export_pdf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isGeneratingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "Export PDF",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                // 3 Top Metrics: Working Days (Entries), Total Earnings, Total Expenses
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeaderStatPill(
                        label = "Work Entries",
                        value = "${summary.totalWorkingDays}",
                        modifier = Modifier.weight(1f)
                    )
                    HeaderStatPill(
                        label = "Total Earnings",
                        value = DutyCalculations.formatCurrency(
                            summary.totalWorkingEarnings + summary.additionalDocumentEarnings,
                            sym
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    HeaderStatPill(
                        label = "Total Expenses",
                        value = DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, sym),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Scrollable Body
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Primary Actions Bar: "+ Add Work" & "Export PDF"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            editingWorkEntry = null
                            showWorkFormDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("add_work_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_add_worked_day),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = { onExportPdf(monthId) },
                        enabled = !isGeneratingPdf,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_export_pdf),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Section Header & Table/Card Toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Saved Work Entries (${workEntries.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Up to 2 work entries per date • Continuous Sl.No",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { useTableView = true },
                            modifier = Modifier.testTag("view_mode_table_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.TableChart,
                                contentDescription = "Table view",
                                tint = if (useTableView) MaterialTheme.colorScheme.primary else SubtleSlate
                            )
                        }
                        IconButton(
                            onClick = { useTableView = false },
                            modifier = Modifier.testTag("view_mode_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewAgenda,
                                contentDescription = "Card view",
                                tint = if (!useTableView) MaterialTheme.colorScheme.primary else SubtleSlate
                            )
                        }
                    }
                }
            }

            // Empty State OR Saved Work Entries Register
            if (workEntries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SoftBorderBlue)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(SoftIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WorkOutline,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Work Entries Yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$monthTitle is currently empty. Tap \"+ Add Work\" to add your first work entry and automatically generate serial numbers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (useTableView) {
                item {
                    Text(
                        text = "Swipe horizontally to view all expense columns, Edit, and Delete actions.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SoftBorderBlue)
                    ) {
                        Column(modifier = Modifier.horizontalScroll(tableHorizontalScroll)) {
                            DutyTableHeaderRow()

                            workEntries.forEachIndexed { idx, duty ->
                                val serialNumber = idx + 1
                                DutyTableDataRow(
                                    serialNumber = serialNumber,
                                    duty = duty,
                                    year = month.year,
                                    month = month.month,
                                    defaultWage = month.dailyWageRate,
                                    currencySymbol = sym,
                                    isAlt = idx % 2 == 1,
                                    onEditClick = {
                                        editingWorkEntry = duty
                                        showWorkFormDialog = true
                                    },
                                    onDeleteClick = {
                                        pendingDeleteWorkEntry = duty
                                    }
                                )
                                HorizontalDivider(
                                    color = SoftBorderBlue.copy(alpha = 0.55f),
                                    thickness = 0.6.dp
                                )
                            }
                            DutyTableTotalsRow(summary = summary, currencySymbol = sym)
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = workEntries,
                    key = { _, item -> item.id }
                ) { idx, duty ->
                    DutyDayCardRow(
                        serialNumber = idx + 1,
                        duty = duty,
                        year = month.year,
                        month = month.month,
                        defaultWage = month.dailyWageRate,
                        currencySymbol = sym,
                        onEditClick = {
                            editingWorkEntry = duty
                            showWorkFormDialog = true
                        },
                        onDeleteClick = {
                            pendingDeleteWorkEntry = duty
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }

            // Additional Document Work Section ("Aadhar / PAN / Voter Work")
            item {
                Spacer(modifier = Modifier.height(14.dp))
                DocumentWorkSectionCard(
                    year = month.year,
                    month = month.month,
                    documentWorks = documentWorks,
                    totalDocs = summary.totalDocumentsProcessed,
                    totalEarnings = summary.additionalDocumentEarnings,
                    currencySymbol = sym,
                    onAddClick = {
                        editingDocEntry = null
                        showDocDialog = true
                    },
                    onEditClick = { entry ->
                        editingDocEntry = entry
                        showDocDialog = true
                    },
                    onDeleteClick = onDeleteDocumentWork,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Monthly Financial Summary Section
            item {
                Spacer(modifier = Modifier.height(16.dp))
                FinancialSummaryCard(
                    summary = summary,
                    currencySymbol = sym,
                    onEditAdvanceClick = { showAdvanceDialog = true },
                    onEditPreviousDueClick = { showPrevDueDialog = true },
                    onExportPdfClick = { onExportPdf(monthId) },
                    isGeneratingPdf = isGeneratingPdf,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item {
                FooterCredit(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    // Add / Edit Work Dialog
    if (showWorkFormDialog) {
        WorkEntryFormDialog(
            monthId = monthId,
            year = month.year,
            month = month.month,
            totalDaysInMonth = month.totalDaysInMonth,
            existingDuties = workEntries,
            existingEntry = editingWorkEntry,
            applicableDailyWage = applicableNewWorkWage,
            currencySymbol = sym,
            onDismiss = {
                showWorkFormDialog = false
                editingWorkEntry = null
            },
            onSave = { entity ->
                onSaveWorkEntry(entity)
                showWorkFormDialog = false
                editingWorkEntry = null
            },
            onRequestDelete = { toDelete ->
                showWorkFormDialog = false
                editingWorkEntry = null
                pendingDeleteWorkEntry = toDelete
            }
        )
    }

    // Delete Work Confirmation Dialog
    pendingDeleteWorkEntry?.let { entry ->
        DeleteWorkConfirmationDialog(
            onDismiss = { pendingDeleteWorkEntry = null },
            onConfirmDelete = {
                onDeleteWorkEntry(monthId, entry.id)
                pendingDeleteWorkEntry = null
            }
        )
    }

    if (showDocDialog) {
        DocumentWorkFormDialog(
            monthId = monthId,
            year = month.year,
            month = month.month,
            totalDaysInMonth = month.totalDaysInMonth,
            defaultRate = settings.documentWorkRate,
            currencySymbol = sym,
            existingEntry = editingDocEntry,
            onDismiss = {
                showDocDialog = false
                editingDocEntry = null
            },
            onSave = { entry ->
                onSaveDocumentWork(entry)
                showDocDialog = false
                editingDocEntry = null
            }
        )
    }

    if (showAdvanceDialog) {
        SingleAmountInputDialog(
            title = "Advance Received",
            subtitle = "Enter the advance amount already received for $monthTitle.",
            label = "Advance Amount ($sym)",
            initialValue = summary.advanceReceived,
            currencySymbol = sym,
            onDismiss = { showAdvanceDialog = false },
            onConfirm = { amount ->
                onUpdateAdvance(monthId, amount)
                showAdvanceDialog = false
            }
        )
    }

    if (showPrevDueDialog) {
        SingleAmountInputDialog(
            title = "Previous Month Due",
            subtitle = if (isEarliestMonth) {
                "Enter any opening balance carried forward into $monthTitle."
            } else {
                "Previous due is auto-carried forward from the prior month. You may override it or reset to Auto."
            },
            label = "Previous Month Due ($sym)",
            initialValue = summary.previousMonthDue,
            currencySymbol = sym,
            allowResetToAuto = !isEarliestMonth && month.openingPreviousDue != null,
            onResetToAuto = {
                onUpdateOpeningPreviousDue(monthId, null)
                showPrevDueDialog = false
            },
            onDismiss = { showPrevDueDialog = false },
            onConfirm = { amount ->
                onUpdateOpeningPreviousDue(monthId, amount)
                showPrevDueDialog = false
            }
        )
    }
}

@Composable
private fun HeaderStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private object TableCols {
    val slNo: Dp = 44.dp
    val date: Dp = 102.dp
    val place: Dp = 148.dp
    val wage: Dp = 76.dp
    val expense: Dp = 72.dp
    val total: Dp = 84.dp
    val remarks: Dp = 136.dp
    val actions: Dp = 88.dp
}

@Composable
private fun DutyTableHeaderRow() {
    Row(
        modifier = Modifier
            .background(DeepNavyBlue)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderCell("Sl.", TableCols.slNo, TextAlign.Center)
        HeaderCell("Date", TableCols.date, TextAlign.Start)
        HeaderCell("Place", TableCols.place, TextAlign.Start)
        HeaderCell("Wage", TableCols.wage, TextAlign.End)
        HeaderCell("Auto/Toto", TableCols.expense, TextAlign.End)
        HeaderCell("Metro", TableCols.expense, TextAlign.End)
        HeaderCell("Train", TableCols.expense, TextAlign.End)
        HeaderCell("Bus", TableCols.expense, TextAlign.End)
        HeaderCell("Lunch", TableCols.expense, TextAlign.End)
        HeaderCell("Other", TableCols.expense, TextAlign.End)
        HeaderCell("Total Exp.", TableCols.total, TextAlign.End)
        HeaderCell("From / Remarks", TableCols.remarks, TextAlign.Start)
        HeaderCell("Actions", TableCols.actions, TextAlign.Center)
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, align: TextAlign) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp)
    )
}

@Composable
private fun DutyTableDataRow(
    serialNumber: Int,
    duty: DailyDutyEntity,
    year: Int,
    month: Int,
    defaultWage: Double,
    currencySymbol: String,
    isAlt: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val bg = if (isAlt) Color(0xFFF7FAFE) else Color.White
    fun fmt(v: Double): String = if (v > 0.0) DutyCalculations.formatCurrency(v, currencySymbol) else "-"
    val entryWage = duty.dailyWage ?: defaultWage

    Row(
        modifier = Modifier
            .background(bg)
            .clickable(onClick = onEditClick)
            .padding(vertical = 6.dp)
            .testTag("work_row_$serialNumber"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DataCell(
            text = serialNumber.toString(),
            width = TableCols.slNo,
            align = TextAlign.Center,
            isMono = true,
            color = RoyalBlue,
            bold = true
        )
        DataCell(
            text = DutyCalculations.formatDateDdMmYyyy(year, month, duty.dayOfMonth),
            width = TableCols.date,
            align = TextAlign.Start,
            isMono = true
        )
        DataCell(
            text = duty.place.ifBlank { "Worked" },
            width = TableCols.place,
            align = TextAlign.Start,
            bold = true
        )
        DataCell(
            text = DutyCalculations.formatCurrency(entryWage, currencySymbol),
            width = TableCols.wage,
            align = TextAlign.End,
            isMono = true,
            color = EmeraldGreen,
            bold = true
        )
        DataCell(fmt(duty.autoTotoExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(fmt(duty.metroExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(fmt(duty.trainExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(fmt(duty.busExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(fmt(duty.lunchExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(fmt(duty.otherExpense), TableCols.expense, TextAlign.End, isMono = true)
        DataCell(
            text = DutyCalculations.formatCurrency(duty.totalDailyExpense, currencySymbol),
            width = TableCols.total,
            align = TextAlign.End,
            isMono = true,
            bold = true,
            color = RoyalBlue
        )
        DataCell(duty.remarks.ifBlank { "-" }, TableCols.remarks, TextAlign.Start, color = MutedSlate)

        Row(
            modifier = Modifier.width(TableCols.actions),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("edit_work_row_$serialNumber")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit work entry",
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("delete_work_row_$serialNumber")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete work entry",
                    tint = CrimsonDue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DutyTableTotalsRow(
    summary: MonthlyFinancialSummary,
    currencySymbol: String
) {
    Row(
        modifier = Modifier
            .background(SoftIceBlue)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DataCell("", TableCols.slNo, TextAlign.Center)
        DataCell("TOTAL", TableCols.date, TextAlign.Start, bold = true, color = DeepNavyBlue)
        DataCell("${summary.totalWorkingDays} Work Entries", TableCols.place, TextAlign.Start, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalWorkingEarnings, currencySymbol), TableCols.wage, TextAlign.End, isMono = true, bold = true, color = EmeraldGreen)
        DataCell(DutyCalculations.formatCurrency(summary.totalAutoToto, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalMetro, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalTrain, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalBus, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalLunch, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalOtherExpenses, currencySymbol), TableCols.expense, TextAlign.End, isMono = true, bold = true, color = DeepNavyBlue)
        DataCell(DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, currencySymbol), TableCols.total, TextAlign.End, isMono = true, bold = true, color = RoyalBlue)
        DataCell("Journey: ${DutyCalculations.formatCurrency(summary.totalJourneyExpenses, currencySymbol)}", TableCols.remarks, TextAlign.Start, bold = true, color = DeepNavyBlue)
        DataCell("", TableCols.actions, TextAlign.Center)
    }
}

@Composable
private fun DataCell(
    text: String,
    width: Dp,
    align: TextAlign,
    isMono: Boolean = false,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = if (isMono) MonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        ),
        color = color,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp)
    )
}

@Composable
private fun DutyDayCardRow(
    serialNumber: Int,
    duty: DailyDutyEntity,
    year: Int,
    month: Int,
    defaultWage: Double,
    currencySymbol: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateText = DutyCalculations.formatDateDdMmYyyy(year, month, duty.dayOfMonth)
    val dayShort = DutyCalculations.dayOfWeekName(year, month, duty.dayOfMonth, short = true)
    val entryWage = duty.dailyWage ?: defaultWage

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEditClick)
            .testTag("work_card_$serialNumber"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorderBlue)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SoftIceBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = serialNumber.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = RoyalBlue
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "$dayShort, $dateText",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MutedSlate
                        )
                        Text(
                            text = duty.place,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = DutyCalculations.formatCurrency(entryWage, currencySymbol),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldGreen
                    )
                    Text(
                        text = "Exp: ${DutyCalculations.formatCurrency(duty.totalDailyExpense, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = RoyalBlue
                    )
                }
            }

            val breakdown = buildList {
                if (duty.autoTotoExpense > 0) add("Auto ${DutyCalculations.formatCurrency(duty.autoTotoExpense, currencySymbol)}")
                if (duty.metroExpense > 0) add("Metro ${DutyCalculations.formatCurrency(duty.metroExpense, currencySymbol)}")
                if (duty.trainExpense > 0) add("Train ${DutyCalculations.formatCurrency(duty.trainExpense, currencySymbol)}")
                if (duty.busExpense > 0) add("Bus ${DutyCalculations.formatCurrency(duty.busExpense, currencySymbol)}")
                if (duty.lunchExpense > 0) add("Lunch ${DutyCalculations.formatCurrency(duty.lunchExpense, currencySymbol)}")
                if (duty.otherExpense > 0) add("Other ${DutyCalculations.formatCurrency(duty.otherExpense, currencySymbol)}")
            }
            if (breakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = breakdown.joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }
            if (duty.remarks.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Remarks: ${duty.remarks}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleSlate
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("card_edit_work_$serialNumber")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit")
                }
                TextButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("card_delete_work_$serialNumber")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = CrimsonDue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", color = CrimsonDue)
                }
            }
        }
    }
}

@Composable
private fun DocumentWorkSectionCard(
    year: Int,
    month: Int,
    documentWorks: List<DocumentWorkEntity>,
    totalDocs: Int,
    totalEarnings: Double,
    currencySymbol: String,
    onAddClick: () -> Unit,
    onEditClick: (DocumentWorkEntity) -> Unit,
    onDeleteClick: (DocumentWorkEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorderBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.section_document_work),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Extra document processing earnings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_document_work_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.7f))

            if (documentWorks.isEmpty()) {
                Text(
                    text = "No Aadhar / PAN / Voter work entries added yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            } else {
                documentWorks.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DutyCalculations.formatDateDdMmYyyy(year, month, entry.dayOfMonth),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${entry.documentCount} docs × ${DutyCalculations.formatCurrency(entry.ratePerDocument, currencySymbol)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            if (entry.remarks.isNotBlank()) {
                                Text(
                                    text = entry.remarks,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = DutyCalculations.formatCurrency(entry.totalAmount, currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldGreen
                            )
                            IconButton(onClick = { onEditClick(entry) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit document work",
                                    tint = MutedSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteClick(entry) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete document work",
                                    tint = CrimsonDue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = SoftBorderBlue.copy(alpha = 0.5f))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Document Earnings ($totalDocs docs)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = DutyCalculations.formatCurrency(totalEarnings, currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = EmeraldGreen
                )
            }
        }
    }
}

@Composable
private fun FinancialSummaryCard(
    summary: MonthlyFinancialSummary,
    currencySymbol: String,
    onEditAdvanceClick: () -> Unit,
    onEditPreviousDueClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    isGeneratingPdf: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorderBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoftIceBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.section_financial_summary),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Calculated from saved work entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SoftBorderBlue)
            Spacer(modifier = Modifier.height(8.dp))

            SummaryLine("Total Working Days (Entries)", "${summary.totalWorkingDays}")
            SummaryLine(
                "Daily Wage Rate",
                DutyCalculations.formatCurrency(summary.dailyWorkingRate, currencySymbol) +
                    if (summary.hasMixedDailyWages) " / day (Mixed)" else " / day"
            )
            SummaryLine(
                "Total Working Earnings",
                DutyCalculations.formatCurrency(summary.totalWorkingEarnings, currencySymbol),
                valueColor = EmeraldGreen,
                bold = true
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SoftBorderBlue.copy(alpha = 0.6f))

            SummaryLine("Total Journey Expenses", DutyCalculations.formatCurrency(summary.totalJourneyExpenses, currencySymbol))
            SummaryLine("Total Other Expenses", DutyCalculations.formatCurrency(summary.totalOtherExpenses, currencySymbol))
            SummaryLine(
                "Total Monthly Expenses",
                DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, currencySymbol),
                valueColor = AmberExpense,
                bold = true
            )
            SummaryLine(
                "Additional Document Earnings",
                DutyCalculations.formatCurrency(summary.additionalDocumentEarnings, currencySymbol),
                valueColor = EmeraldGreen
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftIceBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly Total",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeepNavyBlue
                    )
                    Text(
                        text = DutyCalculations.formatCurrency(summary.monthlyTotal, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = RoyalBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Advance Received",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onEditAdvanceClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("edit_advance_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    text = "- ${DutyCalculations.formatCurrency(summary.advanceReceived, currencySymbol)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = CrimsonDue
                )
            }

            SummaryLine(
                label = "Current Month Due",
                value = DutyCalculations.formatCurrency(summary.currentMonthDue, currencySymbol),
                bold = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Previous Month Due",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onEditPreviousDueClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("edit_previous_due_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (summary.isPreviousDueAutoCarried) {
                        Text(
                            text = "Auto carried forward from prior month",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGreen
                        )
                    }
                }
                Text(
                    text = DutyCalculations.formatCurrency(summary.previousMonthDue, currencySymbol),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(colors = listOf(DeepNavyBlue, RoyalBlue)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total Outstanding Amount",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Previous Due + Current Month Due",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = DutyCalculations.formatCurrency(summary.totalOutstandingAmount, currencySymbol),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onExportPdfClick,
                enabled = !isGeneratingPdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("summary_export_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate & Export A4 Monthly PDF Report")
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (bold) MaterialTheme.colorScheme.onSurface else MutedSlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}
