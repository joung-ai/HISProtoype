package com.neurohis.philhealth.cf4

import com.neurohis.ui.cockpit.panels.AlertSeverity

/**
 * RevenueRiskValidator: Detects coding gaps that may result in claim denials.
 * 
 * Analyzes clinical data vs. ICD-10 codes to identify:
 * - Missing diagnoses for documented conditions
 * - Non-PNDF medications (patient out-of-pocket)
 * - Incomplete documentation for reimbursement
 */
class RevenueRiskValidator(private val claim: ClaimData) {

    /**
     * Validate claim and return list of revenue risk alerts.
     */
    fun validate(): List<RevenueAlert> {
        val alerts = mutableListOf<RevenueAlert>()
        
        // REV-001: Hypertension without ICD
        validateHypertension(alerts)
        
        // REV-002: Diabetes without ICD
        validateDiabetes(alerts)
        
        // REV-003: Non-PNDF medications
        validateMedications(alerts)
        
        // REV-004: Missing procedures
        validateProcedures(alerts)
        
        // REV-005: Incomplete vitals
        validateVitals(alerts)
        
        return alerts
    }
    
    private fun validateHypertension(alerts: MutableList<RevenueAlert>) {
        claim.vitals?.let { v ->
            // Stage 2 Hypertension: SBP ≥ 140 or DBP ≥ 90
            if (v.systolic >= 140 || v.diastolic >= 90) {
                if (!claim.hasICD("I10", "I11", "I12", "I13", "I15")) {
                    alerts.add(RevenueAlert(
                        id = "REV-001",
                        severity = AlertSeverity.Warning,
                        title = "Potential Revenue Loss: Hypertension",
                        description = "BP ${v.systolic}/${v.diastolic} mmHg suggests hypertension " +
                                "but no ICD-10 I10-I15 code selected.",
                        action = "Add Hypertension diagnosis to maximize reimbursement",
                        estimatedLoss = 1500.0 // Approximate PHP value
                    ))
                }
            }
        }
    }
    
    private fun validateDiabetes(alerts: MutableList<RevenueAlert>) {
        // Check for diabetes-related keywords in subjective
        val diabetesKeywords = listOf("diabetes", "dm", "hyperglycemia", "blood sugar", "glucose")
        val hasDbKeyword = diabetesKeywords.any { 
            claim.subjective.lowercase().contains(it) || 
            claim.assessment.lowercase().contains(it)
        }
        
        if (hasDbKeyword && !claim.hasICD("E10", "E11", "E13", "E14")) {
            alerts.add(RevenueAlert(
                id = "REV-002",
                severity = AlertSeverity.Warning,
                title = "Potential Revenue Loss: Diabetes",
                description = "Clinical notes mention diabetes-related terms but no ICD-10 E10-E14 code selected.",
                action = "Add Diabetes diagnosis if clinically appropriate",
                estimatedLoss = 2000.0
            ))
        }
    }
    
    private fun validateMedications(alerts: MutableList<RevenueAlert>) {
        val nonPndf = claim.medications.filter { it.pndfCode == null }
        
        if (nonPndf.isNotEmpty()) {
            val totalValue = nonPndf.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
            
            alerts.add(RevenueAlert(
                id = "REV-003",
                severity = AlertSeverity.Info,
                title = "Non-Reimbursable Medications",
                description = "${nonPndf.size} drug(s) not in PNDF: ${nonPndf.joinToString { it.brandName ?: it.genericName }}",
                action = "Consider PNDF generic alternatives for better coverage",
                estimatedLoss = totalValue
            ))
        }
    }
    
    private fun validateProcedures(alerts: MutableList<RevenueAlert>) {
        // Check for procedure-related keywords without RVS codes
        val procedureKeywords = mapOf(
            "suture" to "Minor surgical procedure",
            "incision" to "I&D procedure",
            "injection" to "Injectable administration",
            "catheter" to "Catheterization"
        )
        
        procedureKeywords.forEach { (keyword, description) ->
            if (claim.plan.lowercase().contains(keyword) && 
                claim.procedures.none { it.description.lowercase().contains(keyword) }) {
                alerts.add(RevenueAlert(
                    id = "REV-004-$keyword",
                    severity = AlertSeverity.Info,
                    title = "Unbilled Procedure: $description",
                    description = "Treatment plan mentions '$keyword' but no corresponding RVS code added.",
                    action = "Add RVS code for $description if performed",
                    estimatedLoss = 500.0
                ))
            }
        }
    }
    
    private fun validateVitals(alerts: MutableList<RevenueAlert>) {
        if (claim.vitals == null) {
            alerts.add(RevenueAlert(
                id = "REV-005",
                severity = AlertSeverity.Critical,
                title = "Missing Vital Signs",
                description = "No vital signs documented. PhilHealth requires complete vitals for claim processing.",
                action = "Add BP, HR, RR, and Temperature before submission",
                estimatedLoss = null // Claim may be rejected entirely
            ))
        }
    }
}

/**
 * Revenue Alert data class for display in AI Sidebar.
 */
data class RevenueAlert(
    val id: String,
    val severity: AlertSeverity,
    val title: String,
    val description: String,
    val action: String,
    val estimatedLoss: Double?  // Estimated PHP value at risk
)
