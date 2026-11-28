package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM user_accounts ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<UserAccount>>

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): UserAccount?

    @Query("SELECT * FROM user_accounts WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveAccount(): UserAccount?

    @Query("SELECT * FROM user_accounts WHERE isActive = 1 LIMIT 1")
    fun getActiveAccountFlow(): Flow<UserAccount?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: UserAccount): Long

    @Update
    suspend fun updateAccount(account: UserAccount)

    @Query("UPDATE user_accounts SET isActive = CASE WHEN id = :selectedId THEN 1 ELSE 0 END")
    suspend fun setActiveAccount(selectedId: Long)

    @Query("SELECT * FROM user_accounts ORDER BY id ASC")
    suspend fun getAllAccountsList(): List<UserAccount>

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun getAccountCount(): Int

    @Query("DELETE FROM user_accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: Long)
}
