package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.data.model.HelperContribution
import com.example.data.model.HelperProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface HelperDao {
    @Query("SELECT * FROM helper_profiles WHERE userAccountId = :accountId ORDER BY createdAt, id")
    fun getProfilesForAccountFlow(accountId: Long): Flow<List<HelperProfile>>

    @Query("SELECT * FROM helper_profiles WHERE userAccountId = :accountId ORDER BY createdAt, id")
    suspend fun getProfilesForAccount(accountId: Long): List<HelperProfile>

    @Query("SELECT * FROM helper_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: Long): HelperProfile?

    @Query("SELECT COUNT(*) FROM helper_profiles WHERE userAccountId = :accountId")
    suspend fun countProfilesForAccount(accountId: Long): Int

    @Insert
    suspend fun insertProfile(profile: HelperProfile): Long

    @Insert
    suspend fun insertContribution(contribution: HelperContribution): Long

    @Query("UPDATE helper_profiles SET totalReceived = totalReceived + :amount, cashReceived = cashReceived + :cashAmount, walletReceived = walletReceived + :walletAmount WHERE id = :profileId")
    suspend fun addToTotals(profileId: Long, amount: Double, cashAmount: Double, walletAmount: Double)

    @Query("UPDATE helper_profiles SET name = :name WHERE id = :profileId")
    suspend fun updateProfileName(profileId: Long, name: String)

    @Query("UPDATE helper_profiles SET totalReceived = :newBalance, cashReceived = :cashBalance, walletReceived = :walletBalance WHERE id = :profileId")
    suspend fun updateProfileBalance(profileId: Long, newBalance: Double, cashBalance: Double, walletBalance: Double)

    @Query("DELETE FROM helper_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("DELETE FROM helper_contributions WHERE helperProfileId = :profileId")
    suspend fun deleteContributionsForProfile(profileId: Long)

    @Query("DELETE FROM helper_profiles WHERE userAccountId = :accountId")
    suspend fun deleteAllProfilesForAccount(accountId: Long)

    @Query("DELETE FROM helper_contributions WHERE helperProfileId IN (SELECT id FROM helper_profiles WHERE userAccountId = :accountId)")
    suspend fun deleteAllContributionsForAccount(accountId: Long)

    @Query("UPDATE helper_profiles SET totalReceived = 0.0, cashReceived = 0.0, walletReceived = 0.0 WHERE userAccountId = :accountId")
    suspend fun resetAllBalancesForAccount(accountId: Long)
}
