package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HelpersDialog(
    profiles: List<HelperProfile>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreateProfile: (String) -> Unit,
    onUpdateProfileName: (profileId: Long, newName: String) -> Unit,
    onUpdateProfileBalance: (profileId: Long, cashBalance: Double, walletBalance: Double) -> Unit,
    onDeleteProfile: (profileId: Long) -> Unit,
    onAddMoney: (profileId: Long, amount: Double, paymentMethod: PaymentMethod, monedas: Long) -> Unit,
    onShowTotals: () -> Unit,
    onClearError: () -> Unit
) {
    var newName by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 740.dp)
                .testTag("helpers_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Perfiles de Ayudantes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Crea, modifica datos o saldo, o elimina perfiles",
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

                // Create profile box
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Crear nuevo perfil",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it; onClearError() },
                            placeholder = { Text("Nombre del ayudante") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("helper_name_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onCreateProfile(newName.trim())
                                newName = ""
                                // Al crear un perfil se abre la ventana con el dinero total
                                onShowTotals()
                            },
                            enabled = newName.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_helper_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar Perfil")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Acceso a la ventana con el dinero total (mi recaudo + ayudantes)
                OutlinedButton(
                    onClick = onShowTotals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("show_totals_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color(0xFF0277BD)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Ver dinero total (efectivo + wallet)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Perfiles activos (${profiles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                if (profiles.isEmpty()) {
                    Text(
                        "No hay perfiles creados actualmente. Puedes crear los perfiles que desees arriba.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    profiles.forEach { profile ->
                        key(profile.id) {
                            HelperProfileCard(
                                profile = profile,
                                onUpdateName = { newNameVal -> onUpdateProfileName(profile.id, newNameVal) },
                                onUpdateBalance = { cash, wallet -> onUpdateProfileBalance(profile.id, cash, wallet) },
                                onDelete = { onDeleteProfile(profile.id) },
                                onAddMoney = { amount, method, monedas -> onAddMoney(profile.id, amount, method, monedas) },
                                onClearError = onClearError
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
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
private fun HelperProfileCard(
    profile: HelperProfile,
    onUpdateName: (String) -> Unit,
    onUpdateBalance: (cash: Double, wallet: Double) -> Unit,
    onDelete: () -> Unit,
    onAddMoney: (amount: Double, paymentMethod: PaymentMethod, monedas: Long) -> Unit,
    onClearError: () -> Unit
) {
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var amountToAddText by remember(profile.id) { mutableStateOf("") }
    var monedasText by remember(profile.id) { mutableStateOf("") }
    val parsedAmountToAdd = amountToAddText.replace(',', '.').toDoubleOrNull()
    val parsedMonedas = monedasText.replace(',', '.').toDoubleOrNull()?.toLong() ?: 0L

    var isEditingName by remember { mutableStateOf(false) }
    var editedName by remember(profile.name) { mutableStateOf(profile.name) }

    var isModifyingBalance by remember { mutableStateOf(false) }
    var editedCashText by remember(profile.cashReceived) {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.cashReceived))
    }
    var editedWalletText by remember(profile.walletReceived) {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.walletReceived))
    }
    val parsedEditedCash = editedCashText.replace(',', '.').toDoubleOrNull()
    val parsedEditedWallet = editedWalletText.replace(',', '.').toDoubleOrNull()

    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Name & Action Icons (Edit name & Delete profile)
            if (!isEditingName) {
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
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row {
                        IconButton(
                            onClick = {
                                editedName = profile.name
                                isEditingName = true
                                onClearError()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Modificar nombre",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                showDeleteConfirm = true
                                onClearError()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar perfil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                // Editing Name mode
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Cambiar nombre del perfil",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { isEditingName = false }) {
                            Text("Cancelar")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (editedName.isNotBlank()) {
                                    onUpdateName(editedName.trim())
                                    isEditingName = false
                                }
                            },
                            enabled = editedName.isNotBlank()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar nombre")
                        }
                    }
                }
            }

            // Delete confirmation banner
            AnimatedVisibility(visible = showDeleteConfirm) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "¿Eliminar el perfil '${profile.name}'?",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showDeleteConfirm = false }) {
                                Text("Cancelar", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    onDelete()
                                    showDeleteConfirm = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Eliminar")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Saldos separados: Efectivo y Wallet
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Saldo acumulado:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        currency.format(profile.totalReceived),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Text(
                                text = "Efectivo ${currency.format(profile.cashReceived)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFE1F5FE)
                        ) {
                            Text(
                                text = "Wallet ${currency.format(profile.walletReceived)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0277BD),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                OutlinedButton(
                    onClick = {
                        editedCashText = String.format(Locale.US, "%.2f", profile.cashReceived)
                        editedWalletText = String.format(Locale.US, "%.2f", profile.walletReceived)
                        isModifyingBalance = !isModifyingBalance
                        onClearError()
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (isModifyingBalance) "Ocultar" else "Modificar saldo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Inline form to modify the total balance if a mistake was made
            AnimatedVisibility(visible = isModifyingBalance) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Corregir / Modificar saldo del perfil:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = editedCashText,
                                onValueChange = { editedCashText = it },
                                label = { Text("Efectivo", fontSize = 11.sp) },
                                prefix = { Text("$ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editedWalletText,
                                onValueChange = { editedWalletText = it },
                                label = { Text("Wallet", fontSize = 11.sp) },
                                prefix = { Text("$ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { isModifyingBalance = false }) {
                                Text("Cancelar")
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (parsedEditedCash != null && parsedEditedWallet != null) {
                                        onUpdateBalance(parsedEditedCash, parsedEditedWallet)
                                        isModifyingBalance = false
                                    }
                                },
                                enabled = parsedEditedCash != null && parsedEditedCash >= 0.0 &&
                                    parsedEditedWallet != null && parsedEditedWallet >= 0.0
                            ) {
                                Text("Guardar saldo")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick "Añadir dinero" section
            Text(
                "Añadir dinero entregado:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedPaymentMethod == PaymentMethod.CASH,
                    onClick = { selectedPaymentMethod = PaymentMethod.CASH },
                    label = { Text("Efectivo", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFE8F5E9),
                        selectedLabelColor = Color(0xFF2E7D32),
                        selectedLeadingIconColor = Color(0xFF2E7D32)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("helper_cash_chip_${profile.id}")
                )
                FilterChip(
                    selected = selectedPaymentMethod == PaymentMethod.WALLET,
                    onClick = { selectedPaymentMethod = PaymentMethod.WALLET },
                    label = { Text("Wallet", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFE1F5FE),
                        selectedLabelColor = Color(0xFF0277BD),
                        selectedLeadingIconColor = Color(0xFF0277BD)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("helper_wallet_chip_${profile.id}")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Monto que me entrega el ayudante:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountToAddText,
                    onValueChange = { amountToAddText = it; onClearError() },
                    label = { Text(if (selectedPaymentMethod == PaymentMethod.CASH) "Efectivo" else "Wallet", fontSize = 11.sp) },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("helper_amount_${profile.id}")
                )
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedTextField(
                    value = monedasText,
                    onValueChange = { monedasText = it; onClearError() },
                    label = { Text("Monedas", fontSize = 11.sp) },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("helper_monedas_${profile.id}")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = {
                        onAddMoney(parsedAmountToAdd ?: 0.0, selectedPaymentMethod, parsedMonedas)
                        amountToAddText = ""
                        monedasText = ""
                    },
                    enabled = (parsedAmountToAdd != null && parsedAmountToAdd > 0.0) || parsedMonedas > 0L,
                    modifier = Modifier
                        .testTag("add_helper_money_${profile.id}")
                ) {
                    Icon(
                        imageVector = if (selectedPaymentMethod == PaymentMethod.CASH) Icons.Default.Payments else Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir", fontSize = 13.sp)
                }
            }
        }
    }
}
