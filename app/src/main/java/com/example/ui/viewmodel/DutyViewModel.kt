package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import com.example.data.repository.CreateMonthResult
import com.example.data.repository.DutyRepository
import com.example.data.storage.SavedPdfReport
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class DutyAppUiState(
    val isLoaded: Boolean = false,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val monthlySummaries: List<MonthlyFinancialSummary> = emptyList(),
    val allDutiesByMonth: Map<Long, List<DailyDutyEntity>> = emptyMap(),
    val allDocsByMonth: Map<Long, List<DocumentWorkEntity>> = emptyMap(),
    val savedPdfs: List<SavedPdfReport> = emptyList()
) {
    val currentCalendarTriple: Triple<Int, Int, Int>
        get() = DutyCalculations.todayTriple()

    val currentMonthSummary: MonthlyFinancialSummary?
        get() {
            val (year, month, _) = currentCalendarTriple
            return monthlySummaries.firstOrNull { it.month.year == year && it.month.month == month }
        }

    val latestSummary: MonthlyFinancialSummary?
        get() = monthlySummaries.lastOrNull()

    fun summaryForMonth(monthId: Long): MonthlyFinancialSummary? =
        monthlySummaries.firstOrNull { it.month.id == monthId }

    fun dutiesForMonth(monthId: Long): List<DailyDutyEntity> =
        allDutiesByMonth[monthId].orEmpty()
            .filter { it.isWorked }
            .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })

    fun docsForMonth(monthId: Long): List<DocumentWorkEntity> =
        allDocsByMonth[monthId].orEmpty().sortedBy { it.dayOfMonth }

    fun hasMonth(year: Int, month: Int): Boolean =
        monthlySummaries.any { it.month.year == year && it.month.month == month }
}

data class GeneratedPdfEvent(
    val file: File,
    val monthLabel: String,
    val folderPathLabel: String
)

class DutyViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    val repository = DutyRepository(application, database.dutyDao())

    private val _savedPdfs = MutableStateFlow<List<SavedPdfReport>>(emptyList())
    private val _generatedPdfEvent = MutableStateFlow<GeneratedPdfEvent?>(null)
    val generatedPdfEvent: StateFlow<GeneratedPdfEvent?> = _generatedPdfEvent.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lastBackupDate = MutableStateFlow<String?>(repository.getLastBackupDate())
    val lastBackupDate: StateFlow<String?> = _lastBackupDate.asStateFlow()

    private val _pendingRestorePreview = MutableStateFlow<com.example.data.storage.BackupPreview?>(null)
    val pendingRestorePreview: StateFlow<com.example.data.storage.BackupPreview?> =
        _pendingRestorePreview.asStateFlow()

    private val _exportedBackupFile = MutableStateFlow<File?>(null)
    val exportedBackupFile: StateFlow<File?> = _exportedBackupFile.asStateFlow()

    val uiState: StateFlow<DutyAppUiState> = combine(
        repository.settingsFlow,
        repository.monthsFlow,
        repository.allDutiesFlow,
        repository.allDocumentWorksFlow,
        _savedPdfs
    ) { settings, months, duties, docs, pdfs ->
        val summaries = DutyCalculations.calculateAllSummaries(
            months = months,
            allDuties = duties,
            allDocumentWorks = docs,
            settings = settings
        )
        DutyAppUiState(
            isLoaded = true,
            settings = settings,
            monthlySummaries = summaries,
            allDutiesByMonth = duties.groupBy { it.monthId },
            allDocsByMonth = docs.groupBy { it.monthId },
            savedPdfs = pdfs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DutyAppUiState()
    )

    init {
        refreshSavedPdfs()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(message: String) {
        _statusMessage.value = message
    }

    fun dismissGeneratedPdfEvent() {
        _generatedPdfEvent.value = null
    }

    fun dismissRestorePreview() {
        _pendingRestorePreview.value = null
    }

    fun dismissExportedBackup() {
        _exportedBackupFile.value = null
    }

    fun refreshSavedPdfs() {
        viewModelScope.launch {
            _savedPdfs.value = repository.listSavedPdfs()
        }
    }

    fun completeOnboarding(fullName: String, mobileNumber: String, dailyWorkingRate: Double) {
        viewModelScope.launch {
            repository.saveUserProfile(
                fullName = fullName,
                mobileNumber = mobileNumber,
                dailyWorkingRate = dailyWorkingRate,
                markOnboarded = true
            )
        }
    }

    fun updateSettings(updated: AppSettingsEntity, confirmationMessage: String = "Settings saved.") {
        viewModelScope.launch {
            repository.updateSettings(updated)
            _statusMessage.value = confirmationMessage
        }
    }

    fun updateDailyWageFutureOnly(newRate: Double, documentWorkRate: Double, currencySymbol: String) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(
                current.copy(
                    dailyWorkingRate = newRate.coerceAtLeast(0.0),
                    documentWorkRate = documentWorkRate.coerceAtLeast(0.0),
                    currencySymbol = currencySymbol.trim().ifBlank { "₹" }
                )
            )
            _statusMessage.value = "Daily wages updated to ${DutyCalculations.formatCurrency(newRate, currencySymbol)} for future entries."
        }
    }

    fun updateDailyWageForEntireMonth(
        monthId: Long,
        newRate: Double,
        documentWorkRate: Double,
        currencySymbol: String
    ) {
        viewModelScope.launch {
            val current = uiState.value.settings
            val sym = currencySymbol.trim().ifBlank { "₹" }
            repository.updateSettings(
                current.copy(
                    dailyWorkingRate = newRate.coerceAtLeast(0.0),
                    documentWorkRate = documentWorkRate.coerceAtLeast(0.0),
                    currencySymbol = sym
                )
            )
            repository.updateDailyWageForEntireMonth(monthId, newRate)
            val target = uiState.value.summaryForMonth(monthId)?.month
            val monthLabel = target?.let { "${DutyCalculations.monthName(it.month)} ${it.year}" } ?: "selected month"
            _statusMessage.value = "Daily wages updated to ${DutyCalculations.formatCurrency(newRate, sym)} for $monthLabel."
        }
    }

    fun createNewMonth(year: Int, month: Int, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.createMonth(year, month)) {
                is CreateMonthResult.Success -> {
                    _statusMessage.value = "${DutyCalculations.monthName(month)} $year created."
                    onCreated(result.monthId)
                }
                CreateMonthResult.DuplicateMonth -> {
                    _statusMessage.value = "${DutyCalculations.monthName(month)} $year already exists."
                }
            }
        }
    }

    fun deleteMonth(month: MonthlyRecordEntity) {
        viewModelScope.launch {
            repository.deleteMonth(month)
            _statusMessage.value = "${DutyCalculations.monthName(month.month)} ${month.year} deleted."
        }
    }

    fun saveWorkEntry(duty: DailyDutyEntity, onResult: (com.example.data.repository.SaveWorkResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.saveWorkEntry(duty)
            when (result) {
                com.example.data.repository.SaveWorkResult.Success -> {
                    _statusMessage.value = if (duty.id > 0L) "Work entry updated." else "Work entry saved."
                }
                com.example.data.repository.SaveWorkResult.MaxEntriesForDateReached -> {
                    _statusMessage.value = "Maximum 2 work entries are allowed for this date."
                }
            }
            onResult(result)
        }
    }

    fun deleteWorkEntry(monthId: Long, dutyId: Long) {
        viewModelScope.launch {
            repository.deleteWorkEntry(monthId, dutyId)
            _statusMessage.value = "Work entry deleted."
        }
    }

    fun deletePdfReport(file: File) {
        viewModelScope.launch {
            val deleted = repository.deletePdfReport(file)
            refreshSavedPdfs()
            _statusMessage.value = if (deleted) {
                "PDF report deleted."
            } else {
                "Unable to delete PDF report."
            }
        }
    }

    fun updateAdvance(monthId: Long, advance: Double) {
        viewModelScope.launch {
            repository.updateAdvanceReceived(monthId, advance)
            _statusMessage.value = "Advance amount updated."
        }
    }

    fun updateOpeningPreviousDue(monthId: Long, due: Double?) {
        viewModelScope.launch {
            repository.updateOpeningPreviousDue(monthId, due)
            _statusMessage.value = if (due == null) {
                "Previous due set to auto carry-forward."
            } else {
                "Previous due updated."
            }
        }
    }

    fun saveDocumentWork(entry: DocumentWorkEntity) {
        viewModelScope.launch {
            repository.saveDocumentWork(entry)
            _statusMessage.value = "Document work saved."
        }
    }

    fun deleteDocumentWork(entry: DocumentWorkEntity) {
        viewModelScope.launch {
            repository.deleteDocumentWork(entry)
            _statusMessage.value = "Document work removed."
        }
    }

    fun generateMonthlyPdf(monthId: Long) {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            runCatching {
                val summary = uiState.value.summaryForMonth(monthId)
                val file = repository.generatePdfForMonth(monthId)
                val label = summary?.let {
                    "${DutyCalculations.monthName(it.month.month)} ${it.month.year}"
                } ?: file.nameWithoutExtension
                val folderPath = summary?.let {
                    repository.folderManager.relativeFolderLabel(it.month.year, it.month.month)
                } ?: "Your Duty List/Profile/Monthly Records"
                refreshSavedPdfs()
                _generatedPdfEvent.value = GeneratedPdfEvent(
                    file = file,
                    monthLabel = label,
                    folderPathLabel = folderPath
                )
            }.onFailure { err ->
                _statusMessage.value = "PDF generation failed: ${err.message ?: "Unknown error"}"
            }
            _isGeneratingPdf.value = false
        }
    }

    fun savePdfCopyToUri(sourceFile: File, targetUri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.copyFileToUri(sourceFile, targetUri)
                _statusMessage.value = "PDF saved successfully."
            }.onFailure { err ->
                _statusMessage.value = "Failed to save PDF: ${err.message ?: "Unknown error"}"
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            runCatching {
                repository.clearTemporaryCache()
                _statusMessage.value = "Cache cleared successfully!"
            }.onFailure { err ->
                _statusMessage.value = "Failed to clear cache: ${err.message ?: "Unknown error"}"
            }
        }
    }

    fun exportBackupToUri(targetUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val localFile = repository.exportBackupToUri(targetUri)
                _lastBackupDate.value = repository.getLastBackupDate()
                _exportedBackupFile.value = localFile
                _statusMessage.value = "JSON backup saved successfully!"
            }.onFailure { err ->
                _statusMessage.value = "Backup failed: ${err.message ?: "Unknown error"}"
            }
        }
    }

    fun prepareBackupRestoreFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val preview = repository.inspectBackupFromUri(sourceUri)
                _pendingRestorePreview.value = preview
            }.onFailure { err ->
                _pendingRestorePreview.value = null
                _statusMessage.value = err.message ?: "Invalid or corrupted backup file."
            }
        }
    }

    fun confirmBackupRestore() {
        val preview = _pendingRestorePreview.value ?: return
        viewModelScope.launch {
            runCatching {
                repository.confirmRestoreBackup(preview.payload)
                _pendingRestorePreview.value = null
                refreshSavedPdfs()
                _statusMessage.value = "Backup restored successfully!"
            }.onFailure { err ->
                _pendingRestorePreview.value = null
                _statusMessage.value = "Restore failed: ${err.message ?: "Invalid backup file"}"
            }
        }
    }

    fun restoreBackupFromUri(sourceUri: Uri) {
        prepareBackupRestoreFromUri(sourceUri)
    }
}
