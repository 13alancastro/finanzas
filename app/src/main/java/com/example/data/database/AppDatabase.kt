package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AccountDao
import com.example.data.dao.ClientDao
import com.example.data.dao.CycleDao
import com.example.data.dao.ProductDao
import com.example.data.model.ClientRecord
import com.example.data.model.ProductItem
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [UserAccount::class, WorkCycle::class, ClientRecord::class, ProductItem::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun cycleDao(): CycleDao
    abstract fun clientDao(): ClientDao
    abstract fun productDao(): ProductDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "misaldo_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate default account and active cycle
                        CoroutineScope(Dispatchers.IO).launch {
                            val database = getInstance(context)
                            val defaultAccountId = database.accountDao().insertAccount(
                                UserAccount(
                                    username = "Mi Negocio",
                                    businessName = "Distribuciones y Cobranzas",
                                    role = "Principal",
                                    isActive = true
                                )
                            )
                            database.cycleDao().insertCycle(
                                WorkCycle(
                                    userAccountId = defaultAccountId,
                                    cycleNumber = 1,
                                    title = "Ruta / Jornada 1",
                                    status = "ACTIVE"
                                )
                            )
                            // Sample available products for sale
                            database.productDao().insertProduct(
                                ProductItem(
                                    userAccountId = defaultAccountId,
                                    name = "Pack Bebidas Surtidas (12u)",
                                    price = 120.0
                                )
                            )
                            database.productDao().insertProduct(
                                ProductItem(
                                    userAccountId = defaultAccountId,
                                    name = "Caja Galletas Chocolate",
                                    price = 45.0
                                )
                            )
                            database.productDao().insertProduct(
                                ProductItem(
                                    userAccountId = defaultAccountId,
                                    name = "Aceite Vegetal 1L",
                                    price = 38.0
                                )
                            )
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
