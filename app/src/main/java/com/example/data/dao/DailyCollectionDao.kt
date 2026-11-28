package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.DailyCollectionRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyCollectionDao {
    @Query("SELECT * FROM daily_collection_records WHERE userAccountId = :accountId ORDER BY createdAt DESC, id DESC")
    fun getForAccountFlow(accountId: Long): Flow<List<DailyCollectionRecord>>

    @Query("SELECT * FROM daily_collection_records WHERE userAccountId = :accountId AND dateKey = :dateKey LIMIT 1")
    suspend fun getForDate(accountId: Long, dateKey: String): DailyCollectionRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DailyCollectionRecord): Long

    @Query("DELETE FROM daily_collection_records WHERE userAccountId = :accountId")
    suspend fun deleteAllForAccount(accountId: Long)
}
