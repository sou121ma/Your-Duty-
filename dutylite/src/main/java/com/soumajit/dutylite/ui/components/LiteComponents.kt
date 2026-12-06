package com.soumajit.dutylite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.soumajit.dutylite.R
import com.soumajit.dutylite.data.LiteRepository
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.ui.theme.DangerContainer
import com.soumajit.dutylite.ui.theme.DangerRed
import com.soumajit.dutylite.ui.theme.FacebookBlue
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.GreenSoftContainer
import com.soumajit.dutylite.ui.theme.HeartBorder
import com.soumajit.dutylite.ui.theme.HeartContainer
import com.soumajit.dutylite.ui.theme.HeartRose
import com.soumajit.dutylite.ui.theme.InstagramMagenta
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted
import com.soumajit.dutylite.ui.theme.WhatsAppGreen
import com.soumajit.dutylite.util.LiteSocialPlatform
import com.soumajit.dutylite.util.LiteSupportActions
import java.io.File

fun sanitizeDecimal(raw: String): String {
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
    return sb.toString()
}

@Composable
fun LiteFooter(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showSupportDialog by remember { mutableStateOf(false) }

    if (showSupportDialog) {
        LiteHelpsMeDialog(onDismiss = { showSupportDialog = false })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(modifier = Modifier.width(72.dp), color = SoftGreenBorder)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.footer_credit),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = GreenDark
        )
        Text(
            text = "WhatsApp: ${LiteSupportActions.DEVELOPER_MOBILE}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiteSocialChip(
                label = stringResource(R.string.social_whatsapp),
                iconRes = R.drawable.ic_social_whatsapp,
                color = WhatsAppGreen,
                onClick = { LiteSupportActions.openSocialLink(context, LiteSocialPlatform.WHATSAPP) },
                modifier = Modifier.testTag("lite_social_whatsapp")
            )
            LiteSocialChip(
                label = stringResource(R.string.social_facebook),
                iconRes = R.drawable.ic_social_facebook,
                color = FacebookBlue,
                onClick = { LiteSupportActions.openSocialLink(context, LiteSocialPlatform.FACEBOOK) },
                modifier = Modifier.testTag("lite_social_facebook")
            )
            LiteSocialChip(
                label = stringResource(R.string.social_instagram),
                iconRes = R.drawable.ic_social_instagram,
                color = InstagramMagenta,
                onClick = { LiteSupportActions.openSocialLink(context, LiteSocialPlatform.INSTAGRAM) },
                modifier = Modifier.testTag("lite_social_instagram")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = HeartContainer,
            border = BorderStroke(1.dp, HeartBorder),
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { showSupportDialog = true }
                .testTag("lite_footer_helps_me")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = HeartRose, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.helps_me_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = HeartRose
                )
            }
        }
    }
}

@Composable
private fun LiteSocialChip(
    label: String,
    iconRes: Int,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    tint = PureWhite,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiteHelpsMeCard(
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HeartBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = HeartRose, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.helps_me_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = HeartRose
                    )
                }
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }
            }

            Text(
                text = stringResource(R.string.helps_me_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { LiteSupportActions.launchUpiPayment(context, 5) },
                    colors = ButtonDefaults.buttonColors(containerColor = HeartRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lite_pay_5_button")
                ) {
                    Text("Pay ₹5", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { LiteSupportActions.launchUpiPayment(context, 10) },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lite_pay_10_button")
                ) {
                    Text("Pay ₹10", fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GreenSoftContainer,
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UPI ID: ${LiteSupportActions.UPI_ID}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = GreenDark
                        )
                        Text(
                            text = "UPI Number: ${LiteSupportActions.UPI_NUMBER}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextMuted
                        )
                    }
                    FilledTonalButton(
                        onClick = { LiteSupportActions.copyUpiId(context) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("lite_copy_upi_button")
                    ) {
                        Text("Copy")
                    }
                }
            }

            Text(
                text = stringResource(R.string.helps_me_optional),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LiteHelpsMeDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            LiteHelpsMeCard(onClose = onDismiss)
        }
    }
}

@Composable
fun AddMonthDialog(
    existsChecker: (Int, Int) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    val (todayYear, todayMonth, _) = remember { LiteCalculations.todayTriple() }
    var year by remember { mutableIntStateOf(todayYear) }
    var month by remember { mutableIntStateOf(todayMonth) }
    val isDuplicate = existsChecker(year, month)
    val months = remember { LiteCalculations.allMonths() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Add New Month", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GreenSoftContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (year > 2020) year-- }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous year", tint = GreenPrimary)
                        }
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GreenDark
                        )
                        IconButton(onClick = { if (year < 2040) year++ }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year", tint = GreenPrimary)
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                ) {
                    itemsIndexed(months) { idx, name ->
                        val mNum = idx + 1
                        val exists = existsChecker(year, mNum)
                        val selected = month == mNum
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected -> GreenPrimary
                                exists -> GreenSoftContainer
                                else -> PureWhite
                            },
                            border = BorderStroke(1.dp, if (selected) GreenPrimary else SoftGreenBorder),
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { month = mNum }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = name.take(3) + if (exists) " ✓" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) PureWhite else GreenDark
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isDuplicate) {
                        "${LiteCalculations.monthName(month)} $year already exists."
                    } else {
                        "Creates an empty record for ${LiteCalculations.monthName(month)} $year."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDuplicate) DangerRed else TextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(year, month) },
                enabled = !isDuplicate,
                modifier = Modifier.testTag("lite_confirm_add_month")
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
fun WorkEntryDialog(
    year: Int,
    month: Int,
    monthId: Long,
    applicableDailyWage: Double,
    existingEntries: List<LiteWorkEntryEntity>,
    editingEntry: LiteWorkEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (LiteWorkEntryEntity) -> Unit,
    monthSelectorHeader: (@Composable () -> Unit)? = null
) {
    val isEditing = editingEntry != null
    val totalDays = remember(year, month) { LiteCalculations.daysInMonth(year, month) }
    val countByDay = remember(existingEntries, editingEntry) {
        existingEntries
            .filter { it.id != editingEntry?.id }
            .groupingBy { it.dayOfMonth }
            .eachCount()
    }
    val initialDay = remember(monthId, editingEntry, year, month, totalDays) {
        if (editingEntry != null) {
            editingEntry.dayOfMonth
        } else {
            val (ty, tm, td) = LiteCalculations.todayTriple()
            val candidate = if (ty == year && tm == month) td.coerceIn(1, totalDays) else 1
            if ((countByDay[candidate] ?: 0) < LiteRepository.MAX_ENTRIES_PER_DATE) {
                candidate
            } else {
                (1..totalDays).firstOrNull { (countByDay[it] ?: 0) < LiteRepository.MAX_ENTRIES_PER_DATE } ?: 1
            }
        }
    }

    var selectedDay by remember(monthId, year, month, editingEntry) { mutableIntStateOf(initialDay) }
    var place by remember { mutableStateOf(editingEntry?.place ?: "") }
    var autoToto by remember { mutableStateOf(if ((editingEntry?.autoToto ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.autoToto) else "") }
    var metro by remember { mutableStateOf(if ((editingEntry?.metro ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.metro) else "") }
    var train by remember { mutableStateOf(if ((editingEntry?.train ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.train) else "") }
    var bus by remember { mutableStateOf(if ((editingEntry?.bus ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.bus) else "") }
    var lunch by remember { mutableStateOf(if ((editingEntry?.lunch ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.lunch) else "") }
    var other by remember { mutableStateOf(if ((editingEntry?.other ?: 0.0) > 0.0) LiteCalculations.formatPlainNumber(editingEntry!!.other) else "") }
    var remarks by remember { mutableStateOf(editingEntry?.remarks ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedDayCount = countByDay[selectedDay] ?: 0
    val isDayFull = selectedDayCount >= LiteRepository.MAX_ENTRIES_PER_DATE
    val liveTotal = (autoToto.toDoubleOrNull() ?: 0.0) +
        (metro.toDoubleOrNull() ?: 0.0) +
        (train.toDoubleOrNull() ?: 0.0) +
        (bus.toDoubleOrNull() ?: 0.0) +
        (lunch.toDoubleOrNull() ?: 0.0) +
        (other.toDoubleOrNull() ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Column {
                Text(if (isEditing) "Edit Work Entry" else "Add Work Entry", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Date: ${LiteCalculations.formatDate(year, month, selectedDay)}  •  Wage: ${LiteCalculations.formatCurrency(editingEntry?.dailyWage ?: applicableDailyWage)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GreenPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monthSelectorHeader?.invoke()
                Text("Select Date (Max 2 entries/date)", style = MaterialTheme.typography.labelMedium, color = GreenDark)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    items(totalDays) { idx ->
                        val day = idx + 1
                        val cnt = countByDay[day] ?: 0
                        val selected = selectedDay == day
                        val full = cnt >= LiteRepository.MAX_ENTRIES_PER_DATE
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                selected -> GreenPrimary
                                full -> DangerContainer
                                cnt == 1 -> GreenSoftContainer
                                else -> PureWhite
                            },
                            border = BorderStroke(1.dp, if (selected) GreenPrimary else SoftGreenBorder),
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedDay = day
                                    errorMsg = if (full) "Maximum 2 work entries are allowed for this date." else null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$day",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected -> PureWhite
                                        full -> DangerRed
                                        else -> GreenDark
                                    }
                                )
                            }
                        }
                    }
                }

                if (isDayFull || errorMsg != null) {
                    Text(
                        text = errorMsg ?: stringResource(R.string.error_max_two_entries),
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                }

                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it; errorMsg = null },
                    label = { Text("Place / Work Location") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth().testTag("lite_work_place_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseField("Auto / Toto", autoToto, { autoToto = sanitizeDecimal(it) }, Modifier.weight(1f))
                    ExpenseField("Metro", metro, { metro = sanitizeDecimal(it) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseField("Train", train, { train = sanitizeDecimal(it) }, Modifier.weight(1f))
                    ExpenseField("Bus", bus, { bus = sanitizeDecimal(it) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseField("Lunch", lunch, { lunch = sanitizeDecimal(it) }, Modifier.weight(1f))
                    ExpenseField("Other", other, { other = sanitizeDecimal(it) }, Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GreenSoftContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Daily Expense", style = MaterialTheme.typography.labelMedium, color = GreenDark)
                        Text(
                            text = LiteCalculations.formatCurrency(liveTotal),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GreenDark
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isDayFull) {
                        errorMsg = "Maximum 2 work entries are allowed for this date."
                        return@Button
                    }
                    onSave(
                        LiteWorkEntryEntity(
                            id = editingEntry?.id ?: 0L,
                            monthId = monthId,
                            dayOfMonth = selectedDay,
                            place = place.trim(),
                            autoToto = autoToto.toDoubleOrNull() ?: 0.0,
                            metro = metro.toDoubleOrNull() ?: 0.0,
                            train = train.toDoubleOrNull() ?: 0.0,
                            bus = bus.toDoubleOrNull() ?: 0.0,
                            lunch = lunch.toDoubleOrNull() ?: 0.0,
                            other = other.toDoubleOrNull() ?: 0.0,
                            remarks = remarks.trim(),
                            dailyWage = editingEntry?.dailyWage ?: applicableDailyWage,
                            createdAt = editingEntry?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = !isDayFull,
                modifier = Modifier.testTag("lite_save_work_button")
            ) {
                Text(if (isEditing) "Update" else "Save Work")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExpenseField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        prefix = { Text("₹") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PdfReadyDialog(
    file: File,
    onDismiss: () -> Unit,
    onView: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("PDF Report Ready") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(file.name, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Button(onClick = onView, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("View PDF")
                }
                FilledTonalButton(onClick = onSave, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Save PDF to Device")
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share PDF")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
