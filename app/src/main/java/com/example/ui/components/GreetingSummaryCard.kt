package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

/** Formatea moneda con separador de miles colombiano (punto). */
private fun formatearMoneda(valor: Long): String =
    String.format(Locale.US, "%,d", valor).replace(',', '.')

/**
 * Tarjeta principal de la pantalla de inicio, organizada por importancia:
 * 1) RECAUDO TOTAL (todo sumado), 2) pestañas Efectivo / Wallet / Moneda,
 * 3) desglose de mi recaudo y ayudantes, 4) acciones principales y herramientas.
 */
@Composable
fun GreetingSummaryCard(
    account: UserAccount?,
    activeCycle: WorkCycle?,
    totalCollected: Double,
    totalCollectedCash: Double = 0.0,
    totalCollectedWallet: Double = 0.0,
    monedaMyTotal: Long = 0L,
    monedaHelpersTotal: Long = 0L,
    helpersCollectedCash: Double = 0.0,
    helpersCollectedWallet: Double = 0.0,
    totalPending: Double,
    totalClients: Int,
    completeDeliveries: Int,
    rejectedDeliveries: Int,
    availableProductsCount: Int,
    helperProfiles: List<HelperProfile> = emptyList(),
    onAddClientClick: () -> Unit,
    onLiquidateClick: () -> Unit,
    onFinishDayClick: () -> Unit,
    onHelpersClick: () -> Unit,
    onMonedaClick: () -> Unit,
    onRecaudoTotalClick: () -> Unit,
    onReturnClick: () -> Unit,
    onReturnsHistoryClick: () -> Unit,
    onClientsHistoryClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onProductsClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    val (greetingText, greetingIcon, greetingSubtitle) = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 5..11 -> Triple("¡Buenos días!", "☀️", "Listo para la ruta y cobranza de la mañana")
            hour in 12..18 -> Triple("¡Buenas tardes!", "🌤️", "Continuemos con las entregas y cobros")
            else -> Triple("¡Buenas noches!", "🌙", "Resumen de jornada y arqueo de cuentas")
        }
    }

    // 0 = Efectivo, 1 = Wallet, 2 = Moneda
    var selectedTab by remember { mutableStateOf(0) }

    val helpersCash = remember(helperProfiles) { helperProfiles.sumOf { it.cashReceived } }
    val helpersWallet = remember(helperProfiles) { helperProfiles.sumOf { it.walletReceived } }
    val monedaTotal = monedaMyTotal + monedaHelpersTotal

    // Recaudo total: efectivo + wallet + moneda (míos y de ayudantes)
    val recaudoTotal = remember(
        totalCollectedCash, totalCollectedWallet, helpersCash, helpersWallet, monedaTotal
    ) {
        totalCollectedCash + totalCollectedWallet + helpersCash + helpersWallet + monedaTotal.toDouble()
    }

    val selectedMyTotal = when (selectedTab) {
        0 -> totalCollectedCash
        1 -> totalCollectedWallet
        else -> monedaMyTotal.toDouble()
    }
    val selectedHelpersTotal = when (selectedTab) {
        0 -> helpersCash
        1 -> helpersWallet
        else -> monedaHelpersTotal.toDouble()
    }
    val esMoneda = selectedTab == 2
    val totalLabel = when (selectedTab) {
        0 -> "EFECTIVO"
        1 -> "WALLET"
        else -> "MONEDA"
    }
    fun mostrar(valor: Double): String =
        if (esMoneda) formatearMoneda(valor.toLong()) else currencyFormat.format(valor)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("greeting_summary_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {

            // ---------- Encabezado ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greetingText $greetingIcon",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "¡Bienvenido, ${account?.username ?: "Operador"}!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$greetingSubtitle • ${account?.businessName ?: "Coca-cola"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ---------- 1. RECAUDO TOTAL (todo sumado) ----------
            Surface(
                onClick = onRecaudoTotalClick,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1B5E20),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recaudo_total_button")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFFC8E6C9),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "RECAUDO TOTAL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC8E6C9)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        currencyFormat.format(recaudoTotal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        "Efectivo + Wallet + Moneda + Ayudantes · toca para ver el desglose",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8E6C9)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ---------- 2. PESTAÑAS: Efectivo | Wallet | Moneda ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MethodTab(
                    label = "Efectivo",
                    amount = currencyFormat.format(totalCollectedCash),
                    icon = Icons.Default.Payments,
                    selected = selectedTab == 0,
                    accent = Color(0xFF2E7D32),
                    selectedContainer = Color(0xFFE8F5E9),
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f).testTag("tab_efectivo")
                )
                MethodTab(
                    label = "Wallet",
                    amount = currencyFormat.format(totalCollectedWallet),
                    icon = Icons.Default.AccountBalanceWallet,
                    selected = selectedTab == 1,
                    accent = Color(0xFF0277BD),
                    selectedContainer = Color(0xFFE1F5FE),
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f).testTag("tab_wallet")
                )
                MethodTab(
                    label = "Moneda",
                    amount = formatearMoneda(monedaTotal),
                    icon = Icons.Default.Payments,
                    selected = esMoneda,
                    accent = Color(0xFFE65100),
                    selectedContainer = Color(0xFFFFF3E0),
                    detail = "Yo ${formatearMoneda(monedaMyTotal)} · Ayud. ${formatearMoneda(monedaHelpersTotal)}",
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1.1f).testTag("tab_moneda")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ---------- 3. MI RECAUDO / DE AYUDANTES ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.Start) {
                        Text(
                            "MI RECAUDO · $totalLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            mostrar(selectedMyTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (esMoneda) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Cobrado por mí",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedHelpersTotal > 0) Color(0xFFE1F5FE) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.Start) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = null,
                                tint = Color(0xFF0277BD),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "DE AYUDANTES · $totalLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0277BD),
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            mostrar(selectedHelpersTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (esMoneda) Color(0xFFE65100) else Color(0xFF01579B)
                        )
                        Text(
                            if (helperProfiles.isNotEmpty()) "${helperProfiles.size} ayudante(s)" else "Sin ayudantes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Desglose de ayudantes (en moneda solo hay un acumulado conjunto)
            if (helperProfiles.isNotEmpty() && !esMoneda) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Dinero que cada ayudante me está entregando:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            helperProfiles.forEach { helper ->
                                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE1F5FE)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "${helper.name}: ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF01579B)
                                        )
                                        Text(
                                            currencyFormat.format(
                                                if (selectedTab == 0) helper.cashReceived else helper.walletReceived
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0277BD)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (helperProfiles.isNotEmpty() && esMoneda) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF3E0),
                    modifier = Modifier.fillMaxWidth().clickableMoneda(onMonedaClick)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Moneda de ayudantes + la mía",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            formatearMoneda(monedaTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ---------- 4. POR COBRAR ----------
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (totalPending > 0) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MoneyOff,
                        contentDescription = null,
                        tint = if (totalPending > 0) Color(0xFFC62828) else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "POR COBRAR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (totalPending > 0) Color(0xFFB71C1C) else MaterialTheme.colorScheme.outline
                        )
                        Text(
                            currencyFormat.format(totalPending),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (totalPending > 0) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ---------- 5. Métricas ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetricChip("Clientes", totalClients.toString(), Icons.Default.Group, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MetricChip("Stock", availableProductsCount.toString(), Icons.Default.Inventory2, Color(0xFF0277BD), Modifier.weight(1f))
                MetricChip("Completos", completeDeliveries.toString(), Icons.Default.DoneAll, Color(0xFF1B8738), Modifier.weight(1f))
                MetricChip("Rechazos", rejectedDeliveries.toString(), Icons.Default.Warning, if (rejectedDeliveries > 0) Color(0xFFD97706) else MaterialTheme.colorScheme.outline, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ---------- 6. Acciones organizadas por categoría ----------
            Text(
                "CLIENTES Y COBROS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddClientClick,
                    modifier = Modifier.weight(1.3f).height(46.dp).testTag("add_client_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agregar Cliente", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onClientsHistoryClick,
                    modifier = Modifier.weight(1f).height(46.dp).testTag("clients_history_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Clientes", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "DINERO Y CIERRE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLiquidateClick,
                    modifier = Modifier.weight(1f).height(46.dp).testTag("liquidate_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Liquidar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onHelpersClick,
                    modifier = Modifier.weight(1f).height(46.dp).testTag("helpers_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Ayudantes", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCalendarClick,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("calendar_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Calendario", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                OutlinedButton(
                    onClick = onFinishDayClick,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("finish_day_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Terminar ruta", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "DEVOLUCIONES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE65100),
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onReturnClick,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("return_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(17.dp), tint = Color(0xFFE65100))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Devolución", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFE65100))
                }
                OutlinedButton(
                    onClick = onReturnsHistoryClick,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("returns_history_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ver devoluciones", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "HERRAMIENTAS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            // ---------- 7. Herramientas ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onProductsClick,
                    modifier = Modifier.weight(1.25f).height(42.dp).testTag("products_available_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(17.dp), tint = Color(0xFF0277BD))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Productos", fontSize = 10.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onVoiceClick,
                    modifier = Modifier.weight(0.75f).height(42.dp).testTag("voice_command_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Voz", fontSize = 10.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportPdfClick,
                    modifier = Modifier.weight(0.75f).height(42.dp).testTag("export_pdf_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("PDF", fontSize = 10.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportCsvClick,
                    modifier = Modifier.weight(0.75f).height(42.dp).testTag("export_excel_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Excel", fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Surface con click para el resumen de moneda. */
private fun Modifier.clickableMoneda(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

@Composable
private fun MethodTab(
    label: String,
    amount: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    selectedContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedContainer else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricChip(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
