package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Registro de un producto devuelto (por cajas o por unidades), con foto opcional. */
@Entity(tableName = "return_records")
data class ReturnRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userAccountId: Long,
    val cycleId: Long = 0L,
    val product: String,
    val quantity: Int,
    val unit: String = "UNIDADES", // UNIDADES o CAJAS
    val photoFileName: String? = null,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    val unitLabel: String get() = if (unit == "CAJAS") "Cajas" else "Unidades"
}
