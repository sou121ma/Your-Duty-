package com.example

import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DutyCalculationsTest {

    @Test
    fun leapYearAndDaysInMonthAreAccurate() {
        assertTrue(DutyCalculations.isLeapYear(2024))
        assertFalse(DutyCalculations.isLeapYear(2026))
        assertTrue(DutyCalculations.isLeapYear(2028))
        assertFalse(DutyCalculations.isLeapYear(2100))
        assertTrue(DutyCalculations.isLeapYear(2000))

        assertEquals(29, DutyCalculations.daysInMonth(2024, 2))
        assertEquals(28, DutyCalculations.daysInMonth(2026, 2))
        assertEquals(29, DutyCalculations.daysInMonth(2028, 2))
        assertEquals(30, DutyCalculations.daysInMonth(2026, 11))
        assertEquals(31, DutyCalculations.daysInMonth(2026, 12))
    }

    @Test
    fun indianCurrencyAndDateFormatting() {
        assertEquals("₹0", DutyCalculations.formatCurrency(0.0))
        assertEquals("₹645", DutyCalculations.formatCurrency(645.0))
        assertEquals("₹9,100", DutyCalculations.formatCurrency(9100.0))
        assertEquals("₹14,145", DutyCalculations.formatCurrency(14145.0))
        assertEquals("₹1,25,400", DutyCalculations.formatCurrency(125400.0))
        assertEquals("₹1,25,400.50", DutyCalculations.formatCurrency(125400.5))
        assertEquals("05-12-2026", DutyCalculations.formatDateDdMmYyyy(2026, 12, 5))
    }

    @Test
    fun matchesExcelNovemberAndCarriesForwardToDecember() {
        val settings = AppSettingsEntity(
            fullName = "Soumajit Maity",
            mobileNumber = "7585081578",
            isOnboarded = true,
            dailyWorkingRate = 700.0,
            documentWorkRate = 30.0
        )

        val nov = MonthlyRecordEntity(
            id = 1L,
            year = 2026,
            month = 11,
            totalDaysInMonth = 30,
            dailyWageRate = 700.0,
            advanceReceived = 0.0,
            openingPreviousDue = 4250.0
        )
        val dec = MonthlyRecordEntity(
            id = 2L,
            year = 2026,
            month = 12,
            totalDaysInMonth = 31,
            dailyWageRate = 700.0,
            advanceReceived = 500.0,
            openingPreviousDue = null // auto carry forward from Nov
        )

        // Exact 13 worked days from November 2026 sheet totaling ₹645 journey
        val novDuties = listOf(
            DailyDutyEntity(monthId = 1L, dayOfMonth = 1, isWorked = true, place = "Southern Avenue", metroExpense = 30.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 2, isWorked = true, place = "Southern Avenue", metroExpense = 30.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 3, isWorked = true, place = "Southern Avenue", metroExpense = 30.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 7, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 9, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 10, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 5.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 14, isWorked = true, place = "Agarpara Txa", autoTotoExpense = 20.0, metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 15, isWorked = true, place = "Titagarh SBI", autoTotoExpense = 15.0, metroExpense = 40.0, trainExpense = 5.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 17, isWorked = true, place = "Titagarh SBI Agar. Txa", autoTotoExpense = 20.0, metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 21, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 22, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 5.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 23, isWorked = true, place = "Titagarh SBI", metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 29, isWorked = true, place = "Titagarh SBI", autoTotoExpense = 15.0, metroExpense = 40.0, trainExpense = 10.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 1L, dayOfMonth = 30, isWorked = false)
        )

        val novDocs = listOf(
            DocumentWorkEntity(monthId = 1L, dayOfMonth = 5, documentCount = 2, ratePerDocument = 30.0),
            DocumentWorkEntity(monthId = 1L, dayOfMonth = 17, documentCount = 1, ratePerDocument = 30.0),
            DocumentWorkEntity(monthId = 1L, dayOfMonth = 26, documentCount = 2, ratePerDocument = 30.0)
        )

        val decDuties = listOf(
            DailyDutyEntity(monthId = 2L, dayOfMonth = 1, isWorked = true, place = "Field", metroExpense = 25.0, dailyWage = 700.0),
            DailyDutyEntity(monthId = 2L, dayOfMonth = 5, isWorked = true, place = "Chiladangi Tark", metroExpense = 30.0, trainExpense = 30.0, busExpense = 56.0, dailyWage = 700.0)
        )

        val summaries = DutyCalculations.calculateAllSummaries(
            months = listOf(dec, nov),
            allDuties = novDuties + decDuties,
            allDocumentWorks = novDocs,
            settings = settings
        )

        assertEquals(2, summaries.size)

        val novSummary = summaries[0]
        assertEquals(13, novSummary.totalWorkingDays)
        assertEquals(700.0, novSummary.dailyWorkingRate, 0.001)
        assertEquals(9100.0, novSummary.totalWorkingEarnings, 0.001)
        assertEquals(645.0, novSummary.totalJourneyExpenses, 0.001)
        assertEquals(150.0, novSummary.additionalDocumentEarnings, 0.001)
        assertEquals(9895.0, novSummary.monthlyTotal, 0.001)
        assertEquals(9895.0, novSummary.currentMonthDue, 0.001)
        assertEquals(4250.0, novSummary.previousMonthDue, 0.001)
        assertEquals(14145.0, novSummary.totalOutstandingAmount, 0.001)

        val decSummary = summaries[1]
        assertEquals(2, decSummary.totalWorkingDays)
        assertEquals(1400.0, decSummary.totalWorkingEarnings, 0.001)
        assertEquals(141.0, decSummary.totalJourneyExpenses, 0.001)
        assertEquals(1541.0, decSummary.monthlyTotal, 0.001)
        assertEquals(1041.0, decSummary.currentMonthDue, 0.001)
        assertTrue(decSummary.isPreviousDueAutoCarried)
        assertEquals(14145.0, decSummary.previousMonthDue, 0.001)
        assertEquals(15186.0, decSummary.totalOutstandingAmount, 0.001)
    }

    @Test
    fun independentPerMonthDailyWagesDoNotAlterPastMonths() {
        // Global settings later changed to ₹800, while Jan=₹700, Feb=₹750, Mar=₹800
        val settings = AppSettingsEntity(dailyWorkingRate = 800.0)

        val jan = MonthlyRecordEntity(id = 1L, year = 2026, month = 1, totalDaysInMonth = 31, dailyWageRate = 700.0)
        val feb = MonthlyRecordEntity(id = 2L, year = 2026, month = 2, totalDaysInMonth = 28, dailyWageRate = 750.0)
        val mar = MonthlyRecordEntity(id = 3L, year = 2026, month = 3, totalDaysInMonth = 31, dailyWageRate = 800.0)

        val janDuties = (1..10).map { d ->
            DailyDutyEntity(monthId = 1L, dayOfMonth = d, isWorked = true, place = "Branch A", dailyWage = 700.0)
        }
        val febDuties = (1..10).map { d ->
            DailyDutyEntity(monthId = 2L, dayOfMonth = d, isWorked = true, place = "Branch B", dailyWage = 750.0)
        }
        val marDuties = (1..10).map { d ->
            DailyDutyEntity(monthId = 3L, dayOfMonth = d, isWorked = true, place = "Branch C", dailyWage = 800.0)
        }

        val summaries = DutyCalculations.calculateAllSummaries(
            months = listOf(jan, feb, mar),
            allDuties = janDuties + febDuties + marDuties,
            allDocumentWorks = emptyList(),
            settings = settings
        )

        assertEquals(700.0, summaries[0].dailyWorkingRate, 0.001)
        assertEquals(7000.0, summaries[0].totalWorkingEarnings, 0.001)
        assertFalse(summaries[0].hasMixedDailyWages)

        assertEquals(750.0, summaries[1].dailyWorkingRate, 0.001)
        assertEquals(7500.0, summaries[1].totalWorkingEarnings, 0.001)
        assertFalse(summaries[1].hasMixedDailyWages)

        assertEquals(800.0, summaries[2].dailyWorkingRate, 0.001)
        assertEquals(8000.0, summaries[2].totalWorkingEarnings, 0.001)
        assertFalse(summaries[2].hasMixedDailyWages)
    }

    @Test
    fun futureOnlyWageChangeMidMonthPreservesEarlierEntries() {
        val settings = AppSettingsEntity(dailyWorkingRate = 800.0)
        val feb = MonthlyRecordEntity(id = 10L, year = 2026, month = 2, totalDaysInMonth = 28, dailyWageRate = 750.0)

        // First 5 days logged at ₹750; user changed daily wage to ₹800 with "Only to future duty entries"; 6th day logged at ₹800
        val duties = listOf(
            DailyDutyEntity(monthId = 10L, dayOfMonth = 1, isWorked = true, place = "Site", dailyWage = 750.0),
            DailyDutyEntity(monthId = 10L, dayOfMonth = 2, isWorked = true, place = "Site", dailyWage = 750.0),
            DailyDutyEntity(monthId = 10L, dayOfMonth = 3, isWorked = true, place = "Site", dailyWage = 750.0),
            DailyDutyEntity(monthId = 10L, dayOfMonth = 4, isWorked = true, place = "Site", dailyWage = 750.0),
            DailyDutyEntity(monthId = 10L, dayOfMonth = 5, isWorked = true, place = "Site", dailyWage = 750.0),
            DailyDutyEntity(monthId = 10L, dayOfMonth = 6, isWorked = true, place = "Site", dailyWage = 800.0)
        )

        val summary = DutyCalculations.calculateAllSummaries(
            months = listOf(feb),
            allDuties = duties,
            allDocumentWorks = emptyList(),
            settings = settings
        ).first()

        assertEquals(6, summary.totalWorkingDays)
        assertTrue(summary.hasMixedDailyWages)
        assertEquals(5 * 750.0 + 800.0, summary.totalWorkingEarnings, 0.001)
    }
}
