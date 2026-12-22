package com.expensetracker.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Generates and stores the SQLCipher database passphrase wrapped by an
 * AES-256-GCM key living inside the Android Keystore.
 *
 * No key material is hardcoded, and no cloud backup or external service is used.
 */
object DatabaseKeyManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "expense_tracker_db_master_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private const val PREFS_NAME = "secure_db_key_prefs"
    private const val KEY_ENCRYPTED_PASSPHRASE = "encrypted_db_passphrase"
    private const val KEY_PASSPHRASE_IV = "encrypted_db_passphrase_iv"
    private const val PASSPHRASE_BYTES = 32

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getOrCreatePassphrase(context: Context): String {
        val sp = prefs(context)
        val encodedCiphertext = sp.getString(KEY_ENCRYPTED_PASSPHRASE, null)
        val encodedIv = sp.getString(KEY_PASSPHRASE_IV, null)

        if (!encodedCiphertext.isNullOrBlank() && !encodedIv.isNullOrBlank()) {
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            val ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            val decrypted = decryptWithKeystore(iv, ciphertext)
            return try {
                String(decrypted, Charsets.UTF_8)
            } finally {
                decrypted.fill(0)
            }
        }

        // First launch (or after secure wipe): generate 256 bits of cryptographic entropy.
        val randomBytes = ByteArray(PASSPHRASE_BYTES)
        SecureRandom().nextBytes(randomBytes)
        val passphrase = Base64.encodeToString(randomBytes, Base64.NO_WRAP)
        randomBytes.fill(0)

        val passphraseBytes = passphrase.toByteArray(Charsets.UTF_8)
        val (iv, ciphertext) = try {
            encryptWithKeystore(passphraseBytes)
        } finally {
            passphraseBytes.fill(0)
        }

        sp.edit()
            .putString(KEY_PASSPHRASE_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(KEY_ENCRYPTED_PASSPHRASE, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .commit()

        return passphrase
    }

    /**
     * Crypto-shredding helper: deletes the wrapped passphrase and removes the
     * master key from Android Keystore.
     */
    @Synchronized
    fun destroyKeyMaterial(context: Context) {
        prefs(context).edit().clear().commit()
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptWithKeystore(plaintext: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return iv to ciphertext
    }

    private fun decryptWithKeystore(iv: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        return cipher.doFinal(ciphertext)
    }
}
