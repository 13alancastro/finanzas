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
import com.example.data.dao.DailyCollectionDao
import com.example.data.dao.HelperDao
import com.example.data.dao.ProductDao
import com.example.data.dao.ReturnDao
import com.example.data.model.CashLiquidationRecord
import com.example.data.model.DailyCollectionRecord
import com.example.data.model.ClientRecord
import com.example.data.model.HelperContribution
import com.example.data.model.HelperProfile
import com.example.data.model.ProductItem
import com.example.data.model.ReturnRecord
import com.example.data.model.UserAccount
import com.example.data.model.WorkCycle
import java.io.File

@Database(
    entities = [
        UserAccount::class,
        WorkCycle::class,
        ClientRecord::class,
        ProductItem::class,
        CashLiquidationRecord::class,
        HelperProfile::class,
        HelperContribution::class,
        DailyCollectionRecord::class,
        ReturnRecord::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun cycleDao(): CycleDao
    abstract fun clientDao(): ClientDao
    abstract fun productDao(): ProductDao
    abstract fun cashLiquidationDao(): CashLiquidationDao
    abstract fun helperDao(): HelperDao
    abstract fun dailyCollectionDao(): DailyCollectionDao
    abstract fun returnDao(): ReturnDao

    companion object {
        const val DATABASE_NAME = "misaldo_database.db"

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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `daily_collection_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userAccountId` INTEGER NOT NULL,
                        `cycleId` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `totalCollected` REAL NOT NULL,
                        `clientCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_collection_records_userAccountId_dateKey` ON `daily_collection_records` (`userAccountId`, `dateKey`)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `myCollectedAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `productsSoldCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `productsSoldAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `productsSoldSummary` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `helpersCollectedAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `helpersSummary` TEXT NOT NULL DEFAULT ''")
                db.execSQL("DROP INDEX IF EXISTS `index_daily_collection_records_userAccountId_dateKey`")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `dateOnly` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `rejectedClientsCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `rejectedClientsSummary` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `liquidatedAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `liquidatedSummary` TEXT NOT NULL DEFAULT ''")
            }
        }

        // v7 -> v8: separa el dinero cobrado en efectivo y en wallet, tanto para
        // los clientes como para los ayudantes y el historial de cierres.
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Clientes: método de pago con el que cobró cada pedido.
                db.execSQL("ALTER TABLE `clients` ADD COLUMN `paymentMethod` TEXT NOT NULL DEFAULT 'CASH'")

                // Ayudantes: saldo separado por método (efectivo / wallet).
                db.execSQL("ALTER TABLE `helper_profiles` ADD COLUMN `cashReceived` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `helper_profiles` ADD COLUMN `walletReceived` REAL NOT NULL DEFAULT 0.0")
                // Los saldos existentes se conservan como efectivo.
                db.execSQL("UPDATE `helper_profiles` SET `cashReceived` = `totalReceived`")

                db.execSQL("ALTER TABLE `helper_contributions` ADD COLUMN `paymentMethod` TEXT NOT NULL DEFAULT 'CASH'")

                // Historial diario: desglose efectivo / wallet.
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `myCollectedCash` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `myCollectedWallet` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `helpersCollectedCash` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_collection_records` ADD COLUMN `helpersCollectedWallet` REAL NOT NULL DEFAULT 0.0")
                // Los cierres anteriores se conservan como efectivo.
                db.execSQL("UPDATE `daily_collection_records` SET `myCollectedCash` = `myCollectedAmount`")
                db.execSQL("UPDATE `daily_collection_records` SET `helpersCollectedCash` = `helpersCollectedAmount`")

                // Ciclos: total cerrado separado por método.
                db.execSQL("ALTER TABLE `work_cycles` ADD COLUMN `totalCollectedCash` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `work_cycles` ADD COLUMN `totalCollectedWallet` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("UPDATE `work_cycles` SET `totalCollectedCash` = `totalCollected`")
            }
        }

        // v8 -> v9: guarda cuánto dinero de ayudantes se incluyó en cada
        // liquidación para no sumarlo dos veces en las entregas parciales.
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cash_liquidations` ADD COLUMN `helpersAmount` REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `return_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userAccountId` INTEGER NOT NULL,
                        `cycleId` INTEGER NOT NULL DEFAULT 0,
                        `product` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `unit` TEXT NOT NULL DEFAULT 'UNIDADES',
                        `photoFileName` TEXT,
                        `notes` TEXT NOT NULL DEFAULT '',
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
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_3_4)
                    .addMigrations(MIGRATION_4_5)
                    .addMigrations(MIGRATION_5_6)
                    .addMigrations(MIGRATION_6_7)
                    .addMigrations(MIGRATION_7_8)
                    .addMigrations(MIGRATION_8_9)
                    .addMigrations(MIGRATION_9_10)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            super.onDestructiveMigration(db)
                            // Si una migración falla y hay que recrear la base, se guarda
                            // una copia del archivo anterior antes de perder los datos.
                            runCatching {
                                val source = context.getDatabasePath(DATABASE_NAME)
                                if (source.exists()) {
                                    val dir = File(context.filesDir, "backups").apply { mkdirs() }
                                    source.copyTo(
                                        File(dir, "antes_de_migracion_${System.currentTimeMillis()}.db"),
                                        overwrite = true
                                    )
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /** Cierra y olvida la instancia abierta (necesario para restaurar un respaldo). */
        fun closeAndReset() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }
    }
}
