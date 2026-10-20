package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_accounts")
data class UserAccount(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val username: String,
    val businessName: String,
    val role: String = "Administrador",
    val pin: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
