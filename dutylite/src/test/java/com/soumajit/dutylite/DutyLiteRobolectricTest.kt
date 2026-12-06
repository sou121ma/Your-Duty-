package com.soumajit.dutylite

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.soumajit.dutylite.data.LiteBackupManager
import com.soumajit.dutylite.data.LiteCreateMonthResult
import com.soumajit.dutylite.data.LiteDatabase
import com.soumajit.dutylite.data.LiteProfileEntity
import com.soumajit.dutylite.data.LiteRepository
import com.soumajit.dutylite.data.LiteSaveWorkResult
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.domain.LiteMonthSummary
import com.soumajit.dutylite.pdf.LitePdfGenerator
import com.soumajit.dutylite.util.LiteSocialPlatform
import com.soumajit.dutylite.util.LiteSupportActions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DutyLiteRobolectricTest {

    private lateinit var app: Application
    private lateinit var db: LiteDatabase
    private lateinit var repo: LiteRepository

    private class StubPdfGenerator : LitePdfGenerator() {
        override fun generateReport(
            outputFile: File,
            profile: LiteProfileEntity,
            summary: LiteMonthSummary,
            entries: List<LiteWorkEntryEntity>
        ): File {
            outputFile.parentFile?.mkdirs()
            outputFile.writeText("%PDF-1.4\n% ${summary.title}\n%%EOF")
            return outputFile
        }
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, LiteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LiteRepository(app, db.liteDao(), StubPdfGenerator())
        repo.reportsRootDir().deleteRecursively()
    }

    @After
    fun tearDown() {
        db.close()
        repo.reportsRootDir().deleteRecursively()
    }

    @Test
    fun hasIndependentIdentityAndName() {
        assertEquals("Duty Lite", app.getString(R.string.app_name))
        assertEquals("com.soumajit.dutylite", app.packageName)
    }

    @Test
    fun createsEmptyMonthsBlocksDuplicatesAndEnforcesMaxTwoPerDate() = runTest {
        repo.saveProfile("Soumajit Maity", "7585081578", 700.0)
        val created = repo.createEmptyMonth(2026, 12)
        assertTrue(created is LiteCreateMonthResult.Success)
        val monthId = (created as LiteCreateMonthResult.Success).monthId

        assertTrue(repo.observeEntriesForMonth(monthId).first().isEmpty())
        assertEquals(LiteCreateMonthResult.DuplicateMonth, repo.createEmptyMonth(2026, 12))

        assertEquals(
            LiteSaveWorkResult.Success,
            repo.saveWorkEntry(LiteWorkEntryEntity(monthId = monthId, dayOfMonth = 5, place = "Kolkata", autoToto = 20.0))
        )
        assertEquals(
            LiteSaveWorkResult.Success,
            repo.saveWorkEntry(LiteWorkEntryEntity(monthId = monthId, dayOfMonth = 5, place = "Howrah", metro = 30.0))
        )
        assertEquals(
            LiteSaveWorkResult.MaxEntriesForDateReached,
            repo.saveWorkEntry(LiteWorkEntryEntity(monthId = monthId, dayOfMonth = 5, place = "Salt Lake"))
        )

        // In-place edit must NOT duplicate
        val entries = repo.observeEntriesForMonth(monthId).first()
        assertEquals(2, entries.size)
        assertEquals(
            LiteSaveWorkResult.Success,
            repo.saveWorkEntry(entries[1].copy(place = "Howrah Station", lunch = 50.0))
        )
        val afterEdit = repo.observeEntriesForMonth(monthId).first()
        assertEquals(2, afterEdit.size)
        assertEquals("Howrah Station", afterEdit[1].place)

        // Delete updates count and calculations
        repo.deleteWorkEntry(afterEdit[0].id)
        val remaining = repo.observeEntriesForMonth(monthId).first()
        assertEquals(1, remaining.size)
        val summary = LiteCalculations.calculateSummaries(repo.monthsFlow.first(), remaining).first()
        assertEquals(1, summary.totalWorkEntries)
        assertEquals(700.0, summary.workingEarnings, 0.001)
        assertEquals(80.0, summary.totalExpenses, 0.001)
    }

    @Test
    fun calculatesEarningsExpensesCarryForwardAndPreservesPdfOnDelete() = runTest {
        repo.saveProfile("Soumajit Maity", "7585081578", 700.0)
        val novId = (repo.createEmptyMonth(2026, 11) as LiteCreateMonthResult.Success).monthId
        val decId = (repo.createEmptyMonth(2026, 12) as LiteCreateMonthResult.Success).monthId

        // 10 work entries in Nov => ₹7,000 earnings
        for (d in 1..10) {
            repo.saveWorkEntry(LiteWorkEntryEntity(monthId = novId, dayOfMonth = d, place = "Site $d", bus = 20.0))
        }
        repo.updateAdvance(novId, 1000.0)

        // 2 work entries in Dec => ₹1,400 earnings
        repo.saveWorkEntry(LiteWorkEntryEntity(monthId = decId, dayOfMonth = 2, place = "Office", other = 50.0))
        repo.saveWorkEntry(LiteWorkEntryEntity(monthId = decId, dayOfMonth = 2, place = "Branch", train = 30.0))

        val summaries = LiteCalculations.calculateSummaries(repo.monthsFlow.first(), repo.allEntriesFlow.first())
        val novSummary = summaries[0]
        val decSummary = summaries[1]

        assertEquals(10, novSummary.totalWorkEntries)
        assertEquals(7000.0, novSummary.workingEarnings, 0.001)
        assertEquals(200.0, novSummary.totalJourneyExpenses, 0.001)
        assertEquals(6200.0, novSummary.totalOutstandingAmount, 0.001)

        assertEquals(2, decSummary.totalWorkEntries)
        assertEquals(1400.0, decSummary.workingEarnings, 0.001)
        assertEquals(6200.0, decSummary.previousMonthDue, 0.001)
        assertEquals(7680.0, decSummary.totalOutstandingAmount, 0.001)

        // Generate PDF for Nov, delete PDF -> Nov entries intact
        val pdf = repo.generatePdfForMonth(novId)
        assertTrue(pdf.exists())
        assertEquals(1, repo.listSavedPdfs().size)
        assertTrue(repo.deletePdfFile(pdf))
        assertFalse(pdf.exists())
        assertEquals(10, repo.observeEntriesForMonth(novId).first().size)
    }

    @Test
    fun buildsValidSocialAndUpiIntentsAndCopiesUpiId() {
        val upi5 = LiteSupportActions.buildUpiUri(5)
        assertEquals(
            "upi://pay?pa=dvideo121@okhdfcbank&pn=Soumajit%20Maity&am=5&cu=INR&tn=Support%20for%20Duty%20Lite",
            upi5.toString()
        )
        assertEquals("10", LiteSupportActions.buildUpiUri(10).getQueryParameter("am"))

        assertEquals("https://wa.me/917585081578", LiteSupportActions.buildSocialIntent(LiteSocialPlatform.WHATSAPP).dataString)
        assertEquals("https://www.facebook.com/sou121ma", LiteSupportActions.buildSocialIntent(LiteSocialPlatform.FACEBOOK).dataString)
        assertEquals("https://www.instagram.com/sou121ma", LiteSupportActions.buildSocialIntent(LiteSocialPlatform.INSTAGRAM).dataString)
        assertEquals(Intent.ACTION_VIEW, LiteSupportActions.buildUpiIntent(5).action)

        assertTrue(LiteSupportActions.copyUpiId(app))
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("dvideo121@okhdfcbank", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun backupRestorePreservesRecordsCalculationsAndRejectsFullVersionOrCorruptedJson() = runTest {
        repo.saveProfile("Soumajit Maity", "7585081578", 750.0)
        val decId = (repo.createEmptyMonth(2026, 12) as LiteCreateMonthResult.Success).monthId
        repo.saveWorkEntry(LiteWorkEntryEntity(monthId = decId, dayOfMonth = 5, place = "Kolkata", autoToto = 25.0))
        repo.saveWorkEntry(LiteWorkEntryEntity(monthId = decId, dayOfMonth = 5, place = "Howrah", metro = 35.0))
        repo.updateAdvance(decId, 500.0)

        val json = LiteBackupManager.serializeBackup(
            profile = repo.profileFlow.first(),
            months = repo.monthsFlow.first(),
            entries = repo.allEntriesFlow.first()
        )
        assertTrue(json.contains("\"application_id\": \"com.soumajit.dutylite\""))

        val preview = LiteBackupManager.inspectBackup(json)
        assertEquals("Duty Lite", preview.appName)
        assertEquals(LiteBackupManager.LITE_APP_BACKUP_ID, preview.applicationId)
        assertEquals(1, preview.monthCount)
        assertEquals(2, preview.workEntryCount)

        // Overwrite profile, then transactionally restore
        repo.saveProfile("Other User", "1234567890", 500.0)
        repo.confirmRestoreBackup(preview.payload)

        val restoredProfile = repo.profileFlow.first()
        assertEquals("Soumajit Maity", restoredProfile.fullName)
        assertEquals(750.0, restoredProfile.dailyWage, 0.001)

        val restoredMonths = repo.monthsFlow.first()
        val restoredEntries = repo.allEntriesFlow.first()
        assertEquals(1, restoredMonths.size)
        assertEquals(2, restoredEntries.size)
        val summary = LiteCalculations.calculateSummaries(restoredMonths, restoredEntries).first()
        assertEquals(1500.0, summary.workingEarnings, 0.001)
        assertEquals(60.0, summary.totalExpenses, 0.001)
        assertEquals(500.0, summary.advanceReceived, 0.001)
        assertEquals(1060.0, summary.totalOutstandingAmount, 0.001)

        // Corrupted JSON must be rejected
        val corruptErr = runCatching { LiteBackupManager.inspectBackup("corrupted{{{") }.exceptionOrNull()
        assertTrue(corruptErr is IllegalArgumentException)

        // Full Version ("Your Duty List") backup MUST be rejected by Duty Lite
        val fullAppJson = """
            {
              "application_id": "com.soumajit.yourdutylist",
              "app": "Your Duty List",
              "backup_version": 4,
              "settings": { "fullName": "Soumajit", "mobileNumber": "7585081578", "dailyWorkingRate": 700 },
              "months": []
            }
        """.trimIndent()
        val mismatchErr = runCatching { LiteBackupManager.inspectBackup(fullAppJson) }.exceptionOrNull()
        assertTrue(mismatchErr is IllegalArgumentException)
        assertTrue(mismatchErr!!.message!!.contains("Your Duty List", ignoreCase = true))
    }

    @Test
    fun clearTemporaryCacheKeepsProfileRecordsPdfsAndBackupsSafe() = runTest {
        repo.saveProfile("Soumajit Maity", "7585081578", 700.0)
        val decId = (repo.createEmptyMonth(2026, 12) as LiteCreateMonthResult.Success).monthId
        repo.saveWorkEntry(LiteWorkEntryEntity(monthId = decId, dayOfMonth = 6, place = "Kolkata", bus = 20.0))
        val pdf = repo.generatePdfForMonth(decId)
        val backup = File(repo.backupsRootDir(), "DutyLite_Backup_2026-12-06.json").apply { writeText("{}") }

        val tempFile = File(app.cacheDir, "lite_temp.tmp").apply { writeText("temporary") }
        assertTrue(tempFile.exists())

        val cleared = repo.clearTemporaryCache()
        assertTrue(cleared > 0L)
        assertFalse(tempFile.exists())

        assertTrue(pdf.exists())
        assertTrue(backup.exists())
        assertEquals("Soumajit Maity", repo.profileFlow.first().fullName)
        assertEquals(1, repo.monthsFlow.first().size)
        assertEquals(1, repo.observeEntriesForMonth(decId).first().size)
    }
}
