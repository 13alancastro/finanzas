package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "helper_contributions")
data class HelperContribution(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val helperProfileId: Long,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val timestamp: Long = System.currentTimeMillis()
)
