package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ProductItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE userAccountId = :accountId AND isSold = 0 ORDER BY id DESC")
    fun getAvailableProductsFlow(accountId: Long): Flow<List<ProductItem>>

    @Query("SELECT * FROM products WHERE userAccountId = :accountId AND isSold = 1 ORDER BY soldTimestamp DESC")
    fun getSoldProductsFlow(accountId: Long): Flow<List<ProductItem>>

    @Query("SELECT * FROM products WHERE userAccountId = :accountId AND isSold = 1 ORDER BY soldTimestamp DESC")
    suspend fun getSoldProductsForAccount(accountId: Long): List<ProductItem>

    @Query("SELECT * FROM products WHERE userAccountId = :accountId ORDER BY isSold ASC, id DESC")
    fun getAllProductsFlow(accountId: Long): Flow<List<ProductItem>>

    @Query("SELECT COUNT(*) FROM products WHERE userAccountId = :accountId AND isSold = 0")
    fun getAvailableCountFlow(accountId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductItem): Long

    @Update
    suspend fun updateProduct(product: ProductItem)

    @Query("UPDATE products SET isSold = 1, soldToClientName = :clientName, soldTimestamp = :timestamp WHERE id = :productId")
    suspend fun markAsSold(productId: Long, clientName: String, timestamp: Long)

    @Query("UPDATE products SET isSold = 0, soldToClientName = '', soldTimestamp = NULL WHERE id = :productId")
    suspend fun markAsAvailable(productId: Long)

    @Delete
    suspend fun deleteProduct(product: ProductItem)

    @Query("DELETE FROM products WHERE userAccountId = :accountId AND isSold = 1")
    suspend fun deleteSoldProductsForAccount(accountId: Long)

    @Query("DELETE FROM products WHERE userAccountId = :accountId")
    suspend fun deleteAllProductsForAccount(accountId: Long)
}
