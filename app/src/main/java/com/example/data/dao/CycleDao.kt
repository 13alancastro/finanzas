package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.WorkCycle
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleDao {
    @Query("SELECT * FROM work_cycles WHERE userAccountId = :accountId AND status = 'ACTIVE' ORDER BY id DESC LIMIT 1")
    fun getActiveCycleFlow(accountId: Long): Flow<WorkCycle?>

    @Query("SELECT * FROM work_cycles WHERE userAccountId = :accountId AND status = 'ACTIVE' ORDER BY id DESC LIMIT 1")
    suspend fun getActiveCycle(accountId: Long): WorkCycle?

    @Query("SELECT * FROM work_cycles WHERE userAccountId = :accountId ORDER BY id DESC")
    fun getAllCyclesFlow(accountId: Long): Flow<List<WorkCycle>>

    @Query("SELECT * FROM work_cycles WHERE id = :cycleId LIMIT 1")
    suspend fun getCycleById(cycleId: Long): WorkCycle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: WorkCycle): Long

    @Update
    suspend fun updateCycle(cycle: WorkCycle)

    @Query("SELECT COUNT(*) FROM work_cycles WHERE userAccountId = :accountId")
    suspend fun countCycles(accountId: Long): Int

    @Query("DELETE FROM work_cycles WHERE userAccountId = :accountId")
    suspend fun deleteAllCyclesForAccount(accountId: Long)
}
