package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.AppDatabase
import com.example.data.model.ClientRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.PaymentMethod
import com.example.data.repository.AccountingRepository
import com.example.ui.components.AppLockScreen
import com.example.ui.components.ClientCard
import com.example.ui.components.GreetingSummaryCard
import com.example.ui.dialogs.AccountSwitchDialog
import com.example.ui.dialogs.AddEditClientDialog
import com.example.ui.dialogs.CashReceivedDialog
import com.example.ui.dialogs.ClientsHistoryDialog
import com.example.ui.dialogs.MonedaTotalesDialog
import com.example.ui.dialogs.ReturnDialog
import com.example.ui.dialogs.ReturnsHistoryDialog
import com.example.ui.dialogs.DailyCalendarDialog
import com.example.ui.dialogs.HistoryDialog
import com.example.ui.dialogs.HelpersDialog
import com.example.ui.dialogs.LiquidationDialog
import com.example.ui.dialogs.ProductsDialog
import com.example.ui.dialogs.SettingsDialog
import com.example.ui.dialogs.TotalsSummaryDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AccountingViewModel
import com.example.ui.viewmodel.ClientFilter
import androidx.compose.runtime.LaunchedEffect
import java.util.Calendar
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideNavigationBar()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = AccountingRepository(database)
        val prefs = getSharedPreferences(AccountingViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val viewModelFactory = AccountingViewModel.Factory(repository, prefs)

        setContent {
            val viewModel: AccountingViewModel = viewModel(factory = viewModelFactory)
            val themeMode by viewModel.themeMode.collectAsState()

            MyApplicationTheme(themeMode = themeMode) {
                CocaColaApp(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavigationBar()
    }

    private fun hideNavigationBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CocaColaApp(viewModel: AccountingViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeAccount by viewModel.activeAccount.collectAsState()
    val allAccounts by viewModel.allAccounts.collectAsState()
    val activeCycle by viewModel.activeCycle.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val rawCycleClients by viewModel.rawCycleClients.collectAsState()
    val allCycles by viewModel.allCycles.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val clientFilter by viewModel.clientFilter.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    // Products states
    val availableProducts by viewModel.availableProducts.collectAsState()
    val soldProducts by viewModel.soldProducts.collectAsState()
    val availableProductsCount by viewModel.availableProductsCount.collectAsState()
    val isProductsOpen by viewModel.isProductsDialogOpen.collectAsState()

    // Dialog flags
    val isAddEditOpen by viewModel.isAddEditClientOpen.collectAsState()
    val editingClient by viewModel.editingClient.collectAsState()
    val voiceDraft by viewModel.voiceDraftText.collectAsState()
    val voiceDraftName by viewModel.voiceDraftName.collectAsState()
    val voiceDraftAmount by viewModel.voiceDraftAmount.collectAsState()
    val voiceDraftPhone by viewModel.voiceDraftPhone.collectAsState()
    val voiceDraftAddress by viewModel.voiceDraftAddress.collectAsState()
    val isClientsHistoryOpen by viewModel.isClientsHistoryOpen.collectAsState()
    val isLiquidationOpen by viewModel.isLiquidationOpen.collectAsState()
    val liquidationError by viewModel.liquidationError.collectAsState()
    val liquidationSuccessMessage by viewModel.liquidationSuccessMessage.collectAsState()
    val cashLiquidations by viewModel.cashLiquidations.collectAsState()
    val dailyCollections by viewModel.dailyCollections.collectAsState()
    val dailyCollectionMessage by viewModel.dailyCollectionMessage.collectAsState()
    val helperProfiles by viewModel.helperProfiles.collectAsState()
    val isHelpersDialogOpen by viewModel.isHelpersDialogOpen.collectAsState()
    val helperError by viewModel.helperError.collectAsState()
    val isAccountSwitchOpen by viewModel.isAccountSwitchOpen.collectAsState()
    val accountError by viewModel.accountError.collectAsState()
    val isHistoryOpen by viewModel.isHistoryOpen.collectAsState()
    val isCalendarOpen by viewModel.isCalendarOpen.collectAsState()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsState()
    val lastLiquidatedCycle by viewModel.lastLiquidatedCycle.collectAsState()
    val allAccountClients by viewModel.allAccountClients.collectAsState()
    val cashCollectionEvent by viewModel.cashCollectionEvent.collectAsState()
    val monedaMyTotal by viewModel.monedaMyTotal.collectAsState()
    val monedaHelpersTotal by viewModel.monedaHelpersTotal.collectAsState()
    val isReturnDialogOpen by viewModel.isReturnDialogOpen.collectAsState()
    val isReturnsHistoryOpen by viewModel.isReturnsHistoryOpen.collectAsState()
    val returns by viewModel.returns.collectAsState()
    var showFinishRouteConfirm by remember { androidx.compose.runtime.mutableStateOf(false) }
    var showRestTomorrowDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var finishedRecordSummary by remember { androidx.compose.runtime.mutableStateOf<com.example.data.model.DailyCollectionRecord?>(null) }
    var showTotalsSummary by remember { androidx.compose.runtime.mutableStateOf(false) }
    var showMonedaTotales by remember { androidx.compose.runtime.mutableStateOf(false) }
    // Cuenta desbloqueada en esta sesión. Se vuelve a bloquear al salir de la app.
    var unlockedAccountId by remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }

    // Calculated metrics
    val totalCollected = remember(rawCycleClients) { rawCycleClients.sumOf { it.amountPaid } }
    val totalCollectedCash = remember(rawCycleClients) {
        rawCycleClients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
    }
    val totalCollectedWallet = remember(rawCycleClients) {
        rawCycleClients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }
    }
    val totalPending = remember(rawCycleClients) { rawCycleClients.sumOf { it.pendingBalance } }
    val totalClientsCount = rawCycleClients.size
    val completeDeliveries = remember(rawCycleClients) { rawCycleClients.count { it.deliveryStatus == DeliveryStatus.COMPLETED } }
    val rejectedDeliveries = remember(rawCycleClients) { rawCycleClients.count { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS } }
    val pendingDebtClientsCount = remember(rawCycleClients) { rawCycleClients.count { it.pendingBalance > 0 } }
    val alarmClientsCount = remember(rawCycleClients) { rawCycleClients.count { it.reminderTimestamp != null } }

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    LaunchedEffect(Unit) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour in 5..11 -> "¡Buenos días! ☀️"
            hour in 12..18 -> "¡Buenas tardes! 🌤️"
            else -> "¡Buenas noches! 🌙"
        }
        snackbarHostState.showSnackbar("$greeting Bienvenido a Coca-cola")
    }

    LaunchedEffect(liquidationSuccessMessage) {
        liquidationSuccessMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearLiquidationSuccessMessage()
        }
    }

    LaunchedEffect(dailyCollectionMessage) {
        dailyCollectionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearDailyCollectionMessage()
        }
    }

    // Speech recognition launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.processVoiceInput(spoken)
            }
        }
    }

    fun startVoiceCommand() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Di el cliente, monto pagado o saldo pendiente...")
            }
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Abriendo registro manual...", Toast.LENGTH_SHORT).show()
            viewModel.openAddClientDialog()
        }
    }

    // Restaurar un respaldo (.zip) desde el selector de archivos del sistema
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(
                context = context,
                uri = uri,
                onSuccess = {
                    Toast.makeText(context, "Respaldo restaurado. Reiniciando la app...", Toast.LENGTH_LONG).show()
                    restartApp(context)
                },
                onError = { message ->
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    // Las alarmas de cobro necesitan permiso de notificaciones en Android 13+
    RequestNotificationPermission()

    // Al salir de la app se olvida el desbloqueo: si la cuenta tiene clave,
    // se vuelve a pedir al regresar.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                unlockedAccountId = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Si la cuenta activa tiene clave y aún no se desbloqueó, mostrar la pantalla
    // de bloqueo y no permitir acceso al resto de la app.
    val lockedAccount = activeAccount?.takeIf {
        it.pin.isNotBlank() && unlockedAccountId != it.id
    }
    if (lockedAccount != null) {
        AppLockScreen(
            account = lockedAccount,
            onUnlock = { unlockedAccountId = lockedAccount.id }
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { viewModel.openSettingsDialog() }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.cocacola_logo),
                            contentDescription = "Logo Coca-cola",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Coca-cola",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ventas & Cobranza",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                actions = {
                    // Products Available button with badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE1F5FE),
                        modifier = Modifier
                            .clickable { viewModel.openProductsDialog() }
                            .padding(end = 6.dp)
                            .testTag("top_bar_products_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = "Productos",
                                tint = Color(0xFF0277BD),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$availableProductsCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF01579B)
                            )
                        }
                    }

                    // Account switcher
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { viewModel.openAccountSwitchDialog() }
                            .padding(end = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Cuentas",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            val username = activeAccount?.username ?: "Usuario"
                            val displayUser = if (username.length > 8) username.take(7) + ".." else username
                            Text(
                                text = displayUser,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Calendar icon
                    IconButton(
                        onClick = { viewModel.openCalendarDialog() },
                        modifier = Modifier.testTag("calendar_button_topbar")
                    ) {
                        Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Calendario Diario", tint = MaterialTheme.colorScheme.primary)
                    }

                    // History icon
                    IconButton(
                        onClick = { viewModel.openHistoryDialog() },
                        modifier = Modifier.testTag("history_button")
                    ) {
                        Icon(imageVector = Icons.Default.History, contentDescription = "Historial", tint = MaterialTheme.colorScheme.onSurface)
                    }

                    // Settings icon
                    IconButton(
                        onClick = { viewModel.openSettingsDialog() },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Ajustes", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openAddClientDialog() },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo Cliente", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_client")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Notice banner if a cycle was just liquidated
            item {
                AnimatedVisibility(visible = lastLiquidatedCycle != null) {
                    val justLiquidated = lastLiquidatedCycle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("¡Ciclo liquidado con éxito!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF1B5E20))
                                    Text(
                                        text = "Total cerrado: ${currencyFormat.format(justLiquidated?.totalCollected ?: 0.0)}. Registro limpiado para nuevo ciclo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.dismissLastLiquidatedCycle() }) {
                                Icon(Icons.Default.Close, contentDescription = "Descartar", tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Top Greeting & Financial Summary Card
            item {
                GreetingSummaryCard(
                    account = activeAccount,
                    activeCycle = activeCycle,
                    totalCollected = totalCollected,
                    totalCollectedCash = totalCollectedCash,
                    totalCollectedWallet = totalCollectedWallet,
                    monedaMyTotal = monedaMyTotal,
                    monedaHelpersTotal = monedaHelpersTotal,
                    totalPending = totalPending,
                    totalClients = totalClientsCount,
                    completeDeliveries = completeDeliveries,
                    rejectedDeliveries = rejectedDeliveries,
                    availableProductsCount = availableProductsCount,
                    helperProfiles = helperProfiles,
                    onAddClientClick = { viewModel.openAddClientDialog() },
                    onLiquidateClick = { viewModel.openLiquidationDialog() },
                    onFinishDayClick = { showFinishRouteConfirm = true },
                    onHelpersClick = { viewModel.openHelpersDialog() },
                    onMonedaClick = { showMonedaTotales = true },
                    onRecaudoTotalClick = { showTotalsSummary = true },
                    onReturnClick = { viewModel.openReturnDialog() },
                    onReturnsHistoryClick = { viewModel.openReturnsHistory() },
                    onClientsHistoryClick = { viewModel.openClientsHistory() },
                    onCalendarClick = { viewModel.openCalendarDialog() },
                    onProductsClick = { viewModel.openProductsDialog() },
                    onExportPdfClick = {
                        if (rawCycleClients.isEmpty()) {
                            Toast.makeText(context, "No hay clientes en este ciclo para exportar", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.exportCurrentCyclePdf(context)
                        }
                    },
                    onExportCsvClick = {
                        if (rawCycleClients.isEmpty()) {
                            Toast.makeText(context, "No hay clientes en este ciclo para exportar", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.exportCurrentCycleCsv(context)
                        }
                    },
                    onVoiceClick = { startVoiceCommand() }
                )
            }

            // Search and Status Filters
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Buscar cliente, saldo pendiente, rechazo...") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_clients_input"),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Extended Filter chips including Saldo Pendiente and Alarmas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = clientFilter == ClientFilter.ALL,
                            onClick = { viewModel.setClientFilter(ClientFilter.ALL) },
                            label = { Text("Todos (${rawCycleClients.size})", fontSize = 11.sp) },
                            modifier = Modifier.testTag("filter_all_chip")
                        )
                        FilterChip(
                            selected = clientFilter == ClientFilter.PENDING_BALANCE,
                            onClick = { viewModel.setClientFilter(ClientFilter.PENDING_BALANCE) },
                            label = { Text("Pendientes ($pendingDebtClientsCount)", fontSize = 11.sp) },
                            leadingIcon = {
                                if (clientFilter == ClientFilter.PENDING_BALANCE) {
                                    Icon(Icons.Default.MoneyOff, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.testTag("filter_pending_chip")
                        )
                        FilterChip(
                            selected = clientFilter == ClientFilter.WITH_ALARM,
                            onClick = { viewModel.setClientFilter(ClientFilter.WITH_ALARM) },
                            label = { Text("Alarmas ($alarmClientsCount)", fontSize = 11.sp) },
                            leadingIcon = {
                                if (clientFilter == ClientFilter.WITH_ALARM) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.testTag("filter_alarm_chip")
                        )
                        FilterChip(
                            selected = clientFilter == ClientFilter.REJECTED,
                            onClick = { viewModel.setClientFilter(ClientFilter.REJECTED) },
                            label = { Text("Rechazos ($rejectedDeliveries)", fontSize = 11.sp) },
                            modifier = Modifier.testTag("filter_rejections_chip")
                        )
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Clientes del Ciclo Actual",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${clients.size} registro(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Empty state
            if (clients.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.PostAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isNotBlank() || clientFilter != ClientFilter.ALL)
                                    "No se encontraron clientes con el filtro aplicado."
                                else
                                    "Sin registros en el ciclo actual",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isNotBlank() || clientFilter != ClientFilter.ALL)
                                    "Prueba cambiando el término de búsqueda o filtro."
                                else
                                    "Agrega clientes, cuánto te pagaron, saldo pendiente con alarma de recordatorio, o vende productos del inventario disponible.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(clients, key = { it.id }) { client ->
                    ClientCard(
                        client = client,
                        onEditClick = { viewModel.openEditClientDialog(it) },
                        onDeleteClick = {
                            viewModel.deleteClient(context, it)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Cliente eliminado del ciclo")
                            }
                        },
                        onMarkFullyPaid = {
                            viewModel.markClientFullyPaid(context, it)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Saldo de '${it.name}' liquidado como pagado")
                            }
                        }
                    )
                }
            }

            // Bottom Spacing for FAB
            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Dialogs
    if (isAddEditOpen) {
        AddEditClientDialog(
            clientToEdit = editingClient,
            voiceDraft = voiceDraft,
            voiceDraftName = voiceDraftName,
            voiceDraftAmount = voiceDraftAmount,
            voiceDraftPhone = voiceDraftPhone,
            voiceDraftAddress = voiceDraftAddress,
            availableProducts = availableProducts,
            onDismiss = { viewModel.closeAddEditClientDialog() },
            onSaveBitmap = { ctx, bmp -> viewModel.saveGiftPhoto(ctx, bmp) },
            onConfirm = { id, name, phone, address, amount, method, pending, reminderTime, note, desc, status, rej, gift, photo, moneda ->
                viewModel.saveClient(
                    context = context,
                    id = id,
                    name = name,
                    phone = phone,
                    address = address,
                    amountPaid = amount,
                    paymentMethod = method,
                    pendingBalance = pending,
                    reminderTimestamp = reminderTime,
                    reminderNote = note,
                    description = desc,
                    deliveryStatus = status,
                    rejectedProduct = rej,
                    hasGift = gift,
                    giftPhotoFileName = photo
                )
                viewModel.registrarMoneda(
                    sourceDescription = "Cobro de $name",
                    amount = amount,
                    monedaManual = moneda.takeIf { it > 0L },
                    fromHelpers = false
                )
                coroutineScope.launch {
                    val msg = if (reminderTime != null)
                        "Cliente '$name' guardado con alarma de pago programada ⏰"
                    else
                        "Cliente '$name' guardado con éxito"
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    if (isProductsOpen) {
        ProductsDialog(
            availableProducts = availableProducts,
            soldProducts = soldProducts,
            onDismiss = { viewModel.closeProductsDialog() },
            onAddProduct = { name, price ->
                viewModel.addProduct(name, price)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Producto '$name' agregado a disponibles")
                }
            },
            onMarkAsSold = { productId, clientName ->
                viewModel.markProductAsSold(productId, clientName)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Producto marcado como Vendido ✓")
                }
            },
            onMarkAsAvailable = { productId ->
                viewModel.markProductAsAvailable(productId)
            },
            onDeleteProduct = { prod ->
                viewModel.deleteProduct(prod)
            }
        )
    }

    if (isLiquidationOpen) {
        LiquidationDialog(
            cycle = activeCycle,
            clients = rawCycleClients,
            liquidationRecords = cashLiquidations.filter { it.cycleId == activeCycle?.id },
            helperProfiles = helperProfiles,
            monedaMyTotal = monedaMyTotal,
            monedaHelpersTotal = monedaHelpersTotal,
            errorMessage = liquidationError,
            onDismiss = { viewModel.closeLiquidationDialog() },
            onConfirmLiquidation = { type, amount, notes, includeHelpers, moneda, incluirMonedaAyudantes ->
                viewModel.confirmLiquidation(type, amount, notes, includeHelpers, moneda, incluirMonedaAyudantes)
            },
            onClearError = { viewModel.clearLiquidationError() },
            onExportPdf = {
                viewModel.exportCurrentCyclePdf(context)
            },
            onExportCsv = {
                viewModel.exportCurrentCycleCsv(context)
            }
        )
    }

    if (isHelpersDialogOpen) {
        HelpersDialog(
            profiles = helperProfiles,
            errorMessage = helperError,
            onDismiss = { viewModel.closeHelpersDialog() },
            onCreateProfile = { name -> viewModel.createHelperProfile(name) },
            onUpdateProfileName = { id, name -> viewModel.updateHelperProfileName(id, name) },
            onUpdateProfileBalance = { id, cash, wallet -> viewModel.updateHelperProfileBalance(id, cash, wallet) },
            onDeleteProfile = { id -> viewModel.deleteHelperProfile(id) },
            onAddMoney = { profileId, amount, method, monedas ->
                if (amount > 0.0) {
                    viewModel.addHelperContribution(profileId, amount, method)
                }
                val helperName = helperProfiles.firstOrNull { it.id == profileId }?.name ?: "Ayudante"
                viewModel.registrarMoneda(
                    sourceDescription = "$helperName entregó ${method.label.lowercase()}",
                    amount = amount,
                    monedaManual = monedas.takeIf { it > 0L },
                    fromHelpers = true
                )
            },
            onShowTotals = { showTotalsSummary = true },
            onClearError = { viewModel.clearHelperError() }
        )
    }

    if (showTotalsSummary) {
        TotalsSummaryDialog(
            myCollectedCash = totalCollectedCash,
            myCollectedWallet = totalCollectedWallet,
            monedaMyTotal = monedaMyTotal,
            monedaHelpersTotal = monedaHelpersTotal,
            helperProfiles = helperProfiles,
            onDismiss = { showTotalsSummary = false }
        )
    }

    if (showFinishRouteConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFinishRouteConfirm = false },
            title = {
                Text("¿Terminar Ruta y Cerrar Día?", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Se registrará en el historial de cierres:")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Dinero recaudado de tus clientes: ${currencyFormat.format(totalCollected)}")
                    Text("   – Efectivo: ${currencyFormat.format(totalCollectedCash)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32))
                    Text("   – Wallet: ${currencyFormat.format(totalCollectedWallet)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF0277BD))
                    Text("• Productos disponibles vendidos: ${soldProducts.size} unidad(es)")
                    val helpersTotal = helperProfiles.sumOf { it.totalReceived }
                    Text("• Dinero recaudado por ayudantes: ${currencyFormat.format(helpersTotal)}")
                    Text("   – Efectivo: ${currencyFormat.format(helperProfiles.sumOf { it.cashReceived })}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32))
                    Text("   – Wallet: ${currencyFormat.format(helperProfiles.sumOf { it.walletReceived })}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF0277BD))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Al confirmar, los perfiles de los ayudantes se eliminarán y los valores quedarán en cero para la próxima ruta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.finishRoute { record ->
                            finishedRecordSummary = record
                            showRestTomorrowDialog = true
                        }
                        showFinishRouteConfirm = false
                    }
                ) {
                    Text("Terminar ruta")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showFinishRouteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showRestTomorrowDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRestTomorrowDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🌙", fontSize = 26.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("¡Ruta Terminada!", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Que tengas un buen día, nos vemos mañana 😊",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Has cerrado la ruta de hoy con éxito. Todo el dinero recolectado, los clientes atendidos, las fotos y las entregas de ayudantes quedaron guardados en el historial del Calendario Diario.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val myAmount = finishedRecordSummary?.myCollectedAmount ?: totalCollected
                            val helperAmount = finishedRecordSummary?.helpersCollectedAmount ?: helperProfiles.sumOf { it.totalReceived }
                            val grandTotal = finishedRecordSummary?.totalCollected ?: (myAmount + helperAmount)

                            Text("• Dinero que recolecté principalmente: ${currencyFormat.format(myAmount)}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "   Efectivo: ${currencyFormat.format(finishedRecordSummary?.myCollectedCash ?: totalCollectedCash)} · Wallet: ${currencyFormat.format(finishedRecordSummary?.myCollectedWallet ?: totalCollectedWallet)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("• Dinero entregado por ayudantes: ${currencyFormat.format(helperAmount)}", fontWeight = FontWeight.Bold, color = Color(0xFF0277BD), style = MaterialTheme.typography.bodySmall)
                            Text(
                                "   Efectivo: ${currencyFormat.format(finishedRecordSummary?.helpersCollectedCash ?: helperProfiles.sumOf { it.cashReceived })} · Wallet: ${currencyFormat.format(finishedRecordSummary?.helpersCollectedWallet ?: helperProfiles.sumOf { it.walletReceived })}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("• Gran Total del día: ${currencyFormat.format(grandTotal)}", fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestTomorrowDialog = false
                        viewModel.openCalendarDialog()
                    }
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver Historial en Calendario")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showRestTomorrowDialog = false }) {
                    Text("Aceptar / Descansar")
                }
            }
        )
    }

    if (isAccountSwitchOpen) {
        AccountSwitchDialog(
            activeAccount = activeAccount,
            allAccounts = allAccounts,
            errorMessage = accountError,
            onDismiss = { viewModel.closeAccountSwitchDialog() },
            onSelectAccount = { id -> viewModel.switchAccount(id) },
            onCreateAccount = { user, biz, pin -> viewModel.createAccount(user, biz, pin) },
            onSetPin = { pin -> viewModel.setPin(pin) },
            onDeleteAccount = { id -> viewModel.deleteAccount(id) },
            onClearError = { viewModel.clearAccountError() }
        )
    }

    if (isCalendarOpen) {
        DailyCalendarDialog(
            dailyCollections = dailyCollections,
            activeCycle = activeCycle,
            currentClients = rawCycleClients,
            allAccountClients = allAccountClients,
            helperProfiles = helperProfiles,
            cashLiquidations = cashLiquidations,
            soldProducts = soldProducts,
            onExportDailyPdf = { dateTitle, dateOnly, myCollected, myCollectedCash, myCollectedWallet, helpersCollected, helpersCollectedCash, helpersCollectedWallet, helpersSummary, liquidatedAmount, liquidatedSummary, productsSoldCount, productsSoldAmount, productsSoldSummary, clients ->
                viewModel.exportDailyReportPdf(
                    context = context,
                    dateTitle = dateTitle,
                    dateOnly = dateOnly,
                    myCollected = myCollected,
                    myCollectedCash = myCollectedCash,
                    myCollectedWallet = myCollectedWallet,
                    helpersCollected = helpersCollected,
                    helpersCollectedCash = helpersCollectedCash,
                    helpersCollectedWallet = helpersCollectedWallet,
                    helpersSummary = helpersSummary,
                    liquidatedAmount = liquidatedAmount,
                    liquidatedSummary = liquidatedSummary,
                    productsSoldCount = productsSoldCount,
                    productsSoldAmount = productsSoldAmount,
                    productsSoldSummary = productsSoldSummary,
                    clients = clients
                )
            },
            onDismiss = { viewModel.closeCalendarDialog() }
        )
    }

    if (isHistoryOpen) {
        HistoryDialog(
            cycles = allCycles,
            liquidationRecords = cashLiquidations,
            dailyCollections = dailyCollections,
            onDismiss = { viewModel.closeHistoryDialog() },
            onOpenCalendar = { viewModel.openCalendarDialog() },
            onExportPdf = { cycle -> viewModel.exportHistoricalCyclePdf(context, cycle) },
            onExportCsv = { cycle -> viewModel.exportHistoricalCycleCsv(context, cycle) }
        )
    }

    if (isSettingsOpen) {
        SettingsDialog(
            currentThemeMode = themeMode,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onDismiss = { viewModel.closeSettingsDialog() },
            onExportBackup = {
                viewModel.exportBackup(context) { message ->
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            },
            onRestoreBackup = {
                restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            }
        )
    }

    // Ventana "MONEDA": aparece en la pantalla principal cuando se registra un
    // cobro en efectivo o cuando un ayudante recauda dinero en efectivo.
    cashCollectionEvent?.let { event ->
        CashReceivedDialog(
            cobroAmount = event.cobroAmount,
            monedaValue = event.monedaValue,
            monedaMyTotal = monedaMyTotal,
            monedaHelpersTotal = monedaHelpersTotal,
            sourceDescription = event.sourceDescription,
            fromHelpers = event.fromHelpers,
            onDismiss = { viewModel.clearCashCollectionEvent() }
        )
    }

    if (showMonedaTotales) {
        MonedaTotalesDialog(
            monedaMyTotal = monedaMyTotal,
            monedaHelpersTotal = monedaHelpersTotal,
            onQuitarMoneda = { cantidad, incluirAyudantes ->
                viewModel.quitarMonedas(cantidad, incluirAyudantes)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Se quitaron $cantidad de moneda")
                }
            },
            onDismiss = { showMonedaTotales = false }
        )
    }

    if (isReturnDialogOpen) {
        ReturnDialog(
            onDismiss = { viewModel.closeReturnDialog() },
            onSave = { product, quantity, unit, bitmap, notes ->
                viewModel.saveReturn(context, product, quantity, unit, bitmap, notes)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Devolución de $product guardada en el historial")
                }
            }
        )
    }

    if (isClientsHistoryOpen) {
        ClientsHistoryDialog(
            clients = allAccountClients,
            onDismiss = { viewModel.closeClientsHistory() },
            onCharge = { client, amount ->
                viewModel.cobrarClienteGuardado(context, client, amount)
                viewModel.closeClientsHistory()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Cobro de ${currencyFormat.format(amount)} guardado para ${client.name}")
                }
            },
            onEdit = { client ->
                viewModel.closeClientsHistory()
                viewModel.openEditClientDialog(client)
            },
            onDelete = { client ->
                viewModel.deleteClientFromHistory(client.name, client.phone)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Cliente '${client.name}' eliminado del historial")
                }
            }
        )
    }
}

/**
 * Pide el permiso de notificaciones (Android 13+) la primera vez que se abre la
 * app. Sin este permiso las alarmas de cobro se programan pero no se muestran.
 */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(AccountingViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        prefs.edit().putBoolean("notifications_requested", true).apply()
        if (!granted) {
            Toast.makeText(
                context,
                "Sin permiso de notificaciones las alarmas de cobro no sonarán. Puedes activarlo en los ajustes del teléfono.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        val alreadyAsked = prefs.getBoolean("notifications_requested", false)
        if (!granted && !alreadyAsked) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Reinicia la app en un proceso limpio (necesario tras restaurar un respaldo). */
private fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (intent != null) context.startActivity(intent)
    // Se deja un instante para que el sistema alcance a lanzar la nueva pantalla.
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
        Process.killProcess(Process.myPid())
    }, 800)
}
