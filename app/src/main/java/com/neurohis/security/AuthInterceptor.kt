package com.neurohis.security

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Auth Interceptor for Retrofit
 *
 * Automatically adds JWT Bearer token to all API requests.
 * Handles token refresh if access token is expired.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenStore
) : Interceptor {

    companion object {
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val TOKEN_PREFIX = "Bearer "

        // Endpoints that don't require authentication
        private val NO_AUTH_ENDPOINTS = setOf(
            "/auth/login",
            "/auth/refresh"
        )
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath

        // Skip auth for login/refresh endpoints
        if (NO_AUTH_ENDPOINTS.any { path.endsWith(it) }) {
            return chain.proceed(original)
        }

        // Get valid token
        val token = runBlocking {
            tokenStore.getValidAccessToken()
        }

        // If no valid token, proceed without auth header (will likely fail)
        if (token == null) {
            return chain.proceed(original)
        }

        // Add Authorization header
        val authenticatedRequest = original.newBuilder()
            .header(HEADER_AUTHORIZATION, "$TOKEN_PREFIX$token")
            .build()

        return chain.proceed(authenticatedRequest)
    }
}
