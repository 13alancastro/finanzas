package com.example.ui.dialogs

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.ClientRecord
import com.example.data.model.DailyCollectionRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductItem
import com.example.data.model.WorkCycle
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DailyCalendarDialog(
    dailyCollections: List<DailyCollectionRecord>,
    activeCycle: WorkCycle?,
    currentClients: List<ClientRecord>,
    allAccountClients: List<ClientRecord>,
    helperProfiles: List<HelperProfile>,
    cashLiquidations: List<CashLiquidationRecord>,
    soldProducts: List<ProductItem>,
    onExportDailyPdf: (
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
        clients: List<ClientRecord>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val now = remember { Calendar.getInstance() }

    var displayedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(now.get(Calendar.DAY_OF_MONTH)) }

    // State for viewing full-size photo
    var viewingPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewingPhotoClientName by remember { mutableStateOf("") }

    // Month names in Spanish
    val monthNames = remember {
        listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )
    }

    val daysOfWeek = remember { listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom") }

    // Calculate calendar grid metrics
    val cal = remember(displayedYear, displayedMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val firstDayOfWeek = remember(cal) {
        (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    val daysInMonth = remember(cal) {
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val isCurrentMonthToday = (now.get(Calendar.YEAR) == displayedYear && now.get(Calendar.MONTH) == displayedMonth)
    val todayDayNumber = if (isCurrentMonthToday) now.get(Calendar.DAY_OF_MONTH) else -1

    // Helper function to match a day to historical closed records
    fun getRecordsForDay(day: Int): List<DailyCollectionRecord> {
        val targetDayStr = String.format(Locale.US, "%04d-%02d-%02d", displayedYear, displayedMonth + 1, day)
        val altDayStr = String.format(Locale.US, "%02d/%02d/%04d", day, displayedMonth + 1, displayedYear)
        return dailyCollections.filter { record ->
            record.dateOnly == targetDayStr ||
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(record.createdAt)) == targetDayStr ||
                    record.dateKey.contains(altDayStr)
        }
    }

    // Records for the selected day
    val selectedDayRecords = remember(displayedYear, displayedMonth, selectedDay, dailyCollections) {
        getRecordsForDay(selectedDay)
    }

    val isSelectedDayToday = isCurrentMonthToday && selectedDay == todayDayNumber

    // Formatted date strings for selected date
    val selectedTargetDayStr = remember(displayedYear, displayedMonth, selectedDay) {
        String.format(Locale.US, "%04d-%02d-%02d", displayedYear, displayedMonth + 1, selectedDay)
    }

    val selectedDateDisplay = remember(displayedYear, displayedMonth, selectedDay) {
        val selCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, selectedDay)
        }
        val dayNameFormat = SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", Locale("es", "ES"))
        val raw = dayNameFormat.format(selCal.time)
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("es", "ES")) else it.toString() }
    }

    // Clients attended on the selected day
    val selectedDayClients = remember(
        displayedYear,
        displayedMonth,
        selectedDay,
        selectedDayRecords,
        allAccountClients,
        currentClients,
        isSelectedDayToday
    ) {
        val cycleIds = selectedDayRecords.map { it.cycleId }.toSet()
        val found = allAccountClients.filter { client ->
            (cycleIds.isNotEmpty() && cycleIds.contains(client.cycleId)) ||
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(client.timestamp)) == selectedTargetDayStr
        }.toMutableList()

        if (isSelectedDayToday) {
            currentClients.forEach { c ->
                if (found.none { it.id == c.id }) {
                    found.add(c)
                }
            }
        }
        found.distinctBy { it.id }
    }

    // Filtered lists for photos and rejections
    val clientsWithPhotos = remember(selectedDayClients) {
        selectedDayClients.filter { !it.giftPhotoFileName.isNullOrBlank() || it.hasGift }
    }

    val clientsWithRejections = remember(selectedDayClients) {
        selectedDayClients.filter { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }
    }

    // Aggregate numbers for the selected day
    val dayMyCollected = remember(selectedDayRecords, selectedDayClients, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.myCollectedAmount }
        } else {
            selectedDayClients.sumOf { it.amountPaid }
        }
    }

    val dayMyCollectedCash = remember(selectedDayRecords, selectedDayClients) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.myCollectedCash }
        } else {
            selectedDayClients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
        }
    }

    val dayMyCollectedWallet = remember(selectedDayRecords, selectedDayClients) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.myCollectedWallet }
        } else {
            selectedDayClients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }
        }
    }

    val dayHelpersCollected = remember(selectedDayRecords, helperProfiles, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.helpersCollectedAmount }
        } else if (isSelectedDayToday) {
            helperProfiles.sumOf { it.totalReceived }
        } else 0.0
    }

    val dayHelpersCollectedCash = remember(selectedDayRecords, helperProfiles, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.helpersCollectedCash }
        } else if (isSelectedDayToday) {
            helperProfiles.sumOf { it.cashReceived }
        } else 0.0
    }

    val dayHelpersCollectedWallet = remember(selectedDayRecords, helperProfiles, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.helpersCollectedWallet }
        } else if (isSelectedDayToday) {
            helperProfiles.sumOf { it.walletReceived }
        } else 0.0
    }

    val dayHelpersSummary = remember(selectedDayRecords, helperProfiles, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.joinToString("; ") { it.helpersSummary }
        } else if (isSelectedDayToday) {
            if (helperProfiles.isNotEmpty()) {
                helperProfiles.joinToString("; ") { "${it.name}: ${currencyFormat.format(it.totalReceived)}" }
            } else {
                "Sin ayudantes registrados hoy"
            }
        } else {
            "Sin ayudantes registrados"
        }
    }

    val dayLiquidatedAmount = remember(selectedDayRecords, cashLiquidations, activeCycle, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.sumOf { it.liquidatedAmount }
        } else if (isSelectedDayToday) {
            cashLiquidations.filter { it.cycleId == activeCycle?.id }.sumOf { it.amount }
        } else 0.0
    }

    val dayLiquidatedSummary = remember(selectedDayRecords, cashLiquidations, activeCycle, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) {
            selectedDayRecords.joinToString("; ") { it.liquidatedSummary }
        } else if (isSelectedDayToday) {
            val list = cashLiquidations.filter { it.cycleId == activeCycle?.id }
            if (list.isNotEmpty()) {
                list.joinToString("; ") { "${if (it.type == "PARTIAL") "Parcial" else "Total"}: ${currencyFormat.format(it.amount)}" }
            } else "Sin liquidaciones registradas hoy"
        } else "Sin liquidaciones"
    }

    val daySoldProductsCount = remember(selectedDayRecords, soldProducts, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) selectedDayRecords.sumOf { it.productsSoldCount }
        else if (isSelectedDayToday) soldProducts.size else 0
    }

    val daySoldProductsAmount = remember(selectedDayRecords, soldProducts, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) selectedDayRecords.sumOf { it.productsSoldAmount }
        else if (isSelectedDayToday) soldProducts.sumOf { it.price } else 0.0
    }

    val daySoldProductsSummary = remember(selectedDayRecords, soldProducts, isSelectedDayToday) {
        if (selectedDayRecords.isNotEmpty()) selectedDayRecords.joinToString("; ") { it.productsSoldSummary }
        else if (isSelectedDayToday && soldProducts.isNotEmpty()) {
            soldProducts.joinToString(", ") { "${it.name} (${currencyFormat.format(it.price)})" }
        } else "Ninguno"
    }

    val dayGrandTotal = remember(dayMyCollected, dayHelpersCollected, daySoldProductsAmount) {
        dayMyCollected + dayHelpersCollected + daySoldProductsAmount
    }

    // Total collected this displayed month
    val monthTotalCollected = remember(displayedYear, displayedMonth, dailyCollections) {
        val prefix = String.format(Locale.US, "%04d-%02d", displayedYear, displayedMonth + 1)
        dailyCollections.filter {
            it.dateOnly.startsWith(prefix) ||
                    SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.createdAt)) == prefix
        }.sumOf { it.totalCollected }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 760.dp)
                .testTag("daily_calendar_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Calendario Diario",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Historial de clientes, fotos, rechazos y ayudantes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Month Navigator Bar
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (displayedMonth == 0) {
                                    displayedMonth = 11
                                    displayedYear -= 1
                                } else {
                                    displayedMonth -= 1
                                }
                                selectedDay = 1
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior")
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${monthNames[displayedMonth]} $displayedYear",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total mes: ${currencyFormat.format(monthTotalCollected)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    displayedYear = now.get(Calendar.YEAR)
                                    displayedMonth = now.get(Calendar.MONTH)
                                    selectedDay = now.get(Calendar.DAY_OF_MONTH)
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .padding(end = 4.dp)
                            ) {
                                Text("Hoy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = {
                                    if (displayedMonth == 11) {
                                        displayedMonth = 0
                                        displayedYear += 1
                                    } else {
                                        displayedMonth += 1
                                    }
                                    selectedDay = 1
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Weekday Headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    daysOfWeek.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Calendar Grid
                val totalCells = firstDayOfWeek + daysInMonth
                val totalRows = (totalCells + 6) / 7

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (row in 0 until totalRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNumber = cellIndex - firstDayOfWeek + 1

                                if (dayNumber in 1..daysInMonth) {
                                    val isSelected = (dayNumber == selectedDay)
                                    val isToday = (dayNumber == todayDayNumber)
                                    val recordsForCell = getRecordsForDay(dayNumber)
                                    val hasHistory = recordsForCell.isNotEmpty()

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                    hasHistory -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedDay = dayNumber },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNumber.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday || hasHistory) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    isToday -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )

                                            // Green dot if day has closed history
                                            if (hasHistory) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFF2E7D32)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // Detail Header for the Selected Day
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDateDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isSelectedDayToday) {
                            Text(
                                text = "• Jornada de hoy (En tiempo real)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Bold
                            )
                        } else if (selectedDayRecords.isNotEmpty()) {
                            Text(
                                text = "• ${selectedDayRecords.size} ruta(s) cerrada(s) registrada(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0277BD),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Button to Export PDF for this specific day
                    Button(
                        onClick = {
                            onExportDailyPdf(
                                selectedDateDisplay,
                                selectedTargetDayStr,
                                dayMyCollected,
                                dayMyCollectedCash,
                                dayMyCollectedWallet,
                                dayHelpersCollected,
                                dayHelpersCollectedCash,
                                dayHelpersCollectedWallet,
                                dayHelpersSummary,
                                dayLiquidatedAmount,
                                dayLiquidatedSummary,
                                daySoldProductsCount,
                                daySoldProductsAmount,
                                daySoldProductsSummary,
                                selectedDayClients
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Exportar PDF",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Exportar PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Check if day has data (either closed records, today's active route, or attended clients)
                val hasDayData = selectedDayRecords.isNotEmpty() || (isSelectedDayToday && (currentClients.isNotEmpty() || helperProfiles.isNotEmpty())) || selectedDayClients.isNotEmpty()

                if (hasDayData) {
                    // 1. Resumen Financiero del Día
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Balance del Día",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Total: ${currencyFormat.format(dayGrandTotal)}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(10.dp))

                            // 1. Dinero que yo recogí principalmente
                            DetailSectionRow(
                                icon = Icons.Default.Person,
                                iconColor = MaterialTheme.colorScheme.primary,
                                title = "Dinero que recolecté principalmente",
                                amount = currencyFormat.format(dayMyCollected),
                                description = "${selectedDayClients.size} clientes atendidos"
                            )
                            Text(
                                text = "Efectivo: ${currencyFormat.format(dayMyCollectedCash)} · Wallet: ${currencyFormat.format(dayMyCollectedWallet)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 34.dp, top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // 2. Dinero recolectado por cada ayudante
                            DetailSectionRow(
                                icon = Icons.Default.Group,
                                iconColor = Color(0xFF0277BD),
                                title = "Dinero que me dio cada ayudante",
                                amount = currencyFormat.format(dayHelpersCollected),
                                description = if (dayHelpersSummary.isNotBlank()) dayHelpersSummary else "Sin entregas de ayudantes"
                            )
                            Text(
                                text = "Efectivo: ${currencyFormat.format(dayHelpersCollectedCash)} · Wallet: ${currencyFormat.format(dayHelpersCollectedWallet)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 34.dp, top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // 3. Dinero que liquidé
                            DetailSectionRow(
                                icon = Icons.Default.ReceiptLong,
                                iconColor = Color(0xFF2E7D32),
                                title = "Dinero liquidado",
                                amount = currencyFormat.format(dayLiquidatedAmount),
                                description = if (dayLiquidatedSummary.isNotBlank()) dayLiquidatedSummary else "Sin liquidaciones registradas"
                            )

                            if (daySoldProductsCount > 0 || daySoldProductsAmount > 0.0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                DetailSectionRow(
                                    icon = Icons.Default.Inventory2,
                                    iconColor = Color(0xFF7B1FA2),
                                    title = "Productos disponibles vendidos",
                                    amount = currencyFormat.format(daySoldProductsAmount),
                                    description = "$daySoldProductsCount unidad(es) ($daySoldProductsSummary)"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. FOTOS TOMADAS EN EL DÍA
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Fotos tomadas en el día",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "${clientsWithPhotos.size} foto(s)",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (clientsWithPhotos.isNotEmpty()) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(clientsWithPhotos, key = { it.id }) { client ->
                                        val bitmap = remember(client.giftPhotoFileName) {
                                            if (!client.giftPhotoFileName.isNullOrBlank()) {
                                                val file = File(context.filesDir, "gift_photos/${client.giftPhotoFileName}")
                                                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                                            } else null
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 2.dp,
                                            modifier = Modifier
                                                .width(110.dp)
                                                .clickable {
                                                    if (bitmap != null) {
                                                        viewingPhotoBitmap = bitmap
                                                        viewingPhotoClientName = client.name
                                                    }
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                if (bitmap != null) {
                                                    Image(
                                                        bitmap = bitmap.asImageBitmap(),
                                                        contentDescription = "Foto de ${client.name}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(90.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier.size(90.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.CardGiftcard,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(32.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = client.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "Toca para ver",
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No se registraron fotos u obsequios para este día.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. RECHAZOS DEL DÍA
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (clientsWithRejections.isNotEmpty()) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (clientsWithRejections.isNotEmpty()) Color(0xFFC62828) else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Rechazos del Día",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (clientsWithRejections.isNotEmpty()) Color(0xFFB71C1C) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (clientsWithRejections.isNotEmpty()) Color(0xFFC62828) else Color(0xFF2E7D32)
                                ) {
                                    Text(
                                        text = "${clientsWithRejections.size} rechazo(s)",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (clientsWithRejections.isNotEmpty()) {
                                clientsWithRejections.forEach { client ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = client.name,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color(0xFFB71C1C)
                                                )
                                                Text(
                                                    text = "Cobrado: ${currencyFormat.format(client.amountPaid)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (client.rejectedProduct.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Producto rechazado: ${client.rejectedProduct}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFC62828),
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "✓ ¡Excelente! No se registraron rechazos en esta fecha.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. CLIENTES ATENDIDOS ESE DÍA
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Clientes Atendidos ese Día",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "${selectedDayClients.size} atendido(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (selectedDayClients.isNotEmpty()) {
                                selectedDayClients.forEachIndexed { idx, client ->
                                    val clientBitmap = remember(client.giftPhotoFileName) {
                                        if (!client.giftPhotoFileName.isNullOrBlank()) {
                                            val file = File(context.filesDir, "gift_photos/${client.giftPhotoFileName}")
                                            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                                        } else null
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Optional photo thumbnail on the left
                                            if (clientBitmap != null) {
                                                Image(
                                                    bitmap = clientBitmap.asImageBitmap(),
                                                    contentDescription = "Foto",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            viewingPhotoBitmap = clientBitmap
                                                            viewingPhotoClientName = client.name
                                                        }
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                            } else {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "${idx + 1}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = client.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = currencyFormat.format(client.amountPaid),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(2.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Hora: ${timeFormat.format(Date(client.timestamp))}" +
                                                                if (client.address.isNotBlank()) " • ${client.address}" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )

                                                    if (client.pendingBalance > 0) {
                                                        Text(
                                                            text = "Debe: ${currencyFormat.format(client.pendingBalance)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFC62828)
                                                        )
                                                    }
                                                }

                                                if (client.deliveryStatus == DeliveryStatus.HAS_REJECTIONS) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = "⚠️ Rechazó: ${client.rejectedProduct.ifBlank { "Producto" }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFFC62828)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No se encontraron clientes registrados para esta fecha.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // Empty state when day has no history and is not active today
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Sin actividad en esta fecha",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No se encontraron rutas para el $selectedDateDisplay. Selecciona en el calendario un día con punto verde para consultar sus clientes, fotos, rechazos y ayudantes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cerrar Calendario")
                }
            }
        }
    }

    // Full-size Photo Viewer Dialog
    if (viewingPhotoBitmap != null) {
        Dialog(
            onDismissRequest = { viewingPhotoBitmap = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Foto: $viewingPhotoClientName",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { viewingPhotoBitmap = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar foto")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Image(
                        bitmap = viewingPhotoBitmap!!.asImageBitmap(),
                        contentDescription = "Foto completa",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { viewingPhotoBitmap = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    amount: String,
    description: String,
    isWarning: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = iconColor.copy(alpha = 0.15f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = amount,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isWarning) Color(0xFFC62828) else iconColor
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isWarning) Color(0xFFB71C1C) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
