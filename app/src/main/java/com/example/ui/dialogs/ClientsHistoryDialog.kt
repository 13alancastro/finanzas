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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ClientRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Historial de clientes guardados: permite buscar un cliente y registrarle un
 * cobro nuevo indicando SOLAMENTE el monto. No muestra los montos de cobros
 * anteriores (ésos quedan archivados en el historial general y calendario).
 */
@Composable
fun ClientsHistoryDialog(
    clients: List<ClientRecord>,
    onDismiss: () -> Unit,
    onCharge: (ClientRecord, Double) -> Unit,
    onEdit: (ClientRecord) -> Unit,
    onDelete: (ClientRecord) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ClientRecord?>(null) }
    var amountText by remember { mutableStateOf("") }
    var clientToDelete by remember { mutableStateOf<ClientRecord?>(null) }

    // Cada cliente aparece una sola vez (se agrupa por nombre + teléfono)
    val uniqueClients = remember(clients, query) {
        com.example.util.ClientUtils.uniqueClients(clients, query)
    }

    val monto = amountText.replace(',', '.').toDoubleOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 740.dp).testTag("clients_history_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Clientes Guardados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${uniqueClients.size} cliente(s) · búscalo y cobra en segundos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Cerrar") }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar por nombre o teléfono") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth().testTag("clients_history_search")
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    if (uniqueClients.isEmpty()) {
                        Text(
                            if (query.isBlank()) "Aún no hay clientes guardados. Agrega uno y quedará aquí para siempre."
                            else "No se encontró ningún cliente con '$query'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        uniqueClients.forEach { client ->
                            val isSelected = selected?.id == client.id
                            Surface(
                                onClick = {
                                    selected = client
                                    amountText = ""
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    .testTag("saved_client_${client.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp).padding(4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(client.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (client.phone.isBlank()) "Sin teléfono · guardado ${dateFormat.format(Date(client.timestamp))}"
                                            else client.phone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEdit(client) },
                                        modifier = Modifier.testTag("edit_client_${client.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar cliente", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { clientToDelete = client },
                                        modifier = Modifier.testTag("delete_client_${client.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar cliente", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                if (selected != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Cobrar a ${selected!!.name}",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = { amountText = it },
                                    label = { Text("Monto a cobrar") },
                                    prefix = { Text("$ ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("new_charge_amount")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (monto != null && monto > 0.0) {
                                            onCharge(selected!!, monto)
                                            selected = null
                                            amountText = ""
                                        }
                                    },
                                    enabled = monto != null && monto > 0.0,
                                    modifier = Modifier.testTag("save_new_charge")
                                ) {
                                    Text("Cobrar")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar")
                }
            }
        }

        if (clientToDelete != null) {
            AlertDialog(
                onDismissRequest = { clientToDelete = null },
                title = { Text("¿Eliminar a ${clientToDelete!!.name}?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Se borrarán todos sus cobros guardados en el historial. Esta acción no se puede deshacer."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDelete(clientToDelete!!)
                            if (selected?.id == clientToDelete!!.id) selected = null
                            clientToDelete = null
                        }
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { clientToDelete = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
