package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userAccountId: Long,
    val name: String,
    val price: Double,
    val isSold: Boolean = false,
    val soldToClientName: String = "",
    val soldTimestamp: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
