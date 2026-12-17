package com.example.ui.viewmodel

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.database.AppDatabase
import com.example.data.model.ClientRecord
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.DailyCollectionRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.ReturnRecord
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import com.example.data.repository.AccountingRepository
import com.example.export.ReportExporter
import com.example.reminder.PaymentReminderScheduler
import com.example.ui.theme.ThemeMode
import com.example.util.MonedaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ClientFilter {
    ALL,
    PENDING_BALANCE,
    WITH_ALARM,
    COMPLETED,
    REJECTED
}

/**
 * Evento de cobro en efectivo (moneda) registrado en la app. Se dispara cuando
 * se guarda un cobro con metodo Efectivo o cuando un ayudante entrega dinero en
 * efectivo, para mostrar la ventana "MONEDA" en la pantalla principal.
 */
data class CashCollectionEvent(
    val monedaValue: Long,
    val sourceDescription: String,
    val fromHelpers: Boolean,
    val cobroAmount: Double? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AccountingViewModel(
    private val repository: AccountingRepository,
    private val prefs: SharedPreferences
) : ViewModel() {

    companion object {
        const val PREFS_NAME = "misaldo_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_MONEDA_MY = "moneda_acumulada_mi_recaudo"
        private const val KEY_MONEDA_HELPERS = "moneda_acumulada_ayudantes"
    }

    val activeAccount: StateFlow<UserAccount?> = repository.activeAccount
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allAccounts: StateFlow<List<UserAccount>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCycle: StateFlow<WorkCycle?> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getActiveCycleFlow(account.id)
            } else {
                flowOf(null)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allCycles: StateFlow<List<WorkCycle>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getAllCyclesFlow(account.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashLiquidations: StateFlow<List<CashLiquidationRecord>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) repository.getCashLiquidationsFlow(account.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val helperProfiles: StateFlow<List<HelperProfile>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) repository.getHelperProfilesFlow(account.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyCollections: StateFlow<List<DailyCollectionRecord>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) repository.getDailyCollectionsFlow(account.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val returns: StateFlow<List<ReturnRecord>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) repository.getReturnsFlow(account.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableProducts: StateFlow<List<com.example.data.model.ProductItem>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getAvailableProductsFlow(account.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val soldProducts: StateFlow<List<com.example.data.model.ProductItem>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getSoldProductsFlow(account.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableProductsCount: StateFlow<Int> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getAvailableCountFlow(account.id)
            } else {
                flowOf(0)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _rawClients = activeCycle
        .flatMapLatest { cycle ->
            if (cycle != null) {
                repository.getClientsForCycleFlow(cycle.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _clientFilter = MutableStateFlow(ClientFilter.ALL)
    val clientFilter = _clientFilter.asStateFlow()

    val clients: StateFlow<List<ClientRecord>> = combine(
        _rawClients,
        _searchQuery,
        _clientFilter
    ) { raw, query, filter ->
        raw.filter { client ->
            val matchesQuery = query.isBlank() ||
                    client.name.contains(query, ignoreCase = true) ||
                    client.description.contains(query, ignoreCase = true) ||
                    client.rejectedProduct.contains(query, ignoreCase = true) ||
                    client.reminderNote.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                ClientFilter.ALL -> true
                ClientFilter.PENDING_BALANCE -> client.pendingBalance > 0
                ClientFilter.WITH_ALARM -> client.reminderTimestamp != null
                ClientFilter.COMPLETED -> client.deliveryStatus == DeliveryStatus.COMPLETED
                ClientFilter.REJECTED -> client.deliveryStatus == DeliveryStatus.HAS_REJECTIONS
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawCycleClients: StateFlow<List<ClientRecord>> = _rawClients

    val allAccountClients: StateFlow<List<ClientRecord>> = activeAccount
        .flatMapLatest { account ->
            if (account != null) {
                repository.getAllClientsForAccountFlow(account.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Theme mode state (persistido entre sesiones)
    private val _themeMode = MutableStateFlow(
        runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
    )
    val themeMode = _themeMode.asStateFlow()

    // Dialog & UI interaction states
    private val _isAddEditClientOpen = MutableStateFlow(false)
    val isAddEditClientOpen = _isAddEditClientOpen.asStateFlow()

    private val _editingClient = MutableStateFlow<ClientRecord?>(null)
    val editingClient = _editingClient.asStateFlow()

    private val _isLiquidationOpen = MutableStateFlow(false)
    val isLiquidationOpen = _isLiquidationOpen.asStateFlow()

    private val _liquidationError = MutableStateFlow<String?>(null)
    val liquidationError = _liquidationError.asStateFlow()

    private val _isHelpersDialogOpen = MutableStateFlow(false)
    val isHelpersDialogOpen = _isHelpersDialogOpen.asStateFlow()

    private val _helperError = MutableStateFlow<String?>(null)
    val helperError = _helperError.asStateFlow()

    private val _liquidationSuccessMessage = MutableStateFlow<String?>(null)
    val liquidationSuccessMessage = _liquidationSuccessMessage.asStateFlow()

    private val _dailyCollectionMessage = MutableStateFlow<String?>(null)
    val dailyCollectionMessage = _dailyCollectionMessage.asStateFlow()

    // Evento de cobro en efectivo (moneda) para mostrar la ventana "MONEDA"
    private val _cashCollectionEvent = MutableStateFlow<CashCollectionEvent?>(null)
    val cashCollectionEvent = _cashCollectionEvent.asStateFlow()

    // Acumulados de MONEDA (los valores despues del punto, con 3 decimales).
    // Se guardan en SharedPreferences para no perderlos al cerrar la app.
    private val _monedaMyTotal = MutableStateFlow(prefs.getLong(KEY_MONEDA_MY, 0L))
    val monedaMyTotal = _monedaMyTotal.asStateFlow()

    private val _monedaHelpersTotal = MutableStateFlow(prefs.getLong(KEY_MONEDA_HELPERS, 0L))
    val monedaHelpersTotal = _monedaHelpersTotal.asStateFlow()

    private val _isAccountSwitchOpen = MutableStateFlow(false)
    val isAccountSwitchOpen = _isAccountSwitchOpen.asStateFlow()

    private val _accountError = MutableStateFlow<String?>(null)
    val accountError = _accountError.asStateFlow()

    private val _isHistoryOpen = MutableStateFlow(false)
    val isHistoryOpen = _isHistoryOpen.asStateFlow()

    private val _isCalendarOpen = MutableStateFlow(false)
    val isCalendarOpen = _isCalendarOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen = _isSettingsOpen.asStateFlow()

    private val _isProductsDialogOpen = MutableStateFlow(false)
    val isProductsDialogOpen = _isProductsDialogOpen.asStateFlow()

    private val _isReturnDialogOpen = MutableStateFlow(false)
    val isReturnDialogOpen = _isReturnDialogOpen.asStateFlow()

    private val _isReturnsHistoryOpen = MutableStateFlow(false)
    val isReturnsHistoryOpen = _isReturnsHistoryOpen.asStateFlow()

    private val _lastLiquidatedCycle = MutableStateFlow<WorkCycle?>(null)
    val lastLiquidatedCycle = _lastLiquidatedCycle.asStateFlow()

    private val _voiceDraftText = MutableStateFlow<String?>(null)
    val voiceDraftText = _voiceDraftText.asStateFlow()

    private val _voiceDraftName = MutableStateFlow<String?>(null)
    val voiceDraftName = _voiceDraftName.asStateFlow()

    private val _voiceDraftAmount = MutableStateFlow<Double?>(null)
    val voiceDraftAmount = _voiceDraftAmount.asStateFlow()

    private val _voiceDraftPhone = MutableStateFlow<String?>(null)
    val voiceDraftPhone = _voiceDraftPhone.asStateFlow()

    private val _voiceDraftAddress = MutableStateFlow<String?>(null)
    val voiceDraftAddress = _voiceDraftAddress.asStateFlow()

    private val _isClientsHistoryOpen = MutableStateFlow(false)
    val isClientsHistoryOpen = _isClientsHistoryOpen.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultAccount()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setClientFilter(filter: ClientFilter) {
        _clientFilter.value = filter
    }

    fun openAddClientDialog(
        prefillNotes: String? = null,
        prefillName: String? = null,
        prefillAmount: Double? = null,
        prefillPhone: String? = null,
        prefillAddress: String? = null
    ) {
        _editingClient.value = null
        _voiceDraftText.value = prefillNotes
        _voiceDraftName.value = prefillName
        _voiceDraftAmount.value = prefillAmount
        _voiceDraftPhone.value = prefillPhone
        _voiceDraftAddress.value = prefillAddress
        _isAddEditClientOpen.value = true
    }

    fun openEditClientDialog(client: ClientRecord) {
        _editingClient.value = client
        _voiceDraftText.value = null
        _voiceDraftName.value = null
        _voiceDraftAmount.value = null
        _voiceDraftPhone.value = null
        _voiceDraftAddress.value = null
        _isAddEditClientOpen.value = true
    }

    fun openClientsHistory() { _isClientsHistoryOpen.value = true }
    fun closeClientsHistory() { _isClientsHistoryOpen.value = false }

    /** Registra un cobro nuevo a un cliente ya guardado, en el ciclo actual. */
    fun cobrarClienteGuardado(context: Context, client: ClientRecord, amount: Double) {
        saveClient(
            context = context,
            name = client.name,
            phone = client.phone,
            address = client.address,
            amountPaid = amount,
            paymentMethod = PaymentMethod.CASH,
            pendingBalance = 0.0,
            reminderTimestamp = null,
            reminderNote = "",
            description = "Cobro a cliente guardado",
            deliveryStatus = DeliveryStatus.COMPLETED,
            rejectedProduct = "",
            hasGift = false,
            giftPhotoFileName = null
        )
    }

    fun closeAddEditClientDialog() {
        _isAddEditClientOpen.value = false
        _editingClient.value = null
        _voiceDraftText.value = null
        _voiceDraftName.value = null
        _voiceDraftAmount.value = null
        _voiceDraftPhone.value = null
        _voiceDraftAddress.value = null
    }

    fun openLiquidationDialog() {
        _liquidationError.value = null
        _isLiquidationOpen.value = true
    }

    fun closeLiquidationDialog() {
        _isLiquidationOpen.value = false
        _liquidationError.value = null
    }

    fun clearLiquidationError() {
        _liquidationError.value = null
    }

    fun clearLiquidationSuccessMessage() {
        _liquidationSuccessMessage.value = null
    }

    fun clearDailyCollectionMessage() {
        _dailyCollectionMessage.value = null
    }

    /**
     * Registra la moneda recaudada y muestra la ventana "MONEDA".
     * @param monedaManual valor escrito por el usuario en el campo Moneda; si
     *        viene vacio se toma la parte fraccionaria del cobro (100.500 -> 500).
     */
    fun registrarMoneda(
        sourceDescription: String,
        amount: Double,
        monedaManual: Long? = null,
        fromHelpers: Boolean
    ) {
        val moneda = if (monedaManual != null && monedaManual > 0L) monedaManual else extraerMoneda(amount)
        if (moneda <= 0L) return

        if (fromHelpers) {
            val nuevo = _monedaHelpersTotal.value + moneda
            _monedaHelpersTotal.value = nuevo
            prefs.edit().putLong(KEY_MONEDA_HELPERS, nuevo).apply()
        } else {
            val nuevo = _monedaMyTotal.value + moneda
            _monedaMyTotal.value = nuevo
            prefs.edit().putLong(KEY_MONEDA_MY, nuevo).apply()
        }

        _cashCollectionEvent.value = CashCollectionEvent(
            monedaValue = moneda,
            sourceDescription = sourceDescription,
            fromHelpers = fromHelpers,
            cobroAmount = if (amount > 0.0) amount else null
        )
    }

    fun notifyCashCollection(sourceDescription: String, amount: Double, fromHelpers: Boolean) {
        registrarMoneda(sourceDescription, amount, null, fromHelpers)
    }

    /** Descuenta la moneda que se entrega en una liquidación. */
    fun liquidarMoneda(moneda: Long, incluirAyudantes: Boolean) {
        if (moneda <= 0L) return
        val (nuevoMio, nuevoAyud) = MonedaUtils.descontarMoneda(
            _monedaMyTotal.value,
            _monedaHelpersTotal.value,
            moneda,
            incluirAyudantes
        )
        _monedaMyTotal.value = nuevoMio
        _monedaHelpersTotal.value = nuevoAyud
        prefs.edit()
            .putLong(KEY_MONEDA_MY, nuevoMio)
            .putLong(KEY_MONEDA_HELPERS, nuevoAyud)
            .apply()
    }

    /** Pone la moneda en cero al cerrar el ciclo o terminar la ruta. */
    fun reiniciarMoneda() {
        _monedaMyTotal.value = 0L
        _monedaHelpersTotal.value = 0L
        prefs.edit()
            .putLong(KEY_MONEDA_MY, 0L)
            .putLong(KEY_MONEDA_HELPERS, 0L)
            .apply()
    }

    /**
     * Extrae la parte fraccionaria de un cobro (los valores despues del punto).
     * Ejemplo: 100.500 -> 500 unidades de moneda (3 decimales).
     */
    private fun extraerMoneda(amount: Double): Long = MonedaUtils.extraerMoneda(amount)

    fun clearCashCollectionEvent() {
        _cashCollectionEvent.value = null
    }

    fun finishRoute(onSuccess: ((DailyCollectionRecord) -> Unit)? = null) {
        val account = activeAccount.value ?: return
        val cycle = activeCycle.value ?: run {
            _dailyCollectionMessage.value = "No hay una jornada activa para terminar."
            return
        }
        viewModelScope.launch {
            try {
                val record = repository.finishRoute(account.id, cycle.id)
                val formattedTotal = java.text.NumberFormat.getCurrencyInstance(Locale.US)
                    .format(record.totalCollected)
                _dailyCollectionMessage.value = "Ruta terminada con éxito: $formattedTotal recaudados. ¡Que tengas un buen día, nos vemos mañana!"
                // La moneda no debe aparecer en la siguiente jornada
                reiniciarMoneda()
                onSuccess?.invoke(record)
            } catch (error: Exception) {
                _dailyCollectionMessage.value = error.message ?: "No se pudo terminar la ruta."
            }
        }
    }

    fun finishDay() {
        finishRoute()
    }

    fun openHelpersDialog() {
        _helperError.value = null
        _isHelpersDialogOpen.value = true
    }

    fun closeHelpersDialog() {
        _isHelpersDialogOpen.value = false
        _helperError.value = null
    }

    fun clearHelperError() {
        _helperError.value = null
    }

    fun createHelperProfile(name: String) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            try {
                repository.createHelperProfile(account.id, name)
                _helperError.value = null
            } catch (error: IllegalArgumentException) {
                _helperError.value = error.message ?: "No se pudo crear el perfil"
            }
        }
    }

    fun updateHelperProfileName(profileId: Long, newName: String) {
        viewModelScope.launch {
            try {
                repository.updateHelperProfileName(profileId, newName)
                _helperError.value = null
            } catch (error: IllegalArgumentException) {
                _helperError.value = error.message ?: "No se pudo actualizar el nombre"
            }
        }
    }

    fun updateHelperProfileBalance(profileId: Long, cashBalance: Double, walletBalance: Double) {
        viewModelScope.launch {
            try {
                repository.updateHelperProfileBalance(profileId, cashBalance, walletBalance)
                _helperError.value = null
            } catch (error: IllegalArgumentException) {
                _helperError.value = error.message ?: "No se pudo modificar el saldo"
            }
        }
    }

    fun deleteHelperProfile(profileId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteHelperProfile(profileId)
                _helperError.value = null
            } catch (error: Exception) {
                _helperError.value = error.message ?: "No se pudo eliminar el perfil"
            }
        }
    }

    fun addHelperContribution(profileId: Long, amount: Double, paymentMethod: PaymentMethod) {
        viewModelScope.launch {
            try {
                repository.addHelperContribution(profileId, amount, paymentMethod)
                _helperError.value = null
            } catch (error: IllegalArgumentException) {
                _helperError.value = error.message ?: "No se pudo guardar el monto"
            }
        }
    }

    fun openAccountSwitchDialog() {
        _accountError.value = null
        _isAccountSwitchOpen.value = true
    }

    fun closeAccountSwitchDialog() {
        _isAccountSwitchOpen.value = false
        _accountError.value = null
    }

    fun clearAccountError() {
        _accountError.value = null
    }

    fun openHistoryDialog() {
        _isHistoryOpen.value = true
    }

    fun closeHistoryDialog() {
        _isHistoryOpen.value = false
    }

    fun openCalendarDialog() {
        _isCalendarOpen.value = true
    }

    fun closeCalendarDialog() {
        _isCalendarOpen.value = false
    }

    fun openSettingsDialog() {
        _isSettingsOpen.value = true
    }

    fun closeSettingsDialog() {
        _isSettingsOpen.value = false
    }

    fun openProductsDialog() {
        _isProductsDialogOpen.value = true
    }

    fun closeProductsDialog() {
        _isProductsDialogOpen.value = false
    }

    fun openReturnDialog() { _isReturnDialogOpen.value = true }
    fun closeReturnDialog() { _isReturnDialogOpen.value = false }
    fun openReturnsHistory() { _isReturnsHistoryOpen.value = true }
    fun closeReturnsHistory() { _isReturnsHistoryOpen.value = false }

    fun quitarMonedas(cantidad: Long, incluirAyudantes: Boolean) {
        liquidarMoneda(cantidad, incluirAyudantes)
    }

    fun saveReturn(
        context: Context,
        product: String,
        quantity: Int,
        unit: String,
        bitmap: Bitmap?,
        notes: String
    ) {
        val account = activeAccount.value ?: return
        val cycleId = activeCycle.value?.id ?: 0L
        viewModelScope.launch {
            try {
                val photoName = bitmap?.let { saveGiftPhoto(context, it) }
                repository.addReturn(
                    ReturnRecord(
                        userAccountId = account.id,
                        cycleId = cycleId,
                        product = product.trim(),
                        quantity = quantity,
                        unit = unit,
                        photoFileName = photoName,
                        notes = notes.trim()
                    )
                )
                closeReturnDialog()
            } catch (error: IllegalArgumentException) {
                // Validación del formulario; el diálogo se encarga de mostrarla
            }
        }
    }

    fun deleteReturn(id: Long) {
        viewModelScope.launch { repository.deleteReturn(id) }
    }

    fun exportReturnsPdf(context: Context) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            val records = withContext(Dispatchers.IO) { repository.getReturns(account.id) }
            val file = withContext(Dispatchers.IO) { ReportExporter.exportReturnsPdf(context, records, account) }
            ReportExporter.shareFile(context, file, "application/pdf", "Devoluciones Coca-cola")
        }
    }

    fun exportReturnsCsv(context: Context) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            val records = withContext(Dispatchers.IO) { repository.getReturns(account.id) }
            val file = withContext(Dispatchers.IO) { ReportExporter.exportReturnsCsv(context, records, account) }
            ReportExporter.shareFile(context, file, "text/csv", "Devoluciones Coca-cola")
        }
    }

    fun addProduct(name: String, price: Double) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            repository.addProduct(account.id, name, price)
        }
    }

    fun markProductAsSold(productId: Long, clientName: String = "") {
        viewModelScope.launch {
            repository.markProductAsSold(productId, clientName)
        }
    }

    fun markProductAsAvailable(productId: Long) {
        viewModelScope.launch {
            repository.markProductAsAvailable(productId)
        }
    }

    fun deleteProduct(product: com.example.data.model.ProductItem) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun dismissLastLiquidatedCycle() {
        _lastLiquidatedCycle.value = null
    }

    fun saveClient(
        context: Context,
        id: Long = 0,
        name: String,
        phone: String,
        address: String,
        amountPaid: Double,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        pendingBalance: Double,
        reminderTimestamp: Long?,
        reminderNote: String,
        description: String,
        deliveryStatus: DeliveryStatus,
        rejectedProduct: String,
        hasGift: Boolean,
        giftPhotoFileName: String?
    ) {
        val cycle = activeCycle.value ?: return
        val account = activeAccount.value ?: return

        viewModelScope.launch {
            val record = ClientRecord(
                id = id,
                cycleId = cycle.id,
                userAccountId = account.id,
                name = name.trim(),
                phone = phone.trim(),
                address = address.trim(),
                amountPaid = amountPaid,
                paymentMethod = paymentMethod,
                pendingBalance = pendingBalance,
                reminderTimestamp = reminderTimestamp,
                reminderNote = reminderNote.trim(),
                description = description.trim(),
                deliveryStatus = deliveryStatus,
                rejectedProduct = if (deliveryStatus == DeliveryStatus.HAS_REJECTIONS) rejectedProduct.trim() else "",
                hasGift = hasGift,
                giftPhotoFileName = if (hasGift) giftPhotoFileName else null
            )
            val assignedId = if (id == 0L) {
                repository.addClient(record)
            } else {
                repository.updateClient(record)
                id
            }

            // Schedule alarm if requested
            if (reminderTimestamp != null && reminderTimestamp > System.currentTimeMillis()) {
                PaymentReminderScheduler.scheduleReminder(
                    context = context,
                    clientId = assignedId,
                    clientName = name.trim(),
                    pendingAmount = pendingBalance,
                    triggerTimeMillis = reminderTimestamp,
                    note = reminderNote.trim()
                )
            } else {
                PaymentReminderScheduler.cancelReminder(context, assignedId)
            }

            closeAddEditClientDialog()
        }
    }

    fun deleteClient(context: Context, client: ClientRecord) {
        viewModelScope.launch {
            PaymentReminderScheduler.cancelReminder(context, client.id)
            repository.deleteClient(client)
        }
    }

    fun deleteClientFromHistory(name: String, phone: String) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            repository.deleteClientHistory(account.id, name, phone)
        }
    }

    fun updateClientReminder(context: Context, client: ClientRecord, newReminderTime: Long?, newNote: String) {
        viewModelScope.launch {
            val updated = client.copy(
                reminderTimestamp = newReminderTime,
                reminderNote = newNote
            )
            repository.updateClient(updated)
            if (newReminderTime != null && newReminderTime > System.currentTimeMillis()) {
                PaymentReminderScheduler.scheduleReminder(
                    context = context,
                    clientId = client.id,
                    clientName = client.name,
                    pendingAmount = client.pendingBalance,
                    triggerTimeMillis = newReminderTime,
                    note = newNote
                )
            } else {
                PaymentReminderScheduler.cancelReminder(context, client.id)
            }
        }
    }

    fun markClientFullyPaid(context: Context, client: ClientRecord) {
        viewModelScope.launch {
            val updated = client.copy(
                amountPaid = client.amountPaid + client.pendingBalance,
                pendingBalance = 0.0,
                reminderTimestamp = null
            )
            PaymentReminderScheduler.cancelReminder(context, client.id)
            repository.updateClient(updated)

            // Ventana "MONEDA": el cobro se liquido en efectivo con valor fraccionario.
            if (client.paymentMethod == PaymentMethod.CASH && client.pendingBalance > 0.0 && extraerMoneda(client.pendingBalance) > 0L) {
                notifyCashCollection(
                    sourceDescription = "Cobro de ${client.name}",
                    amount = client.pendingBalance,
                    fromHelpers = false
                )
            }
        }
    }

    fun confirmLiquidation(
        type: String,
        amount: Double,
        notes: String = "",
        includeHelpers: Boolean = false,
        monedaALiquidar: Long = 0L,
        incluirMonedaAyudantes: Boolean = false
    ) {
        val cycle = activeCycle.value ?: return
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            try {
                val closedCycle = repository.recordLiquidation(cycle.id, account.id, type, amount, notes, includeHelpers)
                if (closedCycle != null) {
                    // Liquidación total: se cierra el ciclo y la moneda queda en cero
                    reiniciarMoneda()
                    _lastLiquidatedCycle.value = closedCycle
                    _searchQuery.value = ""
                    _clientFilter.value = ClientFilter.ALL
                    _liquidationSuccessMessage.value = "Liquidación total registrada. El ciclo se cerró correctamente."
                } else {
                    // Liquidación parcial: solo se descuenta la moneda entregada
                    if (monedaALiquidar > 0L) {
                        liquidarMoneda(monedaALiquidar, incluirMonedaAyudantes)
                    }
                    _liquidationSuccessMessage.value = "Liquidación parcial registrada. El ciclo sigue abierto."
                }
                closeLiquidationDialog()
            } catch (error: IllegalArgumentException) {
                _liquidationError.value = error.message ?: "No se pudo registrar la liquidación"
            }
        }
    }

    fun switchAccount(accountId: Long) {
        viewModelScope.launch {
            repository.switchAccount(accountId)
            closeAccountSwitchDialog()
        }
    }

    fun createAccount(username: String, businessName: String, pin: String) {
        viewModelScope.launch {
            try {
                val id = repository.createAccount(username, businessName, pin)
                repository.switchAccount(id)
                _accountError.value = null
                closeAccountSwitchDialog()
            } catch (error: IllegalArgumentException) {
                _accountError.value = error.message ?: "No se pudo crear la cuenta"
            }
        }
    }

    fun setPin(pin: String) {
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            try {
                repository.updateAccountPin(account.id, pin)
                _accountError.value = null
            } catch (error: IllegalArgumentException) {
                _accountError.value = error.message ?: "No se pudo guardar la clave"
            }
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteAccount(accountId)
                _accountError.value = null
            } catch (error: IllegalArgumentException) {
                _accountError.value = error.message ?: "No se pudo eliminar la cuenta"
            }
        }
    }

    fun saveGiftPhoto(context: Context, bitmap: Bitmap): String {
        val giftDir = File(context.filesDir, "gift_photos")
        if (!giftDir.exists()) giftDir.mkdirs()

        val fileName = "gift_${System.currentTimeMillis()}.jpg"
        val file = File(giftDir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return fileName
    }

    fun exportCurrentCyclePdf(context: Context) {
        val cycle = activeCycle.value ?: return
        val clientsList = _rawClients.value
        val account = activeAccount.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ReportExporter.exportToPdf(context, cycle, clientsList, account, returns.value)
            }
            ReportExporter.shareFile(context, file, "application/pdf", "Reporte Misaldo PDF - ${cycle.title}")
        }
    }

    fun exportCurrentCycleCsv(context: Context) {
        val cycle = activeCycle.value ?: return
        val clientsList = _rawClients.value
        val account = activeAccount.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ReportExporter.exportToCsv(context, cycle, clientsList, account, returns.value)
            }
            ReportExporter.shareFile(context, file, "text/csv", "Reporte Misaldo CSV - ${cycle.title}")
        }
    }

    fun exportHistoricalCyclePdf(context: Context, cycle: WorkCycle) {
        viewModelScope.launch {
            val clientsList = withContext(Dispatchers.IO) { repository.getCycleClients(cycle.id) }
            val account = activeAccount.value
            val cycleReturns = withContext(Dispatchers.IO) { repository.getReturnsForCycle(cycle.id) }
            val file = withContext(Dispatchers.IO) {
                ReportExporter.exportToPdf(context, cycle, clientsList, account, cycleReturns)
            }
            ReportExporter.shareFile(context, file, "application/pdf", "Reporte Misaldo PDF - ${cycle.title}")
        }
    }

    fun exportHistoricalCycleCsv(context: Context, cycle: WorkCycle) {
        viewModelScope.launch {
            val clientsList = withContext(Dispatchers.IO) { repository.getCycleClients(cycle.id) }
            val account = activeAccount.value
            val cycleReturns = withContext(Dispatchers.IO) { repository.getReturnsForCycle(cycle.id) }
            val file = withContext(Dispatchers.IO) {
                ReportExporter.exportToCsv(context, cycle, clientsList, account, cycleReturns)
            }
            ReportExporter.shareFile(context, file, "text/csv", "Reporte Misaldo CSV - ${cycle.title}")
        }
    }

    fun exportDailyReportPdf(
        context: Context,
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
    ) {
        val account = activeAccount.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ReportExporter.exportDailyReportPdf(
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
                    clients = clients,
                    returns = returns.value,
                    account = account
                )
            }
            ReportExporter.shareFile(
                context = context,
                file = file,
                mimeType = "application/pdf",
                title = "Reporte Historial Diario - $dateTitle"
            )
        }
    }

    fun processVoiceInput(spokenText: String) {
        val cleanText = spokenText.trim()
        val regexNumber = Regex("(\\d+([.,]\\d{1,2})?)")
        val match = regexNumber.find(cleanText)
        val detectedAmount = match?.value?.replace(',', '.')?.toDoubleOrNull() ?: 0.0

        // El nombre es lo que se dijo antes del primer monto:
        // "cobré a Pedro 50" -> "Pedro"
        val nameCandidate = if (match != null) cleanText.substring(0, match.range.first) else cleanText
        val cleanedName = nameCandidate
            .replace(
                Regex("(?i)\\b(cliente|señor|senor|doña|dona|cobre|cobré|pague|pagué|por|de|a|el|la|un|una)\\b"),
                " "
            )
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',', '.', ':', '-')

        openAddClientDialog(
            prefillNotes = cleanText,
            prefillName = cleanedName.ifBlank { null }?.take(40),
            prefillAmount = detectedAmount.takeIf { it > 0.0 }
        )
    }

    // ---------------------------------------------------------------------
    // Respaldos: permiten mover los datos a otro teléfono o pasar de la
    // versión de pruebas a la versión firmada de producción.
    // ---------------------------------------------------------------------
    fun exportBackup(context: Context, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val file = BackupManager.exportBackup(context, AppDatabase.getInstance(context))
                ReportExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/zip",
                    title = "Respaldo Coca-cola"
                )
            } catch (error: Exception) {
                onError(error.message ?: "No se pudo crear el respaldo")
            }
        }
    }

    fun restoreBackup(
        context: Context,
        uri: Uri,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                BackupManager.restoreBackup(context, uri)
                onSuccess()
            } catch (error: Exception) {
                onError(error.message ?: "No se pudo restaurar el respaldo")
            }
        }
    }

    class Factory(
        private val repository: AccountingRepository,
        private val prefs: SharedPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AccountingViewModel::class.java)) {
                return AccountingViewModel(repository, prefs) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
