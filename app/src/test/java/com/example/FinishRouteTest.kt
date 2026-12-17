package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.PaymentMethod
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import com.example.data.repository.AccountingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Comprueba que "Terminar ruta" deja en cero el dinero de los ayudantes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FinishRouteTest {

    @Test
    fun `terminar ruta elimina ayudantes y sus aportes`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = AccountingRepository(db)

        val accountId = db.accountDao().insertAccount(
            UserAccount(username = "Prueba", businessName = "Negocio", pin = "", isActive = true)
        )
        val cycleId = db.cycleDao().insertCycle(
            WorkCycle(userAccountId = accountId, cycleNumber = 1, title = "Ruta #1", status = "ACTIVE")
        )

        val helperId = repo.createHelperProfile(accountId, "Ayudante 1")
        repo.addHelperContribution(helperId, 50.0, PaymentMethod.CASH)
        repo.addHelperContribution(helperId, 25.0, PaymentMethod.WALLET)

        assertEquals(75.0, repo.getHelperProfilesFlow(accountId).first().sumOf { it.totalReceived }, 0.001)

        repo.finishRoute(accountId, cycleId)

        val after = repo.getHelperProfilesFlow(accountId).first()
        assertEquals(0, after.size)
        assertEquals(0.0, after.sumOf { it.cashReceived }, 0.001)
        assertEquals(0.0, after.sumOf { it.walletReceived }, 0.001)
        db.close()
    }
}
