package com.example.data.repository

import com.example.data.database.AppDatabase
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.DailyCollectionRecord
import com.example.data.model.ClientRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelperContribution
import com.example.data.model.HelperProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.ReturnRecord
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import com.example.util.ClientUtils
import kotlinx.coroutines.Dispatchers
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccountingRepository(private val database: AppDatabase) {
    private val accountDao = database.accountDao()
    private val cycleDao = database.cycleDao()
    private val clientDao = database.clientDao()
    private val cashLiquidationDao = database.cashLiquidationDao()
    private val helperDao = database.helperDao()
    private val dailyCollectionDao = database.dailyCollectionDao()
    private val returnDao = database.returnDao()

    val allAccounts: Flow<List<UserAccount>> = accountDao.getAllAccounts()
    val activeAccount: Flow<UserAccount?> = accountDao.getActiveAccountFlow()

    fun getReturnsFlow(accountId: Long): Flow<List<ReturnRecord>> = returnDao.getForAccountFlow(accountId)

    suspend fun updateAccountPin(accountId: Long, pin: String) {
        require(ClientUtils.validPin(pin)) { "La clave debe tener 4 dígitos (o vacía para quitarla)" }
        withContext(Dispatchers.IO) {
            val account = accountDao.getAccountById(accountId) ?: return@withContext
            accountDao.updateAccount(account.copy(pin = pin))
        }
    }

    suspend fun getReturns(accountId: Long): List<ReturnRecord> = withContext(Dispatchers.IO) {
        returnDao.getForAccount(accountId)
    }

    suspend fun getReturnsForCycle(cycleId: Long): List<ReturnRecord> = withContext(Dispatchers.IO) {
        returnDao.getForCycle(cycleId)
    }

    suspend fun addReturn(record: ReturnRecord): Long = withContext(Dispatchers.IO) {
        require(record.product.isNotBlank()) { "Escribe el producto devuelto" }
        require(record.quantity > 0) { "La cantidad debe ser mayor que cero" }
        returnDao.insert(record)
    }

    suspend fun deleteReturn(id: Long) = withContext(Dispatchers.IO) {
        returnDao.delete(id)
    }

    fun getActiveCycleFlow(accountId: Long): Flow<WorkCycle?> {
        return cycleDao.getActiveCycleFlow(accountId)
    }

    fun getClientsForCycleFlow(cycleId: Long): Flow<List<ClientRecord>> {
        return clientDao.getClientsForCycleFlow(cycleId)
    }

    fun getAllCyclesFlow(accountId: Long): Flow<List<WorkCycle>> {
        return cycleDao.getAllCyclesFlow(accountId)
    }

    suspend fun ensureActiveCycle(accountId: Long): WorkCycle {
        return withContext(Dispatchers.IO) {
            val existing = cycleDao.getActiveCycle(accountId)
            if (existing != null) {
                existing
            } else {
                val cycleCount = cycleDao.countCycles(accountId)
                val newCycle = WorkCycle(
                    userAccountId = accountId,
                    cycleNumber = cycleCount + 1,
                    title = "Ciclo #${cycleCount + 1}",
                    status = "ACTIVE"
                )
                val newId = cycleDao.insertCycle(newCycle)
                newCycle.copy(id = newId)
            }
        }
    }

    suspend fun ensureDefaultAccount(): UserAccount {
        return withContext(Dispatchers.IO) {
            val existing = accountDao.getActiveAccount()
            if (existing != null) {
                existing
            } else {
                val id = accountDao.insertAccount(
                    UserAccount(
                        username = "Mi Negocio",
                        businessName = "Distribuciones y Cobranzas",
                        role = "Principal",
                        isActive = true
                    )
                )
                val account = accountDao.getAccountById(id) ?: UserAccount(
                    id = id,
                    username = "Mi Negocio",
                    businessName = "Distribuciones y Cobranzas",
                    isActive = true
                )
                ensureActiveCycle(account.id)
                account
            }
        }
    }

    suspend fun switchAccount(accountId: Long) {
        withContext(Dispatchers.IO) {
            accountDao.setActiveAccount(accountId)
            ensureActiveCycle(accountId)
        }
    }

    suspend fun createAccount(username: String, businessName: String, pin: String): Long {
        return withContext(Dispatchers.IO) {
            val cleanUsername = username.trim()
            val cleanPin = pin.trim()
            require(cleanUsername.isNotEmpty()) { "Escribe un nombre de usuario" }
            require(cleanPin.isEmpty() || (cleanPin.length == 4 && cleanPin.all { it.isDigit() })) {
                "La clave debe tener exactamente 4 dígitos, o dejarse vacía"
            }
            val id = accountDao.insertAccount(
                UserAccount(
                    username = cleanUsername,
                    businessName = businessName.trim().ifEmpty { "Negocio $cleanUsername" },
                    pin = cleanPin,
                    isActive = false
                )
            )
            // also initialize a first cycle for this account
            cycleDao.insertCycle(
                WorkCycle(
                    userAccountId = id,
                    cycleNumber = 1,
                    title = "Ciclo #1",
                    status = "ACTIVE"
                )
            )
            id
        }
    }

    /**
     * Elimina una cuenta junto con todos sus datos (ciclos, clientes, productos,
     * liquidaciones, ayudantes e historial). Nunca elimina la última cuenta.
     * Si la cuenta eliminada era la activa, activa otra automáticamente.
     */
    suspend fun deleteAccount(accountId: Long) {
        val nextActiveId = withContext(Dispatchers.IO) {
            database.withTransaction {
                val total = accountDao.getAccountCount()
                require(total > 1) {
                    "No puedes eliminar la única cuenta. Crea otra cuenta primero."
                }
                val target = accountDao.getAccountById(accountId)
                    ?: throw IllegalArgumentException("La cuenta ya no existe")

                // Borrar primero los datos dependientes de la cuenta.
                helperDao.deleteAllContributionsForAccount(accountId)
                helperDao.deleteAllProfilesForAccount(accountId)
                dailyCollectionDao.deleteAllForAccount(accountId)
                cashLiquidationDao.deleteAllForAccount(accountId)
                productDao.deleteAllProductsForAccount(accountId)
                clientDao.deleteAllClientsForAccount(accountId)
                cycleDao.deleteAllCyclesForAccount(accountId)
                accountDao.deleteAccount(accountId)

                if (target.isActive) {
                    val next = accountDao.getAllAccountsList().firstOrNull()
                    if (next != null) {
                        accountDao.setActiveAccount(next.id)
                        next.id
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        }
        if (nextActiveId != null) {
            ensureActiveCycle(nextActiveId)
        }
    }

    suspend fun addClient(client: ClientRecord): Long {
        return withContext(Dispatchers.IO) {
            clientDao.insertClient(client)
        }
    }

    suspend fun updateClient(client: ClientRecord) {
        withContext(Dispatchers.IO) {
            clientDao.updateClient(client)
        }
    }

    suspend fun deleteClient(client: ClientRecord) {
        withContext(Dispatchers.IO) {
            clientDao.deleteClient(client)
        }
    }

    suspend fun deleteClientHistory(accountId: Long, name: String, phone: String) {
        withContext(Dispatchers.IO) {
            clientDao.deleteClientHistory(accountId, name, phone)
        }
    }

    fun getCashLiquidationsFlow(accountId: Long) = cashLiquidationDao.getForAccountFlow(accountId)

    fun getHelperProfilesFlow(accountId: Long) = helperDao.getProfilesForAccountFlow(accountId)

    fun getDailyCollectionsFlow(accountId: Long) = dailyCollectionDao.getForAccountFlow(accountId)

    suspend fun finishRoute(accountId: Long, cycleId: Long): DailyCollectionRecord {
        return withContext(Dispatchers.IO) {
            database.withTransaction {
                val cycle = cycleDao.getCycleById(cycleId)
                    ?: throw IllegalStateException("No se encontró la jornada activa")
                require(cycle.userAccountId == accountId) {
                    "La jornada no pertenece a esta cuenta"
                }

                // 1. Dinero que yo recogí (clientes de la ruta)
                val clients = clientDao.getClientsForCycle(cycleId)
                val myCollected = clients.sumOf { it.amountPaid }
                val myCollectedCash = clients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
                val myCollectedWallet = clients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }

                // 2. Productos disponibles que vendí
                val soldProducts = productDao.getSoldProductsForAccount(accountId)
                val soldCount = soldProducts.size
                val soldAmount = soldProducts.sumOf { it.price }
                val soldSummary = if (soldProducts.isNotEmpty()) {
                    soldProducts.joinToString(", ") { "${it.name} ($${String.format(java.util.Locale.US, "%.2f", it.price)})" }
                } else {
                    "Ninguno"
                }

                // 3. Dinero que cada ayudante recaudó
                val helperProfiles = helperDao.getProfilesForAccount(accountId)
                val helpersCollected = helperProfiles.sumOf { it.totalReceived }
                val helpersCollectedCash = helperProfiles.sumOf { it.cashReceived }
                val helpersCollectedWallet = helperProfiles.sumOf { it.walletReceived }
                val helpersSummary = if (helperProfiles.isNotEmpty()) {
                    helperProfiles.joinToString("; ") {
                        "${it.name}: $${String.format(java.util.Locale.US, "%.2f", it.totalReceived)}" +
                            " (Efectivo $${String.format(java.util.Locale.US, "%.2f", it.cashReceived)}" +
                            " / Wallet $${String.format(java.util.Locale.US, "%.2f", it.walletReceived)})"
                    }
                } else {
                    "Sin ayudantes registrados"
                }

                // 4. Clientes que rechazaron
                val rejectedClients = clients.filter { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }
                val rejectedCount = rejectedClients.size
                val rejectedSummary = if (rejectedClients.isNotEmpty()) {
                    rejectedClients.joinToString("; ") { c ->
                        val detail = if (c.rejectedProduct.isNotBlank()) " (Rechazó: ${c.rejectedProduct})" else ""
                        "${c.name}$detail"
                    }
                } else {
                    "Sin rechazos"
                }

                // 5. Dinero liquidado
                val totalLiquidated = cashLiquidationDao.getTotalDeliveredForCycle(cycleId)
                val cycleLiquidations = cashLiquidationDao.getForCycle(cycleId)
                val liquidatedSummary = if (cycleLiquidations.isNotEmpty()) {
                    cycleLiquidations.joinToString("; ") { liq ->
                        val typeLabel = if (liq.type == "PARTIAL") "Parcial" else "Total"
                        val notesStr = if (liq.notes.isNotBlank()) " - ${liq.notes}" else ""
                        "$typeLabel: $${String.format(java.util.Locale.US, "%.2f", liq.amount)}$notesStr"
                    }
                } else {
                    "Sin liquidaciones entregadas"
                }

                // Gran Total recaudado en la ruta
                val grandTotal = myCollected + helpersCollected + soldAmount

                val dateKey = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                val dateOnly = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

                val record = DailyCollectionRecord(
                    userAccountId = accountId,
                    cycleId = cycleId,
                    dateKey = dateKey,
                    dateOnly = dateOnly,
                    totalCollected = grandTotal,
                    clientCount = clients.size,
                    myCollectedAmount = myCollected,
                    myCollectedCash = myCollectedCash,
                    myCollectedWallet = myCollectedWallet,
                    productsSoldCount = soldCount,
                    productsSoldAmount = soldAmount,
                    productsSoldSummary = soldSummary,
                    helpersCollectedAmount = helpersCollected,
                    helpersCollectedCash = helpersCollectedCash,
                    helpersCollectedWallet = helpersCollectedWallet,
                    helpersSummary = helpersSummary,
                    rejectedClientsCount = rejectedCount,
                    rejectedClientsSummary = rejectedSummary,
                    liquidatedAmount = totalLiquidated,
                    liquidatedSummary = liquidatedSummary,
                    createdAt = System.currentTimeMillis()
                )

                val insertedId = dailyCollectionDao.insert(record)

                // Cerrar el ciclo actual y marcarlo terminado para preservar sus clientes
                val currentCycle = cycleDao.getCycleById(cycleId)
                if (currentCycle != null) {
                    val closedCycle = currentCycle.copy(
                        status = "COMPLETED",
                        endTime = System.currentTimeMillis(),
                        totalCollected = myCollected,
                        totalCollectedCash = myCollectedCash,
                        totalCollectedWallet = myCollectedWallet,
                        totalPending = clients.sumOf { it.pendingBalance },
                        totalClients = clients.size,
                        completeDeliveries = clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED },
                        rejectedDeliveries = rejectedCount,
                        notes = "Ruta terminada el $dateKey"
                    )
                    cycleDao.updateCycle(closedCycle)

                    // Iniciar nuevo ciclo en blanco para la siguiente jornada ("vuelve mañana")
                    val nextCycleCount = cycleDao.countCycles(accountId) + 1
                    val newCycle = WorkCycle(
                        userAccountId = accountId,
                        cycleNumber = nextCycleCount,
                        title = "Ruta #$nextCycleCount",
                        status = "ACTIVE"
                    )
                    cycleDao.insertCycle(newCycle)
                }

                // 4. Luego de dar clic en terminar ruta: los perfiles se eliminan y valores quedan en cero
                helperDao.deleteAllContributionsForAccount(accountId)
                helperDao.deleteAllProfilesForAccount(accountId)

                // Limpiar productos marcados como vendidos para la siguiente ruta
                productDao.deleteSoldProductsForAccount(accountId)

                record.copy(id = insertedId)
            }
        }
    }

    suspend fun finishDay(accountId: Long, cycleId: Long, dateKey: String): Pair<DailyCollectionRecord, Boolean> {
        val record = finishRoute(accountId, cycleId)
        return record to true
    }

    suspend fun createHelperProfile(accountId: Long, name: String): Long {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Escribe el nombre del ayudante" }
        return withContext(Dispatchers.IO) {
            helperDao.insertProfile(HelperProfile(userAccountId = accountId, name = normalizedName))
        }
    }

    suspend fun updateHelperProfileName(profileId: Long, newName: String) {
        val normalizedName = newName.trim()
        require(normalizedName.isNotEmpty()) { "El nombre no puede estar vacío" }
        withContext(Dispatchers.IO) {
            helperDao.updateProfileName(profileId, normalizedName)
        }
    }

    suspend fun updateHelperProfileBalance(profileId: Long, cashBalance: Double, walletBalance: Double) {
        require(cashBalance >= 0.0 && walletBalance >= 0.0) { "El saldo no puede ser negativo" }
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val current = helperDao.getProfileById(profileId)
                val previousBalance = current?.totalReceived ?: 0.0
                val newBalance = cashBalance + walletBalance
                helperDao.updateProfileBalance(profileId, newBalance, cashBalance, walletBalance)
                // Registrar solo la diferencia para no inflar el historial de aportes.
                val delta = newBalance - previousBalance
                if (delta != 0.0) {
                    helperDao.insertContribution(
                        HelperContribution(
                            helperProfileId = profileId,
                            amount = delta,
                            paymentMethod = PaymentMethod.CASH,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteHelperProfile(profileId: Long) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                helperDao.deleteContributionsForProfile(profileId)
                helperDao.deleteProfile(profileId)
            }
        }
    }

    suspend fun addHelperContribution(profileId: Long, amount: Double, paymentMethod: PaymentMethod) {
        require(amount > 0.0) { "El monto debe ser mayor que cero" }
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val timestamp = System.currentTimeMillis()
                helperDao.insertContribution(
                    HelperContribution(
                        helperProfileId = profileId,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        timestamp = timestamp
                    )
                )
                val cashAmount = if (paymentMethod == PaymentMethod.CASH) amount else 0.0
                val walletAmount = if (paymentMethod == PaymentMethod.WALLET) amount else 0.0
                helperDao.addToTotals(profileId, amount, cashAmount, walletAmount)
            }
        }
    }

    suspend fun recordLiquidation(
        cycleId: Long,
        accountId: Long,
        type: String,
        requestedAmount: Double,
        notes: String = "",
        includeHelpers: Boolean = false
    ): WorkCycle? {
        return withContext(Dispatchers.IO) {
            database.withTransaction {
                val currentCycle = cycleDao.getCycleById(cycleId)
                    ?: throw IllegalStateException("Cycle not found")
                require(currentCycle.userAccountId == accountId) { "El ciclo no pertenece a esta cuenta" }

                val clients = clientDao.getClientsForCycle(cycleId)
                val totalPaid = clients.sumOf { it.amountPaid }
                val totalPaidCash = clients.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amountPaid }
                val totalPaidWallet = clients.filter { it.paymentMethod == PaymentMethod.WALLET }.sumOf { it.amountPaid }
                val alreadyDelivered = cashLiquidationDao.getTotalDeliveredForCycle(cycleId)
                val alreadyHelpersDelivered = cashLiquidationDao.getTotalHelpersDeliveredForCycle(cycleId)

                // Dinero propio pendiente y dinero de ayudantes pendiente por entregar.
                val myDelivered = (alreadyDelivered - alreadyHelpersDelivered).coerceAtLeast(0.0)
                val myOutstanding = (totalPaid - myDelivered).coerceAtLeast(0.0)
                val helpersTotal = helperDao.getProfilesForAccount(accountId).sumOf { it.totalReceived }
                val helpersRemaining = (helpersTotal - alreadyHelpersDelivered).coerceAtLeast(0.0)
                val helpersToAdd = if (includeHelpers && helpersRemaining > 0.005) helpersRemaining else 0.0

                require(type == "PARTIAL" || type == "TOTAL") { "Tipo de liquidación inválido" }
                val baseAmount = if (type == "TOTAL") myOutstanding else requestedAmount
                require(baseAmount >= 0.0 && (type == "TOTAL" || baseAmount > 0.0)) {
                    "El monto de la liquidación parcial debe ser mayor que cero"
                }
                require(baseAmount <= myOutstanding + 0.005) {
                    "El monto no puede superar el saldo pendiente de liquidar"
                }
                val amount = baseAmount + helpersToAdd

                cashLiquidationDao.insert(
                    CashLiquidationRecord(
                        userAccountId = accountId,
                        cycleId = cycleId,
                        type = type,
                        amount = amount,
                        helpersAmount = helpersToAdd,
                        notes = notes.trim()
                    )
                )

                if (type == "PARTIAL") {
                    null
                } else {
                    val totalPending = clients.sumOf { it.pendingBalance }
                    val fullCount = clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED }
                    val rejectionsCount = clients.count { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }
                    val liquidated = currentCycle.copy(
                        status = "LIQUIDATED",
                        endTime = System.currentTimeMillis(),
                        totalCollected = totalPaid,
                        totalCollectedCash = totalPaidCash,
                        totalCollectedWallet = totalPaidWallet,
                        totalPending = totalPending,
                        totalClients = clients.size,
                        completeDeliveries = fullCount,
                        rejectedDeliveries = rejectionsCount,
                        notes = notes.trim()
                    )
                    cycleDao.updateCycle(liquidated)

                    val nextCycleCount = cycleDao.countCycles(currentCycle.userAccountId) + 1
                    val newCycle = WorkCycle(
                        userAccountId = currentCycle.userAccountId,
                        cycleNumber = nextCycleCount,
                        title = "Ciclo #$nextCycleCount",
                        status = "ACTIVE"
                    )
                    newCycle.copy(id = cycleDao.insertCycle(newCycle))
                }
            }
        }
    }

    private val productDao = database.productDao()

    fun getAvailableProductsFlow(accountId: Long) = productDao.getAvailableProductsFlow(accountId)
    fun getSoldProductsFlow(accountId: Long) = productDao.getSoldProductsFlow(accountId)
    fun getAllProductsFlow(accountId: Long) = productDao.getAllProductsFlow(accountId)
    fun getAvailableCountFlow(accountId: Long) = productDao.getAvailableCountFlow(accountId)

    suspend fun addProduct(accountId: Long, name: String, price: Double): Long {
        return withContext(Dispatchers.IO) {
            productDao.insertProduct(
                com.example.data.model.ProductItem(
                    userAccountId = accountId,
                    name = name.trim(),
                    price = price,
                    isSold = false
                )
            )
        }
    }

    suspend fun markProductAsSold(productId: Long, clientName: String = "") {
        withContext(Dispatchers.IO) {
            productDao.markAsSold(productId, clientName.trim(), System.currentTimeMillis())
        }
    }

    suspend fun markProductAsAvailable(productId: Long) {
        withContext(Dispatchers.IO) {
            productDao.markAsAvailable(productId)
        }
    }

    suspend fun deleteProduct(product: com.example.data.model.ProductItem) {
        withContext(Dispatchers.IO) {
            productDao.deleteProduct(product)
        }
    }

    suspend fun getCycleClients(cycleId: Long): List<ClientRecord> {
        return withContext(Dispatchers.IO) {
            clientDao.getClientsForCycle(cycleId)
        }
    }

    fun getAllClientsForAccountFlow(accountId: Long) = clientDao.getAllClientsForAccountFlow(accountId)

    suspend fun getAllClientsForAccount(accountId: Long): List<ClientRecord> {
        return withContext(Dispatchers.IO) {
            clientDao.getAllClientsForAccount(accountId)
        }
    }
}
