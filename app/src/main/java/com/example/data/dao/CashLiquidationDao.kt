package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.data.model.CashLiquidationRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface CashLiquidationDao {
    @Query("SELECT * FROM cash_liquidations WHERE userAccountId = :accountId ORDER BY timestamp DESC, id DESC")
    fun getForAccountFlow(accountId: Long): Flow<List<CashLiquidationRecord>>

    @Query("SELECT * FROM cash_liquidations WHERE cycleId = :cycleId ORDER BY timestamp DESC, id DESC")
    suspend fun getForCycle(cycleId: Long): List<CashLiquidationRecord>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM cash_liquidations WHERE cycleId = :cycleId")
    suspend fun getTotalDeliveredForCycle(cycleId: Long): Double

    @Query("SELECT COALESCE(SUM(helpersAmount), 0.0) FROM cash_liquidations WHERE cycleId = :cycleId")
    suspend fun getTotalHelpersDeliveredForCycle(cycleId: Long): Double

    @Insert
    suspend fun insert(record: CashLiquidationRecord): Long

    @Query("DELETE FROM cash_liquidations WHERE userAccountId = :accountId")
    suspend fun deleteAllForAccount(accountId: Long)
}
