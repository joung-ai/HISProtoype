package com.neurohis.data.repository

import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.PatientEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Patient Repository
 * 
 * Single source of truth for patient data.
 * Abstracts local database and future remote API.
 */
@Singleton
class PatientRepository @Inject constructor(
    private val patientDao: PatientDao
) {
    
    /**
     * Get all patients as Flow
     */
    fun getAllPatients(): Flow<List<PatientEntity>> {
        return patientDao.getAllPatients()
    }
    
    /**
     * Search patients by name or MRN
     */
    fun searchPatients(query: String): Flow<List<PatientEntity>> {
        return patientDao.searchPatients(query)
    }
    
    /**
     * Get patient by ID
     */
    suspend fun getPatientById(id: String): PatientEntity? {
        return patientDao.getPatientById(id)
    }
    
    /**
     * Get patient by ID as Flow
     */
    fun getPatientByIdFlow(id: String): Flow<PatientEntity?> {
        return patientDao.getPatientByIdFlow(id)
    }
    
    /**
     * Get patient by MRN
     */
    suspend fun getPatientByMrn(mrn: String): PatientEntity? {
        return patientDao.getPatientByMrn(mrn)
    }
    
    /**
     * Create new patient
     */
    suspend fun createPatient(
        givenName: String,
        familyName: String,
        gender: String? = null,
        birthDate: java.time.LocalDate? = null,
        phone: String? = null,
        email: String? = null,
        addressLine: String? = null,
        city: String? = null,
        state: String? = null,
        postalCode: String? = null,
        allergies: List<String> = emptyList(),
        bloodType: String? = null,
        emergencyContactName: String? = null,
        emergencyContactPhone: String? = null,
        emergencyContactRelation: String? = null
    ): PatientEntity {
        val patient = PatientEntity(
            id = UUID.randomUUID().toString(),
            mrn = generateMrn(),
            givenName = givenName,
            familyName = familyName,
            gender = gender,
            birthDate = birthDate,
            phone = phone,
            email = email,
            addressLine = addressLine,
            city = city,
            state = state,
            postalCode = postalCode,
            allergiesJson = allergies.joinToString(","),
            bloodType = bloodType,
            emergencyContactName = emergencyContactName,
            emergencyContactPhone = emergencyContactPhone,
            emergencyContactRelation = emergencyContactRelation,
            photoUri = null,
            isActive = true,
            syncStatus = "PENDING",
            lastModified = LocalDateTime.now()
        )
        
        patientDao.insert(patient)
        return patient
    }
    
    /**
     * Update patient
     */
    suspend fun updatePatient(patient: PatientEntity) {
        val updated = patient.copy(
            lastModified = LocalDateTime.now(),
            syncStatus = "PENDING",
            localVersion = patient.localVersion + 1
        )
        patientDao.update(updated)
    }
    
    /**
     * Soft delete patient
     */
    suspend fun deletePatient(patientId: String) {
        patientDao.softDelete(patientId, LocalDateTime.now())
    }
    
    /**
     * Get pending sync count
     */
    fun getPendingSyncCount(): Flow<Int> {
        return patientDao.getPendingSyncCount()
    }
    
    /**
     * Generate unique MRN
     */
    private fun generateMrn(): String {
        val year = java.time.Year.now().value
        val random = (100000..999999).random()
        return "MRN-$year-$random"
    }
}
