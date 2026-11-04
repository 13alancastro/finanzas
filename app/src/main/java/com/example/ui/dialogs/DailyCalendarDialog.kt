package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.ProductItem
import com.example.data.model.WorkCycle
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
    helperProfiles: List<HelperProfile>,
    cashLiquidations: List<CashLiquidationRecord>,
    soldProducts: List<ProductItem>,
    onDismiss: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val now = remember { Calendar.getInstance() }

    var displayedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(now.get(Calendar.DAY_OF_MONTH)) }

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
        // Monday = 0, Sunday = 6
        (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    val daysInMonth = remember(cal) {
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Is today currently in this displayed month?
    val isCurrentMonthToday = (now.get(Calendar.YEAR) == displayedYear && now.get(Calendar.MONTH) == displayedMonth)
    val todayDayNumber = if (isCurrentMonthToday) now.get(Calendar.DAY_OF_MONTH) else -1

    // Helper function to match a day to historical records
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

    // Is the selected day "Today"?
    val isSelectedDayToday = isCurrentMonthToday && selectedDay == todayDayNumber

    // Formatted date string for selected date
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
                                "Historial de recaudos, ayudantes y rechazos por fecha",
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

                // Calendar Grid (7 columns x rows)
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

                                            // Small indicator dot if day has closed routes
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
                                    // Empty padding cell
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // Detail View for the Selected Day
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
                                text = "• Fecha de hoy",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // If selected day has closed route records
                if (selectedDayRecords.isNotEmpty()) {
                    selectedDayRecords.forEachIndexed { index, record ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Header: Route title & Grand Total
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
                                            text = "Ruta Cerrada ${if (selectedDayRecords.size > 1) "#${index + 1}" else ""}",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Total: ${currencyFormat.format(record.totalCollected)}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }

                                Text(
                                    text = "Hora de cierre: ${record.dateKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(10.dp))

                                // 1. Dinero que yo recogí principalmente
                                DetailSectionRow(
                                    icon = Icons.Default.Person,
                                    iconColor = MaterialTheme.colorScheme.primary,
                                    title = "Dinero que recolecté principalmente",
                                    amount = currencyFormat.format(record.myCollectedAmount),
                                    description = "${record.clientCount} clientes atendidos"
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // 2. Dinero recolectado por cada ayudante
                                DetailSectionRow(
                                    icon = Icons.Default.Group,
                                    iconColor = Color(0xFF0277BD),
                                    title = "Dinero de ayudantes",
                                    amount = currencyFormat.format(record.helpersCollectedAmount),
                                    description = if (record.helpersSummary.isNotBlank() && record.helpersSummary != "Sin ayudantes registrados") {
                                        record.helpersSummary
                                    } else {
                                        "No se registraron entregas de ayudantes en esta ruta"
                                    }
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // 3. Clientes que rechazaron
                                val hasRejections = record.rejectedClientsSummary.isNotBlank() &&
                                        record.rejectedClientsSummary != "Sin rechazos" &&
                                        record.rejectedClientsSummary != "Ninguno"

                                DetailSectionRow(
                                    icon = Icons.Default.Warning,
                                    iconColor = if (hasRejections) Color(0xFFC62828) else MaterialTheme.colorScheme.outline,
                                    title = "Clientes que rechazaron",
                                    amount = if (hasRejections) "${record.rejectedClientsCount} cliente(s)" else "0 rechazos",
                                    description = if (hasRejections) {
                                        record.rejectedClientsSummary
                                    } else {
                                        "No se registraron rechazos en esta ruta ✓"
                                    },
                                    isWarning = hasRejections
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // 4. Dinero que liquidé
                                DetailSectionRow(
                                    icon = Icons.Default.ReceiptLong,
                                    iconColor = Color(0xFF2E7D32),
                                    title = "Dinero que liquidé / entregué",
                                    amount = currencyFormat.format(record.liquidatedAmount),
                                    description = if (record.liquidatedSummary.isNotBlank() && record.liquidatedSummary != "Sin liquidaciones entregadas") {
                                        record.liquidatedSummary
                                    } else {
                                        "Sin liquidaciones registradas para este ciclo"
                                    }
                                )

                                // 5. Productos vendidos (si aplica)
                                if (record.productsSoldCount > 0 || record.productsSoldAmount > 0.0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    DetailSectionRow(
                                        icon = Icons.Default.Inventory2,
                                        iconColor = Color(0xFF7B1FA2),
                                        title = "Productos disponibles vendidos",
                                        amount = currencyFormat.format(record.productsSoldAmount),
                                        description = "${record.productsSoldCount} unidad(es) vendidas (${record.productsSoldSummary})"
                                    )
                                }
                            }
                        }
                    }
                }

                // If selected day is TODAY, also show the live progress of today's active route!
                if (isSelectedDayToday) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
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
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2E7D32))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Ruta en Curso (Hoy)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "En tiempo real",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Live metrics for today
                            val liveMyCollected = currentClients.sumOf { it.amountPaid }
                            val liveHelpersTotal = helperProfiles.sumOf { it.totalReceived }
                            val liveRejectedClients = currentClients.filter { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }
                            val liveLiquidations = cashLiquidations.filter { it.cycleId == activeCycle?.id }
                            val liveLiquidatedAmount = liveLiquidations.sumOf { it.amount }

                            DetailSectionRow(
                                icon = Icons.Default.Person,
                                iconColor = MaterialTheme.colorScheme.primary,
                                title = "Dinero que llevo recolectado (Principal)",
                                amount = currencyFormat.format(liveMyCollected),
                                description = "${currentClients.size} clientes registrados en la ruta actual"
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            DetailSectionRow(
                                icon = Icons.Default.Group,
                                iconColor = Color(0xFF0277BD),
                                title = "Dinero acumulado por ayudantes hoy",
                                amount = currencyFormat.format(liveHelpersTotal),
                                description = if (helperProfiles.isNotEmpty()) {
                                    helperProfiles.joinToString("; ") { "${it.name}: ${currencyFormat.format(it.totalReceived)}" }
                                } else {
                                    "Sin ayudantes registrados en este momento"
                                }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            DetailSectionRow(
                                icon = Icons.Default.Warning,
                                iconColor = if (liveRejectedClients.isNotEmpty()) Color(0xFFC62828) else MaterialTheme.colorScheme.outline,
                                title = "Clientes que han rechazado hoy",
                                amount = "${liveRejectedClients.size} rechazo(s)",
                                description = if (liveRejectedClients.isNotEmpty()) {
                                    liveRejectedClients.joinToString("; ") { c ->
                                        val prod = if (c.rejectedProduct.isNotBlank()) " (Rechazó: ${c.rejectedProduct})" else ""
                                        "${c.name}$prod"
                                    }
                                } else {
                                    "No hay rechazos registrados en la jornada de hoy ✓"
                                },
                                isWarning = liveRejectedClients.isNotEmpty()
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            DetailSectionRow(
                                icon = Icons.Default.ReceiptLong,
                                iconColor = Color(0xFF2E7D32),
                                title = "Dinero liquidado hoy",
                                amount = currencyFormat.format(liveLiquidatedAmount),
                                description = if (liveLiquidations.isNotEmpty()) {
                                    liveLiquidations.joinToString("; ") { "${if (it.type == "PARTIAL") "Parcial" else "Total"}: ${currencyFormat.format(it.amount)}" }
                                } else {
                                    "Aún no se han realizado liquidaciones en la ruta actual"
                                }
                            )
                        }
                    }
                }

                // If selected day has neither closed records nor today's active data
                if (selectedDayRecords.isEmpty() && !isSelectedDayToday) {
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
                                text = "No se encontraron rutas terminadas para el $selectedDateDisplay. Selecciona en el calendario un día con punto verde para consultar sus datos.",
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
