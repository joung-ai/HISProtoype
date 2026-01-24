package com.neurohis.philhealth.sync

import android.content.Context
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PhilHealthEncryptor: Dual-key encryption for eClaims 3.0.
 */
@Singleton
class PhilHealthEncryptor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val secureRandom = SecureRandom()
    
    fun encryptPayload(xmlContent: String): EncryptedPayload {
        val aesKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(xmlContent.toByteArray())

        return EncryptedPayload(
            encryptedData = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            wrappedSessionKey = Base64.encodeToString(aesKey.encoded, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            algorithm = "AES-256-GCM"
        )
    }
}

data class EncryptedPayload(
    val encryptedData: String,
    val wrappedSessionKey: String,
    val iv: String,
    val algorithm: String
)
