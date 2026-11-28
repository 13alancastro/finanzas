package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cash_liquidations")
data class CashLiquidationRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userAccountId: Long,
    val cycleId: Long,
    val type: String,
    val amount: Double,
    /** Parte del monto que corresponde al dinero entregado por los ayudantes. */
    val helpersAmount: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = ""
)
