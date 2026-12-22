package com.expensetracker.app.security

import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.FileInputStream

/**
 * Detects whether an existing Room SQLite database file is still unencrypted
 * and safely migrates it to SQLCipher using `sqlcipher_export`.
 *
 * The original plaintext database is only removed after the encrypted copy
 * passes `PRAGMA quick_check` and `user_version` verification.
 */
object DatabaseEncryptionMigrator {
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    fun isPlaintextSqliteFile(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_HEADER.size) return false
        val header = ByteArray(SQLITE_HEADER.size)
        val read = FileInputStream(file).use { it.read(header) }
        return read == SQLITE_HEADER.size && header.contentEquals(SQLITE_HEADER)
    }

    fun migrateIfPlaintext(context: Context, dbName: String, passphrase: String) {
        val dbFile = context.getDatabasePath(dbName)
        if (!isPlaintextSqliteFile(dbFile)) return

        val parentDir = dbFile.parentFile ?: return
        parentDir.mkdirs()

        val tempEncrypted = File(parentDir, "${dbName}_enc.tmp")
        val backupPlaintext = File(parentDir, "${dbName}_plain.bak")

        // Remove stale temp/backup files from any interrupted previous attempt.
        if (tempEncrypted.exists()) tempEncrypted.delete()
        if (backupPlaintext.exists()) backupPlaintext.delete()

        // Create an empty 0-byte target file with app-private permissions before ATTACH.
        check(tempEncrypted.createNewFile()) { "Could not create temporary encrypted database file." }

        val walFile = File(parentDir, "$dbName-wal")
        val shmFile = File(parentDir, "$dbName-shm")
        val escapedTempPath = tempEncrypted.absolutePath.replace("'", "''")
        val escapedPassphrase = passphrase.replace("'", "''")

        try {
            // Include CREATE_IF_NECESSARY so ATTACH inherits permission to create/initialize target.
            val plainDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                ByteArray(0),
                null,
                SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY,
                null
            )
            val userVersion: Int
            plainDb.use { db ->
                db.rawQuery("PRAGMA wal_checkpoint(FULL);", null)?.use { it.moveToFirst() }
                db.rawQuery("PRAGMA journal_mode = DELETE;", null)?.use { it.moveToFirst() }
                userVersion = db.rawQuery("PRAGMA user_version;", null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                } ?: 0

                db.execSQL(
                    "ATTACH DATABASE '$escapedTempPath' AS encrypted KEY '$escapedPassphrase';"
                )
                db.rawQuery("SELECT sqlcipher_export('encrypted');", null)?.use { it.moveToFirst() }
                db.execSQL("PRAGMA encrypted.user_version = $userVersion;")
                db.execSQL("DETACH DATABASE encrypted;")
            }

            // Verify encrypted copy opens properly and passes integrity + schema version checks.
            val verifyDb = SQLiteDatabase.openDatabase(
                tempEncrypted.absolutePath,
                passphrase.toByteArray(Charsets.UTF_8),
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null
            )
            val isOk = verifyDb.use { db ->
                val quickCheck = db.rawQuery("PRAGMA quick_check;", null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else ""
                } ?: ""
                val encVersion = db.rawQuery("PRAGMA user_version;", null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else -1
                } ?: -1
                quickCheck.equals("ok", ignoreCase = true) && encVersion == userVersion
            }

            check(isOk) { "Encrypted database verification failed; keeping plaintext backup." }

            // Swap files safely: rename plaintext -> .bak, move encrypted into place, remove .bak.
            check(dbFile.renameTo(backupPlaintext)) { "Could not stage plaintext database backup." }
            if (!tempEncrypted.renameTo(dbFile)) {
                backupPlaintext.renameTo(dbFile)
                error("Could not finalize encrypted database file.")
            }

            // Clean up old sidecars and plaintext backup only after successful swap.
            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()
            if (backupPlaintext.exists()) backupPlaintext.delete()
        } catch (t: Throwable) {
            if (tempEncrypted.exists()) tempEncrypted.delete()
            throw t
        }
    }
}
