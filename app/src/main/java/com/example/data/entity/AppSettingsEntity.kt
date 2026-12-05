package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val mobileNumber: String = "",
    val isOnboarded: Boolean = false,
    val dailyWorkingRate: Double = 700.0,
    val documentWorkRate: Double = 30.0,
    val currencySymbol: String = "₹",
    val pdfIncludeUnworkedDays: Boolean = true,
    val pdfIncludeRemarks: Boolean = true,
    val pdfIncludeFooterCredit: Boolean = true
)
