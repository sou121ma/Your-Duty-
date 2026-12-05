package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "monthly_records",
    indices = [Index(value = ["year", "month"], unique = true)]
)
data class MonthlyRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val month: Int, // 1..12
    val totalDaysInMonth: Int,
    val dailyWageRate: Double = 700.0,
    val advanceReceived: Double = 0.0,
    val openingPreviousDue: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)
