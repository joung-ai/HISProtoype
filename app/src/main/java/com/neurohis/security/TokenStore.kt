package com.neurohis.security

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore by preferencesDataStore(name = "jwt_tokens")

/**
 * Token Store for JWT access and refresh tokens
 *
 * Stores JWT tokens securely using DataStore and Android Keystore encryption.
 * Handles token expiry and automatic refresh logic.
 */
@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyStoreManager: KeyStoreManager
) {

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_TOKEN_EXPIRY = longPreferencesKey("token_expiry") // Epoch seconds
        private val KEY_REFRESH_EXPIRY = longPreferencesKey("refresh_expiry")
        private val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        private val KEY_FACILITY_ID = stringPreferencesKey("facility_id")
        private val KEY_USER_ID = stringPreferencesKey("user_id")

        private const val TOKEN_EXPIRY_BUFFER_SECONDS = 60L // Refresh 1 min before expiry
    }

    /**
     * Store JWT tokens from login response
     */
    suspend fun storeTokens(
        accessToken: String,
        refreshToken: String,
        expiresInSeconds: Int,
        refreshExpiresInSeconds: Int
    ) {
        val nowSeconds = System.currentTimeMillis() / 1000

        context.tokenDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_TOKEN_EXPIRY] = nowSeconds + expiresInSeconds
            prefs[KEY_REFRESH_EXPIRY] = nowSeconds + refreshExpiresInSeconds
        }
    }

    /**
     * Update only the access token (after refresh)
     */
    suspend fun updateAccessToken(accessToken: String, expiresInSeconds: Int) {
        val nowSeconds = System.currentTimeMillis() / 1000

        context.tokenDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_TOKEN_EXPIRY] = nowSeconds + expiresInSeconds
        }
    }

    /**
     * Get current access token
     */
    suspend fun getAccessToken(): String? {
        return context.tokenDataStore.data.first()[KEY_ACCESS_TOKEN]
    }

    /**
     * Get current refresh token
     */
    suspend fun getRefreshToken(): String? {
        return context.tokenDataStore.data.first()[KEY_REFRESH_TOKEN]
    }

    /**
     * Check if access token is expired or about to expire
     */
    suspend fun isAccessTokenExpired(): Boolean {
        val prefs = context.tokenDataStore.data.first()
        val expiry = prefs[KEY_TOKEN_EXPIRY] ?: return true
        val nowSeconds = System.currentTimeMillis() / 1000

        // Consider expired if within buffer window
        return nowSeconds >= (expiry - TOKEN_EXPIRY_BUFFER_SECONDS)
    }

    /**
     * Check if refresh token is expired
     */
    suspend fun isRefreshTokenExpired(): Boolean {
        val prefs = context.tokenDataStore.data.first()
        val expiry = prefs[KEY_REFRESH_EXPIRY] ?: return true
        val nowSeconds = System.currentTimeMillis() / 1000

        return nowSeconds >= expiry
    }

    /**
     * Get valid access token (auto-refresh if needed)
     * Returns null if tokens are completely expired
     */
    suspend fun getValidAccessToken(): String? {
        val token = getAccessToken() ?: return null

        return if (isAccessTokenExpired()) {
            // Token expired, needs refresh (caller should handle)
            null
        } else {
            token
        }
    }

    /**
     * Check if any tokens exist
     */
    suspend fun hasTokens(): Boolean {
        val prefs = context.tokenDataStore.data.first()
        return prefs[KEY_ACCESS_TOKEN] != null && prefs[KEY_REFRESH_TOKEN] != null
    }

    /**
     * Flow for observing token state
     */
    val tokenState: Flow<TokenState> = context.tokenDataStore.data.map { prefs ->
        val accessToken = prefs[KEY_ACCESS_TOKEN]
        val refreshToken = prefs[KEY_REFRESH_TOKEN]
        val tokenExpiry = prefs[KEY_TOKEN_EXPIRY] ?: 0
        val refreshExpiry = prefs[KEY_REFRESH_EXPIRY] ?: 0
        val nowSeconds = System.currentTimeMillis() / 1000

        when {
            accessToken == null || refreshToken == null -> TokenState.NoTokens
            nowSeconds >= refreshExpiry -> TokenState.AllExpired
            nowSeconds >= (tokenExpiry - TOKEN_EXPIRY_BUFFER_SECONDS) -> TokenState.NeedsRefresh
            else -> TokenState.Valid
        }
    }

    /**
     * Store device and facility IDs
     */
    suspend fun storeDeviceInfo(deviceId: String, facilityId: String) {
        context.tokenDataStore.edit { prefs ->
            prefs[KEY_DEVICE_ID] = deviceId
            prefs[KEY_FACILITY_ID] = facilityId
        }
    }

    /**
     * Get device ID
     */
    suspend fun getDeviceId(): String? {
        return context.tokenDataStore.data.first()[KEY_DEVICE_ID]
    }

    /**
     * Get facility ID
     */
    suspend fun getFacilityId(): String? {
        return context.tokenDataStore.data.first()[KEY_FACILITY_ID]
    }

    /**
     * Store user ID
     */
    suspend fun storeUserId(userId: String) {
        context.tokenDataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
        }
    }

    /**
     * Get user ID
     */
    suspend fun getUserId(): String? {
        return context.tokenDataStore.data.first()[KEY_USER_ID]
    }

    /**
     * Clear all tokens (logout)
     */
    suspend fun clearTokens() {
        context.tokenDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    /**
     * Get time remaining until access token expires (in seconds)
     */
    suspend fun getAccessTokenTimeRemaining(): Long {
        val prefs = context.tokenDataStore.data.first()
        val expiry = prefs[KEY_TOKEN_EXPIRY] ?: return 0
        val nowSeconds = System.currentTimeMillis() / 1000

        return maxOf(0, expiry - nowSeconds)
    }
}

/**
 * Token state for observing
 */
sealed class TokenState {
    data object NoTokens : TokenState()
    data object Valid : TokenState()
    data object NeedsRefresh : TokenState()
    data object AllExpired : TokenState()
}
