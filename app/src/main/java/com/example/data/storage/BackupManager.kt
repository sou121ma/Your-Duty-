package com.example.data.storage

import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.domain.DutyCalculations
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: AppSettingsEntity,
    val monthsWithData: List<Triple<MonthlyRecordEntity, List<DailyDutyEntity>, List<DocumentWorkEntity>>>
)

object BackupManager {
    private const val BACKUP_SCHEMA_VERSION = 3

    fun serializeBackup(
        settings: AppSettingsEntity,
        months: List<MonthlyRecordEntity>,
        duties: List<DailyDutyEntity>,
        documentWorks: List<DocumentWorkEntity>
    ): String {
        val dutiesByMonth = duties.filter { it.isWorked }.groupBy { it.monthId }
        val docsByMonth = documentWorks.groupBy { it.monthId }

        val root = JSONObject().apply {
            put("app", "Your Duty List")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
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
                    put(JSONObject().apply {
                        put("year", m.year)
                        put("month", m.month)
                        put("totalDaysInMonth", m.totalDaysInMonth)
                        put("dailyWageRate", m.dailyWageRate)
                        put("advanceReceived", m.advanceReceived)
                        if (m.openingPreviousDue != null) {
                            put("openingPreviousDue", m.openingPreviousDue)
                        }
                        put("createdAt", m.createdAt)
                        put("duties", JSONArray().apply {
                            dutiesByMonth[m.id].orEmpty()
                                .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })
                                .forEach { d ->
                                    put(JSONObject().apply {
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

    fun parseBackup(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        if (root.optString("app") != "Your Duty List") {
            throw IllegalArgumentException("This file is not a valid Your Duty List backup.")
        }
        val settingsObj = root.getJSONObject("settings")
        val settings = AppSettingsEntity(
            id = 1,
            fullName = settingsObj.optString("fullName", ""),
            mobileNumber = settingsObj.optString("mobileNumber", ""),
            isOnboarded = settingsObj.optBoolean("isOnboarded", true),
            dailyWorkingRate = settingsObj.optDouble("dailyWorkingRate", 700.0).coerceAtLeast(0.0),
            documentWorkRate = settingsObj.optDouble("documentWorkRate", 30.0).coerceAtLeast(0.0),
            currencySymbol = settingsObj.optString("currencySymbol", "₹").ifBlank { "₹" },
            pdfIncludeUnworkedDays = settingsObj.optBoolean("pdfIncludeUnworkedDays", true),
            pdfIncludeRemarks = settingsObj.optBoolean("pdfIncludeRemarks", true),
            pdfIncludeFooterCredit = settingsObj.optBoolean("pdfIncludeFooterCredit", true)
        )

        val monthsArray = root.optJSONArray("months") ?: JSONArray()
        val monthsWithData = mutableListOf<Triple<MonthlyRecordEntity, List<DailyDutyEntity>, List<DocumentWorkEntity>>>()
        val seenKeys = mutableSetOf<Pair<Int, Int>>()

        for (i in 0 until monthsArray.length()) {
            val mObj = monthsArray.getJSONObject(i)
            val year = mObj.getInt("year")
            val month = mObj.getInt("month")
            if (month !in 1..12 || year !in 1970..2100) continue
            if (!seenKeys.add(year to month)) continue

            val totalDays = DutyCalculations.daysInMonth(year, month)
            val openingDue = if (mObj.has("openingPreviousDue") && !mObj.isNull("openingPreviousDue")) {
                mObj.getDouble("openingPreviousDue")
            } else {
                null
            }
            val monthDailyWageRate = mObj.optDouble("dailyWageRate", settings.dailyWorkingRate).coerceAtLeast(0.0)
            val monthEntity = MonthlyRecordEntity(
                year = year,
                month = month,
                totalDaysInMonth = totalDays,
                dailyWageRate = monthDailyWageRate,
                advanceReceived = mObj.optDouble("advanceReceived", 0.0).coerceAtLeast(0.0),
                openingPreviousDue = openingDue,
                createdAt = mObj.optLong("createdAt", System.currentTimeMillis())
            )

            // Preserve multiple worked entries per date (up to 2 per date)
            val countPerDay = mutableMapOf<Int, Int>()
            val workedDuties = mutableListOf<DailyDutyEntity>()
            val dutiesArray = mObj.optJSONArray("duties") ?: JSONArray()
            for (j in 0 until dutiesArray.length()) {
                val dObj = dutiesArray.getJSONObject(j)
                val day = dObj.getInt("dayOfMonth")
                if (day !in 1..totalDays) continue
                val isWorked = dObj.optBoolean("isWorked", true)
                if (!isWorked) continue
                val currentCount = countPerDay[day] ?: 0
                if (currentCount >= 2) continue
                countPerDay[day] = currentCount + 1

                val entryWage = if (dObj.has("dailyWage") && !dObj.isNull("dailyWage")) {
                    dObj.getDouble("dailyWage").coerceAtLeast(0.0)
                } else {
                    monthDailyWageRate
                }
                workedDuties.add(
                    DailyDutyEntity(
                        monthId = 0,
                        dayOfMonth = day,
                        isWorked = true,
                        place = dObj.optString("place", ""),
                        autoTotoExpense = dObj.optDouble("autoTotoExpense", 0.0).coerceAtLeast(0.0),
                        metroExpense = dObj.optDouble("metroExpense", 0.0).coerceAtLeast(0.0),
                        trainExpense = dObj.optDouble("trainExpense", 0.0).coerceAtLeast(0.0),
                        busExpense = dObj.optDouble("busExpense", 0.0).coerceAtLeast(0.0),
                        lunchExpense = dObj.optDouble("lunchExpense", 0.0).coerceAtLeast(0.0),
                        otherExpense = dObj.optDouble("otherExpense", 0.0).coerceAtLeast(0.0),
                        remarks = dObj.optString("remarks", ""),
                        dailyWage = entryWage,
                        createdAt = dObj.optLong("createdAt", j.toLong() + 1L)
                    )
                )
            }

            val docsList = mutableListOf<DocumentWorkEntity>()
            val docsArray = mObj.optJSONArray("documentWorks") ?: JSONArray()
            for (k in 0 until docsArray.length()) {
                val wObj = docsArray.getJSONObject(k)
                val day = wObj.optInt("dayOfMonth", 1).coerceIn(1, totalDays)
                val count = wObj.optInt("documentCount", 0)
                if (count <= 0) continue
                docsList.add(
                    DocumentWorkEntity(
                        monthId = 0,
                        dayOfMonth = day,
                        documentCount = count,
                        ratePerDocument = wObj.optDouble("ratePerDocument", settings.documentWorkRate).coerceAtLeast(0.0),
                        remarks = wObj.optString("remarks", "")
                    )
                )
            }
            monthsWithData.add(Triple(monthEntity, workedDuties, docsList))
        }

        return BackupPayload(settings = settings, monthsWithData = monthsWithData)
    }
}
