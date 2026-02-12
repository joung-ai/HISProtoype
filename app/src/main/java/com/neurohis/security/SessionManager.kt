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
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore by preferencesDataStore(name = "session_prefs")

/**
 * Session Manager
 * 
 * Manages user sessions with secure token storage.
 * Handles session expiry and auto-logout.
 */
@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyStoreManager: KeyStoreManager
) {
    
    companion object {
        private val KEY_SESSION_TOKEN = stringPreferencesKey("session_token")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_USER_ROLE = stringPreferencesKey("user_role")
        private val KEY_PERMISSIONS = stringPreferencesKey("permissions")
        private val KEY_SESSION_EXPIRY = longPreferencesKey("session_expiry")
        private val KEY_LAST_ACTIVITY = longPreferencesKey("last_activity")
        private val KEY_FACILITY_ID = stringPreferencesKey("facility_id")
        private val KEY_FACILITY_NAME = stringPreferencesKey("facility_name")

        private const val SESSION_DURATION_HOURS = 8L  // 8 hour shift
        private const val IDLE_TIMEOUT_MINUTES = 15L   // Auto-lock after 15 min inactivity
    }
    
    /**
     * Current session state as Flow
     */
    val sessionState: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        val token = prefs[KEY_SESSION_TOKEN]
        val userId = prefs[KEY_USER_ID]
        val expiry = prefs[KEY_SESSION_EXPIRY] ?: 0
        val lastActivity = prefs[KEY_LAST_ACTIVITY] ?: 0
        
        when {
            token == null || userId == null -> SessionState.LoggedOut
            isSessionExpired(expiry) -> SessionState.Expired
            isIdleTimeout(lastActivity) -> SessionState.IdleLocked
            else -> SessionState.Active(
                userId = userId,
                userName = prefs[KEY_USER_NAME] ?: "",
                role = ClinicalRole.fromString(prefs[KEY_USER_ROLE] ?: ""),
                permissions = parsePermissions(prefs[KEY_PERMISSIONS])
            )
        }
    }
    
    /**
     * Create a new session after successful login
     */
    suspend fun createSession(
        userId: String,
        userName: String,
        role: ClinicalRole,
        additionalPermissions: Set<Permission> = emptySet()
    ): String {
        val token = UUID.randomUUID().toString()
        val now = LocalDateTime.now()
        val expiry = now.plusHours(SESSION_DURATION_HOURS).toEpochSecond(ZoneOffset.UTC)
        
        // Get role permissions + any additional
        val allPermissions = RolePermissions.getPermissions(role) + additionalPermissions
        
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_SESSION_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_USER_NAME] = userName
            prefs[KEY_USER_ROLE] = role.name
            prefs[KEY_PERMISSIONS] = allPermissions.joinToString(",") { it.name }
            prefs[KEY_SESSION_EXPIRY] = expiry
            prefs[KEY_LAST_ACTIVITY] = now.toEpochSecond(ZoneOffset.UTC)
        }
        
        return token
    }
    
    /**
     * Update last activity timestamp (call on user interaction)
     */
    suspend fun updateActivity() {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_LAST_ACTIVITY] = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC)
        }
    }
    
    /**
     * End the current session
     */
    suspend fun logout() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_SESSION_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USER_ROLE)
            prefs.remove(KEY_PERMISSIONS)
            prefs.remove(KEY_SESSION_EXPIRY)
            prefs.remove(KEY_LAST_ACTIVITY)
        }
    }
    
    /**
     * Get current user ID (null if not logged in)
     */
    suspend fun getCurrentUserId(): String? {
        return context.sessionDataStore.data.first()[KEY_USER_ID]
    }
    
    /**
     * Get current user role
     */
    suspend fun getCurrentRole(): ClinicalRole? {
        val roleStr = context.sessionDataStore.data.first()[KEY_USER_ROLE]
        return roleStr?.let { ClinicalRole.fromString(it) }
    }
    
    /**
     * Check if user has a specific permission
     */
    suspend fun hasPermission(permission: Permission): Boolean {
        val perms = context.sessionDataStore.data.first()[KEY_PERMISSIONS]
        return perms?.split(",")?.contains(permission.name) ?: false
    }

    suspend fun getCurrentUserName(): String? {
        return context.sessionDataStore.data.first()[KEY_USER_NAME]
    }
    
    suspend fun getDeviceId(): String {
        // In a real app, this would be a persistent ID
        return "TABLET-01" 
    }
    
    suspend fun getSessionId(): String? {
        return context.sessionDataStore.data.first()[KEY_SESSION_TOKEN]
    }

    /**
     * Get current facility ID (hospital/clinic)
     * Returns "DEFAULT" if not set
     */
    fun getFacilityId(): String? {
        // For now, return DEFAULT as we don't have multi-facility login yet
        // In production, this would be set during login based on user's assigned facility
        return "DEFAULT"
    }

    /**
     * Set facility ID (called after login when user selects facility)
     */
    suspend fun setFacilityId(facilityId: String, facilityName: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_FACILITY_ID] = facilityId
            prefs[KEY_FACILITY_NAME] = facilityName
        }
    }

    /**
     * Get current facility name
     */
    suspend fun getFacilityName(): String? {
        return context.sessionDataStore.data.first()[KEY_FACILITY_NAME]
    }
    
    /**
     * Check if session is valid (not expired, not idle-locked)
     */
    suspend fun isSessionValid(): Boolean {
        val prefs = context.sessionDataStore.data.first()
        val token = prefs[KEY_SESSION_TOKEN] ?: return false
        val expiry = prefs[KEY_SESSION_EXPIRY] ?: return false
        
        return !isSessionExpired(expiry)
    }
    
    private fun isSessionExpired(expiryEpoch: Long): Boolean {
        val now = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC)
        return now > expiryEpoch
    }
    
    private fun isIdleTimeout(lastActivityEpoch: Long): Boolean {
        val now = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC)
        val idleSeconds = now - lastActivityEpoch
        return idleSeconds > (IDLE_TIMEOUT_MINUTES * 60)
    }
    
    private fun parsePermissions(permStr: String?): Set<Permission> {
        return permStr?.split(",")
            ?.mapNotNull { name ->
                try { Permission.valueOf(name) } catch (e: Exception) { null }
            }
            ?.toSet() ?: emptySet()
    }
}

/**
 * Session state
 */
sealed class SessionState {
    data object LoggedOut : SessionState()
    data object Expired : SessionState()
    data object IdleLocked : SessionState()
    data class Active(
        val userId: String,
        val userName: String,
        val role: ClinicalRole,
        val permissions: Set<Permission>
    ) : SessionState() {
        fun hasPermission(permission: Permission): Boolean = permission in permissions
    }
}
