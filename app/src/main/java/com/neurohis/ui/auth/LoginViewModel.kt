package com.neurohis.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.security.AuthRepository
import com.neurohis.security.ClinicalRole
import com.neurohis.security.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * LoginViewModel
 *
 * Connects LoginScreen UI to AuthRepository and SessionManager.
 * Supports both API login (with backend) and demo/offline login.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /**
     * Attempt login via backend API
     */
    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Username and password are required")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.login(
                username = username,
                password = password,
                deviceId = sessionManager.getDeviceId(),
                facilityId = sessionManager.getFacilityId() ?: "DEFAULT"
            )

            result.fold(
                onSuccess = {
                    // AuthRepository already calls sessionManager.createSession()
                    // SessionState will automatically become Active via DataStore Flow
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isLoggedIn = true,
                        errorMessage = null
                    )
                },
                onFailure = { error ->
                    val message = when {
                        error.message?.contains("Unable to resolve host") == true ||
                        error.message?.contains("Failed to connect") == true ||
                        error.message?.contains("timeout") == true ->
                            "Cannot reach server. Use Demo Login for offline mode."
                        else -> error.message ?: "Login failed"
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = message
                    )
                }
            )
        }
    }

    /**
     * Demo login for development/offline testing.
     * Creates a local session without hitting the backend API.
     */
    fun demoLogin(role: ClinicalRole) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val (userId, userName) = when (role) {
                ClinicalRole.ATTENDING -> "DEMO-DOC-001" to "Demo Doctor"
                ClinicalRole.REGISTERED_NURSE -> "DEMO-RN-001" to "Demo Nurse"
                ClinicalRole.PHARMACIST -> "DEMO-PH-001" to "Demo Pharmacist"
                ClinicalRole.ADMIN -> "DEMO-ADM-001" to "Demo Admin"
                else -> "DEMO-USR-001" to "Demo User"
            }

            sessionManager.createSession(
                userId = userId,
                userName = userName,
                role = role
            )

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isLoggedIn = true,
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

data class LoginUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null
)
