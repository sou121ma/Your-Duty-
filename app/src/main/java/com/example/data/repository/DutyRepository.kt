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
import com.example.domain.MonthlyFinancialSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

sealed class CreateMonthResult {
    data class Success(val monthId: Long) : CreateMonthResult()
    data object DuplicateMonth : CreateMonthResult()
}

class DutyRepository(
    private val context: Context,
    private val dao: DutyDao,
    val folderManager: LocalFolderManager = LocalFolderManager(context),
    private val pdfGenerator: MonthlyPdfGenerator = MonthlyPdfGenerator()
) {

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
        val monthId = dao.createMonthWithDays(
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

    suspend fun deleteMonth(month: MonthlyRecordEntity) {
        dao.deleteMonth(month)
    }

    suspend fun getDutyForDay(monthId: Long, dayOfMonth: Int): DailyDutyEntity? {
        return dao.getDutyForDay(monthId, dayOfMonth)
    }

    suspend fun saveWorkedDay(duty: DailyDutyEntity) {
        val existing = dao.getDutyForDay(duty.monthId, duty.dayOfMonth)
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val month = dao.getMonthByIdOnce(duty.monthId)
        val resolvedWage = when {
            duty.dailyWage != null -> duty.dailyWage
            existing != null && existing.isWorked && existing.dailyWage != null -> existing.dailyWage
            existing != null && existing.isWorked -> month?.dailyWageRate ?: settings.dailyWorkingRate
            else -> settings.dailyWorkingRate
        }
        val entityToSave = if (existing != null) {
            duty.copy(id = existing.id, isWorked = true, dailyWage = resolvedWage)
        } else {
            duty.copy(isWorked = true, dailyWage = resolvedWage)
        }
        dao.upsertDuty(entityToSave)
        withContext(Dispatchers.IO) { syncMonthSnapshot(duty.monthId) }
    }

    suspend fun clearWorkedDay(monthId: Long, dayOfMonth: Int) {
        val existing = dao.getDutyForDay(monthId, dayOfMonth) ?: return
        dao.upsertDuty(
            DailyDutyEntity(
                id = existing.id,
                monthId = monthId,
                dayOfMonth = dayOfMonth,
                isWorked = false,
                dailyWage = null
            )
        )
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

        val monthDuties = allDuties.filter { it.monthId == monthId }.sortedBy { it.dayOfMonth }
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

    suspend fun copyFileToUri(sourceFile: File, targetUri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            sourceFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("Unable to open destination file for saving.")
    }

    suspend fun exportBackupToUri(targetUri: Uri): File = withContext(Dispatchers.IO) {
        val json = buildBackupJson()
        // Also keep a timestamped local copy in Your Duty List/Backups
        val localFile = File(
            folderManager.backupsDirectory(),
            "YourDutyList_Backup_${DutyCalculations.formatTodayDdMmYyyy()}.json"
        )
        localFile.writeText(json)

        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Unable to write backup file.")
        localFile
    }

    suspend fun createLocalBackupFile(): File = withContext(Dispatchers.IO) {
        val json = buildBackupJson()
        val localFile = File(
            folderManager.backupsDirectory(),
            "YourDutyList_Backup_${DutyCalculations.formatTodayDdMmYyyy()}.json"
        )
        localFile.writeText(json)
        localFile
    }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Int = withContext(Dispatchers.IO) {
        val rawJson = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to read the selected backup file.")

        val payload = BackupManager.parseBackup(rawJson)
        dao.replaceAllDataForRestore(payload.settings, payload.monthsWithData)

        // Rebuild local folder snapshots for all restored months
        val restoredMonths = dao.getAllMonthsOnce()
        restoredMonths.forEach { m -> syncMonthSnapshot(m.id) }
        restoredMonths.size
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
                duties = allDuties.filter { it.monthId == monthId }.sortedBy { it.dayOfMonth },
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
