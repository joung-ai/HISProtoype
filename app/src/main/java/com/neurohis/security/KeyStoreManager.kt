package com.neurohis.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private val Context.secureDataStore by preferencesDataStore(name = "secure_prefs")

/**
 * KeyStore Manager for secure key storage and encryption
 * 
 * Uses Android Keystore to securely store encryption keys.
 * Database passphrase is generated once and encrypted with keystore key.
 */
@Singleton
class KeyStoreManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    companion object {
        private const val KEYSTORE_ALIAS = "neurohis_db_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private val ENCRYPTED_PASSPHRASE_KEY = stringPreferencesKey("encrypted_db_passphrase")
        private val PASSPHRASE_IV_KEY = stringPreferencesKey("passphrase_iv")
    }
    
    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }
    
    /**
     * Get or generate the database passphrase
     */
    fun getDatabasePassphrase(): CharArray {
        return runBlocking {
            val encryptedPassphrase = context.secureDataStore.data.first()[ENCRYPTED_PASSPHRASE_KEY]
            val iv = context.secureDataStore.data.first()[PASSPHRASE_IV_KEY]
            
            if (encryptedPassphrase != null && iv != null) {
                // Decrypt existing passphrase
                decryptPassphrase(encryptedPassphrase, iv)
            } else {
                // Generate new passphrase
                generateAndStorePassphrase()
            }
        }
    }
    
    private suspend fun generateAndStorePassphrase(): CharArray {
        // Generate a random 32-character passphrase
        val passphrase = generateSecurePassphrase()
        
        // Ensure keystore key exists
        if (!keyStore.containsAlias(KEYSTORE_ALIAS)) {
            generateKeystoreKey()
        }
        
        // Encrypt and store
        val (encrypted, iv) = encryptPassphrase(passphrase)
        
        context.secureDataStore.edit { prefs ->
            prefs[ENCRYPTED_PASSPHRASE_KEY] = encrypted
            prefs[PASSPHRASE_IV_KEY] = iv
        }
        
        return passphrase
    }
    
    private fun generateSecurePassphrase(): CharArray {
        val allowedChars = ('A'..'Z') + ('a'..'z') + ('0'..'9') + listOf('!', '@', '#', '$', '%')
        return (1..32)
            .map { allowedChars.random() }
            .toCharArray()
    }
    
    private fun generateKeystoreKey() {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        
        val keySpec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false) // Can be set to true for extra security
            .build()
        
        keyGenerator.init(keySpec)
        keyGenerator.generateKey()
    }
    
    private fun getSecretKey(): SecretKey {
        return (keyStore.getEntry(KEYSTORE_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }
    
    private fun encryptPassphrase(passphrase: CharArray): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        
        val iv = cipher.iv
        val encrypted = cipher.doFinal(String(passphrase).toByteArray(Charsets.UTF_8))
        
        return Pair(
            Base64.encodeToString(encrypted, Base64.NO_WRAP),
            Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }
    
    private fun decryptPassphrase(encryptedData: String, ivString: String): CharArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = Base64.decode(ivString, Base64.NO_WRAP)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
        
        val encrypted = Base64.decode(encryptedData, Base64.NO_WRAP)
        val decrypted = cipher.doFinal(encrypted)
        
        return String(decrypted, Charsets.UTF_8).toCharArray()
    }
    
    /**
     * Encrypt sensitive data (e.g., for transit)
     */
    fun encrypt(data: ByteArray): Pair<ByteArray, ByteArray> {
        if (!keyStore.containsAlias(KEYSTORE_ALIAS)) {
            generateKeystoreKey()
        }
        
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        
        return Pair(cipher.doFinal(data), cipher.iv)
    }
    
    /**
     * Decrypt sensitive data
     */
    fun decrypt(encryptedData: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
        
        return cipher.doFinal(encryptedData)
    }
}
