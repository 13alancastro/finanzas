package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_collection_records",
    indices = [Index(value = ["userAccountId", "dateKey"], unique = true)]
)
data class DailyCollectionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userAccountId: Long,
    val cycleId: Long,
    val dateKey: String,
    val totalCollected: Double,
    val clientCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)
