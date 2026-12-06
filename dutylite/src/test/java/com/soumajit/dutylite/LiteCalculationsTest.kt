package com.soumajit.dutylite

import com.soumajit.dutylite.data.LiteMonthEntity
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteCalculationsTest {

    @Test
    fun calculatesEarningsFor10And20EntriesAndCarryForwardDues() {
        val nov = LiteMonthEntity(id = 1L, year = 2026, month = 11, dailyWageRate = 700.0, advanceReceived = 1000.0)
        val dec = LiteMonthEntity(id = 2L, year = 2026, month = 12, dailyWageRate = 700.0, advanceReceived = 500.0)

        val novEntries = (1..10).map { d ->
            LiteWorkEntryEntity(monthId = 1L, dayOfMonth = d, place = "Site $d", bus = 25.0, dailyWage = 700.0)
        }
        // 20 entries across 10 dates (2 entries per date!)
        val decEntries = (1..10).flatMap { d ->
            listOf(
                LiteWorkEntryEntity(monthId = 2L, dayOfMonth = d, place = "Morning $d", metro = 20.0, dailyWage = 700.0),
                LiteWorkEntryEntity(monthId = 2L, dayOfMonth = d, place = "Afternoon $d", other = 10.0, dailyWage = 700.0)
            )
        }

        val summaries = LiteCalculations.calculateSummaries(listOf(dec, nov), novEntries + decEntries)
        assertEquals(2, summaries.size)

        val novSum = summaries[0]
        assertEquals(10, novSum.totalWorkEntries)
        assertEquals(7000.0, novSum.workingEarnings, 0.001)
        assertEquals(250.0, novSum.totalJourneyExpenses, 0.001)
        assertEquals(6250.0, novSum.currentMonthDue, 0.001)
        assertEquals(6250.0, novSum.totalOutstandingAmount, 0.001)

        val decSum = summaries[1]
        assertEquals(20, decSum.totalWorkEntries)
        assertEquals(14000.0, decSum.workingEarnings, 0.001)
        assertEquals(200.0, decSum.totalJourneyExpenses, 0.001)
        assertEquals(100.0, decSum.totalOtherExpenses, 0.001)
        assertEquals(13800.0, decSum.currentMonthDue, 0.001)
        assertEquals(6250.0, decSum.previousMonthDue, 0.001)
        assertEquals(20050.0, decSum.totalOutstandingAmount, 0.001)
    }

    @Test
    fun formatsIndianCurrencyDatesAndLeapYearsAccurately() {
        assertEquals("₹7,000", LiteCalculations.formatCurrency(7000.0))
        assertEquals("₹14,000", LiteCalculations.formatCurrency(14000.0))
        assertEquals("₹1,25,400", LiteCalculations.formatCurrency(125400.0))
        assertEquals("05-12-2026", LiteCalculations.formatDate(2026, 12, 5))
        assertTrue(LiteCalculations.isLeapYear(2024))
        assertFalse(LiteCalculations.isLeapYear(2026))
        assertEquals(29, LiteCalculations.daysInMonth(2024, 2))
        assertEquals(28, LiteCalculations.daysInMonth(2026, 2))
    }
}
