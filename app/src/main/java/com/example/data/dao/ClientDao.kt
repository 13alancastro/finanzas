package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ClientRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients WHERE cycleId = :cycleId ORDER BY id DESC")
    fun getClientsForCycleFlow(cycleId: Long): Flow<List<ClientRecord>>

    @Query("SELECT * FROM clients WHERE cycleId = :cycleId ORDER BY id DESC")
    suspend fun getClientsForCycle(cycleId: Long): List<ClientRecord>

    @Query("SELECT * FROM clients WHERE userAccountId = :accountId ORDER BY timestamp DESC")
    fun getAllClientsForAccountFlow(accountId: Long): Flow<List<ClientRecord>>

    @Query("SELECT * FROM clients WHERE userAccountId = :accountId ORDER BY timestamp DESC")
    suspend fun getAllClientsForAccount(accountId: Long): List<ClientRecord>

    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    suspend fun getClientById(id: Long): ClientRecord?

    @Query("SELECT COALESCE(SUM(amountPaid), 0.0) FROM clients WHERE cycleId = :cycleId")
    fun getTotalAmountForCycleFlow(cycleId: Long): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientRecord): Long

    @Update
    suspend fun updateClient(client: ClientRecord)

    @Delete
    suspend fun deleteClient(client: ClientRecord)

    @Query("DELETE FROM clients WHERE cycleId = :cycleId")
    suspend fun clearClientsForCycle(cycleId: Long)

    @Query("DELETE FROM clients WHERE userAccountId = :accountId")
    suspend fun deleteAllClientsForAccount(accountId: Long)

    @Query("DELETE FROM clients WHERE userAccountId = :accountId AND name = :name AND phone = :phone")
    suspend fun deleteClientHistory(accountId: Long, name: String, phone: String)
}
