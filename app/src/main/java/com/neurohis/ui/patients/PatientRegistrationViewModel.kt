package com.neurohis.ui.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.repository.PatientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class PatientRegistrationViewModel @Inject constructor(
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _form = MutableStateFlow(RegistrationForm())
    val form: StateFlow<RegistrationForm> = _form.asStateFlow()

    private val _uiState = MutableStateFlow(RegistrationUiState())
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    fun updateGivenName(value: String) { _form.update { it.copy(givenName = value) } }
    fun updateFamilyName(value: String) { _form.update { it.copy(familyName = value) } }
    fun updateGender(value: String) { _form.update { it.copy(gender = value) } }
    fun updateBirthDate(value: LocalDate?) { _form.update { it.copy(birthDate = value) } }
    fun updatePhone(value: String) { _form.update { it.copy(phone = value) } }
    fun updateEmail(value: String) { _form.update { it.copy(email = value) } }
    fun updateAddressLine(value: String) { _form.update { it.copy(addressLine = value) } }
    fun updateCity(value: String) { _form.update { it.copy(city = value) } }
    fun updateProvince(value: String) { _form.update { it.copy(province = value) } }
    fun updatePostalCode(value: String) { _form.update { it.copy(postalCode = value) } }
    fun updateBloodType(value: String?) { _form.update { it.copy(bloodType = value) } }
    fun updateEmergencyName(value: String) { _form.update { it.copy(emergencyContactName = value) } }
    fun updateEmergencyPhone(value: String) { _form.update { it.copy(emergencyContactPhone = value) } }
    fun updateEmergencyRelation(value: String) { _form.update { it.copy(emergencyContactRelation = value) } }

    fun addAllergy(allergy: String) {
        if (allergy.isNotBlank()) {
            _form.update { it.copy(allergies = it.allergies + allergy.trim()) }
        }
    }

    fun removeAllergy(allergy: String) {
        _form.update { it.copy(allergies = it.allergies - allergy) }
    }

    fun register() {
        val current = _form.value
        if (current.givenName.isBlank() || current.familyName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "First name and last name are required") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val patient = patientRepository.createPatient(
                    givenName = current.givenName.trim(),
                    familyName = current.familyName.trim(),
                    gender = current.gender.ifBlank { null },
                    birthDate = current.birthDate,
                    phone = current.phone.ifBlank { null },
                    email = current.email.ifBlank { null },
                    addressLine = current.addressLine.ifBlank { null },
                    city = current.city.ifBlank { null },
                    state = current.province.ifBlank { null },
                    postalCode = current.postalCode.ifBlank { null },
                    allergies = current.allergies,
                    bloodType = current.bloodType,
                    emergencyContactName = current.emergencyContactName.ifBlank { null },
                    emergencyContactPhone = current.emergencyContactPhone.ifBlank { null },
                    emergencyContactRelation = current.emergencyContactRelation.ifBlank { null }
                )
                _uiState.update { it.copy(isSaving = false, savedPatientId = patient.id) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Failed to save: ${e.message}") }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

data class RegistrationForm(
    val givenName: String = "",
    val familyName: String = "",
    val gender: String = "",
    val birthDate: LocalDate? = null,
    val phone: String = "",
    val email: String = "",
    val addressLine: String = "",
    val city: String = "",
    val province: String = "",
    val postalCode: String = "",
    val bloodType: String? = null,
    val allergies: List<String> = emptyList(),
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val emergencyContactRelation: String = ""
)

data class RegistrationUiState(
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val savedPatientId: String? = null
)
