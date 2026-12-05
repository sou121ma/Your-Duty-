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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.R
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.domain.DutyCalculations
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberExpense
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue

@Composable
fun WorkedDayFormDialog(
    monthId: Long,
    year: Int,
    month: Int,
    totalDaysInMonth: Int,
    existingDuties: List<DailyDutyEntity>,
    initialDayOfMonth: Int,
    isEditingExisting: Boolean,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (DailyDutyEntity) -> Unit,
    onDelete: (dayOfMonth: Int) -> Unit
) {
    val dutiesByDay = remember(existingDuties) { existingDuties.associateBy { it.dayOfMonth } }
    var selectedDay by remember { mutableIntStateOf(initialDayOfMonth.coerceIn(1, totalDaysInMonth)) }
    var explicitEditMode by remember { mutableStateOf(isEditingExisting) }
    var showDayPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val initialEntry = dutiesByDay[selectedDay]?.takeIf { it.isWorked && explicitEditMode }

    var place by remember { mutableStateOf(initialEntry?.place ?: "") }
    var remarks by remember { mutableStateOf(initialEntry?.remarks ?: "") }
    var autoTotoText by remember { mutableStateOf(amountToInput(initialEntry?.autoTotoExpense)) }
    var metroText by remember { mutableStateOf(amountToInput(initialEntry?.metroExpense)) }
    var trainText by remember { mutableStateOf(amountToInput(initialEntry?.trainExpense)) }
    var busText by remember { mutableStateOf(amountToInput(initialEntry?.busExpense)) }
    var lunchText by remember { mutableStateOf(amountToInput(initialEntry?.lunchExpense)) }
    var otherText by remember { mutableStateOf(amountToInput(initialEntry?.otherExpense)) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val existingWorkedOnSelectedDay = dutiesByDay[selectedDay]?.takeIf { it.isWorked }
    val isDuplicateBlocked = !explicitEditMode && existingWorkedOnSelectedDay != null

    val autoVal = parseAmount(autoTotoText)
    val metroVal = parseAmount(metroText)
    val trainVal = parseAmount(trainText)
    val busVal = parseAmount(busText)
    val lunchVal = parseAmount(lunchText)
    val otherVal = parseAmount(otherText)
    val totalDaily = autoVal + metroVal + trainVal + busVal + lunchVal + otherVal

    fun loadExistingForSelectedDay(entry: DailyDutyEntity) {
        explicitEditMode = true
        place = entry.place
        remarks = entry.remarks
        autoTotoText = amountToInput(entry.autoTotoExpense)
        metroText = amountToInput(entry.metroExpense)
        trainText = amountToInput(entry.trainExpense)
        busText = amountToInput(entry.busExpense)
        lunchText = amountToInput(entry.lunchExpense)
        otherText = amountToInput(entry.otherExpense)
        validationError = null
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Duty Entry?") },
            text = {
                Text(
                    "Remove the worked duty entry for ${DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay)}? The date will reset to unworked."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(selectedDay)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonDue)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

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
                        text = if (explicitEditMode) "Edit Worked Day" else "Add Worked Day",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${DutyCalculations.dayOfWeekName(year, month, selectedDay)}, ${DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (explicitEditMode && existingWorkedOnSelectedDay != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonDue),
                        modifier = Modifier.testTag("delete_duty_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete duty", modifier = Modifier.size(18.dp))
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Date Picker Trigger
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, SoftBorderBlue),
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
                                tint = MaterialTheme.colorScheme.primary,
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
                    DayOfMonthGridPicker(
                        totalDays = totalDaysInMonth,
                        selectedDay = selectedDay,
                        workedDays = dutiesByDay.values.filter { it.isWorked }.map { it.dayOfMonth }.toSet(),
                        onDaySelected = { day ->
                            selectedDay = day
                            explicitEditMode = false
                            showDayPicker = false
                            validationError = null
                        }
                    )
                }

                // Duplicate Date Warning
                if (isDuplicateBlocked && existingWorkedOnSelectedDay != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberExpense.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = AmberExpense,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Duty already recorded for ${DutyCalculations.formatDateDdMmYyyy(year, month, selectedDay)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberExpense
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Duplicate entries for the same date are prevented. Choose another date or edit the existing record.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { loadExistingForSelectedDay(existingWorkedOnSelectedDay) },
                                modifier = Modifier.testTag("switch_to_edit_existing_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Existing Entry")
                            }
                        }
                    }
                }

                // Basic Information Section
                Text(
                    text = "Basic Information",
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
                    placeholder = { Text("e.g., Titagarh SBI, Southern Avenue") },
                    leadingIcon = {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    singleLine = true,
                    enabled = !isDuplicateBlocked,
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
                    enabled = !isDuplicateBlocked,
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
                        enabled = !isDuplicateBlocked,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_auto_input")
                    )
                    ExpenseNumericField(
                        label = "Metro",
                        value = metroText,
                        onValueChange = { metroText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isDuplicateBlocked,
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
                        enabled = !isDuplicateBlocked,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_train_input")
                    )
                    ExpenseNumericField(
                        label = "Bus",
                        value = busText,
                        onValueChange = { busText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isDuplicateBlocked,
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
                        enabled = !isDuplicateBlocked,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_lunch_input")
                    )
                    ExpenseNumericField(
                        label = "Other Expense",
                        value = otherText,
                        onValueChange = { otherText = it },
                        currencySymbol = currencySymbol,
                        enabled = !isDuplicateBlocked,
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
                            text = "Total Daily Expense",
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
                    if (cleanPlace.isEmpty()) {
                        validationError = "Please enter the Place / Work Location."
                        return@Button
                    }
                    onSave(
                        DailyDutyEntity(
                            id = existingWorkedOnSelectedDay?.id ?: 0,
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
                            dailyWage = existingWorkedOnSelectedDay?.dailyWage
                        )
                    )
                },
                enabled = !isDuplicateBlocked,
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
                    DayOfMonthGridPicker(
                        totalDays = totalDaysInMonth,
                        selectedDay = selectedDay,
                        workedDays = emptySet(),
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
private fun DayOfMonthGridPicker(
    totalDays: Int,
    selectedDay: Int,
    workedDays: Set<Int>,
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
                .height(196.dp)
                .padding(8.dp)
        ) {
            items(days) { day ->
                val isSelected = day == selectedDay
                val isWorked = day in workedDays
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isWorked -> SoftIceBlue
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
                                fontWeight = if (isSelected || isWorked) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                isSelected -> Color.White
                                isWorked -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (isWorked && !isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldGreen)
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
