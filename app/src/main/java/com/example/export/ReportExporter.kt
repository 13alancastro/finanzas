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
import com.example.data.model.PaymentMethod
import com.example.data.model.ReturnRecord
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
        account: UserAccount?,
        returns: List<ReturnRecord> = emptyList()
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
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 210f, 10f, 10f, paint)

        paint.color = Color.parseColor("#A1F2B9")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 210f, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        val totalAmount = clients.sumOf { it.amountPaid }
        val totalAmountCash = clients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
        val totalAmountWallet = clients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }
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
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.color = Color.parseColor("#2E7D32")
        canvas.drawText("Efectivo: ${currencyFormat.format(totalAmountCash)}", 36f, 168f, textPaint)
        textPaint.color = Color.parseColor("#0277BD")
        canvas.drawText("Wallet: ${currencyFormat.format(totalAmountWallet)}", 220f, 168f, textPaint)

        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#333333")
        canvas.drawText("Clientes: ${clients.size}   |   Completos: $completeDeliveries   |   Con Rechazos: $rejections", 36f, 190f, textPaint)
        canvas.drawText("Devoluciones registradas: ${returns.size} (consultar en el reporte de devoluciones)", 36f, 205f, textPaint)

        // Table Header
        var currentY = 228f
        paint.color = Color.parseColor("#0B6638")
        canvas.drawRect(24f, currentY, pageWidth - 24f, currentY + 24f, paint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText("#", 28f, currentY + 16f, textPaint)
        canvas.drawText("CLIENTE", 48f, currentY + 16f, textPaint)
        canvas.drawText("COBRADO", 160f, currentY + 16f, textPaint)
        canvas.drawText("MÉTODO", 220f, currentY + 16f, textPaint)
        canvas.drawText("PENDIENTE", 270f, currentY + 16f, textPaint)
        canvas.drawText("ESTADO", 335f, currentY + 16f, textPaint)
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

            canvas.drawText(currencyFormat.format(client.amountPaid), 160f, currentY + 15f, textPaint)

            textPaint.color = if (client.paymentMethod == PaymentMethod.WALLET) Color.parseColor("#0277BD") else Color.parseColor("#2E7D32")
            canvas.drawText(client.paymentMethod.label, 220f, currentY + 15f, textPaint)

            if (client.pendingBalance > 0) {
                textPaint.color = Color.parseColor("#C62828")
                canvas.drawText(currencyFormat.format(client.pendingBalance), 270f, currentY + 15f, textPaint)
            } else {
                textPaint.color = Color.parseColor("#666666")
                canvas.drawText("$0.00", 270f, currentY + 15f, textPaint)
            }

            val statusText = if (client.deliveryStatus == DeliveryStatus.COMPLETED) "Completo" else "Rechazos"
            textPaint.color = if (client.deliveryStatus == DeliveryStatus.COMPLETED) Color.parseColor("#0B6638") else Color.parseColor("#D97706")
            canvas.drawText(statusText, 335f, currentY + 15f, textPaint)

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
        account: UserAccount?,
        returns: List<ReturnRecord> = emptyList()
    ): File {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val fileName = "Cocacola_Reporte_Ciclo_${cycle.cycleNumber}_${System.currentTimeMillis()}.csv"
        val csvFile = File(reportsDir, fileName)

        val totalAmount = clients.sumOf { it.amountPaid }
        val totalAmountCash = clients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
        val totalAmountWallet = clients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }
        val totalPending = clients.sumOf { it.pendingBalance }

        val sb = java.lang.StringBuilder()
        sb.append('\uFEFF')
        sb.append("REPORTE DE VENTAS Y COBRANZAS COCA-COLA\n")
        sb.append("Negocio:;\"${account?.businessName ?: "Mi Negocio"}\"\n")
        sb.append("Usuario:;\"${account?.username ?: "Operador"}\"\n")
        sb.append("Ciclo:;\"${cycle.title}\"\n")
        sb.append("Fecha de Liquidación:;\"${dateFormat.format(Date())}\"\n")
        sb.append("Total Cobrado:;\"${currencyFormat.format(totalAmount)}\"\n")
        sb.append("Total Cobrado Efectivo:;\"${currencyFormat.format(totalAmountCash)}\"\n")
        sb.append("Total Cobrado Wallet:;\"${currencyFormat.format(totalAmountWallet)}\"\n")
        sb.append("Total Saldo Pendiente:;\"${currencyFormat.format(totalPending)}\"\n")
        sb.append("Total Clientes:;${clients.size}\n\n")

        sb.append("ID;Cliente;Método de Pago;Monto Cobrado;Saldo Pendiente;Recordatorio Alarma;Teléfono;Dirección;Estado de Entrega;Producto Rechazado;Lleva Obsequio;Notas / Descripción\n")

        clients.forEachIndexed { index, client ->
            val status = if (client.deliveryStatus == DeliveryStatus.COMPLETED) "Pedido Completo" else "Hubo Rechazos"
            val gift = if (client.hasGift) "Sí" else "No"
            val alarmStr = if (client.reminderTimestamp != null) dateFormat.format(Date(client.reminderTimestamp)) else "Ninguno"
            val sanitizedName = client.name.replace("\"", "\"\"")
            val sanitizedNotes = client.description.replace("\"", "\"\"")
            val sanitizedRejected = client.rejectedProduct.replace("\"", "\"\"")

            sb.append("${index + 1};\"$sanitizedName\";\"${client.paymentMethod.label}\";${client.amountPaid};${client.pendingBalance};\"$alarmStr\";\"${client.phone}\";\"${client.address}\";\"$status\";\"$sanitizedRejected\";\"$gift\";\"$sanitizedNotes\"\n")
        }

        sb.append("\nDEVOLUCIONES (${returns.size})\n")
        sb.append("Producto;Cantidad;Unidad;Fecha;Foto;Notas\n")
        returns.forEach { r ->
            val p = r.product.replace("\"", "\"\"")
            val n = r.notes.replace("\"", "\"\"")
            sb.append("\"$p\";${r.quantity};${r.unitLabel};\"${dateFormat.format(Date(r.timestamp))}\";${if (r.photoFileName != null) "Sí" else "No"};\"$n\"\n")
        }

        FileOutputStream(csvFile).use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }

        return csvFile
    }

    fun exportDailyReportPdf(
        context: Context,
        dateTitle: String,
        dateOnly: String,
        myCollected: Double,
        myCollectedCash: Double,
        myCollectedWallet: Double,
        helpersCollected: Double,
        helpersCollectedCash: Double,
        helpersCollectedWallet: Double,
        helpersSummary: String,
        liquidatedAmount: Double,
        liquidatedSummary: String,
        productsSoldCount: Int,
        productsSoldAmount: Double,
        productsSoldSummary: String,
        clients: List<ClientRecord>,
        returns: List<ReturnRecord> = emptyList(),
        account: UserAccount?
    ): File {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val sanitizedDate = dateOnly.replace("-", "").replace("/", "")
        val fileName = "Cocacola_Historial_Diario_${sanitizedDate}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(reportsDir, fileName)

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val paint = Paint()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val grandTotal = myCollected + helpersCollected + productsSoldAmount
        val totalPending = clients.sumOf { it.pendingBalance }
        val completedCount = clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED }
        val rejectedClients = clients.filter { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }
        val photoCount = clients.count { !it.giftPhotoFileName.isNullOrBlank() || it.hasGift }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Header Background
        paint.color = Color.parseColor("#C62828")
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, paint)

        // Header Text
        textPaint.color = Color.WHITE
        textPaint.textSize = 20f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("COCA-COLA - HISTORIAL Y CIERRE DIARIO", 24f, 36f, textPaint)

        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val bizName = account?.businessName ?: "Coca-cola"
        val userLabel = account?.username ?: "Operador"
        canvas.drawText("Fecha: $dateTitle", 24f, 56f, textPaint)
        canvas.drawText("Negocio: $bizName | Operador: $userLabel", 24f, 72f, textPaint)
        canvas.drawText("Emisión: ${dateFormat.format(Date())}", 24f, 86f, textPaint)

        // Summary Card Box
        paint.color = Color.parseColor("#FFF8E1")
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 250f, 10f, 10f, paint)

        paint.color = Color.parseColor("#FFE082")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(24f, 105f, pageWidth - 24f, 250f, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        textPaint.color = Color.parseColor("#B71C1C")
        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("RESUMEN FINANCIERO DEL DÍA", 36f, 124f, textPaint)

        textPaint.textSize = 13f
        textPaint.color = Color.parseColor("#1B5E20")
        canvas.drawText("Gran Total Recaudado: ${currencyFormat.format(grandTotal)}", 36f, 144f, textPaint)

        textPaint.color = if (totalPending > 0) Color.parseColor("#C62828") else Color.parseColor("#333333")
        canvas.drawText("Saldo Pendiente: ${currencyFormat.format(totalPending)}", 300f, 144f, textPaint)

        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#212121")
        canvas.drawText("• Recaudado principalmente: ${currencyFormat.format(myCollected)}", 36f, 162f, textPaint)
        textPaint.color = Color.parseColor("#2E7D32")
        canvas.drawText("   Efectivo: ${currencyFormat.format(myCollectedCash)}", 250f, 162f, textPaint)
        textPaint.color = Color.parseColor("#0277BD")
        canvas.drawText("Wallet: ${currencyFormat.format(myCollectedWallet)}", 400f, 162f, textPaint)

        textPaint.color = Color.parseColor("#212121")
        val helpersTextSafe = if (helpersSummary.isNotBlank() && helpersSummary != "Sin ayudantes registrados") " ($helpersSummary)" else ""
        val helpersDisplay = if (helpersTextSafe.length > 45) helpersTextSafe.take(43) + ".." else helpersTextSafe
        canvas.drawText("• Entregado por ayudantes: ${currencyFormat.format(helpersCollected)}$helpersDisplay", 36f, 180f, textPaint)
        textPaint.color = Color.parseColor("#2E7D32")
        canvas.drawText("   Efectivo: ${currencyFormat.format(helpersCollectedCash)}", 250f, 180f, textPaint)
        textPaint.color = Color.parseColor("#0277BD")
        canvas.drawText("Wallet: ${currencyFormat.format(helpersCollectedWallet)}", 400f, 180f, textPaint)

        textPaint.color = Color.parseColor("#212121")
        val liqSafe = if (liquidatedSummary.isNotBlank() && liquidatedSummary != "Sin liquidaciones entregadas") " ($liquidatedSummary)" else ""
        val liqDisplay = if (liqSafe.length > 50) liqSafe.take(48) + ".." else liqSafe
        canvas.drawText("• Dinero liquidado: ${currencyFormat.format(liquidatedAmount)}$liqDisplay", 36f, 198f, textPaint)

        canvas.drawText("Clientes: ${clients.size} | Completos: $completedCount | Rechazos: ${rejectedClients.size} | Fotos: $photoCount", 36f, 218f, textPaint)
        textPaint.color = Color.parseColor("#616161")
        textPaint.textSize = 9.5f
        canvas.drawText("Gran Total = Mi recaudo + Ayudantes + Productos vendidos", 36f, 236f, textPaint)

        // Table Header
        var currentY = 262f
        fun drawTableHeader(c: android.graphics.Canvas, y: Float) {
            paint.color = Color.parseColor("#C62828")
            c.drawRect(24f, y, pageWidth - 24f, y + 22f, paint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 9f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            c.drawText("#", 28f, y + 15f, textPaint)
            c.drawText("CLIENTE", 46f, y + 15f, textPaint)
            c.drawText("COBRADO", 150f, y + 15f, textPaint)
            c.drawText("MÉTODO", 205f, y + 15f, textPaint)
            c.drawText("PENDIENTE", 255f, y + 15f, textPaint)
            c.drawText("ESTADO", 315f, y + 15f, textPaint)
            c.drawText("FOTO", 370f, y + 15f, textPaint)
            c.drawText("DETALLE / RECHAZO", 410f, y + 15f, textPaint)
        }

        drawTableHeader(canvas, currentY)
        currentY += 24f

        clients.forEachIndexed { index, client ->
            if (currentY > pageHeight - 55f) {
                // Finish current page and start next page
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas

                // Draw small sub-header on continuation page
                paint.color = Color.parseColor("#C62828")
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 30f, paint)
                textPaint.color = Color.WHITE
                textPaint.textSize = 10f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("COCA-COLA - HISTORIAL DIARIO: $dateTitle (Pág. $pageNumber)", 24f, 20f, textPaint)

                currentY = 40f
                drawTableHeader(canvas, currentY)
                currentY += 24f
            }

            // Alternating row background
            if (index % 2 == 0) {
                paint.color = Color.parseColor("#FAFAFA")
                canvas.drawRect(24f, currentY, pageWidth - 24f, currentY + 20f, paint)
            }

            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.color = Color.parseColor("#212121")

            canvas.drawText("${index + 1}", 28f, currentY + 14f, textPaint)

            val nameSafe = if (client.name.length > 20) client.name.take(18) + ".." else client.name
            canvas.drawText(nameSafe, 46f, currentY + 14f, textPaint)

            canvas.drawText(currencyFormat.format(client.amountPaid), 150f, currentY + 14f, textPaint)

            textPaint.color = if (client.paymentMethod == PaymentMethod.WALLET) Color.parseColor("#0277BD") else Color.parseColor("#2E7D32")
            canvas.drawText(client.paymentMethod.label, 205f, currentY + 14f, textPaint)

            if (client.pendingBalance > 0) {
                textPaint.color = Color.parseColor("#C62828")
                canvas.drawText(currencyFormat.format(client.pendingBalance), 255f, currentY + 14f, textPaint)
            } else {
                textPaint.color = Color.parseColor("#757575")
                canvas.drawText("$0.00", 255f, currentY + 14f, textPaint)
            }

            val statusText = if (client.deliveryStatus == DeliveryStatus.COMPLETED) "Completo" else "Rechazo"
            textPaint.color = if (client.deliveryStatus == DeliveryStatus.COMPLETED) Color.parseColor("#2E7D32") else Color.parseColor("#C62828")
            canvas.drawText(statusText, 315f, currentY + 14f, textPaint)

            val hasPhoto = !client.giftPhotoFileName.isNullOrBlank() || client.hasGift
            textPaint.color = if (hasPhoto) Color.parseColor("#0277BD") else Color.parseColor("#757575")
            canvas.drawText(if (hasPhoto) "✓ Sí" else "-", 370f, currentY + 14f, textPaint)

            textPaint.color = Color.parseColor("#424242")
            val note = when {
                client.rejectedProduct.isNotBlank() -> "Rechazó: ${client.rejectedProduct}"
                client.reminderTimestamp != null -> "Alarma: " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(client.reminderTimestamp))
                client.description.isNotBlank() -> client.description
                else -> "-"
            }
            val noteSafe = if (note.length > 26) note.take(24) + ".." else note
            canvas.drawText(noteSafe, 410f, currentY + 14f, textPaint)

            currentY += 20f
        }

        // Empty state in table if no clients
        if (clients.isEmpty()) {
            textPaint.color = Color.parseColor("#757575")
            textPaint.textSize = 10f
            canvas.drawText("No se registraron clientes específicos para esta jornada.", 46f, currentY + 18f, textPaint)
            currentY += 26f
        }

        // Signature lines & Footer
        currentY = (currentY + 25f).coerceAtMost(pageHeight - 45f)
        paint.color = Color.parseColor("#BDBDBD")
        canvas.drawLine(36f, currentY + 20f, 220f, currentY + 20f, paint)
        canvas.drawLine(340f, currentY + 20f, 540f, currentY + 20f, paint)

        textPaint.color = Color.parseColor("#616161")
        textPaint.textSize = 8.5f
        canvas.drawText("Firma del Operador", 85f, currentY + 32f, textPaint)
        canvas.drawText("Firma de Liquidación / Recibido", 365f, currentY + 32f, textPaint)

        canvas.drawText("Coca-cola Gestión Diaria • Reporte generado automáticamente", 24f, pageHeight - 12f, textPaint)

        // Devoluciones en una página separada (se consultan por separado)
        if (returns.isNotEmpty()) {
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas

            paint.color = Color.parseColor("#C62828")
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 60f, paint)
            textPaint.color = Color.WHITE
            textPaint.textSize = 15f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("DEVOLUCIONES - $dateTitle", 24f, 26f, textPaint)
            textPaint.textSize = 10f
            canvas.drawText("Producto devuelto, cantidad y unidad (cajas o unidades)", 24f, 46f, textPaint)

            var ry = 84f
            textPaint.color = Color.parseColor("#C62828")
            textPaint.textSize = 10f
            canvas.drawText("PRODUCTO", 28f, ry, textPaint)
            canvas.drawText("CANT.", 250f, ry, textPaint)
            canvas.drawText("UNIDAD", 310f, ry, textPaint)
            canvas.drawText("FECHA", 375f, ry, textPaint)
            canvas.drawText("FOTO", 510f, ry, textPaint)
            ry += 10f
            canvas.drawLine(24f, ry, pageWidth - 24f, ry, paint)
            ry += 16f

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            returns.take(35).forEach { r ->
                if (ry > pageHeight - 40f) return@forEach
                textPaint.color = Color.parseColor("#212121")
                textPaint.textSize = 9f
                val prod = if (r.product.length > 28) r.product.take(26) + ".." else r.product
                canvas.drawText(prod, 28f, ry, textPaint)
                canvas.drawText(r.quantity.toString(), 250f, ry, textPaint)
                canvas.drawText(r.unitLabel, 310f, ry, textPaint)
                canvas.drawText(SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(r.timestamp)), 375f, ry, textPaint)
                canvas.drawText(if (r.photoFileName != null) "Sí" else "-", 510f, ry, textPaint)
                ry += 18f
            }
        }

        document.finishPage(page)

        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return pdfFile
    }

    /** Reporte exclusivo de devoluciones (PDF). */
    fun exportReturnsPdf(context: Context, returns: List<ReturnRecord>, account: UserAccount?): File {
        val reportsDir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
        val file = File(reportsDir, "Cocacola_Devoluciones_${System.currentTimeMillis()}.pdf")

        val document = PdfDocument()
        val width = 595
        val height = 842
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val canvas = page.canvas
        val paint = Paint()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.parseColor("#C62828")
        canvas.drawRect(0f, 0f, width.toFloat(), 90f, paint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 18f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("COCA-COLA - DEVOLUCIONES", 24f, 40f, textPaint)
        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Negocio: ${account?.businessName ?: "Mi Negocio"} | Usuario: ${account?.username ?: "Operador"}", 24f, 62f, textPaint)
        canvas.drawText("Emitido: ${dateFormat.format(Date())} | Registros: ${returns.size}", 24f, 80f, textPaint)

        var y = 120f
        textPaint.color = Color.parseColor("#C62828")
        textPaint.textSize = 10f
        canvas.drawText("PRODUCTO", 28f, y, textPaint)
        canvas.drawText("CANTIDAD", 290f, y, textPaint)
        canvas.drawText("UNIDAD", 380f, y, textPaint)
        canvas.drawText("FECHA", 455f, y, textPaint)
        y += 8f
        canvas.drawLine(24f, y, width - 24f, y, paint)
        y += 18f

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#212121")
        returns.take(35).forEach { r ->
            if (y > height - 40f) return@forEach
            val prod = if (r.product.length > 32) r.product.take(30) + ".." else r.product
            canvas.drawText(prod, 28f, y, textPaint)
            canvas.drawText(r.quantity.toString(), 290f, y, textPaint)
            canvas.drawText(r.unitLabel, 380f, y, textPaint)
            canvas.drawText(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(r.timestamp)), 455f, y, textPaint)
            if (r.photoFileName != null) canvas.drawText("(foto)", 28f, y + 11f, textPaint)
            y += if (r.photoFileName != null) 28f else 18f
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }

    /** Reporte exclusivo de devoluciones (CSV). */
    fun exportReturnsCsv(context: Context, returns: List<ReturnRecord>, account: UserAccount?): File {
        val reportsDir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
        val file = File(reportsDir, "Cocacola_Devoluciones_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("REPORTE DE DEVOLUCIONES COCA-COLA\n")
        sb.append("Negocio:;\"${account?.businessName ?: "Mi Negocio"}\"\n")
        sb.append("Usuario:;\"${account?.username ?: "Operador"}\"\n")
        sb.append("Emitido:;\"${dateFormat.format(Date())}\"\n")
        sb.append("Total Devoluciones:;${returns.size}\n\n")
        sb.append("Producto;Cantidad;Unidad;Fecha;Foto;Notas\n")
        returns.forEach { r ->
            sb.append("\"${r.product.replace("\"", "\"\"")}\";${r.quantity};${r.unitLabel};\"${dateFormat.format(Date(r.timestamp))}\";\"${if (r.photoFileName != null) "Sí" else "No"}\";\"${r.notes.replace("\"", "\"\"")}\"\n")
        }
        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        return file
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
