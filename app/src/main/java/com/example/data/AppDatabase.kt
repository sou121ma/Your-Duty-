package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.DutyDao
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.data.entity.MonthlyRecordEntity

@Database(
    entities = [
        AppSettingsEntity::class,
        MonthlyRecordEntity::class,
        DailyDutyEntity::class,
        DocumentWorkEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dutyDao(): DutyDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE monthly_records ADD COLUMN dailyWageRate REAL NOT NULL DEFAULT 700.0")
                db.execSQL("ALTER TABLE daily_duties ADD COLUMN dailyWage REAL DEFAULT NULL")
                db.execSQL(
                    """
                    UPDATE monthly_records
                    SET dailyWageRate = COALESCE(
                        (SELECT dailyWorkingRate FROM app_settings WHERE id = 1),
                        700.0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE daily_duties
                    SET dailyWage = (
                        SELECT dailyWageRate FROM monthly_records WHERE monthly_records.id = daily_duties.monthId
                    )
                    WHERE isWorked = 1
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_duties_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        monthId INTEGER NOT NULL,
                        dayOfMonth INTEGER NOT NULL,
                        isWorked INTEGER NOT NULL,
                        place TEXT NOT NULL,
                        autoTotoExpense REAL NOT NULL,
                        metroExpense REAL NOT NULL,
                        trainExpense REAL NOT NULL,
                        busExpense REAL NOT NULL,
                        lunchExpense REAL NOT NULL,
                        otherExpense REAL NOT NULL,
                        remarks TEXT NOT NULL,
                        dailyWage REAL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(monthId) REFERENCES monthly_records(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO daily_duties_new (
                        id, monthId, dayOfMonth, isWorked, place,
                        autoTotoExpense, metroExpense, trainExpense, busExpense,
                        lunchExpense, otherExpense, remarks, dailyWage, createdAt
                    )
                    SELECT
                        id, monthId, dayOfMonth, isWorked, place,
                        autoTotoExpense, metroExpense, trainExpense, busExpense,
                        lunchExpense, otherExpense, remarks, dailyWage, id
                    FROM daily_duties
                    WHERE isWorked = 1
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE daily_duties")
                db.execSQL("ALTER TABLE daily_duties_new RENAME TO daily_duties")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_duties_monthId ON daily_duties(monthId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_duties_monthId_dayOfMonth ON daily_duties(monthId, dayOfMonth)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "your_duty_list.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
