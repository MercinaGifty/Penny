package com.expensetracker.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.expensetracker.app.security.DatabaseEncryptionMigrator
import com.expensetracker.app.security.DatabaseKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [TransactionEntity::class, CardEntity::class, BudgetEntity::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun cardDao(): CardDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val DATABASE_NAME = "expense_tracker.db"

        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Preserves existing saved transactions when upgrading from database v1 to v2.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN category TEXT NOT NULL DEFAULT 'Other'"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN note TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        /**
         * Adds optional cardId linkage on transactions and creates the cards table.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN cardId INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cards (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bankName TEXT NOT NULL,
                        cardType TEXT NOT NULL,
                        network TEXT NOT NULL,
                        lastFour TEXT NOT NULL,
                        holderName TEXT NOT NULL,
                        monthlyLimit REAL,
                        colorStyle INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Adds optional statement and bill due days on cards for Credit Card bill tracking.
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN statementDay INTEGER")
                db.execSQL("ALTER TABLE cards ADD COLUMN billDueDay INTEGER")
            }
        }

        /**
         * Creates the monthly category budgets table.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS budgets (
                        category TEXT NOT NULL PRIMARY KEY,
                        monthlyLimit REAL NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildEncryptedDatabase(context.applicationContext).also { db ->
                    instance = db
                }
            }
        }

        @Synchronized
        fun closeAndReset() {
            instance?.close()
            instance = null
        }

        private fun buildEncryptedDatabase(appContext: Context): AppDatabase {
            // Required by sqlcipher-android (supports Android 16 KB page sizes).
            System.loadLibrary("sqlcipher")

            val passphrase = DatabaseKeyManager.getOrCreatePassphrase(appContext)
            DatabaseEncryptionMigrator.migrateIfPlaintext(
                context = appContext,
                dbName = DATABASE_NAME,
                passphrase = passphrase
            )

            // SupportOpenHelperFactory retains this ByteArray until the DB opens lazily.
            val factory = SupportOpenHelperFactory(passphrase.toByteArray(Charsets.UTF_8))

            return Room.databaseBuilder(
                appContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
        }
    }
}
