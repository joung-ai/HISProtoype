package com.neurohis.philhealth.cf4

import android.util.Xml
import org.xmlpull.v1.XmlSerializer
import java.io.StringWriter
import java.time.format.DateTimeFormatter

/**
 * CF4XMLBuilder: Generates PhilHealth Claim Form 4 compliant XML.
 * 
 * Output conforms to eClaimsDef.dtd schema for eClaims 3.0.
 * Triggered automatically on SaveNote() completion.
 */
class CF4XMLBuilder(private val claim: ClaimData) {

    private val dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm")

    /**
     * Build complete CF4 XML string.
     * @return Result containing XML string or exception
     */
    fun buildXML(): Result<String> {
        val writer = StringWriter()
        val serializer = Xml.newSerializer()
        
        return try {
            serializer.setOutput(writer)
            serializer.startDocument("UTF-8", true)
            
            // Root element
            serializer.startTag(null, "eCLAIMS")
            serializer.attribute(null, "version", "3.0")
            
            // CF1 - Patient Info
            writeCF1(serializer)
            
            // CF2 - Admission/Discharge
            writeCF2(serializer)
            
            // CF4 - Clinical Data
            serializer.startTag(null, "CF4")
            writeCourseInWard(serializer)
            writeVitalSigns(serializer)
            writeDiagnosis(serializer)
            writeDrugMedicines(serializer)
            writeProcedures(serializer)
            writePhysicianInfo(serializer)
            serializer.endTag(null, "CF4")
            
            serializer.endTag(null, "eCLAIMS")
            serializer.endDocument()
            
            Result.success(writer.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun writeCF1(serializer: XmlSerializer) {
        serializer.startTag(null, "CF1")
        
        serializer.startTag(null, "pMemberPIN")
        serializer.text(claim.philHealthPin)
        serializer.endTag(null, "pMemberPIN")
        
        serializer.startTag(null, "pMemberLastName")
        serializer.text(claim.lastName.uppercase())
        serializer.endTag(null, "pMemberLastName")
        
        serializer.startTag(null, "pMemberFirstName")
        serializer.text(claim.firstName.uppercase())
        serializer.endTag(null, "pMemberFirstName")
        
        claim.middleName?.let {
            serializer.startTag(null, "pMemberMiddleName")
            serializer.text(it.uppercase())
            serializer.endTag(null, "pMemberMiddleName")
        }
        
        serializer.startTag(null, "pMemberBirthDate")
        serializer.text(claim.birthDate.format(dateFormatter))
        serializer.endTag(null, "pMemberBirthDate")
        
        serializer.startTag(null, "pMemberSex")
        serializer.text(if (claim.sex == Sex.MALE) "M" else "F")
        serializer.endTag(null, "pMemberSex")
        
        serializer.endTag(null, "CF1")
    }
    
    private fun writeCF2(serializer: XmlSerializer) {
        serializer.startTag(null, "CF2")
        
        serializer.startTag(null, "pHospitalCode")
        serializer.text(claim.hciCode)
        serializer.endTag(null, "pHospitalCode")
        
        serializer.startTag(null, "pPatientType")
        serializer.text(when(claim.patientType) {
            PatientType.INPATIENT -> "I"
            PatientType.OUTPATIENT -> "O"
            PatientType.EMERGENCY -> "E"
        })
        serializer.endTag(null, "pPatientType")
        
        serializer.startTag(null, "pAdmissionDate")
        serializer.text(claim.admissionDate.format(dateTimeFormatter))
        serializer.endTag(null, "pAdmissionDate")
        
        claim.dischargeDate?.let {
            serializer.startTag(null, "pDischargeDate")
            serializer.text(it.format(dateTimeFormatter))
            serializer.endTag(null, "pDischargeDate")
        }
        
        serializer.endTag(null, "CF2")
    }
    
    private fun writeCourseInWard(serializer: XmlSerializer) {
        serializer.startTag(null, "COURSE_IN_THE_WARD")
        
        // Combine subjective and objective, truncate to 2000 chars
        val courseText = buildString {
            append("SUBJECTIVE:\n")
            append(claim.subjective)
            append("\n\nOBJECTIVE:\n")
            append(claim.objective)
            append("\n\nASSESSMENT:\n")
            append(claim.assessment)
            append("\n\nPLAN:\n")
            append(claim.plan)
        }.take(2000)
        
        serializer.text(courseText)
        serializer.endTag(null, "COURSE_IN_THE_WARD")
    }
    
    private fun writeVitalSigns(serializer: XmlSerializer) {
        claim.vitals?.let { v ->
            serializer.startTag(null, "VITAL_SIGNS")
            
            serializer.startTag(null, "BP")
            serializer.text("${v.systolic}/${v.diastolic} mmHg")
            serializer.endTag(null, "BP")
            
            serializer.startTag(null, "HR")
            serializer.text("${v.heartRate} bpm")
            serializer.endTag(null, "HR")
            
            serializer.startTag(null, "RR")
            serializer.text("${v.respiratoryRate} cpm")
            serializer.endTag(null, "RR")
            
            serializer.startTag(null, "TEMP")
            serializer.text("${v.temperature} °C")
            serializer.endTag(null, "TEMP")
            
            v.oxygenSaturation?.let { spo2 ->
                serializer.startTag(null, "SPO2")
                serializer.text("$spo2%")
                serializer.endTag(null, "SPO2")
            }
            
            v.weight?.let { wt ->
                serializer.startTag(null, "WEIGHT")
                serializer.text("$wt kg")
                serializer.endTag(null, "WEIGHT")
            }
            
            v.height?.let { ht ->
                serializer.startTag(null, "HEIGHT")
                serializer.text("$ht cm")
                serializer.endTag(null, "HEIGHT")
            }
            
            serializer.endTag(null, "VITAL_SIGNS")
        }
    }
    
    private fun writeDiagnosis(serializer: XmlSerializer) {
        serializer.startTag(null, "DIAGNOSIS")
        
        // Primary diagnosis first
        claim.icdCodes.filter { it.isPrimary }.forEach { icd ->
            serializer.startTag(null, "PRIMARY")
            serializer.attribute(null, "ICD10_CODE", icd.code)
            serializer.text(icd.description)
            serializer.endTag(null, "PRIMARY")
        }
        
        // Secondary diagnoses
        claim.icdCodes.filter { !it.isPrimary }.forEach { icd ->
            serializer.startTag(null, "SECONDARY")
            serializer.attribute(null, "ICD10_CODE", icd.code)
            serializer.text(icd.description)
            serializer.endTag(null, "SECONDARY")
        }
        
        serializer.endTag(null, "DIAGNOSIS")
    }
    
    private fun writeDrugMedicines(serializer: XmlSerializer) {
        if (claim.medications.isEmpty()) return
        
        serializer.startTag(null, "DRUGS_MEDICINES")
        
        claim.medications.forEach { med ->
            serializer.startTag(null, "DRUG_MEDICINE")
            
            serializer.attribute(null, "PNDF_CODE", med.pndfCode ?: "NON-PNDF")
            serializer.attribute(null, "GENERIC_NAME", med.genericName)
            med.brandName?.let { serializer.attribute(null, "BRAND_NAME", it) }
            serializer.attribute(null, "DOSAGE", med.dosage)
            serializer.attribute(null, "FREQUENCY", med.frequency)
            serializer.attribute(null, "QUANTITY", med.quantity.toString())
            med.unitPrice?.let { 
                serializer.attribute(null, "UNIT_PRICE", String.format("%.2f", it)) 
            }
            
            serializer.endTag(null, "DRUG_MEDICINE")
        }
        
        serializer.endTag(null, "DRUGS_MEDICINES")
    }
    
    private fun writeProcedures(serializer: XmlSerializer) {
        if (claim.procedures.isEmpty()) return
        
        serializer.startTag(null, "PROCEDURES")
        
        claim.procedures.forEach { proc ->
            serializer.startTag(null, "PROCEDURE")
            
            serializer.attribute(null, "RVS_CODE", proc.rvCode)
            serializer.attribute(null, "DATE_PERFORMED", proc.datePerformed.format(dateFormatter))
            proc.laterality?.let { 
                serializer.attribute(null, "LATERALITY", it.name) 
            }
            serializer.text(proc.description)
            
            serializer.endTag(null, "PROCEDURE")
        }
        
        serializer.endTag(null, "PROCEDURES")
    }
    
    private fun writePhysicianInfo(serializer: XmlSerializer) {
        serializer.startTag(null, "ATTENDING_PHYSICIAN")
        
        serializer.startTag(null, "pDoctorPrcNo")
        serializer.text(claim.attendingPhysician.prcLicense)
        serializer.endTag(null, "pDoctorPrcNo")
        
        serializer.startTag(null, "pDoctorTIN")
        serializer.text(claim.attendingPhysician.tin)
        serializer.endTag(null, "pDoctorTIN")
        
        serializer.startTag(null, "pDoctorLastName")
        serializer.text(claim.attendingPhysician.lastName.uppercase())
        serializer.endTag(null, "pDoctorLastName")
        
        serializer.startTag(null, "pDoctorFirstName")
        serializer.text(claim.attendingPhysician.firstName.uppercase())
        serializer.endTag(null, "pDoctorFirstName")
        
        serializer.endTag(null, "ATTENDING_PHYSICIAN")
    }
}
