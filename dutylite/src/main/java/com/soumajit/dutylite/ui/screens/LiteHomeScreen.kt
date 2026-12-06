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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soumajit.dutylite.R
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.ui.components.LiteFooter
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.GreenSoftContainer
import com.soumajit.dutylite.ui.theme.MintBackground
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted
import com.soumajit.dutylite.ui.viewmodel.LiteUiState

@Composable
fun LiteHomeScreen(
    state: LiteUiState,
    onAddWorkClick: () -> Unit,
    onAddNewMonthClick: () -> Unit,
    onViewMonthsClick: () -> Unit,
    contentPadding: PaddingValues
) {
    val active = state.activeSummary
    val (todayYear, todayMonth, _) = LiteCalculations.todayTriple()
    val monthHeader = active?.title ?: "${LiteCalculations.monthName(todayMonth)} $todayYear"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 12.dp)
    ) {
        // Minimal Green Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenPrimary)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.85f)
                )
                Text(
                    text = state.profile.fullName.ifBlank { "Welcome" },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = monthHeader,
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.9f)
                )
            }
        }

        // Clean Summary Card (zero clutter, fast rendering)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Current Summary ($monthHeader)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = GreenDark
                    )
                    HorizontalDivider(color = SoftGreenBorder)

                    SummaryLine("Daily Wages", LiteCalculations.formatCurrency(active?.dailyWageRate ?: state.profile.dailyWage))
                    SummaryLine("Total Working Entries", "${active?.totalWorkEntries ?: 0}")
                    SummaryLine("Total Working Earnings", LiteCalculations.formatCurrency(active?.workingEarnings ?: 0.0))
                    SummaryLine("Total Expenses", LiteCalculations.formatCurrency(active?.totalExpenses ?: 0.0))

                    HorizontalDivider(color = SoftGreenBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GreenSoftContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Outstanding Dues",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = GreenDark
                        )
                        Text(
                            text = LiteCalculations.formatCurrency(active?.totalOutstandingAmount ?: 0.0),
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

        // Main actions: + Add Work, Add New Month, View Monthly Records
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddWorkClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lite_home_add_work")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Add Work", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onAddNewMonthClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GreenPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lite_home_add_month")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_add_new_month), fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onViewMonthsClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lite_home_view_months")
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_view_months), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            LiteFooter()
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            ),
            color = GreenDark
        )
    }
}
