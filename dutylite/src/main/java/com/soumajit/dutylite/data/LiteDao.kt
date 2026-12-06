package com.soumajit.dutylite.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LiteDao {

    @Query("SELECT * FROM lite_profile WHERE id = 1")
    fun observeProfile(): Flow<LiteProfileEntity?>

    @Query("SELECT * FROM lite_profile WHERE id = 1")
    suspend fun getProfileOnce(): LiteProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LiteProfileEntity)

    @Query("SELECT * FROM lite_months ORDER BY year ASC, month ASC")
    fun observeMonthsChronological(): Flow<List<LiteMonthEntity>>

    @Query("SELECT * FROM lite_months ORDER BY year ASC, month ASC")
    suspend fun getAllMonthsOnce(): List<LiteMonthEntity>

    @Query("SELECT * FROM lite_months WHERE id = :monthId")
    suspend fun getMonthByIdOnce(monthId: Long): LiteMonthEntity?

    @Query("SELECT * FROM lite_months WHERE year = :year AND month = :month LIMIT 1")
    suspend fun getMonthByYearAndMonth(year: Int, month: Int): LiteMonthEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMonth(month: LiteMonthEntity): Long

    @Update
    suspend fun updateMonth(month: LiteMonthEntity)

    @Delete
    suspend fun deleteMonth(month: LiteMonthEntity)

    @Query("SELECT * FROM lite_work_entries ORDER BY dayOfMonth ASC, createdAt ASC, id ASC")
    fun observeAllEntries(): Flow<List<LiteWorkEntryEntity>>

    @Query("SELECT * FROM lite_work_entries ORDER BY dayOfMonth ASC, createdAt ASC, id ASC")
    suspend fun getAllEntriesOnce(): List<LiteWorkEntryEntity>

    @Query("SELECT * FROM lite_work_entries WHERE monthId = :monthId ORDER BY dayOfMonth ASC, createdAt ASC, id ASC")
    fun observeEntriesForMonth(monthId: Long): Flow<List<LiteWorkEntryEntity>>

    @Query("SELECT * FROM lite_work_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: Long): LiteWorkEntryEntity?

    @Query(
        "SELECT COUNT(*) FROM lite_work_entries " +
            "WHERE monthId = :monthId AND dayOfMonth = :dayOfMonth AND id != :excludeId"
    )
    suspend fun countEntriesForDate(monthId: Long, dayOfMonth: Int, excludeId: Long = -1L): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: LiteWorkEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: LiteWorkEntryEntity)

    @Query("DELETE FROM lite_work_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)

    @Query("DELETE FROM lite_work_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM lite_months")
    suspend fun deleteAllMonths()

    @Transaction
    suspend fun replaceAllDataForRestore(
        profile: LiteProfileEntity,
        monthsWithEntries: List<Pair<LiteMonthEntity, List<LiteWorkEntryEntity>>>
    ) {
        deleteAllEntries()
        deleteAllMonths()
        upsertProfile(profile.copy(id = 1))
        monthsWithEntries.forEach { (month, entries) ->
            val newMonthId = insertMonth(month.copy(id = 0L))
            entries.forEach { entry ->
                insertEntry(entry.copy(id = 0L, monthId = newMonthId))
            }
        }
    }
}
