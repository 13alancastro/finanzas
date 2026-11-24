package com.example.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.text.NumberFormat
import java.util.Locale

class PaymentReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val clientName = intent.getStringExtra(EXTRA_CLIENT_NAME) ?: "Cliente"
        val pendingAmount = intent.getDoubleExtra(EXTRA_PENDING_AMOUNT, 0.0)
        val clientId = intent.getLongExtra(EXTRA_CLIENT_ID, 0L)
        val reminderNote = intent.getStringExtra(EXTRA_NOTE) ?: ""

        val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US)
        val formattedAmount = currencyFormat.format(pendingAmount)

        createNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CLIENT_ID, clientId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            clientId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val title = "⏰ Recordatorio de Pago - $clientName"
        val content = if (pendingAmount > 0) {
            "Cobro pendiente de $formattedAmount" + if (reminderNote.isNotBlank()) " ($reminderNote)" else ""
        } else {
            "Cobro programado para hoy" + if (reminderNote.isNotBlank()) ": $reminderNote" else ""
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_cocacola)
            .setColor(0xFFD81A24.toInt())
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$content\nToca para abrir Coca-cola y registrar el pago."))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            if (notificationManager.areNotificationsEnabled()) {
                notificationManager.notify(clientId.toInt(), notification)
            }
        } catch (_: SecurityException) {
            // Handled gracefully if notifications are blocked
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Recordatorios de Pago"
            val descriptionText = "Alarmas y recordatorios de cobro a clientes con saldo pendiente"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "misaldo_payment_reminders"
        const val ACTION_PAYMENT_REMINDER = "com.aistudio.misaldo.ACTION_PAYMENT_REMINDER"
        const val EXTRA_CLIENT_ID = "extra_client_id"
        const val EXTRA_CLIENT_NAME = "extra_client_name"
        const val EXTRA_PENDING_AMOUNT = "extra_pending_amount"
        const val EXTRA_NOTE = "extra_note"
    }
}
