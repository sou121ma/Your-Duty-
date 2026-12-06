package com.soumajit.dutylite.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soumajit.dutylite.data.LiteCreateMonthResult
import com.soumajit.dutylite.data.LiteDatabase
import com.soumajit.dutylite.data.LiteMonthEntity
import com.soumajit.dutylite.data.LitePdfReportItem
import com.soumajit.dutylite.data.LiteProfileEntity
import com.soumajit.dutylite.data.LiteRepository
import com.soumajit.dutylite.data.LiteSaveWorkResult
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.domain.LiteMonthSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class LiteUiState(
    val isLoading: Boolean = true,
    val profile: LiteProfileEntity = LiteProfileEntity(),
    val summaries: List<LiteMonthSummary> = emptyList(),
    val entries: List<LiteWorkEntryEntity> = emptyList(),
    val savedPdfs: List<LitePdfReportItem> = emptyList()
) {
    fun monthExists(year: Int, month: Int): Boolean =
        summaries.any { it.month.year == year && it.month.month == month }

    fun summaryFor(monthId: Long): LiteMonthSummary? =
        summaries.firstOrNull { it.month.id == monthId }

    fun entriesFor(monthId: Long): List<LiteWorkEntryEntity> =
        entries
            .filter { it.monthId == monthId }
            .sortedWith(compareBy<LiteWorkEntryEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })

    val activeSummary: LiteMonthSummary?
        get() {
            val (y, m, _) = LiteCalculations.todayTriple()
            return summaries.firstOrNull { it.month.year == y && it.month.month == m }
                ?: summaries.lastOrNull()
        }
}

class LiteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LiteRepository(
        context = application,
        dao = LiteDatabase.getInstance(application).liteDao()
    )

    private val savedPdfsFlow = MutableStateFlow<List<LitePdfReportItem>>(emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _generatedPdf = MutableStateFlow<File?>(null)
    val generatedPdf: StateFlow<File?> = _generatedPdf.asStateFlow()

    val uiState: StateFlow<LiteUiState> = combine(
        repository.profileFlow,
        repository.monthsFlow,
        repository.allEntriesFlow,
        savedPdfsFlow
    ) { profile, months, entries, pdfs ->
        LiteUiState(
            isLoading = false,
            profile = profile,
            summaries = LiteCalculations.calculateSummaries(months, entries),
            entries = entries,
            savedPdfs = pdfs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LiteUiState()
    )

    init {
        refreshPdfs()
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun dismissGeneratedPdf() {
        _generatedPdf.value = null
    }

    fun refreshPdfs() {
        viewModelScope.launch {
            savedPdfsFlow.value = repository.listSavedPdfs()
        }
    }

    fun saveProfile(fullName: String, mobile: String, dailyWage: Double, feedback: String = "Profile saved.") {
        viewModelScope.launch {
            repository.saveProfile(fullName, mobile, dailyWage)
            _message.value = feedback
        }
    }

    fun createMonth(year: Int, month: Int, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.createEmptyMonth(year, month)) {
                is LiteCreateMonthResult.Success -> {
                    _message.value = "${LiteCalculations.monthName(month)} $year added."
                    onCreated(res.monthId)
                }
                LiteCreateMonthResult.DuplicateMonth -> {
                    _message.value = "${LiteCalculations.monthName(month)} $year already exists."
                }
            }
        }
    }

    fun deleteMonth(month: LiteMonthEntity) {
        viewModelScope.launch {
            repository.deleteMonth(month)
            _message.value = "${LiteCalculations.monthName(month.month)} ${month.year} deleted."
        }
    }

    fun saveWorkEntry(entry: LiteWorkEntryEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            when (repository.saveWorkEntry(entry)) {
                LiteSaveWorkResult.Success -> {
                    _message.value = if (entry.id > 0L) "Work entry updated." else "Work entry saved."
                    onSaved()
                }
                LiteSaveWorkResult.MaxEntriesForDateReached -> {
                    _message.value = "Maximum 2 work entries are allowed for this date."
                }
            }
        }
    }

    fun deleteWorkEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteWorkEntry(entryId)
            _message.value = "Work entry deleted."
        }
    }

    fun updateAdvance(monthId: Long, advance: Double) {
        viewModelScope.launch {
            repository.updateAdvance(monthId, advance)
            _message.value = "Advance updated."
        }
    }

    fun exportPdf(monthId: Long) {
        viewModelScope.launch {
            runCatching {
                repository.generatePdfForMonth(monthId)
            }.onSuccess { file ->
                refreshPdfs()
                _generatedPdf.value = file
            }.onFailure { err ->
                _message.value = err.message ?: "Failed to export PDF."
            }
        }
    }

    fun savePdfToUri(source: File, targetUri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.copyPdfToUri(source, targetUri)
            }.onSuccess {
                _message.value = "PDF saved to device."
            }.onFailure {
                _message.value = "Unable to save PDF."
            }
        }
    }

    fun deletePdf(file: File) {
        viewModelScope.launch {
            if (repository.deletePdfFile(file)) {
                refreshPdfs()
                _message.value = "PDF report deleted."
            } else {
                _message.value = "Unable to delete PDF."
            }
        }
    }
}
