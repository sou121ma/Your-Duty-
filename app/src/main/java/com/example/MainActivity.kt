package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.DutyCalculations
import com.example.ui.components.AddNewMonthDialog
import com.example.ui.components.BackupExportedShareDialog
import com.example.ui.components.BackupRestorePreviewDialog
import com.example.ui.components.HomeAddWorkDialog
import com.example.ui.components.PdfExportResultDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MonthlyDutyListScreen
import com.example.ui.screens.MonthlyRecordsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.YourDutyListTheme
import com.example.ui.util.PdfIntentHelper
import com.example.ui.viewmodel.DutyViewModel
import java.io.File

private const val ROUTE_HOME = "home"
private const val ROUTE_RECORDS = "monthly_records"
private const val ROUTE_REPORTS = "reports"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_MONTH_DETAIL = "month_detail/{monthId}"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val BOTTOM_TABS = listOf(
    BottomNavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(ROUTE_RECORDS, "Records", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_records"),
    BottomNavTab(ROUTE_REPORTS, "Reports", Icons.Filled.PictureAsPdf, Icons.Outlined.PictureAsPdf, "nav_reports"),
    BottomNavTab(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YourDutyListTheme {
                YourDutyListApp()
            }
        }
    }
}

@Composable
fun YourDutyListApp(
    viewModel: DutyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val generatedPdfEvent by viewModel.generatedPdfEvent.collectAsStateWithLifecycle()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lastBackupDate by viewModel.lastBackupDate.collectAsStateWithLifecycle()
    val pendingRestorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
    val exportedBackupFile by viewModel.exportedBackupFile.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddMonthDialog by remember { mutableStateOf(false) }
    var showHomeAddWorkDialog by remember { mutableStateOf(false) }
    var pendingPdfFileToSave by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val src = pendingPdfFileToSave
        if (uri != null && src != null) {
            viewModel.savePdfCopyToUri(src, uri)
        }
        pendingPdfFileToSave = null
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

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (!uiState.isLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = RoyalBlue)
        }
        return
    }

    if (!uiState.settings.isOnboarded) {
        WelcomeScreen(
            onComplete = { name, mobile, dailyWages ->
                viewModel.completeOnboarding(name, mobile, dailyWages)
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(ROUTE_HOME, ROUTE_RECORDS, ROUTE_REPORTS, ROUTE_SETTINGS)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (showBottomBar) 4.dp else 12.dp)
            )
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = PureWhite,
                    tonalElevation = 3.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    BOTTOM_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RoyalBlue,
                                selectedTextColor = RoyalBlue,
                                indicatorColor = SoftIceBlue,
                                unselectedIconColor = MutedSlate,
                                unselectedTextColor = MutedSlate
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(ROUTE_HOME) {
                DashboardScreen(
                    uiState = uiState,
                    onAddWorkClick = {
                        if (uiState.monthlySummaries.isEmpty()) {
                            viewModel.showMessage("Please create a monthly record first before adding work.")
                        } else {
                            showHomeAddWorkDialog = true
                        }
                    },
                    onAddNewMonthClick = { showAddMonthDialog = true },
                    onOpenMonth = { monthId ->
                        navController.navigate("month_detail/$monthId")
                    },
                    onDeleteMonth = { month -> viewModel.deleteMonth(month) },
                    contentPadding = innerPadding
                )
            }

            composable(ROUTE_RECORDS) {
                MonthlyRecordsScreen(
                    uiState = uiState,
                    onAddNewMonthClick = { showAddMonthDialog = true },
                    onOpenMonth = { monthId ->
                        navController.navigate("month_detail/$monthId")
                    },
                    onDeleteMonth = { month -> viewModel.deleteMonth(month) },
                    contentPadding = innerPadding
                )
            }

            composable(ROUTE_REPORTS) {
                ReportsScreen(
                    uiState = uiState,
                    isGeneratingPdf = isGeneratingPdf,
                    onGeneratePdf = { monthId -> viewModel.generateMonthlyPdf(monthId) },
                    onViewPdf = { file -> PdfIntentHelper.viewPdf(context, file) },
                    onSavePdf = { file ->
                        pendingPdfFileToSave = file
                        savePdfLauncher.launch(file.name)
                    },
                    onSharePdf = { file, label -> PdfIntentHelper.sharePdf(context, file, label) },
                    onDeletePdf = { file -> viewModel.deletePdfReport(file) },
                    contentPadding = innerPadding
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    settings = uiState.settings,
                    monthlyRecords = uiState.monthlySummaries.map { it.month },
                    lastBackupDate = lastBackupDate,
                    onUpdateSettings = { updated, msg -> viewModel.updateSettings(updated, msg) },
                    onUpdateDailyWageFutureOnly = { newRate, docRate, sym ->
                        viewModel.updateDailyWageFutureOnly(newRate, docRate, sym)
                    },
                    onUpdateDailyWageForEntireMonth = { monthId, newRate, docRate, sym ->
                        viewModel.updateDailyWageForEntireMonth(monthId, newRate, docRate, sym)
                    },
                    onExportBackupClick = {
                        val fileName = "YourDutyList_Backup_${DutyCalculations.formatTodayIso()}.json"
                        exportBackupLauncher.launch(fileName)
                    },
                    onRestoreBackupClick = {
                        restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onClearCacheClick = { viewModel.clearCache() },
                    contentPadding = innerPadding
                )
            }

            composable(
                route = ROUTE_MONTH_DETAIL,
                arguments = listOf(navArgument("monthId") { type = NavType.LongType })
            ) { entry ->
                val monthId = entry.arguments?.getLong("monthId") ?: -1L
                MonthlyDutyListScreen(
                    monthId = monthId,
                    uiState = uiState,
                    isGeneratingPdf = isGeneratingPdf,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveWorkEntry = { duty -> viewModel.saveWorkEntry(duty) },
                    onDeleteWorkEntry = { mId, dutyId -> viewModel.deleteWorkEntry(mId, dutyId) },
                    onUpdateAdvance = { mId, adv -> viewModel.updateAdvance(mId, adv) },
                    onUpdateOpeningPreviousDue = { mId, due -> viewModel.updateOpeningPreviousDue(mId, due) },
                    onSaveDocumentWork = { work -> viewModel.saveDocumentWork(work) },
                    onDeleteDocumentWork = { work -> viewModel.deleteDocumentWork(work) },
                    onExportPdf = { mId -> viewModel.generateMonthlyPdf(mId) }
                )
            }
        }
    }

    if (showAddMonthDialog) {
        AddNewMonthDialog(
            existingMonthChecker = { year, month -> uiState.hasMonth(year, month) },
            onDismiss = { showAddMonthDialog = false },
            onConfirm = { year, month ->
                showAddMonthDialog = false
                viewModel.createNewMonth(year, month) { newMonthId ->
                    navController.navigate("month_detail/$newMonthId")
                }
            }
        )
    }

    if (showHomeAddWorkDialog && uiState.monthlySummaries.isNotEmpty()) {
        HomeAddWorkDialog(
            summaries = uiState.monthlySummaries,
            dutiesByMonth = uiState.allDutiesByMonth,
            defaultDailyWage = uiState.settings.dailyWorkingRate,
            currencySymbol = uiState.settings.currencySymbol.ifBlank { "₹" },
            onDismiss = { showHomeAddWorkDialog = false },
            onSave = { duty ->
                viewModel.saveWorkEntry(duty) { result ->
                    if (result == com.example.data.repository.SaveWorkResult.Success) {
                        showHomeAddWorkDialog = false
                    }
                }
            }
        )
    }

    pendingRestorePreview?.let { preview ->
        BackupRestorePreviewDialog(
            preview = preview,
            onDismiss = { viewModel.dismissRestorePreview() },
            onConfirmRestore = { viewModel.confirmBackupRestore() }
        )
    }

    exportedBackupFile?.let { backupFile ->
        BackupExportedShareDialog(
            backupFile = backupFile,
            onDismiss = { viewModel.dismissExportedBackup() },
            onShare = { PdfIntentHelper.shareBackupJson(context, backupFile) }
        )
    }

    generatedPdfEvent?.let { event ->
        PdfExportResultDialog(
            event = event,
            onDismiss = { viewModel.dismissGeneratedPdfEvent() },
            onViewPdf = { PdfIntentHelper.viewPdf(context, event.file) },
            onSavePdf = {
                pendingPdfFileToSave = event.file
                savePdfLauncher.launch(event.file.name)
            },
            onSharePdf = { PdfIntentHelper.sharePdf(context, event.file, event.monthLabel) }
        )
    }
}
