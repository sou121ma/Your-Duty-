package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import com.example.ui.components.DeleteMonthConfirmationDialog
import com.example.ui.components.FooterCredit
import com.example.ui.components.MonthlyRecordSummaryCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberExpense
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VibrantSkyBlue
import com.example.ui.viewmodel.DutyAppUiState

@Composable
fun DashboardScreen(
    uiState: DutyAppUiState,
    onAddNewMonthClick: () -> Unit,
    onOpenMonth: (Long) -> Unit,
    onDeleteMonth: (MonthlyRecordEntity) -> Unit,
    contentPadding: PaddingValues
) {
    var monthPendingDelete by remember { mutableStateOf<MonthlyRecordEntity?>(null) }

    monthPendingDelete?.let { target ->
        DeleteMonthConfirmationDialog(
            monthTitle = "${DutyCalculations.monthName(target.month)} ${target.year}",
            onDismiss = { monthPendingDelete = null },
            onConfirmDelete = {
                onDeleteMonth(target)
                monthPendingDelete = null
            }
        )
    }
    val (todayYear, todayMonth, todayDay) = uiState.currentCalendarTriple
    val currentMonthName = DutyCalculations.monthName(todayMonth)
    val currentDaysCount = DutyCalculations.daysInMonth(todayYear, todayMonth)
    val todayFormatted = DutyCalculations.formatDateDdMmYyyy(todayYear, todayMonth, todayDay)
    val sym = uiState.settings.currencySymbol.ifBlank { "₹" }

    val currentSummary = uiState.currentMonthSummary
    val activeDuesSummary = currentSummary ?: uiState.latestSummary

    val workingDays = currentSummary?.totalWorkingDays ?: 0
    val currentDailyWage = currentSummary?.dailyWorkingRate ?: uiState.settings.dailyWorkingRate
    val totalWorkingEarnings = currentSummary?.totalWorkingEarnings ?: 0.0
    val docEarnings = currentSummary?.additionalDocumentEarnings ?: 0.0
    val workingEarningsSubtitle = if (docEarnings > 0.0) {
        "+ ${DutyCalculations.formatCurrency(docEarnings, sym)} doc work"
    } else {
        "$workingDays × ${DutyCalculations.formatCurrency(currentDailyWage, sym)}"
    }
    val totalExpenses = currentSummary?.totalMonthlyExpenses ?: 0.0
    val pendingDues = activeDuesSummary?.totalOutstandingAmount ?: 0.0
    val pendingDuesSubtitle = when {
        currentSummary != null -> "Prev ${DutyCalculations.formatCurrency(currentSummary.previousMonthDue, sym)} + Curr ${DutyCalculations.formatCurrency(currentSummary.currentMonthDue, sym)}"
        activeDuesSummary != null -> "As of ${DutyCalculations.monthName(activeDuesSummary.month.month)} ${activeDuesSummary.month.year}"
        else -> "No pending dues recorded"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp)
    ) {
        // Top Branded Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepNavyBlue, RoyalBlue, VibrantSkyBlue)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uiState.settings.fullName.ifBlank { "Duty User" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "$currentMonthName $todayYear",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Today,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = todayFormatted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dashboard 5 Summary Cards
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Current Month (Full-width Hero Card)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SoftBorderBlue),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_card_current_month")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SoftIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Current Month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.card_current_month),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSlate
                                )
                                Text(
                                    text = "$currentMonthName $todayYear",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftIceBlue
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = currentDaysCount.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                }

                // Row 1: Total Working Days & Current Daily Wages
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardMetricCard(
                        title = stringResource(R.string.card_working_days),
                        value = "$workingDays Days",
                        subtitle = "of $currentDaysCount days",
                        icon = Icons.Default.EventAvailable,
                        iconTint = RoyalBlue,
                        iconBg = SoftIceBlue,
                        progress = if (currentDaysCount > 0) workingDays.toFloat() / currentDaysCount.toFloat() else 0f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_card_working_days")
                    )

                    DashboardMetricCard(
                        title = stringResource(R.string.card_daily_wages),
                        value = DutyCalculations.formatCurrency(currentDailyWage, sym),
                        subtitle = if (currentSummary?.hasMixedDailyWages == true) {
                            "Mixed month rates"
                        } else {
                            "Per working day"
                        },
                        icon = Icons.Default.CurrencyRupee,
                        iconTint = RoyalBlue,
                        iconBg = SoftIceBlue,
                        valueColor = RoyalBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_card_daily_wages")
                    )
                }

                // Row 2: Total Working Earnings & Total Expenses
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardMetricCard(
                        title = stringResource(R.string.card_total_earnings),
                        value = DutyCalculations.formatCurrency(totalWorkingEarnings, sym),
                        subtitle = workingEarningsSubtitle,
                        icon = Icons.Default.CurrencyRupee,
                        iconTint = EmeraldGreen,
                        iconBg = EmeraldContainer,
                        valueColor = EmeraldGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_card_earnings")
                    )

                    DashboardMetricCard(
                        title = stringResource(R.string.card_total_expenses),
                        value = DutyCalculations.formatCurrency(totalExpenses, sym),
                        subtitle = "Travel & other daily",
                        icon = Icons.Default.DirectionsTransit,
                        iconTint = AmberExpense,
                        iconBg = AmberContainer,
                        valueColor = AmberExpense,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_card_expenses")
                    )
                }

                // Row 3: Outstanding Dues (Full-width highlight card)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (pendingDues > 0) CrimsonDue.copy(alpha = 0.25f) else SoftBorderBlue
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_card_pending_dues")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (pendingDues > 0) CrimsonContainer else EmeraldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = stringResource(R.string.card_pending_dues),
                                    tint = if (pendingDues > 0) CrimsonDue else EmeraldGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.card_pending_dues),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = pendingDuesSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = DutyCalculations.formatCurrency(pendingDues, sym),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (pendingDues > 0) CrimsonDue else EmeraldGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Prominent "+ Add New Month" CTA Button
                Button(
                    onClick = onAddNewMonthClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("dashboard_add_new_month_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_add_new_month),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Section Header: My Monthly Duty Records
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_my_monthly_records),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = CircleShape,
                    color = SoftIceBlue
                ) {
                    Text(
                        text = "${uiState.monthlySummaries.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (uiState.monthlySummaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Monthly Records Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap \"+ Add New Month\" above to start tracking your working days, travel expenses, and dues.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.monthlySummaries,
                key = { it.month.id }
            ) { summary ->
                MonthlyRecordSummaryCard(
                    summary = summary,
                    currencySymbol = sym,
                    onClick = { onOpenMonth(summary.month.id) },
                    onDeleteMonthClick = { monthPendingDelete = summary.month },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        item {
            FooterCredit()
        }
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SoftBorderBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = RoyalBlue,
                    trackColor = SoftIceBlue
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
