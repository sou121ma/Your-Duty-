package com.soumajit.dutylite.data

import android.content.Context
import android.net.Uri
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.pdf.LitePdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

sealed class LiteCreateMonthResult {
    data class Success(val monthId: Long) : LiteCreateMonthResult()
    data object DuplicateMonth : LiteCreateMonthResult()
}

sealed class LiteSaveWorkResult {
    data object Success : LiteSaveWorkResult()
    data object MaxEntriesForDateReached : LiteSaveWorkResult()
}

data class LitePdfReportItem(
    val file: File,
    val year: Int,
    val monthNumber: Int,
    val monthName: String,
    val lastModifiedMillis: Long,
    val sizeBytes: Long
) {
    val monthYearLabel: String get() = "$monthName $year"
}

class LiteRepository(
    private val context: Context,
    private val dao: LiteDao,
    private val pdfGenerator: LitePdfGenerator = LitePdfGenerator()
) {
    companion object {
        const val MAX_ENTRIES_PER_DATE = 2
    }

    val profileFlow: Flow<LiteProfileEntity> = dao.observeProfile().map { it ?: LiteProfileEntity() }
    val monthsFlow: Flow<List<LiteMonthEntity>> = dao.observeMonthsChronological()
    val allEntriesFlow: Flow<List<LiteWorkEntryEntity>> = dao.observeAllEntries()

    fun observeEntriesForMonth(monthId: Long): Flow<List<LiteWorkEntryEntity>> =
        dao.observeEntriesForMonth(monthId)

    fun reportsRootDir(): File = File(File(context.filesDir, "Duty Lite"), "Reports").apply { mkdirs() }

    private fun pdfFileForMonth(year: Int, month: Int): File {
        val monthName = LiteCalculations.monthName(month)
        val dir = File(File(reportsRootDir(), year.toString()), monthName).apply { mkdirs() }
        return File(dir, "$monthName $year Duty Lite Report.pdf")
    }

    suspend fun saveProfile(fullName: String, mobileNumber: String, dailyWage: Double) {
        dao.upsertProfile(
            LiteProfileEntity(
                id = 1,
                fullName = fullName.trim(),
                mobileNumber = mobileNumber.trim(),
                dailyWage = dailyWage.coerceAtLeast(0.0),
                isRegistered = true
            )
        )
    }

    suspend fun createEmptyMonth(year: Int, month: Int): LiteCreateMonthResult {
        val existing = dao.getMonthByYearAndMonth(year, month)
        if (existing != null) return LiteCreateMonthResult.DuplicateMonth
        val profile = dao.getProfileOnce() ?: LiteProfileEntity()
        val id = dao.insertMonth(
            LiteMonthEntity(
                year = year,
                month = month,
                dailyWageRate = profile.dailyWage
            )
        )
        return LiteCreateMonthResult.Success(id)
    }

    /**
     * Deletes the month and its work entries from Room.
     * Does NOT delete any previously generated PDF files.
     */
    suspend fun deleteMonth(month: LiteMonthEntity) {
        dao.deleteMonth(month)
    }

    suspend fun saveWorkEntry(entry: LiteWorkEntryEntity): LiteSaveWorkResult {
        val isEditing = entry.id > 0L
        val countOnDate = dao.countEntriesForDate(
            monthId = entry.monthId,
            dayOfMonth = entry.dayOfMonth,
            excludeId = if (isEditing) entry.id else -1L
        )
        if (countOnDate >= MAX_ENTRIES_PER_DATE) {
            return LiteSaveWorkResult.MaxEntriesForDateReached
        }

        val profile = dao.getProfileOnce() ?: LiteProfileEntity()
        val month = dao.getMonthByIdOnce(entry.monthId)
        val applicableWage = month?.dailyWageRate ?: profile.dailyWage

        if (isEditing) {
            val existing = dao.getEntryById(entry.id)
            dao.updateEntry(
                entry.copy(
                    dailyWage = existing?.dailyWage ?: applicableWage,
                    createdAt = existing?.createdAt ?: entry.createdAt
                )
            )
        } else {
            dao.insertEntry(
                entry.copy(
                    id = 0L,
                    dailyWage = applicableWage,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        return LiteSaveWorkResult.Success
    }

    suspend fun deleteWorkEntry(entryId: Long) {
        dao.deleteEntryById(entryId)
    }

    suspend fun updateAdvance(monthId: Long, advance: Double) {
        val month = dao.getMonthByIdOnce(monthId) ?: return
        dao.updateMonth(month.copy(advanceReceived = advance.coerceAtLeast(0.0)))
    }

    suspend fun generatePdfForMonth(monthId: Long): File = withContext(Dispatchers.IO) {
        val profile = dao.getProfileOnce() ?: LiteProfileEntity()
        val allMonths = dao.getAllMonthsOnce()
        val allEntries = dao.getAllEntriesOnce()
        val summaries = LiteCalculations.calculateSummaries(allMonths, allEntries)
        val summary = summaries.firstOrNull { it.month.id == monthId }
            ?: throw IllegalStateException("Selected month not found.")

        val monthEntries = allEntries
            .filter { it.monthId == monthId }
            .sortedWith(compareBy<LiteWorkEntryEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })

        val outFile = pdfFileForMonth(summary.month.year, summary.month.month)
        pdfGenerator.generateReport(outFile, profile, summary, monthEntries)
    }

    suspend fun listSavedPdfs(): List<LitePdfReportItem> = withContext(Dispatchers.IO) {
        val root = reportsRootDir()
        if (!root.exists()) return@withContext emptyList()
        val monthNames = LiteCalculations.allMonths()
        val items = mutableListOf<LitePdfReportItem>()
        root.listFiles()?.filter { it.isDirectory }?.forEach { yearDir ->
            val year = yearDir.name.toIntOrNull() ?: return@forEach
            yearDir.listFiles()?.filter { it.isDirectory }?.forEach { monthDir ->
                val monthName = monthDir.name
                val monthNum = (monthNames.indexOfFirst { it.equals(monthName, ignoreCase = true) } + 1)
                    .takeIf { it > 0 } ?: 1
                monthDir.listFiles()
                    ?.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
                    ?.forEach { pdf ->
                        items.add(
                            LitePdfReportItem(
                                file = pdf,
                                year = year,
                                monthNumber = monthNum,
                                monthName = monthName,
                                lastModifiedMillis = pdf.lastModified(),
                                sizeBytes = pdf.length()
                            )
                        )
                    }
            }
        }
        items.sortedWith(
            compareByDescending<LitePdfReportItem> { it.year }
                .thenByDescending { it.monthNumber }
                .thenByDescending { it.lastModifiedMillis }
        )
    }

    suspend fun deletePdfFile(file: File): Boolean = withContext(Dispatchers.IO) {
        file.exists() && file.delete()
    }

    suspend fun copyPdfToUri(source: File, targetUri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            source.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("Unable to save PDF to selected location.")
    }

    fun backupsRootDir(): File = File(File(context.filesDir, "Duty Lite"), "Backups").apply { mkdirs() }

    private val prefs by lazy {
        context.getSharedPreferences("duty_lite_prefs", Context.MODE_PRIVATE)
    }

    fun getLastBackupDate(): String? = prefs.getString("last_backup_date", null)

    private fun saveLastBackupDate(dateDisplay: String) {
        prefs.edit().putString("last_backup_date", dateDisplay).apply()
    }

    /**
     * Safely clears ONLY temporary application cache directories (cacheDir and externalCacheDir).
     * Never deletes Room database files, user profile, daily wage settings, monthly records,
     * saved PDF reports, or JSON backups.
     */
    suspend fun clearTemporaryCache(): Long = withContext(Dispatchers.IO) {
        var bytesCleared = 0L
        fun clearDirContents(dir: File?) {
            if (dir == null || !dir.exists() || !dir.isDirectory) return
            dir.listFiles()?.forEach { child ->
                bytesCleared += deleteRecursivelyCountingBytes(child)
            }
        }
        clearDirContents(context.cacheDir)
        clearDirContents(context.externalCacheDir)
        bytesCleared
    }

    private fun deleteRecursivelyCountingBytes(target: File): Long {
        var cleared = 0L
        if (target.isDirectory) {
            target.listFiles()?.forEach { child ->
                cleared += deleteRecursivelyCountingBytes(child)
            }
        } else {
            cleared += target.length()
        }
        target.delete()
        return cleared
    }

    suspend fun exportBackupToUri(targetUri: Uri): File = withContext(Dispatchers.IO) {
        val profile = dao.getProfileOnce() ?: LiteProfileEntity()
        val months = dao.getAllMonthsOnce()
        val entries = dao.getAllEntriesOnce()
        val json = LiteBackupManager.serializeBackup(profile, months, entries)

        val localFile = File(
            backupsRootDir(),
            "DutyLite_Backup_${LiteCalculations.formatTodayIso()}.json"
        )
        localFile.writeText(json)

        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Unable to write JSON backup file.")

        saveLastBackupDate(LiteCalculations.formatTimestampDisplay(System.currentTimeMillis()))
        localFile
    }

    suspend fun inspectBackupFromUri(sourceUri: Uri): LiteBackupPreview = withContext(Dispatchers.IO) {
        val rawJson = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to read the selected backup file.")
        LiteBackupManager.inspectBackup(rawJson)
    }

    suspend fun confirmRestoreBackup(payload: LiteBackupPayload): Int = withContext(Dispatchers.IO) {
        dao.replaceAllDataForRestore(payload.profile, payload.monthsWithEntries)
        dao.getAllMonthsOnce().size
    }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Int = withContext(Dispatchers.IO) {
        val preview = inspectBackupFromUri(sourceUri)
        confirmRestoreBackup(preview.payload)
    }
}
