package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.ClientRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale.US)
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun exportToPdf(
        context: Context,
        cycle: WorkCycle,
        clients: List<ClientRecord>,
        account: UserAccount?
    ): File {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val fileName = "Cocacola_Reporte_Ciclo_${cycle.cycleNumber}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(reportsDir, fileName)

        val document = PdfDocument()
        val pageWidth = 595 // A4 standard width in points at 72dpi
        val pageHeight = 842 // A4 standard height

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header Background
        paint.color = Color.parseColor("#0B6638")
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, paint)

        // Header Text
        textPaint.color = Color.WHITE
        textPaint.textSize = 22f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("COCA-COLA - REPORTE DE LIQUIDACIÓN", 24f, 40f, textPaint)

        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val bizName = account?.businessName ?: "Mi Negocio"
        val userLabel = account?.username ?: "Operador"
        canvas.drawText("Negocio: $bizName | Usuario: $userLabel", 24f, 62f, textPaint)
        canvas.drawText("Fecha de emisión: ${dateFormat.format(Date())}", 24f, 80f, textPaint)

        // Summary Card Box
        paint.color = Color.parseColor("#EBF5EE")
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 195f, 10f, 10f, paint)

        paint.color = Color.parseColor("#A1F2B9")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 195f, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        val totalAmount = clients.sumOf { it.amountPaid }
        val totalPending = clients.sumOf { it.pendingBalance }
        val completeDeliveries = clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED }
        val rejections = clients.count { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }

        textPaint.color = Color.parseColor("#0B6638")
        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("RESUMEN DEL CICLO: ${cycle.title}", 36f, 126f, textPaint)

        textPaint.textSize = 14f
        textPaint.color = Color.parseColor("#101511")
        canvas.drawText("Total Cobrado: ${currencyFormat.format(totalAmount)}", 36f, 148f, textPaint)

        textPaint.color = if (totalPending > 0) Color.parseColor("#C62828") else Color.parseColor("#101511")
        canvas.drawText("Saldo Pendiente / Por Cobrar: ${currencyFormat.format(totalPending)}", 270f, 148f, textPaint)

        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#333333")
        canvas.drawText("Clientes: ${clients.size}   |   Completos: $completeDeliveries   |   Con Rechazos: $rejections", 36f, 172f, textPaint)

        // Table Header
        var currentY = 215f
        paint.color = Color.parseColor("#0B6638")
        canvas.drawRect(24f, currentY, pageWidth - 24f, currentY + 24f, paint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText("#", 28f, currentY + 16f, textPaint)
        canvas.drawText("CLIENTE", 48f, currentY + 16f, textPaint)
        canvas.drawText("COBRADO", 175f, currentY + 16f, textPaint)
        canvas.drawText("PENDIENTE", 245f, currentY + 16f, textPaint)
        canvas.drawText("ESTADO", 325f, currentY + 16f, textPaint)
        canvas.drawText("ALARMA / NOTAS", 400f, currentY + 16f, textPaint)

        currentY += 26f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 9f

        clients.forEachIndexed { index, client ->
            if (currentY > pageHeight - 50f) {
                return@forEachIndexed
            }

            // Alternating row background
            if (index % 2 == 0) {
                paint.color = Color.parseColor("#F9FBF9")
                canvas.drawRect(24f, currentY, pageWidth - 24f, currentY + 22f, paint)
            }

            textPaint.color = Color.parseColor("#222222")
            canvas.drawText("${index + 1}", 28f, currentY + 15f, textPaint)

            val clientNameSafe = if (client.name.length > 20) client.name.take(18) + ".." else client.name
            canvas.drawText(clientNameSafe, 48f, currentY + 15f, textPaint)

            canvas.drawText(currencyFormat.format(client.amountPaid), 175f, currentY + 15f, textPaint)

            if (client.pendingBalance > 0) {
                textPaint.color = Color.parseColor("#C62828")
                canvas.drawText(currencyFormat.format(client.pendingBalance), 245f, currentY + 15f, textPaint)
            } else {
                textPaint.color = Color.parseColor("#666666")
                canvas.drawText("$0.00", 245f, currentY + 15f, textPaint)
            }

            val statusText = if (client.deliveryStatus == DeliveryStatus.COMPLETED) "Completo" else "Rechazos"
            textPaint.color = if (client.deliveryStatus == DeliveryStatus.COMPLETED) Color.parseColor("#0B6638") else Color.parseColor("#D97706")
            canvas.drawText(statusText, 325f, currentY + 15f, textPaint)

            textPaint.color = Color.parseColor("#333333")
            val alarmNote = when {
                client.reminderTimestamp != null -> "⏰ " + dateFormat.format(Date(client.reminderTimestamp))
                client.rejectedProduct.isNotBlank() -> "Rechazo: " + client.rejectedProduct
                client.description.isNotBlank() -> client.description
                else -> "-"
            }
            val detailSafe = if (alarmNote.length > 25) alarmNote.take(23) + ".." else alarmNote
            canvas.drawText(detailSafe, 400f, currentY + 15f, textPaint)

            currentY += 22f
        }

        // Footer
        paint.color = Color.parseColor("#CCCCCC")
        canvas.drawLine(24f, pageHeight - 35f, pageWidth - 24f, pageHeight - 35f, paint)

        textPaint.color = Color.parseColor("#666666")
        textPaint.textSize = 9f
        canvas.drawText("Generado automáticamente por Coca-cola - Control de preventa, cobros y recordatorios", 24f, pageHeight - 20f, textPaint)

        document.finishPage(page)

        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return pdfFile
    }

    fun exportToCsv(
        context: Context,
        cycle: WorkCycle,
        clients: List<ClientRecord>,
        account: UserAccount?
    ): File {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val fileName = "Cocacola_Reporte_Ciclo_${cycle.cycleNumber}_${System.currentTimeMillis()}.csv"
        val csvFile = File(reportsDir, fileName)

        val totalAmount = clients.sumOf { it.amountPaid }
        val totalPending = clients.sumOf { it.pendingBalance }

        val sb = java.lang.StringBuilder()
        sb.append('\uFEFF')
        sb.append("REPORTE DE VENTAS Y COBRANZAS COCA-COLA\n")
        sb.append("Negocio:;\"${account?.businessName ?: "Mi Negocio"}\"\n")
        sb.append("Usuario:;\"${account?.username ?: "Operador"}\"\n")
        sb.append("Ciclo:;\"${cycle.title}\"\n")
        sb.append("Fecha de Liquidación:;\"${dateFormat.format(Date())}\"\n")
        sb.append("Total Cobrado:;\"${currencyFormat.format(totalAmount)}\"\n")
        sb.append("Total Saldo Pendiente:;\"${currencyFormat.format(totalPending)}\"\n")
        sb.append("Total Clientes:;${clients.size}\n\n")

        sb.append("ID;Cliente;Monto Cobrado;Saldo Pendiente;Recordatorio Alarma;Teléfono;Dirección;Estado de Entrega;Producto Rechazado;Lleva Obsequio;Notas / Descripción\n")

        clients.forEachIndexed { index, client ->
            val status = if (client.deliveryStatus == DeliveryStatus.COMPLETED) "Pedido Completo" else "Hubo Rechazos"
            val gift = if (client.hasGift) "Sí" else "No"
            val alarmStr = if (client.reminderTimestamp != null) dateFormat.format(Date(client.reminderTimestamp)) else "Ninguno"
            val sanitizedName = client.name.replace("\"", "\"\"")
            val sanitizedNotes = client.description.replace("\"", "\"\"")
            val sanitizedRejected = client.rejectedProduct.replace("\"", "\"\"")

            sb.append("${index + 1};\"$sanitizedName\";${client.amountPaid};${client.pendingBalance};\"$alarmStr\";\"${client.phone}\";\"${client.address}\";\"$status\";\"$sanitizedRejected\";\"$gift\";\"$sanitizedNotes\"\n")
        }

        FileOutputStream(csvFile).use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }

        return csvFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, title)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
