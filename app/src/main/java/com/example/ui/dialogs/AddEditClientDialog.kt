package com.example.ui.dialogs

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.model.ClientRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddEditClientDialog(
    clientToEdit: ClientRecord?,
    voiceDraft: String?,
    voiceDraftName: String? = null,
    voiceDraftAmount: Double? = null,
    voiceDraftPhone: String? = null,
    voiceDraftAddress: String? = null,
    availableProducts: List<ProductItem> = emptyList(),
    onDismiss: () -> Unit,
    onSaveBitmap: (Context, Bitmap) -> String,
    onConfirm: (
        id: Long,
        name: String,
        phone: String,
        address: String,
        amountPaid: Double,
        paymentMethod: PaymentMethod,
        pendingBalance: Double,
        reminderTimestamp: Long?,
        reminderNote: String,
        description: String,
        deliveryStatus: DeliveryStatus,
        rejectedProduct: String,
        hasGift: Boolean,
        giftPhotoFileName: String?,
        moneda: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val dateTimeFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    var name by remember {
        mutableStateOf(clientToEdit?.name ?: (voiceDraftName ?: ""))
    }
    var phone by remember {
        mutableStateOf(clientToEdit?.phone ?: (voiceDraftPhone ?: ""))
    }
    var address by remember {
        mutableStateOf(clientToEdit?.address ?: (voiceDraftAddress ?: ""))
    }
    var amountPaidText by remember {
        mutableStateOf(
            when {
                clientToEdit != null && clientToEdit.amountPaid > 0 -> clientToEdit.amountPaid.toString()
                voiceDraftAmount != null && voiceDraftAmount > 0 -> voiceDraftAmount.toString()
                else -> ""
            }
        )
    }

    var paymentMethod by remember {
        mutableStateOf(clientToEdit?.paymentMethod ?: PaymentMethod.CASH)
    }

    // Moneda (monedas del cobro) que se suma al recaudo principal
    var monedaText by remember { mutableStateOf("") }

    // Pending Balance and Payment Reminder Alarm states
    var hasPendingBalance by remember {
        mutableStateOf(clientToEdit != null && clientToEdit.pendingBalance > 0)
    }
    var pendingBalanceText by remember {
        mutableStateOf(
            if (clientToEdit != null && clientToEdit.pendingBalance > 0) clientToEdit.pendingBalance.toString() else ""
        )
    }
    var hasReminderAlarm by remember {
        mutableStateOf(clientToEdit?.reminderTimestamp != null)
    }
    var reminderTimestamp by remember {
        mutableStateOf(clientToEdit?.reminderTimestamp)
    }
    var reminderNote by remember {
        mutableStateOf(clientToEdit?.reminderNote ?: "")
    }

    var description by remember {
        mutableStateOf(clientToEdit?.description ?: (voiceDraft ?: ""))
    }
    var deliveryStatus by remember {
        mutableStateOf(clientToEdit?.deliveryStatus ?: DeliveryStatus.COMPLETED)
    }
    var rejectedProduct by remember {
        mutableStateOf(clientToEdit?.rejectedProduct ?: "")
    }
    var hasGift by remember {
        mutableStateOf(clientToEdit?.hasGift ?: false)
    }
    var giftPhotoFileName by remember {
        mutableStateOf(clientToEdit?.giftPhotoFileName)
    }

    var localBitmap by remember {
        mutableStateOf<Bitmap?>(
            if (!clientToEdit?.giftPhotoFileName.isNullOrEmpty()) {
                val f = File(context.filesDir, "gift_photos/${clientToEdit?.giftPhotoFileName}")
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            } else null
        )
    }

    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            val fileName = onSaveBitmap(context, bmp)
            giftPhotoFileName = fileName
            localBitmap = bmp
            hasGift = true
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        }
    }

    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            cameraLauncher.launch(null)
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun openDateTimePicker() {
        val cal = Calendar.getInstance()
        if (reminderTimestamp != null && reminderTimestamp!! > System.currentTimeMillis()) {
            cal.timeInMillis = reminderTimestamp!!
        }

        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosenCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        chosenCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        chosenCal.set(Calendar.MINUTE, minute)
                        chosenCal.set(Calendar.SECOND, 0)
                        reminderTimestamp = chosenCal.timeInMillis
                        hasReminderAlarm = true
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .testTag("add_client_dialog"),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (clientToEdit == null) "Agregar Cliente" else "Editar Cliente",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Cobro, saldo pendiente y recordatorio de pago",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Available Products Quick Selector (if inventory exists)
                if (availableProducts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cargar producto disponible a este cliente:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableProducts.take(3).forEach { prod ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .clickable {
                                                amountPaidText = prod.price.toString()
                                                description = if (description.isBlank()) "Venta de: ${prod.name}" else "$description - ${prod.name}"
                                            }
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = "${prod.name} ($${prod.price})",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Name input
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = false
                    },
                    label = { Text("Nombre del Cliente *") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("El nombre es obligatorio", color = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_name_input"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono (opcional)") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_phone_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección (opcional)") },
                    leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_address_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Amount Paid input
                OutlinedTextField(
                    value = amountPaidText,
                    onValueChange = {
                        amountPaidText = it
                        if (it.isNotBlank()) amountError = false
                    },
                    label = { Text("Monto Pagado / Cobrado Hoy ($)") },
                    prefix = { Text("$ ") },
                    isError = amountError,
                    supportingText = {
                        if (amountError) Text("Ingresa un monto válido (puede ser 0 si no pagó)", color = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_amount_input"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Campo de MONEDA: cuantas monedas (valores despues del punto) se recaudaron
                OutlinedTextField(
                    value = monedaText,
                    onValueChange = { monedaText = it },
                    label = { Text("Moneda del cobro (ej: 500)") },
                    prefix = { Text("$ ") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_moneda_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Método de pago con el que el cliente pagó este pedido
                Text(
                    text = "¿Cómo pagó el cliente este pedido?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.CASH,
                        onClick = { paymentMethod = PaymentMethod.CASH },
                        label = { Text("Efectivo", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE8F5E9),
                            selectedLabelColor = Color(0xFF2E7D32),
                            selectedLeadingIconColor = Color(0xFF2E7D32)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_cash_chip")
                    )
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.WALLET,
                        onClick = { paymentMethod = PaymentMethod.WALLET },
                        label = { Text("Wallet", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE1F5FE),
                            selectedLabelColor = Color(0xFF0277BD),
                            selectedLeadingIconColor = Color(0xFF0277BD)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_wallet_chip")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Pending Balance Card (Saldo Pendiente & Alarma)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (hasPendingBalance) Color(0xFFFFF3E0) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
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
                                    imageVector = Icons.Default.MoneyOff,
                                    contentDescription = null,
                                    tint = if (hasPendingBalance) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "¿Quedó con saldo pendiente?",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasPendingBalance) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Para clientes que no pagaron o pagaron incompleto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = hasPendingBalance,
                                onCheckedChange = {
                                    hasPendingBalance = it
                                    if (!it) {
                                        pendingBalanceText = ""
                                        hasReminderAlarm = false
                                        reminderTimestamp = null
                                    }
                                }
                            )
                        }

                        // If pending balance enabled:
                        AnimatedVisibility(visible = hasPendingBalance) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                OutlinedTextField(
                                    value = pendingBalanceText,
                                    onValueChange = { pendingBalanceText = it },
                                    label = { Text("Monto del Saldo Pendiente ($) *") },
                                    prefix = { Text("$ ") },
                                    placeholder = { Text("0.00") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pending_balance_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Payment Reminder Alarm Section
                                Text(
                                    text = "⏰ Alarma y Recordatorio de Pago",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                // Quick presets for alarm time
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                reminderTimestamp = System.currentTimeMillis() + (60 * 60 * 1000) // +1 hour
                                                hasReminderAlarm = true
                                            }
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = "En 1 hora",
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                val cal = Calendar.getInstance().apply {
                                                    set(Calendar.HOUR_OF_DAY, 17)
                                                    set(Calendar.MINUTE, 0)
                                                    set(Calendar.SECOND, 0)
                                                    if (timeInMillis <= System.currentTimeMillis()) {
                                                        add(Calendar.DAY_OF_YEAR, 1)
                                                    }
                                                }
                                                reminderTimestamp = cal.timeInMillis
                                                hasReminderAlarm = true
                                            }
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = "Hoy 5:00 PM",
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .clickable {
                                                val cal = Calendar.getInstance().apply {
                                                    add(Calendar.DAY_OF_YEAR, 1)
                                                    set(Calendar.HOUR_OF_DAY, 9)
                                                    set(Calendar.MINUTE, 0)
                                                    set(Calendar.SECOND, 0)
                                                }
                                                reminderTimestamp = cal.timeInMillis
                                                hasReminderAlarm = true
                                            }
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = "Mañana 9 AM",
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Custom date/time picker button
                                OutlinedButton(
                                    onClick = { openDateTimePicker() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pick_alarm_time_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFE65100))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (reminderTimestamp != null)
                                            "⏰ Alarma fijada: ${dateTimeFormat.format(Date(reminderTimestamp!!))}"
                                        else
                                            "Elegir fecha y hora personalizada para la alarma",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (reminderTimestamp != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sonará una alarma a la hora fijada",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFE65100)
                                        )
                                        TextButton(onClick = { reminderTimestamp = null }) {
                                            Text("Quitar alarma", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                OutlinedTextField(
                                    value = reminderNote,
                                    onValueChange = { reminderNote = it },
                                    label = { Text("Nota de la alarma") },
                                    placeholder = { Text("Ej: Pasar a cobrar en la tarde...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Delivery Status Selector ("Pedido entregado completo" o "Hubo rechazos")
                Text(
                    text = "Estado de la Entrega",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = deliveryStatus == DeliveryStatus.COMPLETED,
                        onClick = { deliveryStatus = DeliveryStatus.COMPLETED },
                        label = { Text("Pedido completo", fontSize = 12.sp) },
                        leadingIcon = {
                            if (deliveryStatus == DeliveryStatus.COMPLETED) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE8F5E9),
                            selectedLabelColor = Color(0xFF2E7D32),
                            selectedLeadingIconColor = Color(0xFF2E7D32)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_completed_chip")
                    )

                    FilterChip(
                        selected = deliveryStatus == DeliveryStatus.HAS_REJECTIONS,
                        onClick = { deliveryStatus = DeliveryStatus.HAS_REJECTIONS },
                        label = { Text("Hubo rechazos", fontSize = 12.sp) },
                        leadingIcon = {
                            if (deliveryStatus == DeliveryStatus.HAS_REJECTIONS) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFFF3E0),
                            selectedLabelColor = Color(0xFFE65100),
                            selectedLeadingIconColor = Color(0xFFE65100)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_rejections_chip")
                    )
                }

                AnimatedVisibility(visible = deliveryStatus == DeliveryStatus.HAS_REJECTIONS) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        OutlinedTextField(
                            value = rejectedProduct,
                            onValueChange = { rejectedProduct = it },
                            label = { Text("¿Qué producto se rechazó y motivo?") },
                            placeholder = { Text("Ej: 2 botellas de 2L con sello roto") },
                            leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFE65100)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rejected_product_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Description / Notes Field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción o notas del cliente") },
                    placeholder = { Text("Ej: Pagó en efectivo, factura pendiente, cobrar próximo lunes...") },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_notes_input"),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Obsequio Photo Button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Obsequio o Promoción",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            if (hasGift && localBitmap != null) {
                                TextButton(
                                    onClick = {
                                        hasGift = false
                                        localBitmap = null
                                        giftPhotoFileName = null
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Quitar foto", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Quitar", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { launchCamera() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("take_gift_photo_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Cámara", modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (localBitmap == null) "Toma una foto si lleva obsequio" else "Volver a tomar foto del obsequio",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (localBitmap != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = localBitmap!!.asImageBitmap(),
                                    contentDescription = "Foto capturada del obsequio",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "✓ Foto capturada con éxito",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Se adjuntará al registro del cliente",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Confirmation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }

                    Button(
                        onClick = {
                            // Acepta coma o punto como separador decimal (valores fraccionados)
                            val parsedAmount = if (amountPaidText.isBlank()) 0.0 else amountPaidText.replace(',', '.').toDoubleOrNull()
                            val parsedPending = if (hasPendingBalance) (pendingBalanceText.replace(',', '.').toDoubleOrNull() ?: 0.0) else 0.0
                            val parsedMoneda = monedaText.replace(',', '.').toDoubleOrNull()?.toLong() ?: 0L
                            var valid = true

                            if (name.isBlank()) {
                                nameError = true
                                valid = false
                            }
                            if (parsedAmount == null || parsedAmount < 0) {
                                amountError = true
                                valid = false
                            }

                            if (valid && parsedAmount != null) {
                                onConfirm(
                                    clientToEdit?.id ?: 0L,
                                    name,
                                    phone,
                                    address,
                                    parsedAmount,
                                    paymentMethod,
                                    parsedPending,
                                    if (hasPendingBalance) reminderTimestamp else null,
                                    if (hasPendingBalance) reminderNote else "",
                                    description,
                                    deliveryStatus,
                                    rejectedProduct,
                                    hasGift,
                                    giftPhotoFileName,
                                    parsedMoneda
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("save_client_button")
                    ) {
                        Text("Guardar Cliente", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
