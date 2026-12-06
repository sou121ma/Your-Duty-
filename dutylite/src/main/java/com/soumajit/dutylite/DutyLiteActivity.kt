package com.soumajit.dutylite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.ui.components.AddMonthDialog
import com.soumajit.dutylite.ui.components.LiteBackupReadyDialog
import com.soumajit.dutylite.ui.components.LiteHomeAddWorkDialog
import com.soumajit.dutylite.ui.components.LiteRestorePreviewDialog
import com.soumajit.dutylite.ui.components.PdfReadyDialog
import com.soumajit.dutylite.ui.screens.LiteHomeScreen
import com.soumajit.dutylite.ui.screens.LiteMonthDetailScreen
import com.soumajit.dutylite.ui.screens.LiteMonthsScreen
import com.soumajit.dutylite.ui.screens.LiteRegistrationScreen
import com.soumajit.dutylite.ui.screens.LiteReportsScreen
import com.soumajit.dutylite.ui.screens.LiteSettingsScreen
import com.soumajit.dutylite.ui.theme.DutyLiteTheme
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.viewmodel.LiteViewModel
import com.soumajit.dutylite.util.LiteSupportActions
import java.io.File

private enum class LiteTab { HOME, MONTHS, REPORTS, SETTINGS }

class DutyLiteActivity : ComponentActivity() {
    private val viewModel: LiteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DutyLiteTheme {
                DutyLiteApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DutyLiteApp(viewModel: LiteViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val generatedPdf by viewModel.generatedPdf.collectAsStateWithLifecycle()
    val lastBackupDate by viewModel.lastBackupDate.collectAsStateWithLifecycle()
    val pendingRestorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
    val exportedBackupFile by viewModel.exportedBackupFile.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(LiteTab.HOME) }
    var openMonthId by remember { mutableStateOf<Long?>(null) }
    var showAddMonthDialog by remember { mutableStateOf(false) }
    var showHomeAddWorkDialog by remember { mutableStateOf(false) }
    var pendingSavePdf by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val src = pendingSavePdf
        if (uri != null && src != null) {
            viewModel.savePdfToUri(src, uri)
        }
        pendingSavePdf = null
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.prepareBackupRestoreFromUri(uri)
        }
    }

    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    if (showAddMonthDialog) {
        AddMonthDialog(
            existsChecker = { y, m -> state.monthExists(y, m) },
            onDismiss = { showAddMonthDialog = false },
            onSave = { y, m ->
                showAddMonthDialog = false
                viewModel.createMonth(y, m) { newId ->
                    openMonthId = newId
                }
            }
        )
    }

    if (showHomeAddWorkDialog && state.summaries.isNotEmpty()) {
        LiteHomeAddWorkDialog(
            summaries = state.summaries,
            entries = state.entries,
            onDismiss = { showHomeAddWorkDialog = false },
            onSave = { entry ->
                viewModel.saveWorkEntry(entry) {
                    showHomeAddWorkDialog = false
                }
            }
        )
    }

    pendingRestorePreview?.let { preview ->
        LiteRestorePreviewDialog(
            preview = preview,
            onDismiss = { viewModel.dismissRestorePreview() },
            onConfirmRestore = { viewModel.confirmBackupRestore() }
        )
    }

    exportedBackupFile?.let { backupFile ->
        LiteBackupReadyDialog(
            backupFile = backupFile,
            onDismiss = { viewModel.dismissExportedBackup() },
            onShare = { LiteSupportActions.shareBackupJson(context, backupFile) }
        )
    }

    generatedPdf?.let { file ->
        PdfReadyDialog(
            file = file,
            onDismiss = { viewModel.dismissGeneratedPdf() },
            onView = { LiteSupportActions.viewPdf(context, file) },
            onSave = {
                pendingSavePdf = file
                savePdfLauncher.launch(file.name)
            },
            onShare = { LiteSupportActions.sharePdf(context, file) }
        )
    }

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        !state.profile.isRegistered -> {
            LiteRegistrationScreen(
                onRegister = { name, mobile, wage ->
                    viewModel.saveProfile(name, mobile, wage, "Welcome to Duty Lite!")
                }
            )
        }
        openMonthId != null -> {
            val summary = state.summaryFor(openMonthId!!)
            if (summary == null) {
                openMonthId = null
            } else {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
                    LiteMonthDetailScreen(
                        summary = summary,
                        entries = state.entriesFor(summary.month.id),
                        onBack = { openMonthId = null },
                        onSaveWork = { entry, onDone -> viewModel.saveWorkEntry(entry, onDone) },
                        onDeleteWork = { id -> viewModel.deleteWorkEntry(id) },
                        onUpdateAdvance = { adv -> viewModel.updateAdvance(summary.month.id, adv) },
                        onExportPdf = { viewModel.exportPdf(summary.month.id) }
                    )
                }
            }
        }
        else -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(containerColor = PureWhite) {
                        NavigationBarItem(
                            selected = activeTab == LiteTab.HOME,
                            onClick = { activeTab = LiteTab.HOME },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_home)) }
                        )
                        NavigationBarItem(
                            selected = activeTab == LiteTab.MONTHS,
                            onClick = { activeTab = LiteTab.MONTHS },
                            icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_months)) }
                        )
                        NavigationBarItem(
                            selected = activeTab == LiteTab.REPORTS,
                            onClick = {
                                activeTab = LiteTab.REPORTS
                                viewModel.refreshPdfs()
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_reports)) }
                        )
                        NavigationBarItem(
                            selected = activeTab == LiteTab.SETTINGS,
                            onClick = { activeTab = LiteTab.SETTINGS },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_settings)) }
                        )
                    }
                }
            ) { innerPadding ->
                when (activeTab) {
                    LiteTab.HOME -> LiteHomeScreen(
                        state = state,
                        onAddWorkClick = {
                            if (state.summaries.isEmpty()) {
                                viewModel.showMessage("Please create a monthly record first before adding work.")
                            } else {
                                showHomeAddWorkDialog = true
                            }
                        },
                        onAddNewMonthClick = { showAddMonthDialog = true },
                        onViewMonthsClick = { activeTab = LiteTab.MONTHS },
                        contentPadding = innerPadding
                    )
                    LiteTab.MONTHS -> LiteMonthsScreen(
                        state = state,
                        onAddNewMonthClick = { showAddMonthDialog = true },
                        onOpenMonth = { openMonthId = it },
                        onDeleteMonth = { viewModel.deleteMonth(it) },
                        contentPadding = innerPadding
                    )
                    LiteTab.REPORTS -> LiteReportsScreen(
                        pdfs = state.savedPdfs,
                        onViewPdf = { LiteSupportActions.viewPdf(context, it) },
                        onSharePdf = { LiteSupportActions.sharePdf(context, it) },
                        onSavePdf = { file ->
                            pendingSavePdf = file
                            savePdfLauncher.launch(file.name)
                        },
                        onDeletePdf = { viewModel.deletePdf(it) },
                        contentPadding = innerPadding
                    )
                    LiteTab.SETTINGS -> LiteSettingsScreen(
                        profile = state.profile,
                        monthCount = state.summaries.size,
                        lastBackupDate = lastBackupDate,
                        onSaveProfile = { n, m, w -> viewModel.saveProfile(n, m, w, "Settings updated.") },
                        onExportBackupClick = {
                            exportBackupLauncher.launch("DutyLite_Backup_${LiteCalculations.formatTodayIso()}.json")
                        },
                        onRestoreBackupClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onClearCacheClick = { viewModel.clearCache() },
                        contentPadding = innerPadding
                    )
                }
            }
        }
    }
}
