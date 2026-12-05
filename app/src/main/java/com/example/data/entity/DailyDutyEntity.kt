package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_duties",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthId"]),
        Index(value = ["monthId", "dayOfMonth"])
    ]
)
data class DailyDutyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: Long,
    val dayOfMonth: Int, // 1..31
    val isWorked: Boolean = true,
    val place: String = "",
    val autoTotoExpense: Double = 0.0,
    val metroExpense: Double = 0.0,
    val trainExpense: Double = 0.0,
    val busExpense: Double = 0.0,
    val lunchExpense: Double = 0.0,
    val otherExpense: Double = 0.0,
    val remarks: String = "",
    val dailyWage: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val journeyExpense: Double
        get() = autoTotoExpense + metroExpense + trainExpense + busExpense + lunchExpense

    val totalDailyExpense: Double
        get() = journeyExpense + otherExpense
}
