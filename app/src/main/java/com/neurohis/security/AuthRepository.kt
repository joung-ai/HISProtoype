package com.neurohis.security

import com.neurohis.data.remote.api.AuthApi
import com.neurohis.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Authentication Repository
 *
 * Handles login, logout, token refresh, and session management.
 * Integrates JWT tokens with SessionManager.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val sessionManager: SessionManager
) {

    /**
     * Login with credentials
     */
    suspend fun login(
        username: String,
        password: String,
        deviceId: String,
        facilityId: String,
        biometricToken: String? = null
    ): Result<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val request = LoginRequest(
                username = username,
                password = password,
                deviceId = deviceId,
                facilityId = facilityId,
                biometricToken = biometricToken
            )

            val response = authApi.login(request)

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(
                    Exception("Login failed: ${response.code()} ${response.message()}")
                )
            }

            val apiResponse = response.body()!!

            if (!apiResponse.success || apiResponse.data == null) {
                val errorMsg = apiResponse.error?.message ?: "Unknown error"
                return@withContext Result.failure(Exception(errorMsg))
            }

            val loginData = apiResponse.data

            // Store JWT tokens
            tokenStore.storeTokens(
                accessToken = loginData.accessToken,
                refreshToken = loginData.refreshToken,
                expiresInSeconds = loginData.expiresIn,
                refreshExpiresInSeconds = loginData.refreshExpiresIn
            )

            // Store device/facility info
            tokenStore.storeDeviceInfo(deviceId, facilityId)

            // Create session in SessionManager
            val role = ClinicalRole.fromString(loginData.user.role)
            val permissions = loginData.user.permissions.mapNotNull { permStr ->
                try {
                    Permission.valueOf(permStr)
                } catch (e: Exception) {
                    null
                }
            }.toSet()

            sessionManager.createSession(
                userId = loginData.user.userId,
                userName = loginData.user.name,
                role = role,
                additionalPermissions = permissions
            )

            Result.success(loginData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Refresh access token
     */
    suspend fun refreshToken(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val refreshToken = tokenStore.getRefreshToken()
                ?: return@withContext Result.failure(Exception("No refresh token available"))

            if (tokenStore.isRefreshTokenExpired()) {
                // Refresh token expired, need to re-login
                logout()
                return@withContext Result.failure(Exception("Refresh token expired. Please login again."))
            }

            val request = RefreshTokenRequest(refreshToken = refreshToken)
            val response = authApi.refreshToken(request)

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(
                    Exception("Token refresh failed: ${response.code()}")
                )
            }

            val apiResponse = response.body()!!

            if (!apiResponse.success || apiResponse.data == null) {
                val errorMsg = apiResponse.error?.message ?: "Unknown error"
                return@withContext Result.failure(Exception(errorMsg))
            }

            val refreshData = apiResponse.data

            // Update access token
            tokenStore.updateAccessToken(
                accessToken = refreshData.accessToken,
                expiresInSeconds = refreshData.expiresIn
            )

            Result.success(refreshData.accessToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Logout
     */
    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val deviceId = tokenStore.getDeviceId() ?: "unknown"
            val request = LogoutRequest(deviceId = deviceId)

            // Call logout API (best effort)
            try {
                authApi.logout(request)
            } catch (e: Exception) {
                // Ignore API errors during logout
            }

            // Clear local tokens and session
            tokenStore.clearTokens()
            sessionManager.logout()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Validate current token
     */
    suspend fun validateToken(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.validateToken()

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.success(false)
            }

            val apiResponse = response.body()!!
            val isValid = apiResponse.success && apiResponse.data?.valid == true

            if (!isValid) {
                // Token invalid, clear session
                tokenStore.clearTokens()
                sessionManager.logout()
            }

            Result.success(isValid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Check if user is authenticated
     */
    suspend fun isAuthenticated(): Boolean {
        return tokenStore.hasTokens() && !tokenStore.isRefreshTokenExpired()
    }

    /**
     * Get valid access token (auto-refresh if needed)
     */
    suspend fun getValidAccessToken(): String? {
        // Check if access token needs refresh
        if (tokenStore.isAccessTokenExpired()) {
            val refreshResult = refreshToken()
            if (refreshResult.isFailure) {
                return null
            }
            return refreshResult.getOrNull()
        }

        return tokenStore.getAccessToken()
    }
}
