package com.soumajit.dutylite.domain

import com.soumajit.dutylite.data.LiteMonthEntity
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class LiteMonthSummary(
    val month: LiteMonthEntity,
    val totalWorkEntries: Int,
    val dailyWageRate: Double,
    val workingEarnings: Double,
    val totalAutoToto: Double,
    val totalMetro: Double,
    val totalTrain: Double,
    val totalBus: Double,
    val totalLunch: Double,
    val totalJourneyExpenses: Double,
    val totalOtherExpenses: Double,
    val totalExpenses: Double,
    val monthlyTotal: Double,
    val advanceReceived: Double,
    val previousMonthDue: Double,
    val currentMonthDue: Double,
    val totalOutstandingAmount: Double
) {
    val title: String
        get() = "${LiteCalculations.monthName(month.month)} ${month.year}"
}

object LiteCalculations {

    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun allMonths(): List<String> = MONTHS

    fun monthName(month: Int): String = MONTHS.getOrElse(month - 1) { "Month $month" }

    fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun todayTriple(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance()
        return Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun formatDate(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%02d-%02d-%04d", day, month, year)

    fun formatToday(): String {
        val (y, m, d) = todayTriple()
        return formatDate(y, m, d)
    }

    fun formatTodayIso(): String {
        val (y, m, d) = todayTriple()
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatTimestampDisplay(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%02d-%02d-%04d %02d:%02d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun formatCurrency(amount: Double): String {
        val isNegative = amount < -0.004
        val roundedCents = (abs(amount) * 100.0).roundToLong()
        val whole = roundedCents / 100
        val fraction = (roundedCents % 100).toInt()
        val sign = if (isNegative) "-" else ""
        val formattedWhole = formatIndianInteger(whole)
        return if (fraction == 0) {
            "${sign}₹$formattedWhole"
        } else {
            "${sign}₹$formattedWhole.${String.format(Locale.US, "%02d", fraction)}"
        }
    }

    fun formatPlainNumber(amount: Double): String {
        val roundedCents = (abs(amount) * 100.0).roundToLong()
        val whole = roundedCents / 100
        val fraction = (roundedCents % 100).toInt()
        return if (fraction == 0) whole.toString() else String.format(Locale.US, "%d.%02d", whole, fraction)
    }

    private fun formatIndianInteger(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val lastThree = str.substring(str.length - 3)
        val remaining = str.substring(0, str.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    /**
     * Calculates chronological financial summaries across all months,
     * automatically carrying forward each month's Total Outstanding Amount to the next month.
     */
    fun calculateSummaries(
        months: List<LiteMonthEntity>,
        allEntries: List<LiteWorkEntryEntity>
    ): List<LiteMonthSummary> {
        val sortedMonths = months.sortedWith(compareBy<LiteMonthEntity> { it.year }.thenBy { it.month })
        val entriesByMonth = allEntries.groupBy { it.monthId }

        var carriedDue = 0.0
        var hasPrevious = false

        return sortedMonths.map { month ->
            val entries = entriesByMonth[month.id].orEmpty()
            val workCount = entries.size
            val workingEarnings = entries.sumOf { it.dailyWage }

            val autoToto = entries.sumOf { it.autoToto }
            val metro = entries.sumOf { it.metro }
            val train = entries.sumOf { it.train }
            val bus = entries.sumOf { it.bus }
            val lunch = entries.sumOf { it.lunch }
            val journeyExpenses = autoToto + metro + train + bus + lunch
            val otherExpenses = entries.sumOf { it.other }
            val totalExpenses = journeyExpenses + otherExpenses

            val monthlyTotal = workingEarnings + totalExpenses
            val advance = month.advanceReceived
            val currentMonthDue = monthlyTotal - advance
            val prevDue = month.openingPreviousDue ?: if (hasPrevious) carriedDue else 0.0
            val totalOutstanding = prevDue + currentMonthDue

            carriedDue = totalOutstanding
            hasPrevious = true

            LiteMonthSummary(
                month = month,
                totalWorkEntries = workCount,
                dailyWageRate = month.dailyWageRate,
                workingEarnings = workingEarnings,
                totalAutoToto = autoToto,
                totalMetro = metro,
                totalTrain = train,
                totalBus = bus,
                totalLunch = lunch,
                totalJourneyExpenses = journeyExpenses,
                totalOtherExpenses = otherExpenses,
                totalExpenses = totalExpenses,
                monthlyTotal = monthlyTotal,
                advanceReceived = advance,
                previousMonthDue = prevDue,
                currentMonthDue = currentMonthDue,
                totalOutstandingAmount = totalOutstanding
            )
        }
    }
}
