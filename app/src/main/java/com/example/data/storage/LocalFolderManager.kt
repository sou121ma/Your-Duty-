package com.example.data.storage

import android.content.Context
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedPdfReport(
    val file: File,
    val year: Int,
    val monthName: String,
    val fileName: String,
    val lastModifiedMillis: Long,
    val sizeBytes: Long
)

class LocalFolderManager(private val context: Context) {

    fun rootDirectory(): File {
        return File(context.filesDir, "Your Duty List").apply { mkdirs() }
    }

    fun profileDirectory(): File {
        return File(rootDirectory(), "Profile").apply { mkdirs() }
    }

    fun monthlyRecordsRoot(): File {
        return File(profileDirectory(), "Monthly Records").apply { mkdirs() }
    }

    fun monthDirectory(year: Int, month: Int): File {
        val monthName = DutyCalculations.monthName(month)
        return File(File(monthlyRecordsRoot(), year.toString()), monthName).apply { mkdirs() }
    }

    fun backupsDirectory(): File {
        return File(rootDirectory(), "Backups").apply { mkdirs() }
    }

    fun pdfFileForMonth(year: Int, month: Int): File {
        val monthName = DutyCalculations.monthName(month)
        val dir = monthDirectory(year, month)
        return File(dir, "Monthly_Duty_Report_${monthName}_${year}.pdf")
    }

    fun writeMonthSnapshot(
        month: MonthlyRecordEntity,
        duties: List<DailyDutyEntity>,
        docs: List<DocumentWorkEntity>,
        summary: MonthlyFinancialSummary?
    ) {
        val dir = monthDirectory(month.year, month.month)
        val snapshotFile = File(dir, "monthly_record.json")
        val json = JSONObject().apply {
            put("year", month.year)
            put("month", month.month)
            put("monthName", DutyCalculations.monthName(month.month))
            put("totalDaysInMonth", month.totalDaysInMonth)
            put("dailyWageRate", month.dailyWageRate)
            put("advanceReceived", month.advanceReceived)
            if (month.openingPreviousDue != null) {
                put("openingPreviousDue", month.openingPreviousDue)
            }
            summary?.let { s ->
                put("summary", JSONObject().apply {
                    put("totalWorkingDays", s.totalWorkingDays)
                    put("dailyWorkingRate", s.dailyWorkingRate)
                    put("totalWorkingEarnings", s.totalWorkingEarnings)
                    put("totalJourneyExpenses", s.totalJourneyExpenses)
                    put("totalOtherExpenses", s.totalOtherExpenses)
                    put("totalMonthlyExpenses", s.totalMonthlyExpenses)
                    put("additionalDocumentEarnings", s.additionalDocumentEarnings)
                    put("monthlyTotal", s.monthlyTotal)
                    put("advanceReceived", s.advanceReceived)
                    put("previousMonthDue", s.previousMonthDue)
                    put("currentMonthDue", s.currentMonthDue)
                    put("totalOutstandingAmount", s.totalOutstandingAmount)
                })
            }
            put("dailyDuties", JSONArray().apply {
                duties.forEach { d ->
                    put(JSONObject().apply {
                        put("dayOfMonth", d.dayOfMonth)
                        put("date", DutyCalculations.formatDateDdMmYyyy(month.year, month.month, d.dayOfMonth))
                        put("isWorked", d.isWorked)
                        put("place", d.place)
                        put("autoTotoExpense", d.autoTotoExpense)
                        put("metroExpense", d.metroExpense)
                        put("trainExpense", d.trainExpense)
                        put("busExpense", d.busExpense)
                        put("lunchExpense", d.lunchExpense)
                        put("otherExpense", d.otherExpense)
                        put("totalDailyExpense", d.totalDailyExpense)
                        put("remarks", d.remarks)
                        if (d.dailyWage != null) {
                            put("dailyWage", d.dailyWage)
                        }
                    })
                }
            })
            put("documentWorks", JSONArray().apply {
                docs.forEach { w ->
                    put(JSONObject().apply {
                        put("dayOfMonth", w.dayOfMonth)
                        put("date", DutyCalculations.formatDateDdMmYyyy(month.year, month.month, w.dayOfMonth))
                        put("documentCount", w.documentCount)
                        put("ratePerDocument", w.ratePerDocument)
                        put("totalAmount", w.totalAmount)
                        put("remarks", w.remarks)
                    })
                }
            })
        }
        snapshotFile.writeText(json.toString(2))
    }

    fun listSavedPdfReports(): List<SavedPdfReport> {
        val root = monthlyRecordsRoot()
        if (!root.exists()) return emptyList()
        val results = mutableListOf<SavedPdfReport>()
        root.listFiles()?.filter { it.isDirectory }?.forEach { yearDir ->
            val year = yearDir.name.toIntOrNull() ?: return@forEach
            yearDir.listFiles()?.filter { it.isDirectory }?.forEach { monthDir ->
                val monthName = monthDir.name
                monthDir.listFiles()
                    ?.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
                    ?.forEach { pdf ->
                        results.add(
                            SavedPdfReport(
                                file = pdf,
                                year = year,
                                monthName = monthName,
                                fileName = pdf.name,
                                lastModifiedMillis = pdf.lastModified(),
                                sizeBytes = pdf.length()
                            )
                        )
                    }
            }
        }
        return results.sortedByDescending { it.lastModifiedMillis }
    }

    fun relativeFolderLabel(year: Int, month: Int): String {
        return "Your Duty List/Profile/Monthly Records/$year/${DutyCalculations.monthName(month)}"
    }
}
