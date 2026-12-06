package com.soumajit.dutylite.data

import com.soumajit.dutylite.domain.LiteCalculations
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class LiteBackupPayload(
    val profile: LiteProfileEntity,
    val monthsWithEntries: List<Pair<LiteMonthEntity, List<LiteWorkEntryEntity>>>
)

data class LiteBackupPreview(
    val appName: String,
    val applicationId: String,
    val backupVersion: Int,
    val createdAtMillis: Long,
    val createdAtDisplay: String,
    val monthCount: Int,
    val workEntryCount: Int,
    val payload: LiteBackupPayload
)

object LiteBackupManager {
    const val LITE_APP_BACKUP_ID = "com.soumajit.dutylite"
    const val FULL_APP_BACKUP_ID = "com.soumajit.yourdutylist"
    const val LITE_APP_NAME = "Duty Lite"
    const val BACKUP_VERSION = 1

    fun serializeBackup(
        profile: LiteProfileEntity,
        months: List<LiteMonthEntity>,
        entries: List<LiteWorkEntryEntity>
    ): String {
        val nowMillis = System.currentTimeMillis()
        val createdAtDisplay = LiteCalculations.formatTimestampDisplay(nowMillis)
        val entriesByMonth = entries.groupBy { it.monthId }
        val summaryByMonthId = LiteCalculations.calculateSummaries(months, entries)
            .associateBy { it.month.id }

        val root = JSONObject().apply {
            put("application_id", LITE_APP_BACKUP_ID)
            put("app", LITE_APP_NAME)
            put("backup_version", BACKUP_VERSION)
            put("created_at", createdAtDisplay)
            put("exportedAtMillis", nowMillis)
            put("profile", JSONObject().apply {
                put("fullName", profile.fullName)
                put("mobileNumber", profile.mobileNumber)
                put("dailyWage", profile.dailyWage)
                put("isRegistered", profile.isRegistered)
            })
            put("months", JSONArray().apply {
                months.sortedWith(compareBy<LiteMonthEntity> { it.year }.thenBy { it.month }).forEach { m ->
                    val summary = summaryByMonthId[m.id]
                    val sortedEntries = entriesByMonth[m.id].orEmpty()
                        .sortedWith(compareBy<LiteWorkEntryEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })
                    put(JSONObject().apply {
                        put("year", m.year)
                        put("month", m.month)
                        put("monthName", LiteCalculations.monthName(m.month))
                        put("dailyWageRate", m.dailyWageRate)
                        put("advanceReceived", m.advanceReceived)
                        if (m.openingPreviousDue != null) {
                            put("openingPreviousDue", m.openingPreviousDue)
                        }
                        put("createdAt", m.createdAt)
                        if (summary != null) {
                            put("financialSummary", JSONObject().apply {
                                put("totalWorkEntries", summary.totalWorkEntries)
                                put("workingEarnings", summary.workingEarnings)
                                put("totalExpenses", summary.totalExpenses)
                                put("monthlyTotal", summary.monthlyTotal)
                                put("advanceReceived", summary.advanceReceived)
                                put("previousMonthDue", summary.previousMonthDue)
                                put("currentMonthDue", summary.currentMonthDue)
                                put("totalOutstandingAmount", summary.totalOutstandingAmount)
                            })
                        }
                        put("entries", JSONArray().apply {
                            sortedEntries.forEachIndexed { idx, e ->
                                put(JSONObject().apply {
                                    put("serialNo", idx + 1)
                                    put("date", LiteCalculations.formatDate(m.year, m.month, e.dayOfMonth))
                                    put("dayOfMonth", e.dayOfMonth)
                                    put("place", e.place)
                                    put("autoToto", e.autoToto)
                                    put("metro", e.metro)
                                    put("train", e.train)
                                    put("bus", e.bus)
                                    put("lunch", e.lunch)
                                    put("other", e.other)
                                    put("dailyWage", e.dailyWage)
                                    put("createdAt", e.createdAt)
                                })
                            }
                        })
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun inspectBackup(rawJson: String): LiteBackupPreview {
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

        if (appId == FULL_APP_BACKUP_ID || appNameField.equals("Your Duty List", ignoreCase = true)) {
            throw IllegalArgumentException(
                "This backup belongs to Your Duty List (Full Version) and cannot be restored into Duty Lite."
            )
        }
        if (appId != LITE_APP_BACKUP_ID) {
            throw IllegalArgumentException("This file is not a valid Duty Lite backup.")
        }

        val profileObj = root.optJSONObject("profile")
            ?: throw IllegalArgumentException("Backup file is missing profile information.")

        val profile = LiteProfileEntity(
            id = 1,
            fullName = profileObj.optString("fullName", ""),
            mobileNumber = profileObj.optString("mobileNumber", ""),
            dailyWage = profileObj.optDouble("dailyWage", 700.0)
                .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 700.0,
            isRegistered = profileObj.optBoolean("isRegistered", true)
        )

        val monthsArray = root.optJSONArray("months") ?: JSONArray()
        val monthsWithEntries = mutableListOf<Pair<LiteMonthEntity, List<LiteWorkEntryEntity>>>()
        val seenMonths = mutableSetOf<Pair<Int, Int>>()

        for (i in 0 until monthsArray.length()) {
            val mObj = monthsArray.optJSONObject(i)
                ?: throw IllegalArgumentException("Backup contains an invalid monthly record.")
            if (!mObj.has("year") || !mObj.has("month")) {
                throw IllegalArgumentException("Backup contains a monthly record missing year or month.")
            }
            val year = mObj.getInt("year")
            val month = mObj.getInt("month")
            if (month !in 1..12 || year !in 1970..2100) continue
            if (!seenMonths.add(year to month)) continue

            val totalDays = LiteCalculations.daysInMonth(year, month)
            val monthWage = mObj.optDouble("dailyWageRate", profile.dailyWage)
                .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: profile.dailyWage
            val openingDue = if (mObj.has("openingPreviousDue") && !mObj.isNull("openingPreviousDue")) {
                mObj.optDouble("openingPreviousDue").takeIf { it.isFinite() }
            } else {
                null
            }
            val monthEntity = LiteMonthEntity(
                year = year,
                month = month,
                dailyWageRate = monthWage,
                advanceReceived = mObj.optDouble("advanceReceived", 0.0)
                    .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                openingPreviousDue = openingDue,
                createdAt = mObj.optLong("createdAt", System.currentTimeMillis())
            )

            val entriesList = mutableListOf<LiteWorkEntryEntity>()
            val countPerDay = mutableMapOf<Int, Int>()
            val entriesArray = mObj.optJSONArray("entries") ?: JSONArray()
            for (j in 0 until entriesArray.length()) {
                val eObj = entriesArray.optJSONObject(j) ?: continue
                if (!eObj.has("dayOfMonth")) continue
                val day = eObj.getInt("dayOfMonth")
                if (day !in 1..totalDays) continue
                val currentCount = countPerDay[day] ?: 0
                if (currentCount >= LiteRepository.MAX_ENTRIES_PER_DATE) continue
                countPerDay[day] = currentCount + 1

                entriesList.add(
                    LiteWorkEntryEntity(
                        monthId = 0L,
                        dayOfMonth = day,
                        place = eObj.optString("place", ""),
                        autoToto = eObj.optDouble("autoToto", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        metro = eObj.optDouble("metro", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        train = eObj.optDouble("train", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        bus = eObj.optDouble("bus", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        lunch = eObj.optDouble("lunch", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        other = eObj.optDouble("other", 0.0)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                        dailyWage = eObj.optDouble("dailyWage", monthWage)
                            .takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: monthWage,
                        createdAt = eObj.optLong("createdAt", j.toLong() + 1L)
                    )
                )
            }
            monthsWithEntries.add(monthEntity to entriesList)
        }

        val payload = LiteBackupPayload(profile = profile, monthsWithEntries = monthsWithEntries)
        val createdMillis = root.optLong("exportedAtMillis", 0L)
        val createdDisplay = root.optString("created_at", "").trim().ifEmpty {
            if (createdMillis > 0L) LiteCalculations.formatTimestampDisplay(createdMillis) else "Unknown"
        }
        val version = root.optInt("backup_version", BACKUP_VERSION)
        val entryCount = monthsWithEntries.sumOf { it.second.size }

        return LiteBackupPreview(
            appName = appNameField.ifEmpty { LITE_APP_NAME },
            applicationId = appId,
            backupVersion = version,
            createdAtMillis = createdMillis,
            createdAtDisplay = createdDisplay,
            monthCount = monthsWithEntries.size,
            workEntryCount = entryCount,
            payload = payload
        )
    }

    fun parseBackup(rawJson: String): LiteBackupPayload = inspectBackup(rawJson).payload
}
