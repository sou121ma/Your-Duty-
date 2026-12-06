package com.example.domain

import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class MonthlyFinancialSummary(
    val month: MonthlyRecordEntity,
    val totalWorkingDays: Int,
    val dailyWorkingRate: Double,
    val hasMixedDailyWages: Boolean,
    val totalWorkingEarnings: Double,
    val totalAutoToto: Double,
    val totalMetro: Double,
    val totalTrain: Double,
    val totalBus: Double,
    val totalLunch: Double,
    val totalJourneyExpenses: Double,
    val totalOtherExpenses: Double,
    val totalMonthlyExpenses: Double,
    val totalDocumentsProcessed: Int,
    val additionalDocumentEarnings: Double,
    val monthlyTotal: Double,
    val advanceReceived: Double,
    val previousMonthDue: Double,
    val isPreviousDueAutoCarried: Boolean,
    val currentMonthDue: Double,
    val totalOutstandingAmount: Double
)

object DutyCalculations {

    private val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val DAY_OF_WEEK_NAMES = listOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    private val SHORT_DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun monthName(month: Int): String {
        return MONTH_NAMES.getOrElse(month - 1) { "Month $month" }
    }

    fun allMonthNames(): List<String> = MONTH_NAMES

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }

    fun dayOfWeekName(year: Int, month: Int, dayOfMonth: Int, short: Boolean = false): String {
        val cal = GregorianCalendar(year, month - 1, dayOfMonth)
        val index = cal.get(Calendar.DAY_OF_WEEK) - 1
        return if (short) {
            SHORT_DAY_NAMES.getOrElse(index) { "" }
        } else {
            DAY_OF_WEEK_NAMES.getOrElse(index) { "" }
        }
    }

    fun formatDateDdMmYyyy(year: Int, month: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%02d-%02d-%04d", dayOfMonth, month, year)
    }

    fun todayTriple(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance()
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatTodayDdMmYyyy(): String {
        val (y, m, d) = todayTriple()
        return formatDateDdMmYyyy(y, m, d)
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

    /**
     * Formats numbers in Indian numbering style (e.g., ₹9,100, ₹14,145, ₹1,25,400.50).
     */
    fun formatCurrency(amount: Double, symbol: String = "₹"): String {
        val isNegative = amount < -0.004
        val absVal = abs(amount)
        val roundedCents = (absVal * 100.0).roundToLong()
        val whole = roundedCents / 100
        val fraction = (roundedCents % 100).toInt()
        val formattedWhole = formatIndianInteger(whole)
        val sign = if (isNegative) "-" else ""
        return if (fraction == 0) {
            "$sign$symbol$formattedWhole"
        } else {
            val fracStr = String.format(Locale.US, "%02d", fraction)
            "$sign$symbol$formattedWhole.$fracStr"
        }
    }

    fun formatPlainAmount(amount: Double): String {
        val roundedCents = (abs(amount) * 100.0).roundToLong()
        val whole = roundedCents / 100
        val fraction = (roundedCents % 100).toInt()
        return if (fraction == 0) {
            whole.toString()
        } else {
            String.format(Locale.US, "%d.%02d", whole, fraction)
        }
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
     * Calculates complete financial summaries across all months in chronological order,
     * automatically carrying forward each month's Total Outstanding Amount to the next month
     * unless an explicit openingPreviousDue override is set on a month.
     */
    fun calculateAllSummaries(
        months: List<MonthlyRecordEntity>,
        allDuties: List<DailyDutyEntity>,
        allDocumentWorks: List<DocumentWorkEntity>,
        settings: AppSettingsEntity
    ): List<MonthlyFinancialSummary> {
        val sortedMonths = months.sortedWith(compareBy<MonthlyRecordEntity> { it.year }.thenBy { it.month })
        val dutiesByMonth = allDuties.groupBy { it.monthId }
        val docsByMonth = allDocumentWorks.groupBy { it.monthId }

        var carriedDue = 0.0
        var hasPrevious = false

        return sortedMonths.map { month ->
            val duties = dutiesByMonth[month.id].orEmpty()
            val workedDuties = duties.filter { it.isWorked }
            val docs = docsByMonth[month.id].orEmpty()

            val workingDays = workedDuties.size
            val monthDailyRate = month.dailyWageRate
            val distinctEntryRates = workedDuties.map { it.dailyWage ?: monthDailyRate }.distinct()
            val hasMixedWages = distinctEntryRates.size > 1
            val effectiveDisplayRate = when {
                distinctEntryRates.size == 1 -> distinctEntryRates.first()
                else -> monthDailyRate
            }
            val workingEarnings = workedDuties.sumOf { it.dailyWage ?: monthDailyRate }

            val autoToto = workedDuties.sumOf { it.autoTotoExpense }
            val metro = workedDuties.sumOf { it.metroExpense }
            val train = workedDuties.sumOf { it.trainExpense }
            val bus = workedDuties.sumOf { it.busExpense }
            val lunch = workedDuties.sumOf { it.lunchExpense }
            val journeyExpenses = autoToto + metro + train + bus + lunch
            val otherExpenses = workedDuties.sumOf { it.otherExpense }
            val totalMonthlyExpenses = journeyExpenses + otherExpenses

            val totalDocs = docs.sumOf { it.documentCount }
            val docEarnings = docs.sumOf { it.totalAmount }

            val monthlyTotal = workingEarnings + totalMonthlyExpenses + docEarnings
            val advance = month.advanceReceived
            val currentMonthDue = monthlyTotal - advance

            val isAutoCarried = month.openingPreviousDue == null && hasPrevious
            val prevDue = month.openingPreviousDue ?: if (hasPrevious) carriedDue else 0.0
            val totalOutstanding = prevDue + currentMonthDue

            carriedDue = totalOutstanding
            hasPrevious = true

            MonthlyFinancialSummary(
                month = month,
                totalWorkingDays = workingDays,
                dailyWorkingRate = effectiveDisplayRate,
                hasMixedDailyWages = hasMixedWages,
                totalWorkingEarnings = workingEarnings,
                totalAutoToto = autoToto,
                totalMetro = metro,
                totalTrain = train,
                totalBus = bus,
                totalLunch = lunch,
                totalJourneyExpenses = journeyExpenses,
                totalOtherExpenses = otherExpenses,
                totalMonthlyExpenses = totalMonthlyExpenses,
                totalDocumentsProcessed = totalDocs,
                additionalDocumentEarnings = docEarnings,
                monthlyTotal = monthlyTotal,
                advanceReceived = advance,
                previousMonthDue = prevDue,
                isPreviousDueAutoCarried = isAutoCarried,
                currentMonthDue = currentMonthDue,
                totalOutstandingAmount = totalOutstanding
            )
        }
    }
}
