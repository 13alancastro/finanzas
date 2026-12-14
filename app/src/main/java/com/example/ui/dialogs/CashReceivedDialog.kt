package com.example.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import java.util.Locale

/**
 * Ventana "MONEDA" de la pantalla principal.
 *
 * Muestra la parte fraccionaria de un cobro en efectivo: por ejemplo, en un
 * cobro de 100.500 pesos, la MONEDA son los 500 que aparecen despues del punto.
 * Ademas muestra los acumulados de moneda del recaudo propio y del de los
 * ayudantes.
 */
@Composable
fun CashReceivedDialog(
    cobroAmount: Double?,
    monedaValue: Long,
    monedaMyTotal: Long,
    monedaHelpersTotal: Long,
    sourceDescription: String,
    fromHelpers: Boolean,
    onDismiss: () -> Unit
) {
    val cobroConTresDecimales = remember(cobroAmount) {
        cobroAmount?.let { String.format(Locale.US, "$%.3f", it) }
    }
    val monedaAcumulada = monedaMyTotal + monedaHelpersTotal

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(16.dp)
                .testTag("cash_received_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier.size(60.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "MONEDA",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF2E7D32)
                )

                if (cobroConTresDecimales != null) {
                    Text(
                        text = "Valor del cobro $cobroConTresDecimales",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Moneda registrada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = formatearMoneda(monedaValue),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (fromHelpers) Color(0xFF0277BD) else Color(0xFF2E7D32)
                )

                Text(
                    text = if (fromHelpers) "Moneda recaudada por el ayudante" else "Moneda de mi cobro",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = sourceDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0277BD)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "MONEDA ACUMULADA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilaMoneda("Mi recaudo", formatearMoneda(monedaMyTotal), Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(4.dp))
                        FilaMoneda("Ayudantes", formatearMoneda(monedaHelpersTotal), Color(0xFF0277BD))
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        FilaMoneda("TOTAL MONEDA", formatearMoneda(monedaAcumulada), MaterialTheme.colorScheme.onSurface, bold = true)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cash_received_accept_button")
                ) {
                    Text("Aceptar")
                }
            }
        }
    }
}

/** Formatea la moneda con separador de miles colombiano (punto). */
private fun formatearMoneda(valor: Long): String =
    String.format(Locale.US, "%,d", valor).replace(',', '.')

@Composable
private fun FilaMoneda(
    etiqueta: String,
    valor: String,
    color: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}

/**
 * Ventana "MONEDA" que se abre desde la pantalla principal para consultar en
 * cualquier momento cuanta moneda se ha recaudado.
 */
@Composable
fun MonedaTotalesDialog(
    monedaMyTotal: Long,
    monedaHelpersTotal: Long,
    onQuitarMoneda: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val total = monedaMyTotal + monedaHelpersTotal
    var quitarText by remember { mutableStateOf("") }
    var quitarDeAyudantes by remember { mutableStateOf(false) }
    val cantidadAQuitar = quitarText.replace(',', '.').toDoubleOrNull()?.toLong() ?: 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(16.dp)
                .testTag("moneda_totales_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier.size(60.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "MONEDA",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF2E7D32)
                )
                Text(
                    "Resumen de moneda recaudada",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        FilaMoneda("Mi recaudo", formatearMoneda(monedaMyTotal), Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(6.dp))
                        FilaMoneda("Ayudantes", formatearMoneda(monedaHelpersTotal), Color(0xFF0277BD))
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        FilaMoneda("TOTAL MONEDA", formatearMoneda(total), MaterialTheme.colorScheme.onSurface, bold = true)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF3E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Quitar monedas",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = quitarText,
                            onValueChange = { quitarText = it },
                            label = { Text("Cantidad de moneda a quitar") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("quitar_moneda_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilterChip(
                            selected = quitarDeAyudantes,
                            onClick = { quitarDeAyudantes = !quitarDeAyudantes },
                            label = { Text("Quitar también de ayudantes", fontSize = 11.sp) },
                            modifier = Modifier.testTag("quitar_moneda_ayudantes_chip")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onQuitarMoneda(cantidadAQuitar, quitarDeAyudantes)
                                quitarText = ""
                            },
                            enabled = cantidadAQuitar > 0L && cantidadAQuitar <= total,
                            modifier = Modifier.fillMaxWidth().testTag("quitar_moneda_button")
                        ) {
                            Text("Quitar monedas")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}
