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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import com.example.ui.components.FooterCredit
import com.example.ui.components.MonthlyRecordSummaryCard
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorderBlue
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VibrantSkyBlue
import com.example.ui.viewmodel.DutyAppUiState

@Composable
fun MonthlyRecordsScreen(
    uiState: DutyAppUiState,
    onAddNewMonthClick: () -> Unit,
    onOpenMonth: (Long) -> Unit,
    onDeleteMonth: (MonthlyRecordEntity) -> Unit,
    contentPadding: PaddingValues
) {
    val sym = uiState.settings.currencySymbol.ifBlank { "₹" }
    val allYears = remember(uiState.monthlySummaries) {
        uiState.monthlySummaries.map { it.month.year }.distinct().sorted()
    }
    var selectedYearFilter by remember { mutableStateOf<Int?>(null) }
    var monthPendingDelete by remember { mutableStateOf<MonthlyRecordEntity?>(null) }

    val groupedByYear = remember(uiState.monthlySummaries, selectedYearFilter) {
        val filtered = if (selectedYearFilter == null) {
            uiState.monthlySummaries
        } else {
            uiState.monthlySummaries.filter { it.month.year == selectedYearFilter }
        }
        filtered.groupBy { it.month.year }.toSortedMap()
    }

    monthPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { monthPendingDelete = null },
            title = { Text("Delete Monthly Record?") },
            text = {
                Text(
                    "Permanently delete ${DutyCalculations.monthName(target.month)} ${target.year} and all its daily duty entries and document work? This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMonth(target)
                        monthPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonDue)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { monthPendingDelete = null }) { Text("Cancel") }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_records),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Organized chronologically by year & month",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onAddNewMonthClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = RoyalBlue
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("records_add_month_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Month", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Folder structure info strip
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftIceBlue,
                border = BorderStroke(1.dp, SoftBorderBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Local Storage Hierarchy",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepNavyBlue
                        )
                        Text(
                            text = "Your Duty List / Profile / Monthly Records / <Year> / <Month>",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }
            }
        }

        // Year filter chips
        if (allYears.size > 1) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedYearFilter == null,
                            onClick = { selectedYearFilter = null },
                            label = { Text("All Years") }
                        )
                    }
                    items(allYears) { yr ->
                        FilterChip(
                            selected = selectedYearFilter == yr,
                            onClick = { selectedYearFilter = yr },
                            label = { Text(yr.toString(), fontFamily = MonoFontFamily) }
                        )
                    }
                }
            }
        }

        if (groupedByYear.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(SoftIceBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No Monthly Duty Records", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Create your first monthly record to log working days, travel expenses, and dues independently for each month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onAddNewMonthClick) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_new_month))
                        }
                    }
                }
            }
        } else {
            groupedByYear.forEach { (year, summariesInYear) ->
                item(key = "year_header_$year") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = DeepNavyBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "•  ${summariesInYear.size} month${if (summariesInYear.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }

                items(
                    items = summariesInYear,
                    key = { it.month.id }
                ) { summary ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        MonthlyRecordSummaryCard(
                            summary = summary,
                            currencySymbol = sym,
                            onClick = { onOpenMonth(summary.month.id) }
                        )
                        IconButton(
                            onClick = { monthPendingDelete = summary.month },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 4.dp)
                                .size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete month record",
                                tint = MutedSlate.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            FooterCredit()
        }
    }
}
