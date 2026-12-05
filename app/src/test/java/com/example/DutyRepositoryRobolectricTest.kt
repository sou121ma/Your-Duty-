package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.pdf.MonthlyPdfGenerator
import com.example.data.repository.CreateMonthResult
import com.example.data.repository.DutyRepository
import com.example.data.repository.SaveWorkResult
import com.example.data.storage.BackupManager
import com.example.data.storage.LocalFolderManager
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DutyRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: DutyRepository
    private lateinit var folderManager: LocalFolderManager
    private var lastPdfDutiesPassed: List<DailyDutyEntity> = emptyList()

    private inner class TestPdfGenerator : MonthlyPdfGenerator() {
        override fun generateMonthlyReport(
            outputFile: File,
            settings: AppSettingsEntity,
            summary: MonthlyFinancialSummary,
            duties: List<DailyDutyEntity>,
            documentWorks: List<DocumentWorkEntity>
        ): File {
            lastPdfDutiesPassed = duties
            outputFile.parentFile?.mkdirs()
            outputFile.writeText("%PDF-1.4\n% ${summary.month.year}-${summary.month.month}\n%%EOF")
            return outputFile
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        folderManager = LocalFolderManager(context)
        folderManager.rootDirectory().deleteRecursively()
        lastPdfDutiesPassed = emptyList()

        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DutyRepository(
            context = context,
            dao = db.dutyDao(),
            folderManager = folderManager,
            pdfGenerator = TestPdfGenerator()
        )
    }

    @After
    fun tearDown() {
        db.close()
        folderManager.rootDirectory().deleteRecursively()
    }

    @Test
    fun createNewMonthStartsCompletelyEmptyAndBlocksDuplicates() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)

        val firstCreate = repository.createMonth(year = 2026, month = 12)
        assertTrue(firstCreate is CreateMonthResult.Success)
        val monthId = (firstCreate as CreateMonthResult.Success).monthId

        // Must NOT auto-generate 28/29/30/31 rows or any serial numbers
        val duties = repository.observeDutiesForMonth(monthId).first()
        assertTrue("Newly created month must be completely empty", duties.isEmpty())

        // Duplicate month+year creation must be prevented
        val duplicateCreate = repository.createMonth(year = 2026, month = 12)
        assertEquals(CreateMonthResult.DuplicateMonth, duplicateCreate)
    }

    @Test
    fun maxTwoWorkEntriesPerDateAndChronologicalSerialOrdering() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)
        val monthId = (repository.createMonth(2026, 12) as CreateMonthResult.Success).monthId

        // Save 1st entry on Dec 10, then 2 entries on Dec 5, then 1 on Dec 8
        assertEquals(
            SaveWorkResult.Success,
            repository.saveWorkEntry(
                DailyDutyEntity(
                    monthId = monthId,
                    dayOfMonth = 10,
                    place = "Kolkata",
                    metroExpense = 40.0
                )
            )
        )
        assertEquals(
            SaveWorkResult.Success,
            repository.saveWorkEntry(
                DailyDutyEntity(
                    monthId = monthId,
                    dayOfMonth = 5,
                    place = "Kolkata",
                    autoTotoExpense = 20.0
                )
            )
        )
        assertEquals(
            SaveWorkResult.Success,
            repository.saveWorkEntry(
                DailyDutyEntity(
                    monthId = monthId,
                    dayOfMonth = 5,
                    place = "Howrah",
                    trainExpense = 15.0,
                    busExpense = 25.0
                )
            )
        )
        assertEquals(
            SaveWorkResult.Success,
            repository.saveWorkEntry(
                DailyDutyEntity(
                    monthId = monthId,
                    dayOfMonth = 8,
                    place = "Durgapur",
                    lunchExpense = 60.0
                )
            )
        )

        // 3rd entry on Dec 5 MUST be rejected
        val thirdOnSameDate = repository.saveWorkEntry(
            DailyDutyEntity(
                monthId = monthId,
                dayOfMonth = 5,
                place = "Salt Lake"
            )
        )
        assertEquals(SaveWorkResult.MaxEntriesForDateReached, thirdOnSameDate)

        // Entries returned in chronological date order => serial numbers 1..4
        val ordered = repository.observeDutiesForMonth(monthId).first()
        assertEquals(4, ordered.size)
        assertEquals(listOf(5, 5, 8, 10), ordered.map { it.dayOfMonth })
        assertEquals(listOf("Kolkata", "Howrah", "Durgapur", "Kolkata"), ordered.map { it.place })

        // Verify financial summary: 4 entries * ₹700 = ₹2,800 + ₹160 expenses = ₹2,960
        val settings = repository.settingsFlow.first()
        val months = repository.monthsFlow.first()
        val summary = DutyCalculations.calculateAllSummaries(months, ordered, emptyList(), settings).first()
        assertEquals(4, summary.totalWorkingDays)
        assertEquals(2800.0, summary.totalWorkingEarnings, 0.001)
        assertEquals(160.0, summary.totalMonthlyExpenses, 0.001)
        assertEquals(2960.0, summary.monthlyTotal, 0.001)
    }

    @Test
    fun editWorkEntryDoesNotDuplicateAndDeleteUpdatesTotalsAndSerials() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)
        val monthId = (repository.createMonth(2026, 12) as CreateMonthResult.Success).monthId

        repository.saveWorkEntry(DailyDutyEntity(monthId = monthId, dayOfMonth = 5, place = "Kolkata", autoTotoExpense = 20.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = monthId, dayOfMonth = 5, place = "Howrah", metroExpense = 30.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = monthId, dayOfMonth = 8, place = "Durgapur", trainExpense = 50.0))

        val initial = repository.observeDutiesForMonth(monthId).first()
        assertEquals(3, initial.size)

        // Edit the 2nd entry on Dec 5 in place (same date already has 2 entries — editing MUST succeed and NOT duplicate!)
        val targetToEdit = initial[1]
        val editResult = repository.saveWorkEntry(
            targetToEdit.copy(
                place = "Howrah Station",
                metroExpense = 45.0,
                lunchExpense = 55.0
            )
        )
        assertEquals(SaveWorkResult.Success, editResult)

        val afterEdit = repository.observeDutiesForMonth(monthId).first()
        assertEquals("Editing must not increase entry count", 3, afterEdit.size)
        assertEquals("Howrah Station", afterEdit[1].place)
        assertEquals(100.0, afterEdit[1].totalDailyExpense, 0.001)
        assertEquals(targetToEdit.id, afterEdit[1].id)

        // Trying to move the Dec 8 entry onto Dec 5 (which already has 2 entries) must fail
        val invalidMove = repository.saveWorkEntry(afterEdit[2].copy(dayOfMonth = 5))
        assertEquals(SaveWorkResult.MaxEntriesForDateReached, invalidMove)

        // Delete the 1st entry on Dec 5
        repository.deleteWorkEntry(monthId = monthId, dutyId = afterEdit[0].id)

        val afterDelete = repository.observeDutiesForMonth(monthId).first()
        assertEquals(2, afterDelete.size)
        assertEquals(listOf("Howrah Station", "Durgapur"), afterDelete.map { it.place })

        // Verify updated calculations: 2 entries * ₹700 = ₹1,400 + (100 + 50) = ₹1,550
        val settings = repository.settingsFlow.first()
        val months = repository.monthsFlow.first()
        val summary = DutyCalculations.calculateAllSummaries(months, afterDelete, emptyList(), settings).first()
        assertEquals(2, summary.totalWorkingDays)
        assertEquals(1400.0, summary.totalWorkingEarnings, 0.001)
        assertEquals(150.0, summary.totalMonthlyExpenses, 0.001)
        assertEquals(1550.0, summary.monthlyTotal, 0.001)
    }

    @Test
    fun deleteMonthPreservesPdfsOtherMonthsAndProfileAndRecalculatesCarriedDue() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)

        val novId = (repository.createMonth(2026, 11) as CreateMonthResult.Success).monthId
        val decId = (repository.createMonth(2026, 12) as CreateMonthResult.Success).monthId

        repository.saveWorkEntry(DailyDutyEntity(monthId = novId, dayOfMonth = 3, place = "Kolkata", metroExpense = 40.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 5, place = "Howrah", busExpense = 60.0))

        // Generate PDF for November 2026
        val novPdf = repository.generatePdfForMonth(novId)
        assertTrue(novPdf.exists())
        assertEquals("November 2026 Duty Report.pdf", novPdf.name)

        // Before deleting November, December carries forward ₹740 previous due
        val settingsBefore = repository.settingsFlow.first()
        val summariesBefore = DutyCalculations.calculateAllSummaries(
            months = repository.monthsFlow.first(),
            allDuties = repository.allDutiesFlow.first(),
            allDocumentWorks = emptyList(),
            settings = settingsBefore
        )
        val decBefore = summariesBefore.first { it.month.id == decId }
        assertEquals(740.0, decBefore.previousMonthDue, 0.001)
        assertEquals(1500.0, decBefore.totalOutstandingAmount, 0.001)

        // Delete November 2026
        val novEntity = repository.observeMonth(novId).first()
        assertNotNull(novEntity)
        repository.deleteMonth(novEntity!!)

        // November record & entries are gone; December and user profile remain intact
        val remainingMonths = repository.monthsFlow.first()
        assertEquals(1, remainingMonths.size)
        assertEquals(decId, remainingMonths.first().id)

        val profile = repository.settingsFlow.first()
        assertEquals("Soumajit Maity", profile.fullName)
        assertTrue(profile.isOnboarded)

        // Previously generated November PDF MUST NOT be automatically deleted!
        assertTrue("Deleting a month must preserve its generated PDF", novPdf.exists())
        val savedPdfs = repository.listSavedPdfs()
        assertEquals(1, savedPdfs.size)
        assertEquals("November 2026", savedPdfs.first().monthYearLabel)

        // December's previous due automatically recalculates to ₹0
        val summariesAfter = DutyCalculations.calculateAllSummaries(
            months = remainingMonths,
            allDuties = repository.allDutiesFlow.first(),
            allDocumentWorks = emptyList(),
            settings = profile
        )
        val decAfter = summariesAfter.first()
        assertEquals(0.0, decAfter.previousMonthDue, 0.001)
        assertEquals(760.0, decAfter.totalOutstandingAmount, 0.001)
    }

    @Test
    fun deletePdfPreservesMonthlyDutyRecords() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)
        val decId = (repository.createMonth(2026, 12) as CreateMonthResult.Success).monthId
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 5, place = "Kolkata", metroExpense = 30.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 5, place = "Howrah", trainExpense = 20.0))

        val pdfFile = repository.generatePdfForMonth(decId)
        assertTrue(pdfFile.exists())
        assertEquals("December 2026 Duty Report.pdf", pdfFile.name)

        // Delete PDF report
        val deleted = repository.deletePdfReport(pdfFile)
        assertTrue(deleted)
        assertFalse(pdfFile.exists())
        assertTrue(repository.listSavedPdfs().isEmpty())

        // Monthly record and all its work entries MUST remain untouched
        assertNotNull(repository.observeMonth(decId).first())
        val duties = repository.observeDutiesForMonth(decId).first()
        assertEquals(2, duties.size)
    }

    @Test
    fun backupAndRestorePreservesMultipleEntriesOnSameDateWithoutPlaceholderRows() = runTest {
        repository.saveUserProfile(fullName = "Soumajit Maity", mobileNumber = "7585081578", dailyWorkingRate = 700.0)
        val decId = (repository.createMonth(2026, 12) as CreateMonthResult.Success).monthId
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 5, place = "Kolkata", autoTotoExpense = 20.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 5, place = "Howrah", metroExpense = 35.0))
        repository.saveWorkEntry(DailyDutyEntity(monthId = decId, dayOfMonth = 8, place = "Durgapur", trainExpense = 90.0))

        val json = BackupManager.serializeBackup(
            settings = repository.settingsFlow.first(),
            months = repository.monthsFlow.first(),
            duties = repository.allDutiesFlow.first(),
            documentWorks = emptyList()
        )
        val parsed = BackupManager.parseBackup(json)
        assertEquals(1, parsed.monthsWithData.size)
        val (_, parsedDuties, _) = parsed.monthsWithData.first()
        assertEquals(3, parsedDuties.size)
        assertEquals(listOf(5, 5, 8), parsedDuties.map { it.dayOfMonth })
        assertEquals(listOf("Kolkata", "Howrah", "Durgapur"), parsedDuties.map { it.place })

        // Restore into Room and confirm no empty rows are created
        db.dutyDao().replaceAllDataForRestore(parsed.settings, parsed.monthsWithData)
        val restoredMonths = repository.monthsFlow.first()
        assertEquals(1, restoredMonths.size)
        val restoredDuties = repository.observeDutiesForMonth(restoredMonths.first().id).first()
        assertEquals(3, restoredDuties.size)
    }
}
