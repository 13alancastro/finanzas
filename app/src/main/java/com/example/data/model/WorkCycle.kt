package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_cycles")
data class WorkCycle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userAccountId: Long,
    val cycleNumber: Int = 1,
    val title: String = "Ciclo de Trabajo",
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null,
    val status: String = "ACTIVE", // "ACTIVE", "LIQUIDATED"
    val totalCollected: Double = 0.0,
    val totalCollectedCash: Double = 0.0,
    val totalCollectedWallet: Double = 0.0,
    val totalPending: Double = 0.0,
    val totalClients: Int = 0,
    val completeDeliveries: Int = 0,
    val rejectedDeliveries: Int = 0,
    val notes: String = ""
)
