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

    @Query("SELECT COUNT(*) FROM helper_profiles WHERE userAccountId = :accountId")
    suspend fun countProfilesForAccount(accountId: Long): Int

    @Insert
    suspend fun insertProfile(profile: HelperProfile): Long

    @Insert
    suspend fun insertContribution(contribution: HelperContribution): Long

    @Query("UPDATE helper_profiles SET totalReceived = totalReceived + :amount WHERE id = :profileId")
    suspend fun addToTotal(profileId: Long, amount: Double)

}
