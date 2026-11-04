package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ClientRecord
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.DailyCollectionRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelperProfile
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import com.example.data.repository.AccountingRepository
import com.example.export.ReportExporter
import com.example.reminder.PaymentReminderScheduler
import com.example.ui.theme.ThemeMode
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

@OptIn(ExperimentalCoroutinesApi::class)
class AccountingViewModel(
    private val repository: AccountingRepository
) : ViewModel() {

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

    // Theme mode state
    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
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

    private val _isAccountSwitchOpen = MutableStateFlow(false)
    val isAccountSwitchOpen = _isAccountSwitchOpen.asStateFlow()

    private val _isHistoryOpen = MutableStateFlow(false)
    val isHistoryOpen = _isHistoryOpen.asStateFlow()

    private val _isCalendarOpen = MutableStateFlow(false)
    val isCalendarOpen = _isCalendarOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen = _isSettingsOpen.asStateFlow()

    private val _isProductsDialogOpen = MutableStateFlow(false)
    val isProductsDialogOpen = _isProductsDialogOpen.asStateFlow()

    private val _lastLiquidatedCycle = MutableStateFlow<WorkCycle?>(null)
    val lastLiquidatedCycle = _lastLiquidatedCycle.asStateFlow()

    private val _voiceDraftText = MutableStateFlow<String?>(null)
    val voiceDraftText = _voiceDraftText.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultAccount()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setClientFilter(filter: ClientFilter) {
        _clientFilter.value = filter
    }

    fun openAddClientDialog(prefillNotes: String? = null, prefillName: String? = null, prefillAmount: Double? = null) {
        _editingClient.value = null
        _voiceDraftText.value = prefillNotes
        _isAddEditClientOpen.value = true
    }

    fun openEditClientDialog(client: ClientRecord) {
        _editingClient.value = client
        _isAddEditClientOpen.value = true
    }

    fun closeAddEditClientDialog() {
        _isAddEditClientOpen.value = false
        _editingClient.value = null
        _voiceDraftText.value = null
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

    fun finishRoute() {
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
                _dailyCollectionMessage.value = "Ruta terminada con éxito: $formattedTotal recaudados. Historial guardado y perfiles reiniciados en cero."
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

    fun updateHelperProfileBalance(profileId: Long, newBalance: Double) {
        viewModelScope.launch {
            try {
                repository.updateHelperProfileBalance(profileId, newBalance)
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

    fun addHelperContribution(profileId: Long, amount: Double) {
        viewModelScope.launch {
            try {
                repository.addHelperContribution(profileId, amount)
                _helperError.value = null
            } catch (error: IllegalArgumentException) {
                _helperError.value = error.message ?: "No se pudo guardar el monto"
            }
        }
    }

    fun openAccountSwitchDialog() {
        _isAccountSwitchOpen.value = true
    }

    fun closeAccountSwitchDialog() {
        _isAccountSwitchOpen.value = false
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
        }
    }

    fun confirmLiquidation(type: String, amount: Double, notes: String = "") {
        val cycle = activeCycle.value ?: return
        val account = activeAccount.value ?: return
        viewModelScope.launch {
            try {
                val closedCycle = repository.recordLiquidation(cycle.id, account.id, type, amount, notes)
                if (closedCycle != null) {
                    _lastLiquidatedCycle.value = closedCycle
                    _searchQuery.value = ""
                    _clientFilter.value = ClientFilter.ALL
                    _liquidationSuccessMessage.value = "Liquidación total registrada. El ciclo se cerró correctamente."
                } else {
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
            val id = repository.createAccount(username, businessName, pin)
            repository.switchAccount(id)
            closeAccountSwitchDialog()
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
        val file = ReportExporter.exportToPdf(context, cycle, clientsList, account)
        ReportExporter.shareFile(context, file, "application/pdf", "Reporte Misaldo PDF - ${cycle.title}")
    }

    fun exportCurrentCycleCsv(context: Context) {
        val cycle = activeCycle.value ?: return
        val clientsList = _rawClients.value
        val account = activeAccount.value
        val file = ReportExporter.exportToCsv(context, cycle, clientsList, account)
        ReportExporter.shareFile(context, file, "text/csv", "Reporte Misaldo CSV - ${cycle.title}")
    }

    fun exportHistoricalCyclePdf(context: Context, cycle: WorkCycle) {
        viewModelScope.launch {
            val clientsList = repository.getCycleClients(cycle.id)
            val account = activeAccount.value
            val file = ReportExporter.exportToPdf(context, cycle, clientsList, account)
            ReportExporter.shareFile(context, file, "application/pdf", "Reporte Misaldo PDF - ${cycle.title}")
        }
    }

    fun exportHistoricalCycleCsv(context: Context, cycle: WorkCycle) {
        viewModelScope.launch {
            val clientsList = repository.getCycleClients(cycle.id)
            val account = activeAccount.value
            val file = ReportExporter.exportToCsv(context, cycle, clientsList, account)
            ReportExporter.shareFile(context, file, "text/csv", "Reporte Misaldo CSV - ${cycle.title}")
        }
    }

    fun processVoiceInput(spokenText: String) {
        var detectedAmount = 0.0
        val regexNumber = Regex("(\\d+([.,]\\d{1,2})?)")
        val match = regexNumber.find(spokenText)
        if (match != null) {
            val numStr = match.value.replace(',', '.')
            detectedAmount = numStr.toDoubleOrNull() ?: 0.0
        }

        openAddClientDialog(
            prefillNotes = spokenText,
            prefillName = if (spokenText.length > 25) spokenText.take(25) else spokenText,
            prefillAmount = if (detectedAmount > 0) detectedAmount else null
        )
    }

    class Factory(private val repository: AccountingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AccountingViewModel::class.java)) {
                return AccountingViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
