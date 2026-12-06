package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.dao.DutyDao
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.data.pdf.MonthlyPdfGenerator
import com.example.data.storage.BackupManager
import com.example.data.storage.LocalFolderManager
import com.example.data.storage.SavedPdfReport
import com.example.domain.DutyCalculations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

sealed class CreateMonthResult {
    data class Success(val monthId: Long) : CreateMonthResult()
    data object DuplicateMonth : CreateMonthResult()
}

sealed class SaveWorkResult {
    data object Success : SaveWorkResult()
    data object MaxEntriesForDateReached : SaveWorkResult()
}

class DutyRepository(
    private val context: Context,
    private val dao: DutyDao,
    val folderManager: LocalFolderManager = LocalFolderManager(context),
    private val pdfGenerator: MonthlyPdfGenerator = MonthlyPdfGenerator()
) {

    companion object {
        const val MAX_WORK_ENTRIES_PER_DATE = 2
    }

    val settingsFlow: Flow<AppSettingsEntity> = dao.observeSettings().map { it ?: AppSettingsEntity() }
    val monthsFlow: Flow<List<MonthlyRecordEntity>> = dao.observeAllMonthsChronological()
    val allDutiesFlow: Flow<List<DailyDutyEntity>> = dao.observeAllDuties()
    val allDocumentWorksFlow: Flow<List<DocumentWorkEntity>> = dao.observeAllDocumentWorks()

    fun observeMonth(monthId: Long): Flow<MonthlyRecordEntity?> = dao.observeMonthById(monthId)
    fun observeDutiesForMonth(monthId: Long): Flow<List<DailyDutyEntity>> = dao.observeDutiesForMonth(monthId)
    fun observeDocumentWorksForMonth(monthId: Long): Flow<List<DocumentWorkEntity>> =
        dao.observeDocumentWorksForMonth(monthId)

    suspend fun saveUserProfile(
        fullName: String,
        mobileNumber: String,
        dailyWorkingRate: Double? = null,
        markOnboarded: Boolean = true
    ) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            current.copy(
                id = 1,
                fullName = fullName.trim(),
                mobileNumber = mobileNumber.trim(),
                dailyWorkingRate = dailyWorkingRate?.coerceAtLeast(0.0) ?: current.dailyWorkingRate,
                isOnboarded = if (markOnboarded) true else current.isOnboarded
            )
        )
    }

    suspend fun updateSettings(updated: AppSettingsEntity) {
        dao.upsertSettings(updated.copy(id = 1))
    }

    suspend fun updateDailyWageFutureOnly(newRate: Double) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(id = 1, dailyWorkingRate = newRate.coerceAtLeast(0.0)))
    }

    suspend fun updateDailyWageForEntireMonth(monthId: Long, newRate: Double) {
        val safeRate = newRate.coerceAtLeast(0.0)
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(id = 1, dailyWorkingRate = safeRate))
        dao.applyDailyWageToEntireMonth(monthId, safeRate)
        withContext(Dispatchers.IO) { syncMonthSnapshot(monthId) }
    }

    suspend fun createMonth(year: Int, month: Int): CreateMonthResult {
        val existing = dao.getMonthByYearAndMonth(year, month)
        if (existing != null) return CreateMonthResult.DuplicateMonth

        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val daysInMonth = DutyCalculations.daysInMonth(year, month)
        val monthId = dao.createEmptyMonth(
            year = year,
            month = month,
            daysInMonth = daysInMonth,
            dailyWageRate = settings.dailyWorkingRate
        )
        withContext(Dispatchers.IO) {
            folderManager.monthDirectory(year, month)
            syncMonthSnapshot(monthId)
        }
        return CreateMonthResult.Success(monthId)
    }

    /**
     * Deletes the monthly record and all its work entries and financial details from Room.
     * Preserves all previously generated PDF reports and other months' records.
     */
    suspend fun deleteMonth(month: MonthlyRecordEntity) {
        dao.deleteMonth(month)
        withContext(Dispatchers.IO) {
            folderManager.deleteMonthSnapshotOnly(month.year, month.month)
        }
    }

    suspend fun saveWorkEntry(duty: DailyDutyEntity): SaveWorkResult {
        val isEditing = duty.id > 0L
        val existingCount = dao.countWorkedEntriesForDate(
            monthId = duty.monthId,
            dayOfMonth = duty.dayOfMonth,
            excludeId = if (isEditing) duty.id else -1L
        )
        if (existingCount >= MAX_WORK_ENTRIES_PER_DATE) {
            return SaveWorkResult.MaxEntriesForDateReached
        }

        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val month = dao.getMonthByIdOnce(duty.monthId)

        if (isEditing) {
            val existing = dao.getDutyById(duty.id)
            val resolvedWage = duty.dailyWage
                ?: existing?.dailyWage
                ?: month?.dailyWageRate
                ?: settings.dailyWorkingRate
            val updatedEntity = duty.copy(
                id = duty.id,
                isWorked = true,
                dailyWage = resolvedWage,
                createdAt = existing?.createdAt ?: duty.createdAt
            )
            dao.updateDuty(updatedEntity)
        } else {
            val resolvedWage = duty.dailyWage ?: month?.dailyWageRate ?: settings.dailyWorkingRate
            val newEntity = duty.copy(
                id = 0L,
                isWorked = true,
                dailyWage = resolvedWage,
                createdAt = System.currentTimeMillis()
            )
            dao.upsertDuty(newEntity)
        }

        withContext(Dispatchers.IO) { syncMonthSnapshot(duty.monthId) }
        return SaveWorkResult.Success
    }

    suspend fun deleteWorkEntry(monthId: Long, dutyId: Long) {
        dao.deleteDutyById(dutyId)
        withContext(Dispatchers.IO) { syncMonthSnapshot(monthId) }
    }

    suspend fun updateAdvanceReceived(monthId: Long, advance: Double) {
        val month = dao.getMonthByIdOnce(monthId) ?: return
        dao.updateMonth(month.copy(advanceReceived = advance.coerceAtLeast(0.0)))
        withContext(Dispatchers.IO) { syncMonthSnapshot(monthId) }
    }

    suspend fun updateOpeningPreviousDue(monthId: Long, openingDue: Double?) {
        val month = dao.getMonthByIdOnce(monthId) ?: return
        dao.updateMonth(month.copy(openingPreviousDue = openingDue))
        withContext(Dispatchers.IO) { syncMonthSnapshot(monthId) }
    }

    suspend fun saveDocumentWork(entry: DocumentWorkEntity) {
        dao.upsertDocumentWork(entry)
        withContext(Dispatchers.IO) { syncMonthSnapshot(entry.monthId) }
    }

    suspend fun deleteDocumentWork(entry: DocumentWorkEntity) {
        dao.deleteDocumentWork(entry)
        withContext(Dispatchers.IO) { syncMonthSnapshot(entry.monthId) }
    }

    suspend fun generatePdfForMonth(monthId: Long): File = withContext(Dispatchers.IO) {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val allMonths = dao.getAllMonthsOnce()
        val allDuties = dao.getAllDutiesOnce()
        val allDocs = dao.getAllDocumentWorksOnce()

        val summaries = DutyCalculations.calculateAllSummaries(allMonths, allDuties, allDocs, settings)
        val summary = summaries.firstOrNull { it.month.id == monthId }
            ?: throw IllegalStateException("Selected month record was not found.")

        val monthDuties = allDuties
            .filter { it.monthId == monthId && it.isWorked }
            .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })
        val monthDocs = allDocs.filter { it.monthId == monthId }.sortedBy { it.dayOfMonth }

        val outputFile = folderManager.pdfFileForMonth(summary.month.year, summary.month.month)
        pdfGenerator.generateMonthlyReport(
            outputFile = outputFile,
            settings = settings,
            summary = summary,
            duties = monthDuties,
            documentWorks = monthDocs
        )
    }

    suspend fun deletePdfReport(file: File): Boolean = withContext(Dispatchers.IO) {
        folderManager.deletePdfFile(file)
    }

    suspend fun copyFileToUri(sourceFile: File, targetUri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            sourceFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("Unable to open destination file for saving.")
    }

    private val prefs by lazy {
        context.getSharedPreferences("your_duty_list_prefs", Context.MODE_PRIVATE)
    }

    fun getLastBackupDate(): String? = prefs.getString("last_backup_date", null)

    private fun saveLastBackupDate(dateDisplay: String) {
        prefs.edit().putString("last_backup_date", dateDisplay).apply()
    }

    /**
     * Safely clears ONLY temporary application cache directories (cacheDir and externalCacheDir).
     * Never deletes Room database files, user profile, monthly records, saved PDF reports,
     * local JSON backups, or application settings.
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
        val json = buildBackupJson()
        val localFile = File(
            folderManager.backupsDirectory(),
            "YourDutyList_Backup_${DutyCalculations.formatTodayIso()}.json"
        )
        localFile.writeText(json)

        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Unable to write backup file.")

        saveLastBackupDate(DutyCalculations.formatTimestampDisplay(System.currentTimeMillis()))
        localFile
    }

    suspend fun inspectBackupFromUri(sourceUri: Uri): com.example.data.storage.BackupPreview =
        withContext(Dispatchers.IO) {
            val rawJson = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Unable to read the selected backup file.")
            BackupManager.inspectBackup(rawJson)
        }

    suspend fun confirmRestoreBackup(payload: com.example.data.storage.BackupPayload): Int =
        withContext(Dispatchers.IO) {
            dao.replaceAllDataForRestore(payload.settings, payload.monthsWithData)
            val restoredMonths = dao.getAllMonthsOnce()
            restoredMonths.forEach { m -> syncMonthSnapshot(m.id) }
            restoredMonths.size
        }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Int = withContext(Dispatchers.IO) {
        val preview = inspectBackupFromUri(sourceUri)
        confirmRestoreBackup(preview.payload)
    }

    suspend fun listSavedPdfs(): List<SavedPdfReport> = withContext(Dispatchers.IO) {
        folderManager.listSavedPdfReports()
    }

    private suspend fun syncMonthSnapshot(monthId: Long) {
        runCatching {
            val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
            val allMonths = dao.getAllMonthsOnce()
            val allDuties = dao.getAllDutiesOnce()
            val allDocs = dao.getAllDocumentWorksOnce()
            val summaries = DutyCalculations.calculateAllSummaries(allMonths, allDuties, allDocs, settings)
            val summary = summaries.firstOrNull { it.month.id == monthId } ?: return
            folderManager.writeMonthSnapshot(
                month = summary.month,
                duties = allDuties
                    .filter { it.monthId == monthId && it.isWorked }
                    .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id }),
                docs = allDocs.filter { it.monthId == monthId }.sortedBy { it.dayOfMonth },
                summary = summary
            )
        }
    }

    private suspend fun buildBackupJson(): String {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val months = dao.getAllMonthsOnce()
        val duties = dao.getAllDutiesOnce()
        val docs = dao.getAllDocumentWorksOnce()
        return BackupManager.serializeBackup(settings, months, duties, docs)
    }
}
