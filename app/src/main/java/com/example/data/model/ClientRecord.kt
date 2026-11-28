package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeliveryStatus {
    COMPLETED,
    HAS_REJECTIONS
}

/** Método con el que el cliente pagó su pedido. */
enum class PaymentMethod {
    CASH,
    WALLET;

    val label: String
        get() = if (this == CASH) "Efectivo" else "Wallet"
}

@Entity(tableName = "clients")
data class ClientRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cycleId: Long,
    val userAccountId: Long,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val amountPaid: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val pendingBalance: Double = 0.0,
    val reminderTimestamp: Long? = null,
    val reminderNote: String = "",
    val isReminderDismissed: Boolean = false,
    val description: String = "",
    val deliveryStatus: DeliveryStatus = DeliveryStatus.COMPLETED,
    val rejectedProduct: String = "",
    val hasGift: Boolean = false,
    val giftPhotoFileName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
