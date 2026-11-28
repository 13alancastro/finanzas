package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "helper_profiles")
data class HelperProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userAccountId: Long,
    val name: String,
    val totalReceived: Double = 0.0,
    val cashReceived: Double = 0.0,
    val walletReceived: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)
