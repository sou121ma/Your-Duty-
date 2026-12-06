package com.soumajit.dutylite.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "lite_profile")
data class LiteProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val mobileNumber: String = "",
    val dailyWage: Double = 700.0,
    val isRegistered: Boolean = false
)

@Entity(
    tableName = "lite_months",
    indices = [Index(value = ["year", "month"], unique = true)]
)
data class LiteMonthEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val month: Int, // 1..12
    val dailyWageRate: Double = 700.0,
    val advanceReceived: Double = 0.0,
    val openingPreviousDue: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lite_work_entries",
    foreignKeys = [
        ForeignKey(
            entity = LiteMonthEntity::class,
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
data class LiteWorkEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: Long,
    val dayOfMonth: Int, // 1..31
    val place: String = "",
    val autoToto: Double = 0.0,
    val metro: Double = 0.0,
    val train: Double = 0.0,
    val bus: Double = 0.0,
    val lunch: Double = 0.0,
    val other: Double = 0.0,
    val remarks: String = "",
    val dailyWage: Double = 700.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val journeyExpense: Double
        get() = autoToto + metro + train + bus + lunch

    val totalExpense: Double
        get() = journeyExpense + other
}
