package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document_works",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["monthId"])]
)
data class DocumentWorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: Long,
    val dayOfMonth: Int, // 1..31
    val documentCount: Int,
    val ratePerDocument: Double = 30.0,
    val remarks: String = ""
) {
    val totalAmount: Double
        get() = documentCount * ratePerDocument
}
