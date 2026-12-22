package com.expensetracker.app.security

import android.content.Context
import com.expensetracker.app.data.AppDatabase
import com.expensetracker.app.data.NotificationAllowlist
import java.io.File

/**
 * Permanently wipes all local Expense Tracker data using crypto-shredding:
 * 1. Closes the Room database instance.
 * 2. Deletes the SQLCipher database file and all SQLite sidecar/temp files.
 * 3. Destroys the Android Keystore master key and wrapped passphrase.
 * 4. Clears the local notification app allowlist.
 */
object SecureDataWiper {
    fun wipeAllData(context: Context) {
        val appContext = context.applicationContext

        // 1. Close active database handle before removing files.
        AppDatabase.closeAndReset()

        // 2. Delete database file + sidecars + any migration leftovers.
        val dbFile = appContext.getDatabasePath(AppDatabase.DATABASE_NAME)
        val parent = dbFile.parentFile
        val filesToDelete = listOfNotNull(
            dbFile,
            parent?.let { File(it, "${AppDatabase.DATABASE_NAME}-wal") },
            parent?.let { File(it, "${AppDatabase.DATABASE_NAME}-shm") },
            parent?.let { File(it, "${AppDatabase.DATABASE_NAME}-journal") },
            parent?.let { File(it, "${AppDatabase.DATABASE_NAME}_enc.tmp") },
            parent?.let { File(it, "${AppDatabase.DATABASE_NAME}_plain.bak") }
        )
        filesToDelete.forEach { file ->
            if (file.exists()) file.delete()
        }

        // 3. Crypto-shred: delete wrapped passphrase and Keystore master key.
        DatabaseKeyManager.destroyKeyMaterial(appContext)

        // 4. Reset notification allowlist preferences.
        NotificationAllowlist.setAllowedPackages(appContext, emptySet())
    }
}
