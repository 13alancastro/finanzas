package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.HelperProfile
import java.text.NumberFormat
import java.util.Locale

/**
 * Ventana de dinero total: suma lo que yo cobré a mis clientes más el dinero
 * que me ha entregado cada ayudante. Separa siempre efectivo de wallet.
 *
 * Si no hay ayudantes, solo se muestra el dinero cobrado por mí.
 */
@Composable
fun TotalsSummaryDialog(
    myCollectedCash: Double,
    myCollectedWallet: Double,
    helperProfiles: List<HelperProfile>,
    monedaMyTotal: Long = 0L,
    monedaHelpersTotal: Long = 0L,
    onDismiss: () -> Unit
) {
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    fun fmtMoneda(v: Long) = String.format(Locale.US, "%,d", v).replace(',', '.')

    val myTotal = myCollectedCash + myCollectedWallet
    val helpersCash = remember(helperProfiles) { helperProfiles.sumOf { it.cashReceived } }
    val helpersWallet = remember(helperProfiles) { helperProfiles.sumOf { it.walletReceived } }
    val helpersTotal = helpersCash + helpersWallet
    val monedaTotal = monedaMyTotal + monedaHelpersTotal
    val grandTotal = myTotal + helpersTotal + monedaTotal.toDouble()
    val hasHelpers = helperProfiles.isNotEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
                .testTag("totals_summary_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Encabezado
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
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Dinero Total",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (hasHelpers)
                                    "Tu recaudo + lo que te dieron los ayudantes"
                                else
                                    "Solo tu recaudo (sin ayudantes)",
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

                // Gran total
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "DINERO TOTAL EN MANO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currency.format(grandTotal),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AmountChip(
                                label = "Efectivo",
                                amount = currency.format(myCollectedCash + helpersCash),
                                color = Color(0xFF2E7D32),
                                container = Color(0xFFE8F5E9),
                                icon = Icons.Default.Payments
                            )
                            AmountChip(
                                label = "Wallet",
                                amount = currency.format(myCollectedWallet + helpersWallet),
                                color = Color(0xFF0277BD),
                                container = Color(0xFFE1F5FE),
                                icon = Icons.Default.AccountBalanceWallet
                            )
                            AmountChip(
                                label = "Moneda",
                                amount = fmtMoneda(monedaTotal),
                                color = Color(0xFFE65100),
                                container = Color(0xFFFFF3E0),
                                icon = Icons.Default.Payments
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mi recaudo
                SectionTitle(
                    icon = Icons.Default.Person,
                    title = "Mi recaudo (clientes)",
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        SummaryRow(
                            label = "Total cobrado por mí",
                            value = currency.format(myTotal),
                            bold = true,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SummaryRow(
                            label = "Efectivo",
                            value = currency.format(myCollectedCash),
                            color = Color(0xFF2E7D32)
                        )
                        SummaryRow(
                            label = "Wallet",
                            value = currency.format(myCollectedWallet),
                            color = Color(0xFF0277BD)
                        )
                        SummaryRow(
                            label = "Moneda",
                            value = fmtMoneda(monedaMyTotal),
                            color = Color(0xFFE65100)
                        )
                    }
                }

                if (hasHelpers) {
                    Spacer(modifier = Modifier.height(14.dp))

                    SectionTitle(
                        icon = Icons.Default.Group,
                        title = "Ayudantes (${helperProfiles.size})",
                        color = Color(0xFF0277BD)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE1F5FE).copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            SummaryRow(
                                label = "Total entregado por ayudantes",
                                value = currency.format(helpersTotal),
                                bold = true,
                                color = Color(0xFF01579B)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            SummaryRow(
                                label = "Efectivo",
                                value = currency.format(helpersCash),
                                color = Color(0xFF2E7D32)
                            )
                            SummaryRow(
                                label = "Wallet",
                                value = currency.format(helpersWallet),
                                color = Color(0xFF0277BD)
                            )
                            SummaryRow(
                                label = "Moneda",
                                value = fmtMoneda(monedaHelpersTotal),
                                color = Color(0xFFE65100)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = Color(0xFF0277BD).copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(8.dp))

                            helperProfiles.forEach { helper ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = helper.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Efectivo ${currency.format(helper.cashReceived)} · Wallet ${currency.format(helper.walletReceived)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = currency.format(helper.totalReceived),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0277BD)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No has creado ayudantes. Solo se muestra el dinero de los clientes que cobraste tú.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar ventana")
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    color: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun AmountChip(
    label: String,
    amount: String,
    color: Color,
    container: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(shape = RoundedCornerShape(10.dp), color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$label: $amount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold,
            color = color
        )
    }
}
