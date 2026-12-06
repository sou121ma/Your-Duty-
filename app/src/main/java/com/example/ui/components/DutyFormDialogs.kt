package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.repository.DutyRepository
import com.example.domain.DutyCalculations
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue

@Composable
fun WorkEntryFormDialog(
    monthId: Long,
    year: Int,
    month: Int,
    totalDaysInMonth: Int,
    existingDuties: List<DailyDutyEntity>,
    existingEntry: DailyDutyEntity?,
    applicableDailyWage: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (DailyDutyEntity) -> Unit,
    onRequestDelete: ((DailyDutyEntity) -> Unit)? = null,
    monthSelectorHeader: (@Composable () -> Unit)? = null
) {
    val isEditing = existingEntry != null
    val defaultDay = remember(monthId, year, month, totalDaysInMonth, existingEntry) {
        if (existingEntry != null) {
            existingEntry.dayOfMonth
        } else {
            val (todayY, todayM, todayD) = DutyCalculations.todayTriple()
            if (todayY == year && todayM == month) todayD.coerceIn(1, totalDaysInMonth) else 1
        }
    }

    var selectedDay by remember(monthId, year, month, existingEntry) {
        mutableIntStateOf(defaultDay.coerceIn(1, totalDaysInMonth))
    }
    var showDayPicker by remember(monthId) { mutableStateOf(false) }

    var place by remember { mutableStateOf(existingEntry?.place ?: "") }
    var remarks by remember { mutableStateOf(existingEntry?.remarks ?: "") }
    var autoTotoText by remember { mutableStateOf(amountToInput(existingEntry?.autoTotoExpense)) }
    var metroText by remember { mutableStateOf(amountToInput(existingEntry?.metroExpense)) }
    var trainText by remember { mutableStateOf(amountToInput(existingEntry?.trainExpense)) }
    var busText by remember { mutableStateOf(amountToInput(existingEntry?.busExpense)) }
    var lunchText by remember { mutableStateOf(amountToInput(existingEntry?.lunchExpense)) }
    var otherText by remember { mutableStateOf(amountToInput(existingEntry?.otherExpense)) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Count existing entries per date (excluding this entry if editing)
    val countByDay = remember(existingDuties, existingEntry) {
        val excludeId = existingEntry?.id ?: -1L
        existingDuties
            .filter { it.isWorked && it.id != excludeId }
            .groupingBy { it.dayOfMonth }
            .eachCount()
    }
    val otherEntriesOnSelectedDate = countByDay[selectedDay] ?: 0
    val isMaxReachedForDate = otherEntriesOnSelectedDate >= DutyRepository.MAX_WORK_ENTRIES_PER_DATE

    val autoVal = parseAmount(autoTotoText)
    val metroVal = parseAmount(metroText)
    val trainVal = parseAmount(trainText)
    val busVal = parseAmount(busText)
    val lunchVal = parseAmount(lunchText)
    val otherVal = parseAmount(otherText)
    val totalDaily = autoVal + metroVal + trainVal + busVal + lunchVal + otherVal
    val displayWage = existingEntry?.dailyWage ?: applicableDailyWage

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) "Edit Work Entry" else "Add Work",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${DutyCalculations.dayOfWeekName(year, month, selectedDay)}, ${DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (existingEntry != null && onRequestDelete != null) {
                    TextButton(
                        onClick = { onRequestDelete(existingEntry) },
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonDue),
                        modifier = Modifier.testTag("delete_duty_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete work entry", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                monthSelectorHeader?.invoke()

                // Daily Wage Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CurrencyRupee,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Applicable Daily Wage",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldGreen
                            )
                        }
                        Text(
                            text = DutyCalculations.formatCurrency(displayWage, currencySymbol),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldGreen
                        )
                    }
                }

                // Date Picker Trigger
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, if (isMaxReachedForDate) CrimsonDue else SoftBorderBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDayPicker = !showDayPicker }
                        .testTag("duty_date_picker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Select date",
                                tint = if (isMaxReachedForDate) CrimsonDue else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Select Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                                Text(
                                    text = DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = if (showDayPicker) "Hide" else "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (showDayPicker) {
                    DayOfMonthCountGridPicker(
                        totalDays = totalDaysInMonth,
                        selectedDay = selectedDay,
                        entryCountByDay = countByDay,
                        onDaySelected = { day ->
                            selectedDay = day
                            showDayPicker = false
                            validationError = null
                        }
                    )
                }

                // Max 2 entries per date warning / 1 entry info
                if (isMaxReachedForDate) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonDue.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("max_entries_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = CrimsonDue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Maximum 2 work entries are allowed for this date.",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonDue
                            )
                        }
                    }
                } else if (otherEntriesOnSelectedDate == 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftIceBlue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "1 entry already exists for this date. You can add 1 more entry (max 2 per date).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Work Details Section
                Text(
                    text = "Work Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = place,
                    onValueChange = {
                        place = it
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Place / Work Location") },
                    placeholder = { Text("e.g., Kolkata, Howrah, Titagarh SBI") },
                    leadingIcon = {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    singleLine = true,
                    enabled = !isMaxReachedForDate,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duty_place_input")
                )

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("From / Remarks") },
                    placeholder = { Text("Optional route or duty note") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    singleLine = true,
                    enabled = !isMaxReachedForDate,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duty_remarks_input")
                )

                HorizontalDivider(color = SoftBorderBlue)

                // Daily Expenses Section
                Text(
                    text = "Daily Expenses ($currencySymbol)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseNumericField(
                        label = "Auto/Toto",
                        value = autoTotoText,
                        onValueChange = { autoTotoText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_auto_input")
                    )
                    ExpenseNumericField(
                        label = "Metro",
                        value = metroText,
                        onValueChange = { metroText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_metro_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseNumericField(
                        label = "Train",
                        value = trainText,
                        onValueChange = { trainText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_train_input")
                    )
                    ExpenseNumericField(
                        label = "Bus",
                        value = busText,
                        onValueChange = { busText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_bus_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseNumericField(
                        label = "Lunch",
                        value = lunchText,
                        onValueChange = { lunchText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_lunch_input")
                    )
                    ExpenseNumericField(
                        label = "Other Expense",
                        value = otherText,
                        onValueChange = { otherText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isMaxReachedForDate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_other_input")
                    )
                }

                // Live Auto-Calculated Total Daily Expense
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Daily Expenses",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = DutyCalculations.formatCurrency(totalDaily, currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrimsonContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonDue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPlace = place.trim()
                    if (isMaxReachedForDate) {
                        validationError = "Maximum 2 work entries are allowed for this date."
                        return@Button
                    }
                    if (cleanPlace.isEmpty()) {
                        validationError = "Please enter the Place / Work Location."
                        return@Button
                    }
                    onSave(
                        DailyDutyEntity(
                            id = existingEntry?.id ?: 0L,
                            monthId = monthId,
                            dayOfMonth = selectedDay,
                            isWorked = true,
                            place = cleanPlace,
                            autoTotoExpense = autoVal,
                            metroExpense = metroVal,
                            trainExpense = trainVal,
                            busExpense = busVal,
                            lunchExpense = lunchVal,
                            otherExpense = otherVal,
                            remarks = remarks.trim(),
                            dailyWage = displayWage,
                            createdAt = existingEntry?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = !isMaxReachedForDate,
                modifier = Modifier.testTag("save_duty_button")
            ) {
                Text(stringResource(R.string.action_save_duty))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_duty_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun DocumentWorkFormDialog(
    monthId: Long,
    year: Int,
    month: Int,
    totalDaysInMonth: Int,
    defaultRate: Double,
    currencySymbol: String,
    existingEntry: DocumentWorkEntity?,
    onDismiss: () -> Unit,
    onSave: (DocumentWorkEntity) -> Unit
) {
    var selectedDay by remember {
        mutableIntStateOf(existingEntry?.dayOfMonth ?: 1.coerceAtMost(totalDaysInMonth))
    }
    var showDayPicker by remember { mutableStateOf(false) }
    var docCountText by remember { mutableStateOf(existingEntry?.documentCount?.toString() ?: "") }
    var rateText by remember {
        mutableStateOf(
            DutyCalculations.formatPlainAmount(existingEntry?.ratePerDocument ?: defaultRate)
        )
    }
    var remarks by remember { mutableStateOf(existingEntry?.remarks ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val countInt = docCountText.toIntOrNull() ?: 0
    val rateVal = parseAmount(rateText)
    val totalAmount = countInt * rateVal

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = if (existingEntry != null) "Edit Document Work" else "Add Document Work",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Aadhar / PAN / Voter Work",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, SoftBorderBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDayPicker = !showDayPicker }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Date", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text(
                                text = DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily)
                            )
                        }
                        Text(
                            text = if (showDayPicker) "Hide" else "Select",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (showDayPicker) {
                    DayOfMonthCountGridPicker(
                        totalDays = totalDaysInMonth,
                        selectedDay = selectedDay,
                        entryCountByDay = emptyMap(),
                        onDaySelected = {
                            selectedDay = it
                            showDayPicker = false
                        }
                    )
                }

                OutlinedTextField(
                    value = docCountText,
                    onValueChange = { input ->
                        docCountText = input.filter { it.isDigit() }.take(5)
                        errorMsg = null
                    },
                    label = { Text("Number of Documents") },
                    placeholder = { Text("e.g., 2") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_count_input")
                )

                ExpenseNumericField(
                    label = "Rate per Document ($currencySymbol)",
                    value = rateText,
                    onValueChange = {
                        rateText = it
                        errorMsg = null
                    },
                    currencySymbol = currencySymbol,
                    enabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_rate_input")
                )

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks (Optional)") },
                    placeholder = { Text("e.g., Aadhar / PAN update") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftIceBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total ($countInt × ${DutyCalculations.formatCurrency(rateVal, currencySymbol)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = DutyCalculations.formatCurrency(totalAmount, currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldGreen
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonDue
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (countInt <= 0) {
                        errorMsg = "Please enter at least 1 document processed."
                        return@Button
                    }
                    if (rateVal < 0.0) {
                        errorMsg = "Rate cannot be negative."
                        return@Button
                    }
                    onSave(
                        DocumentWorkEntity(
                            id = existingEntry?.id ?: 0,
                            monthId = monthId,
                            dayOfMonth = selectedDay,
                            documentCount = countInt,
                            ratePerDocument = rateVal,
                            remarks = remarks.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_document_work_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SingleAmountInputDialog(
    title: String,
    subtitle: String,
    label: String,
    initialValue: Double,
    currencySymbol: String,
    allowResetToAuto: Boolean = false,
    onResetToAuto: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf(amountToInput(initialValue)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpenseNumericField(
                    label = label,
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    currencySymbol = currencySymbol,
                    enabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_amount_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = CrimsonDue)
                }
                if (allowResetToAuto && onResetToAuto != null) {
                    TextButton(onClick = onResetToAuto) {
                        Text("Use Auto Carry-Forward from Previous Month")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = if (amountText.isBlank()) 0.0 else amountText.toDoubleOrNull()
                    if (value == null || value < 0.0) {
                        errorMsg = "Enter a valid non-negative amount."
                    } else {
                        onConfirm(value)
                    }
                },
                modifier = Modifier.testTag("confirm_single_amount_button")
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DayOfMonthCountGridPicker(
    totalDays: Int,
    selectedDay: Int,
    entryCountByDay: Map<Int, Int>,
    onDaySelected: (Int) -> Unit
) {
    val days = remember(totalDays) { (1..totalDays).toList() }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, SoftBorderBlue),
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .padding(8.dp)
        ) {
            items(days) { day ->
                val isSelected = day == selectedDay
                val count = entryCountByDay[day] ?: 0
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                count >= 2 -> CrimsonContainer
                                count == 1 -> SoftIceBlue
                                else -> Color.Transparent
                            }
                        )
                        .clickable { onDaySelected(day) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                isSelected -> Color.White
                                count >= 2 -> CrimsonDue
                                count == 1 -> RoyalBlue
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (count > 0 && !isSelected) {
                            Text(
                                text = "$count/2",
                                fontSize = 8.sp,
                                lineHeight = 8.sp,
                                color = if (count >= 2) CrimsonDue else EmeraldGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseNumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = sanitizeDecimalInput(raw)
            onValueChange(sanitized)
        },
        label = { Text(label, maxLines = 1) },
        prefix = { Text("$currencySymbol ") },
        placeholder = { Text("0") },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !hasDot) {
            hasDot = true
            sb.append(ch)
        }
    }
    return sb.toString().take(10)
}

private fun parseAmount(text: String): Double = text.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

private fun amountToInput(amount: Double?): String {
    if (amount == null || amount <= 0.0) return ""
    return DutyCalculations.formatPlainAmount(amount)
}
