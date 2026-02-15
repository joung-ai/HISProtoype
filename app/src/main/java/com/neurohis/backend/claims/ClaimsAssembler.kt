package com.neurohis.backend.claims

import com.neurohis.philhealth.cf4.*
import com.neurohis.sync.PatientRecordPacket
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Server-Side Claims Assembler Engine (Simulated)
 *
 * This component simulates the backend logic that processes incoming JSON packets from tablets.
 * It performs:
 * 1. Data Integrity Check (already done via HashUtil in real scenario)
 * 2. Clinical Data Validation (PNDF consistency)
 * 3. XML Generation (Mapping JSON -> PhilHealth CF4 XML)
 */
class ClaimsAssembler @Inject constructor(
    private val claimMapper: ClaimMapper
) {

    fun processPacket(packet: PatientRecordPacket): AssemblerResult {
        // 1. Validation
        val validationErrors = validatePacket(packet)
        if (validationErrors.isNotEmpty()) {
            return AssemblerResult.Error(validationErrors)
        }

        // 2. Map to ClaimData using Shared Mapper
        val claimData = claimMapper.mapToClaimData(packet)

        // 3. Generate XML
        val xmlBuilder = CF4XMLBuilder(claimData)
        val xmlResult = xmlBuilder.buildXML()

        return if (xmlResult.isSuccess) {
            AssemblerResult.Success(xmlResult.getOrThrow())
        } else {
            AssemblerResult.Error(listOf("XML Generation Failed: ${xmlResult.exceptionOrNull()?.message}"))
        }
    }

    private fun validatePacket(packet: PatientRecordPacket): List<String> {
        val errors = mutableListOf<String>()

        // Rule: All medications must have PNDF codes
        packet.encounter.meds.forEach { med ->
            if (med.drugCode.isNullOrEmpty()) {
                errors.add("Medication '${med.genericName}' is missing PNDF Code.")
            }
        }

        // Rule: Must have at least one diagnosis
        if (packet.encounter.diagnosis.isEmpty()) {
            errors.add("Encounter missing diagnosis.")
        }

        return errors
    }
}

sealed class AssemblerResult {
    data class Success(val xmlPayload: String) : AssemblerResult()
    data class Error(val errors: List<String>) : AssemblerResult()
}
