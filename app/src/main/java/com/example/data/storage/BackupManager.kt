package com.example.data.storage

import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupPayload(
    val settings: AppSettingsEntity,
    val monthsWithData: List<Triple<MonthlyRecordEntity, List<DailyDutyEntity>, List<DocumentWorkEntity>>>
)

data class BackupPreview(
    val appName: String,
    val applicationId: String,
    val backupVersion: Int,
    val createdAtMillis: Long,
    val createdAtDisplay: String,
    val monthCount: Int,
    val workEntryCount: Int,
    val payload: BackupPayload
)

object BackupManager {
    const val FULL_APP_BACKUP_ID = "com.soumajit.yourdutylist"
    const val LITE_APP_BACKUP_ID = "com.soumajit.dutylite"
    const val FULL_APP_NAME = "Your Duty List"
    const val BACKUP_SCHEMA_VERSION = 4

    fun serializeBackup(
        settings: AppSettingsEntity,
        months: List<MonthlyRecordEntity>,
        duties: List<DailyDutyEntity>,
        documentWorks: List<DocumentWorkEntity>
    ): String {
        val nowMillis = System.currentTimeMillis()
        val createdAtDisplay = DutyCalculations.formatTimestampDisplay(nowMillis)
        val dutiesByMonth = duties.filter { it.isWorked }.groupBy { it.monthId }
        val docsByMonth = documentWorks.groupBy { it.monthId }
        val summaryByMonthId = DutyCalculations.calculateAllSummaries(
            months = months,
            allDuties = duties,
            allDocumentWorks = documentWorks,
            settings = settings
        ).associateBy { it.month.id }

        val root = JSONObject().apply {
            put("application_id", FULL_APP_BACKUP_ID)
            put("app", FULL_APP_NAME)
            put("backup_version", BACKUP_SCHEMA_VERSION)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("created_at", createdAtDisplay)
            put("exportedAtMillis", nowMillis)
            put("settings", JSONObject().apply {
                put("fullName", settings.fullName)
                put("mobileNumber", settings.mobileNumber)
                put("isOnboarded", settings.isOnboarded)
                put("dailyWorkingRate", settings.dailyWorkingRate)
                put("documentWorkRate", settings.documentWorkRate)
                put("currencySymbol", settings.currencySymbol)
                put("pdfIncludeUnworkedDays", settings.pdfIncludeUnworkedDays)
                put("pdfIncludeRemarks", settings.pdfIncludeRemarks)
                put("pdfIncludeFooterCredit", settings.pdfIncludeFooterCredit)
            })
            put("months", JSONArray().apply {
                months.sortedWith(compareBy<MonthlyRecordEntity> { it.year }.thenBy { it.month }).forEach { m ->
                    val summary = summaryByMonthId[m.id]
                    val sortedDuties = dutiesByMonth[m.id].orEmpty()
                        .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })
                    put(JSONObject().apply {
                        put("year", m.year)
                        put("month", m.month)
                        put("monthName", DutyCalculations.monthName(m.month))
                        put("totalDaysInMonth", m.totalDaysInMonth)
                        put("dailyWageRate", m.dailyWageRate)
                        put("advanceReceived", m.advanceReceived)
                        if (m.openingPreviousDue != null) {
                            put("openingPreviousDue", m.openingPreviousDue)
                        }
                        put("createdAt", m.createdAt)
                        if (summary != null) {
                            put("financialSummary", JSONObject().apply {
                                put("totalWorkingEntries", summary.totalWorkingDays)
                                put("totalWorkingEarnings", summary.totalWorkingEarnings)
                                put("totalMonthlyExpenses", summary.totalMonthlyExpenses)
                                put("additionalDocumentEarnings", summary.additionalDocumentEarnings)
                                put("monthlyTotal", summary.monthlyTotal)
                                put("advanceReceived", summary.advanceReceived)
                                put("previousMonthDue", summary.previousMonthDue)
                                put("currentMonthDue", summary.currentMonthDue)
                                put("totalOutstandingAmount", summary.totalOutstandingAmount)
                            })
                        }
                        put("duties", JSONArray().apply {
                            sortedDuties.forEachIndexed { idx, d ->
                                put(JSONObject().apply {
                                    put("serialNo", idx + 1)
                                    put("date", DutyCalculations.formatDateDdMmYyyy(m.year, m.month, d.dayOfMonth))
                                    put("dayOfMonth", d.dayOfMonth)
                                    put("isWorked", true)
                                    put("place", d.place)
                                    put("autoTotoExpense", d.autoTotoExpense)
                                    put("metroExpense", d.metroExpense)
                                    put("trainExpense", d.trainExpense)
                                    put("busExpense", d.busExpense)
                                    put("lunchExpense", d.lunchExpense)
                                    put("otherExpense", d.otherExpense)
                                    put("remarks", d.remarks)
                                    if (d.dailyWage != null) {
                                        put("dailyWage", d.dailyWage)
                                    }
                                    put("createdAt", d.createdAt)
                                })
                            }
                        })
                        put("documentWorks", JSONArray().apply {
                            docsByMonth[m.id].orEmpty().sortedBy { it.dayOfMonth }.forEach { w ->
                                put(JSONObject().apply {
                                    put("dayOfMonth", w.dayOfMonth)
                                    put("documentCount", w.documentCount)
                                    put("ratePerDocument", w.ratePerDocument)
                                    put("remarks", w.remarks)
                                })
                            }
                        })
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun inspectBackup(rawJson: String): BackupPreview {
        if (rawJson.isBlank()) {
            throw IllegalArgumentException("The selected backup file is empty.")
        }
        val root = try {
            JSONObject(rawJson)
        } catch (_: JSONException) {
            throw IllegalArgumentException("Invalid or corrupted JSON backup file.")
        }

        val appId = root.optString("application_id", "").trim()
        val appNameField = root.optString("app", "").trim()

        if (appId == LITE_APP_BACKUP_ID || appNameField.equals("Duty Lite", ignoreCase = true)) {
            throw IllegalArgumentException(
                "This backup belongs to Duty Lite and cannot be restored into Your Duty List."
            )
        }

        val isMatchingFullApp = when {
            appId.isNotEmpty() -> appId == FULL_APP_BACKUP_ID
            else -> appNameField == FULL_APP_NAME
        }
        if (!isMatchingFullApp) {
            throw IllegalArgumentException("This file is not a valid Your Duty List backup.")
        }

        val settingsObj = root.optJSONObject("settings")
            ?: throw IllegalArgumentException("Backup file is missing profile and settings data.")

        val settings = AppSettingsEntity(
            id = 1,
            fullName = settingsObj.optString("fullName", ""),
            mobileNumber = settingsObj.optString("mobileNumber", ""),
            isOnboarded = settingsObj.optBoolean("isOnboarded", true),
            dailyWorkingRate = settingsObj.optDouble("dailyWorkingRate", 700.0)
                .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 700.0,
            documentWorkRate = settingsObj.optDouble("documentWorkRate", 30.0)
                .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 30.0,
            currencySymbol = settingsObj.optString("currencySymbol", "₹").ifBlank { "₹" },
            pdfIncludeUnworkedDays = settingsObj.optBoolean("pdfIncludeUnworkedDays", true),
            pdfIncludeRemarks = settingsObj.optBoolean("pdfIncludeRemarks", true),
            pdfIncludeFooterCredit = settingsObj.optBoolean("pdfIncludeFooterCredit", true)
        )

        val monthsArray = root.optJSONArray("months") ?: JSONArray()
        val monthsWithData = mutableListOf<Triple<MonthlyRecordEntity, List<DailyDutyEntity>, List<DocumentWorkEntity>>>()
        val seenKeys = mutableSetOf<Pair<Int, Int>>()

        for (i in 0 until monthsArray.length()) {
            val mObj = monthsArray.optJSONObject(i)
                ?: throw IllegalArgumentException("Backup contains an invalid monthly record entry.")
            if (!mObj.has("year") || !mObj.has("month")) {
                throw IllegalArgumentException("Backup contains a monthly record missing year or month.")
            }
            val year = mObj.getInt("year")
            val month = mObj.getInt("month")
            if (month !in 1..12 || year !in 1970..2100) continue
            if (!seenKeys.add(year to month)) continue

            val totalDays = DutyCalculations.daysInMonth(year, month)
            val openingDue = if (mObj.has("openingPreviousDue") && !mObj.isNull("openingPreviousDue")) {
                mObj.optDouble("openingPreviousDue").takeIf { it.isFinite() }
            } else {
                null
            }
            val monthDailyWageRate = mObj.optDouble("dailyWageRate", settings.dailyWorkingRate)
                .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: settings.dailyWorkingRate
            val monthEntity = MonthlyRecordEntity(
                year = year,
                month = month,
                totalDaysInMonth = totalDays,
                dailyWageRate = monthDailyWageRate,
                advanceReceived = mObj.optDouble("advanceReceived", 0.0)
                    .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                openingPreviousDue = openingDue,
                createdAt = mObj.optLong("createdAt", System.currentTimeMillis())
            )

            // Preserve multiple worked entries per date (up to 2 per date)
            val countPerDay = mutableMapOf<Int, Int>()
            val workedDuties = mutableListOf<DailyDutyEntity>()
            val dutiesArray = mObj.optJSONArray("duties") ?: JSONArray()
            for (j in 0 until dutiesArray.length()) {
                val dObj = dutiesArray.optJSONObject(j) ?: continue
                if (!dObj.has("dayOfMonth")) continue
                val day = dObj.getInt("dayOfMonth")
                if (day !in 1..totalDays) continue
                val isWorked = dObj.optBoolean("isWorked", true)
                if (!isWorked) continue
                val currentCount = countPerDay[day] ?: 0
                if (currentCount >= 2) continue
                countPerDay[day] = currentCount + 1

                val entryWage = if (dObj.has("dailyWage") && !dObj.isNull("dailyWage")) {
                    dObj.optDouble("dailyWage", monthDailyWageRate)
                        .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: monthDailyWageRate
                } else {
                    monthDailyWageRate
                }
                workedDuties.add(
                    DailyDutyEntity(
                        monthId = 0,
                        dayOfMonth = day,
                        isWorked = true,
                        place = dObj.optString("place", ""),
                        autoTotoExpense = dObj.optDouble("autoTotoExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        metroExpense = dObj.optDouble("metroExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        trainExpense = dObj.optDouble("trainExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        busExpense = dObj.optDouble("busExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        lunchExpense = dObj.optDouble("lunchExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        otherExpense = dObj.optDouble("otherExpense", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        remarks = dObj.optString("remarks", ""),
                        dailyWage = entryWage,
                        createdAt = dObj.optLong("createdAt", j.toLong() + 1L)
                    )
                )
            }

            val docsList = mutableListOf<DocumentWorkEntity>()
            val docsArray = mObj.optJSONArray("documentWorks") ?: JSONArray()
            for (k in 0 until docsArray.length()) {
                val wObj = docsArray.optJSONObject(k) ?: continue
                val day = wObj.optInt("dayOfMonth", 1).coerceIn(1, totalDays)
                val count = wObj.optInt("documentCount", 0)
                if (count <= 0) continue
                docsList.add(
                    DocumentWorkEntity(
                        monthId = 0,
                        dayOfMonth = day,
                        documentCount = count,
                        ratePerDocument = wObj.optDouble("ratePerDocument", settings.documentWorkRate)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: settings.documentWorkRate,
                        remarks = wObj.optString("remarks", "")
                    )
                )
            }
            monthsWithData.add(Triple(monthEntity, workedDuties, docsList))
        }

        val payload = BackupPayload(settings = settings, monthsWithData = monthsWithData)
        val createdMillis = root.optLong("exportedAtMillis", 0L)
        val createdDisplay = root.optString("created_at", "").trim().ifEmpty {
            if (createdMillis > 0L) DutyCalculations.formatTimestampDisplay(createdMillis) else "Unknown"
        }
        val backupVersion = root.optInt(
            "backup_version",
            root.optInt("schemaVersion", 1)
        )
        val totalWorkEntries = monthsWithData.sumOf { it.second.size }

        return BackupPreview(
            appName = appNameField.ifEmpty { FULL_APP_NAME },
            applicationId = appId.ifEmpty { FULL_APP_BACKUP_ID },
            backupVersion = backupVersion,
            createdAtMillis = createdMillis,
            createdAtDisplay = createdDisplay,
            monthCount = monthsWithData.size,
            workEntryCount = totalWorkEntries,
            payload = payload
        )
    }

    fun parseBackup(rawJson: String): BackupPayload = inspectBackup(rawJson).payload
}
