package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_collection_records"
)
data class DailyCollectionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userAccountId: Long,
    val cycleId: Long,
    val dateKey: String,
    val dateOnly: String = "",
    val totalCollected: Double,
    val clientCount: Int,
    val myCollectedAmount: Double = 0.0,
    val myCollectedCash: Double = 0.0,
    val myCollectedWallet: Double = 0.0,
    val productsSoldCount: Int = 0,
    val productsSoldAmount: Double = 0.0,
    val productsSoldSummary: String = "",
    val helpersCollectedAmount: Double = 0.0,
    val helpersCollectedCash: Double = 0.0,
    val helpersCollectedWallet: Double = 0.0,
    val helpersSummary: String = "",
    val rejectedClientsCount: Int = 0,
    val rejectedClientsSummary: String = "",
    val liquidatedAmount: Double = 0.0,
    val liquidatedSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
