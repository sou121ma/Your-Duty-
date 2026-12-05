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
    version = 2,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "your_duty_list.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
