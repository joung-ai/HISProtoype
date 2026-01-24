package com.neurohis.ui.cockpit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.philhealth.cf4.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class CockpitViewModel @Inject constructor(
    private val cf4ClaimService: CF4ClaimService
) : ViewModel() {

    private val _revenueAlerts = MutableStateFlow<List<RevenueAlert>>(emptyList())
    val revenueAlerts = _revenueAlerts.asStateFlow()

    fun finalizeNote(encounterId: String = "demo", patientName: String) {
        viewModelScope.launch {
            // Mock Claim Data for demonstration
            val start = LocalDateTime.now().minusDays(3)
            val end = LocalDateTime.now()
            
            val mockClaim = ClaimData(
                patientId = "PAT-001",
                philHealthPin = "12-345678901-2",
                lastName = "Doe",
                firstName = "John",
                middleName = "M",
                birthDate = LocalDate.of(1980, 1, 1),
                sex = Sex.MALE,
                
                admissionDate = start,
                dischargeDate = end,
                patientType = PatientType.INPATIENT,
                
                subjective = "Patient complains of headache. History of hypertension.",
                objective = "BP 150/90, HR 88",
                vitals = VitalSigns(
                    systolic = 150,
                    diastolic = 90,
                    heartRate = 88,
                    respiratoryRate = 18,
                    temperature = 37.0f,
                    oxygenSaturation = 98,
                    weight = 75.0f,
                    height = 175.0f
                ),
                assessment = "Hypertension, uncontrolled",
                plan = "Start Amlodipine 5mg",
                
                icdCodes = listOf(
                     // Intentionally empty to trigger "Hypertension Not Coded" alert in demo
                     // In real flow, this would be populated by the AI or manual encoding
                ),
                medications = listOf(
                    Medication(
                        genericName = "Clopidogrel",
                        brandName = "Plavix",
                        pndfCode = "PNDF-12345", 
                        dosage = "75mg",
                        frequency = "OD",
                        quantity = 30,
                        unitPrice = 40.00
                    )
                ),
                procedures = emptyList(),
                
                hciCode = "HCI-123",
                attendingPhysician = Physician(
                    prcLicense = "1234567",
                    tin = "123-456-789",
                    lastName = "Smith",
                    firstName = "Jane",
                    specialization = "Internal Medicine"
                )
            )
            
            val result = cf4ClaimService.processNote(mockClaim)
            if (result is CF4ProcessResult.Success) {
                _revenueAlerts.value = result.revenueAlerts
            }
        }
    }
}
