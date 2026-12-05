package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DutyDao {
    // --- Settings ---
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    // --- Monthly Records ---
    @Query("SELECT * FROM monthly_records ORDER BY year ASC, month ASC")
    fun observeAllMonthsChronological(): Flow<List<MonthlyRecordEntity>>

    @Query("SELECT * FROM monthly_records ORDER BY year ASC, month ASC")
    suspend fun getAllMonthsOnce(): List<MonthlyRecordEntity>

    @Query("SELECT * FROM monthly_records WHERE id = :monthId")
    fun observeMonthById(monthId: Long): Flow<MonthlyRecordEntity?>

    @Query("SELECT * FROM monthly_records WHERE id = :monthId")
    suspend fun getMonthByIdOnce(monthId: Long): MonthlyRecordEntity?

    @Query("SELECT * FROM monthly_records WHERE year = :year AND month = :month LIMIT 1")
    suspend fun getMonthByYearAndMonth(year: Int, month: Int): MonthlyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMonth(month: MonthlyRecordEntity): Long

    @Update
    suspend fun updateMonth(month: MonthlyRecordEntity)

    @Delete
    suspend fun deleteMonth(month: MonthlyRecordEntity)

    // --- Work Entries (Daily Duties) ---
    @Query("SELECT * FROM daily_duties WHERE isWorked = 1 ORDER BY monthId ASC, dayOfMonth ASC, createdAt ASC, id ASC")
    fun observeAllDuties(): Flow<List<DailyDutyEntity>>

    @Query("SELECT * FROM daily_duties WHERE isWorked = 1 ORDER BY monthId ASC, dayOfMonth ASC, createdAt ASC, id ASC")
    suspend fun getAllDutiesOnce(): List<DailyDutyEntity>

    @Query("SELECT * FROM daily_duties WHERE monthId = :monthId AND isWorked = 1 ORDER BY dayOfMonth ASC, createdAt ASC, id ASC")
    fun observeDutiesForMonth(monthId: Long): Flow<List<DailyDutyEntity>>

    @Query("SELECT * FROM daily_duties WHERE monthId = :monthId AND isWorked = 1 ORDER BY dayOfMonth ASC, createdAt ASC, id ASC")
    suspend fun getDutiesForMonthOnce(monthId: Long): List<DailyDutyEntity>

    @Query("SELECT * FROM daily_duties WHERE id = :dutyId LIMIT 1")
    suspend fun getDutyById(dutyId: Long): DailyDutyEntity?

    @Query("SELECT COUNT(*) FROM daily_duties WHERE monthId = :monthId AND dayOfMonth = :dayOfMonth AND isWorked = 1 AND id != :excludeId")
    suspend fun countWorkedEntriesForDate(monthId: Long, dayOfMonth: Int, excludeId: Long = -1L): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuties(duties: List<DailyDutyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDuty(duty: DailyDutyEntity): Long

    @Update
    suspend fun updateDuty(duty: DailyDutyEntity)

    @Query("DELETE FROM daily_duties WHERE id = :dutyId")
    suspend fun deleteDutyById(dutyId: Long)

    // --- Document Work (Aadhar / PAN / Voter) ---
    @Query("SELECT * FROM document_works ORDER BY monthId ASC, dayOfMonth ASC, id ASC")
    fun observeAllDocumentWorks(): Flow<List<DocumentWorkEntity>>

    @Query("SELECT * FROM document_works ORDER BY monthId ASC, dayOfMonth ASC, id ASC")
    suspend fun getAllDocumentWorksOnce(): List<DocumentWorkEntity>

    @Query("SELECT * FROM document_works WHERE monthId = :monthId ORDER BY dayOfMonth ASC, id ASC")
    fun observeDocumentWorksForMonth(monthId: Long): Flow<List<DocumentWorkEntity>>

    @Query("SELECT * FROM document_works WHERE monthId = :monthId ORDER BY dayOfMonth ASC, id ASC")
    suspend fun getDocumentWorksForMonthOnce(monthId: Long): List<DocumentWorkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocumentWork(work: DocumentWorkEntity): Long

    @Delete
    suspend fun deleteDocumentWork(work: DocumentWorkEntity)

    @Query("UPDATE monthly_records SET dailyWageRate = :newRate WHERE id = :monthId")
    suspend fun updateMonthWageRateColumn(monthId: Long, newRate: Double)

    @Query("UPDATE daily_duties SET dailyWage = :newRate WHERE monthId = :monthId AND isWorked = 1")
    suspend fun updateWorkedDutiesWageForMonth(monthId: Long, newRate: Double)

    // --- Atomic Transactions ---
    @Transaction
    suspend fun createEmptyMonth(
        year: Int,
        month: Int,
        daysInMonth: Int,
        dailyWageRate: Double
    ): Long {
        return insertMonth(
            MonthlyRecordEntity(
                year = year,
                month = month,
                totalDaysInMonth = daysInMonth,
                dailyWageRate = dailyWageRate
            )
        )
    }

    @Transaction
    suspend fun applyDailyWageToEntireMonth(monthId: Long, newRate: Double) {
        updateMonthWageRateColumn(monthId, newRate)
        updateWorkedDutiesWageForMonth(monthId, newRate)
    }

    @Query("DELETE FROM document_works")
    suspend fun clearAllDocumentWorks()

    @Query("DELETE FROM daily_duties")
    suspend fun clearAllDuties()

    @Query("DELETE FROM monthly_records")
    suspend fun clearAllMonths()

    @Transaction
    suspend fun replaceAllDataForRestore(
        settings: AppSettingsEntity,
        monthsWithData: List<Triple<MonthlyRecordEntity, List<DailyDutyEntity>, List<DocumentWorkEntity>>>
    ) {
        clearAllDocumentWorks()
        clearAllDuties()
        clearAllMonths()
        upsertSettings(settings.copy(id = 1))
        for ((month, duties, docs) in monthsWithData) {
            val newMonthId = insertMonth(month.copy(id = 0))
            val mappedDuties = duties
                .filter { it.isWorked }
                .map { it.copy(id = 0, monthId = newMonthId, isWorked = true) }
            if (mappedDuties.isNotEmpty()) {
                insertDuties(mappedDuties)
            }
            for (doc in docs) {
                upsertDocumentWork(doc.copy(id = 0, monthId = newMonthId))
            }
        }
    }
}
