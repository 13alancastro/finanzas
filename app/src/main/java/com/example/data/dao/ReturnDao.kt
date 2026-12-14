package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.data.model.ReturnRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ReturnDao {
    @Query("SELECT * FROM return_records WHERE userAccountId = :accountId ORDER BY timestamp DESC, id DESC")
    fun getForAccountFlow(accountId: Long): Flow<List<ReturnRecord>>

    @Query("SELECT * FROM return_records WHERE userAccountId = :accountId ORDER BY timestamp DESC, id DESC")
    suspend fun getForAccount(accountId: Long): List<ReturnRecord>

    @Query("SELECT * FROM return_records WHERE cycleId = :cycleId ORDER BY timestamp DESC, id DESC")
    suspend fun getForCycle(cycleId: Long): List<ReturnRecord>

    @Insert
    suspend fun insert(record: ReturnRecord): Long

    @Query("DELETE FROM return_records WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM return_records WHERE userAccountId = :accountId")
    suspend fun deleteAllForAccount(accountId: Long)
}
