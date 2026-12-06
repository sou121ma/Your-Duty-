package com.soumajit.dutylite.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LiteProfileEntity::class,
        LiteMonthEntity::class,
        LiteWorkEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LiteDatabase : RoomDatabase() {
    abstract fun liteDao(): LiteDao

    companion object {
        @Volatile
        private var INSTANCE: LiteDatabase? = null

        fun getInstance(context: Context): LiteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LiteDatabase::class.java,
                    "duty_lite.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
