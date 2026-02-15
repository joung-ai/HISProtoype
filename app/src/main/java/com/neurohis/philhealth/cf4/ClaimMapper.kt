package com.neurohis.philhealth.cf4

import com.neurohis.sync.PatientRecordPacket
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Shared mapper to convert Sync Packets (JSON model) into
 * Internal Claim Models (ClaimData) for validation and XML generation.
 */
class ClaimMapper @Inject constructor() {

    fun mapToClaimData(packet: PatientRecordPacket): ClaimData {
        val p = packet.patientProfile
        val e = packet.encounter
        
        // Take the latest vital sign or defaults
        val latestVital = e.vitals.maxByOrNull { it.dateTime }

        return ClaimData(
            patientId = p.hospitalNo, 
            philHealthPin = p.philhealthId ?: "TEMP-PIN",
            lastName = p.lastName,
            firstName = p.firstName,
            middleName = null, // Packet doesn't have middle name
            birthDate = try { LocalDate.parse(p.birthDate) } catch (e: Exception) { LocalDate.now().minusYears(30) },
            sex = if (p.sex.equals("Male", ignoreCase = true)) Sex.MALE else Sex.FEMALE,
            
            hciCode = "H12345", // Mock Hospital Code
            patientType = PatientType.INPATIENT, // Default for now
            admissionDate = try { LocalDateTime.parse(e.admissionDate, DateTimeFormatter.ISO_DATE_TIME) } catch (e: Exception) { LocalDateTime.now() },
            dischargeDate = e.dischargeDate?.let { 
                try { LocalDateTime.parse(it, DateTimeFormatter.ISO_DATE_TIME) } catch (e: Exception) { LocalDateTime.now() }
            } ?: LocalDateTime.now(),
            
            subjective = e.clinicalNotes?.subjective ?: "Refer to physical chart.",
            objective = e.clinicalNotes?.objective ?: "Refer to physical chart.",
            assessment = e.clinicalNotes?.assessment ?: "Refer to physical chart.",
            plan = e.clinicalNotes?.plan ?: "Refer to physical chart.",
            
            vitals = VitalSigns(
                systolic = latestVital?.bpSystolic ?: 120,
                diastolic = latestVital?.bpDiastolic ?: 80,
                heartRate = latestVital?.hr ?: 70,
                respiratoryRate = latestVital?.rr ?: 20,
                temperature = latestVital?.temp?.toFloat() ?: 37.0f,
                oxygenSaturation = 98,
                weight = 60.0f,
                height = 170.0f
            ),
            
            icdCodes = e.diagnosis.map { 
                ICDCode(
                    code = it.icdCode, 
                    description = it.description, 
                    isPrimary = it.type == "Primary"
                ) 
            },
            
            medications = e.meds.map { 
                Medication(
                    pndfCode = it.drugCode,
                    genericName = it.genericName,
                    brandName = null, 
                    dosage = it.dosage,
                    frequency = it.frequency,
                    quantity = 1,
                    unitPrice = 5.0
                ) 
            },
            
            procedures = emptyList(), 
            
            attendingPhysician = Physician(
                prcLicense = "123456",
                tin = "000-000-000",
                lastName = "Doctor",
                firstName = "Juan",
                specialization = "General Practice"
            )
        )
    }
}
