package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AccountDao
import com.example.data.dao.CashLiquidationDao
import com.example.data.dao.ClientDao
import com.example.data.dao.CycleDao
import com.example.data.dao.HelperDao
import com.example.data.dao.ProductDao
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.ClientRecord
import com.example.data.model.HelperContribution
import com.example.data.model.HelperProfile
import com.example.data.model.ProductItem
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserAccount::class,
        WorkCycle::class,
        ClientRecord::class,
        ProductItem::class,
        CashLiquidationRecord::class,
        HelperProfile::class,
        HelperContribution::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun cycleDao(): CycleDao
    abstract fun clientDao(): ClientDao
    abstract fun productDao(): ProductDao
    abstract fun cashLiquidationDao(): CashLiquidationDao
    abstract fun helperDao(): HelperDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `cash_liquidations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userAccountId` INTEGER NOT NULL,
                        `cycleId` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `helper_profiles` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userAccountId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `totalReceived` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `helper_contributions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `helperProfileId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "misaldo_database.db"
                )
                    .addMigrations(MIGRATION_3_4)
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
