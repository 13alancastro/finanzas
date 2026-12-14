package com.example.ui.dialogs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ClientRecord
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.WorkCycle
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiquidationDialog(
    cycle: WorkCycle?,
    clients: List<ClientRecord>,
    liquidationRecords: List<CashLiquidationRecord>,
    helperProfiles: List<HelperProfile>,
    monedaMyTotal: Long = 0L,
    monedaHelpersTotal: Long = 0L,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmLiquidation: (type: String, amount: Double, notes: String, includeHelpers: Boolean, moneda: Long, incluirMonedaAyudantes: Boolean) -> Unit,
    onClearError: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    var notes by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("TOTAL") }
    var partialAmountText by remember { mutableStateOf("") }
    var efectivoText by remember { mutableStateOf("") }
    var monedaText by remember { mutableStateOf("") }
    var incluirMonedaAyudantes by remember { mutableStateOf(false) }
    var showHelpersPrompt by remember { mutableStateOf(false) }

    val totalAmount = remember(clients) { clients.sumOf { it.amountPaid } }
    val totalAmountCash = remember(clients) { clients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid } }
    val totalAmountWallet = remember(clients) { clients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid } }
    val totalPending = remember(clients) { clients.sumOf { it.pendingBalance } }
    val deliveredAmount = remember(liquidationRecords) { liquidationRecords.sumOf { it.amount } }
    val helpersDeliveredAmount = remember(liquidationRecords) { liquidationRecords.sumOf { it.helpersAmount } }
    val myDeliveredAmount = (deliveredAmount - helpersDeliveredAmount).coerceAtLeast(0.0)
    val amountToDeliver = (totalAmount - myDeliveredAmount).coerceAtLeast(0.0)

    val helpersTotal = remember(helperProfiles) { helperProfiles.sumOf { it.totalReceived } }
    val helpersCash = remember(helperProfiles) { helperProfiles.sumOf { it.cashReceived } }
    val helpersWallet = remember(helperProfiles) { helperProfiles.sumOf { it.walletReceived } }
    val helpersRemaining = (helpersTotal - helpersDeliveredAmount).coerceAtLeast(0.0)
    val hasHelpersMoney = helpersRemaining > 0.005
    val partialAmount = partialAmountText.replace(',', '.').toDoubleOrNull()
    val monedaEntregada = monedaText.replace(',', '.').toDoubleOrNull()?.toLong() ?: 0L
    val totalMonedaAcumulada = monedaMyTotal + monedaHelpersTotal
    val monedaDisponible = monedaMyTotal + if (incluirMonedaAyudantes) monedaHelpersTotal else 0L
    fun fmtMoneda(v: Long) = String.format(Locale.US, "%,d", v).replace(',', '.')
    val validPartialAmount = partialAmount != null && partialAmount > 0.0 && partialAmount <= amountToDeliver + 0.005
    val totalClients = clients.size
    val completeCount = remember(clients) { clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED } }
    val rejectedCount = remember(clients) { clients.count { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS } }
    val rejectedClients = remember(clients) { clients.filter { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .testTag("liquidation_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Liquidación de Cuentas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = cycle?.title ?: "Ciclo de Trabajo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Grand Total Box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TOTAL RECAUDADO DE TODOS LOS CLIENTES",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currencyFormat.format(totalAmount),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (totalPending > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFEBEE)
                            ) {
                                Text(
                                    text = "Saldo Pendiente Total: " + currencyFormat.format(totalPending),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE8F5E9)) {
                                Text(
                                    text = "Efectivo: ${currencyFormat.format(totalAmountCash)}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE1F5FE)) {
                                Text(
                                    text = "Wallet: ${currencyFormat.format(totalAmountWallet)}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0277BD)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalClients cliente(s) atendido(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Tipo de liquidación", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == "PARTIAL",
                        onClick = { selectedType = "PARTIAL"; onClearError() },
                        label = { Text("Liquidación parcial") },
                        modifier = Modifier.testTag("partial_liquidation_option")
                    )
                    FilterChip(
                        selected = selectedType == "TOTAL",
                        onClick = { selectedType = "TOTAL"; onClearError() },
                        label = { Text("Liquidación total") },
                        modifier = Modifier.testTag("total_liquidation_option")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF3E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Saldo pendiente de entregar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            currencyFormat.format(amountToDeliver),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100),
                            modifier = Modifier.testTag("cash_pending_to_deliver")
                        )
                        if (selectedType == "PARTIAL") {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = partialAmountText,
                                onValueChange = { partialAmountText = it; onClearError() },
                                label = { Text("Monto que vas a entregar") },
                                prefix = { Text("$ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("partial_liquidation_amount")
                            )
                            if (validPartialAmount) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Saldo pendiente después de esta entrega: ${currencyFormat.format((amountToDeliver - partialAmount!!).coerceAtLeast(0.0))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE65100),
                                    modifier = Modifier.testTag("cash_pending_after_partial")
                                )
                            }
                        } else {
                            Text(
                                "Se registrará y entregará todo este saldo; luego se cerrará el ciclo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Opciones para entregar dinero y LIQUIDAR MONEDAS
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF3E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Entrega de dinero y monedas",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Moneda acumulada · Tuya: ${fmtMoneda(monedaMyTotal)} · Ayudantes: ${fmtMoneda(monedaHelpersTotal)} · Total: ${fmtMoneda(totalMonedaAcumulada)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = efectivoText,
                                onValueChange = { efectivoText = it },
                                label = { Text("Efectivo", fontSize = 11.sp) },
                                prefix = { Text("$ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("liquidation_cash_input")
                            )
                            OutlinedTextField(
                                value = monedaText,
                                onValueChange = { monedaText = it },
                                label = { Text("Moneda a entregar", fontSize = 11.sp) },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("liquidation_moneda_input")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilterChip(
                            selected = incluirMonedaAyudantes,
                            onClick = { incluirMonedaAyudantes = !incluirMonedaAyudantes },
                            label = { Text("Incluir moneda de ayudantes", fontSize = 11.sp) },
                            leadingIcon = {
                                if (incluirMonedaAyudantes) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.testTag("liquidation_incluir_moneda_ayudantes")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                incluirMonedaAyudantes = true
                                monedaText = totalMonedaAcumulada.toString()
                            },
                            enabled = totalMonedaAcumulada > 0L,
                            modifier = Modifier.fillMaxWidth().testTag("liquidation_all_moneda_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Liquidar toda la moneda (${fmtMoneda(totalMonedaAcumulada)})", fontSize = 12.sp)
                        }
                    }
                }

                if (helperProfiles.isNotEmpty() && helpersRemaining > 0.005) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE1F5FE),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Dinero de ayudantes pendiente por entregar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF01579B)
                            )
                            Text(
                                currencyFormat.format(helpersRemaining),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0277BD)
                            )
                            Text(
                                "Efectivo ${currencyFormat.format(helpersCash)} · Wallet ${currencyFormat.format(helpersWallet)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Al liquidar te preguntaremos si deseas sumar este dinero.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF01579B)
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Delivery summary chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Entregas Completas", fontSize = 11.sp, color = Color(0xFF2E7D32))
                            Text("$completeCount", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF2E7D32))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (rejectedCount > 0) Color(0xFFFFF3E0) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Con Rechazos", fontSize = 11.sp, color = if (rejectedCount > 0) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$rejectedCount", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (rejectedCount > 0) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Breakdown of clients
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Detalle de Clientes:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (clients.isEmpty()) {
                    Text(
                        text = "No se han agregado clientes en este ciclo aún.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp)
                        ) {
                            clients.forEachIndexed { index, client ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${index + 1}. ${client.name}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (client.deliveryStatus == DeliveryStatus.HAS_REJECTIONS && client.rejectedProduct.isNotBlank()) {
                                            Text(
                                                text = "Rechazo: ${client.rejectedProduct}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFE65100)
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = currencyFormat.format(client.amountPaid),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = client.paymentMethod.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (client.paymentMethod == PaymentMethod.WALLET) Color(0xFF0277BD) else Color(0xFF2E7D32)
                                        )
                                    }
                                }
                                if (index < clients.size - 1) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // If any rejected products, show dedicated alert box
                if (rejectedClients.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF8E1),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFF57F17),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Inventario Rechazado Para Devolución:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF5D4037)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            rejectedClients.forEach { r ->
                                Text(
                                    text = "• ${r.name}: ${r.rejectedProduct.ifBlank { "Rechazo sin detalle" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF3E2723)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (liquidationRecords.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Entregas registradas en este ciclo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    liquidationRecords.forEach { record ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${if (record.type == "PARTIAL") "Parcial" else "Total"} · ${dateFormat.format(Date(record.timestamp))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(currencyFormat.format(record.amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 5.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total entregado", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(currencyFormat.format(deliveredAmount), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }

                // Export buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportPdf,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar PDF", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar Excel", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Notes for this liquidation
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas de esta entrega (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Clean reset notice
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedType == "PARTIAL")
                                "La liquidación parcial guardará este monto y mantendrá abierto el ciclo. El saldo restante seguirá pendiente de entregar."
                            else
                                "La liquidación total guardará el monto pendiente, cerrará el ciclo y abrirá uno nuevo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action buttons: Cancel and OK (Liquidar y Resetear)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar")
                    }

                    Button(
                        onClick = {
                            if (hasHelpersMoney) {
                                showHelpersPrompt = true
                            } else {
                                val amount = if (selectedType == "TOTAL") amountToDeliver else partialAmount ?: 0.0
                                onConfirmLiquidation(selectedType, amount, notes, false, monedaEntregada, incluirMonedaAyudantes)
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_liquidation_ok_button"),
                        enabled = selectedType == "TOTAL" || validPartialAmount,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedType == "TOTAL") "Liquidar todo" else "Registrar parcial", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showHelpersPrompt) {
        AlertDialog(
            onDismissRequest = { showHelpersPrompt = false },
            title = { Text("¿Sumar el dinero de los ayudantes?", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Tienes ${currencyFormat.format(helpersRemaining)} pendiente de entregar por tus ayudantes.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Efectivo: ${currencyFormat.format(helpersCash)} · Wallet: ${currencyFormat.format(helpersWallet)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "¿Deseas sumar ese dinero a esta liquidación?",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHelpersPrompt = false
                        val base = if (selectedType == "TOTAL") amountToDeliver else partialAmount ?: 0.0
                        onConfirmLiquidation(selectedType, base, notes, true, monedaEntregada, incluirMonedaAyudantes)
                    }
                ) {
                    Text("Sí, sumar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showHelpersPrompt = false
                        val base = if (selectedType == "TOTAL") amountToDeliver else partialAmount ?: 0.0
                        onConfirmLiquidation(selectedType, base, notes, false, monedaEntregada, incluirMonedaAyudantes)
                    }
                ) {
                    Text("No, solo mi dinero")
                }
            }
        )
    }
}
