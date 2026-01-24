package com.neurohis.ai

import com.neurohis.data.local.entity.MedicationRequestEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AI Clinical Suggestion Engine
 * 
 * Provides rule-based clinical suggestions:
 * - Order suggestions based on chief complaint
 * - Drug interaction checking
 * - ICD-10/CPT code suggestions
 * 
 * Follows the "Iron Rule": read-only, can propose but never overwrite.
 */
@Singleton
class ClinicalSuggestionEngine @Inject constructor() {
    
    /**
     * Suggest orders based on chief complaint and context
     */
    fun suggestOrders(
        chiefComplaint: String,
        vitals: Map<String, Double>? = null
    ): List<OrderSuggestion> {
        val suggestions = mutableListOf<OrderSuggestion>()
        val complaintLower = chiefComplaint.lowercase()
        
        // Chest pain workup
        if (complaintLower.contains("chest pain") || 
            complaintLower.contains("chest discomfort") ||
            complaintLower.contains("radiating") && complaintLower.contains("arm")) {
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "Troponin I",
                    reason = "Rule out acute coronary syndrome",
                    priority = OrderPriority.STAT,
                    confidence = 0.92f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "CK-MB",
                    reason = "Cardiac enzyme panel",
                    priority = OrderPriority.STAT,
                    confidence = 0.88f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.DIAGNOSTIC,
                    name = "12-Lead ECG",
                    reason = "Evaluate for ischemia/arrhythmia",
                    priority = OrderPriority.STAT,
                    confidence = 0.95f
                )
            )
        }
        
        // Abdominal pain
        if (complaintLower.contains("abdominal pain") || 
            complaintLower.contains("appendicitis") ||
            complaintLower.contains("rlq pain")) {
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.IMAGING,
                    name = "CT Abdomen/Pelvis with Contrast",
                    reason = "Evaluate for appendicitis/obstruction",
                    priority = OrderPriority.STAT,
                    confidence = 0.85f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "CBC with Differential",
                    reason = "Assess for infection/inflammation",
                    priority = OrderPriority.URGENT,
                    confidence = 0.90f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.DIET,
                    name = "NPO",
                    reason = "Possible surgical intervention",
                    priority = OrderPriority.ROUTINE,
                    confidence = 0.80f
                )
            )
        }
        
        // Shortness of breath
        if (complaintLower.contains("shortness of breath") ||
            complaintLower.contains("dyspnea") ||
            complaintLower.contains("sob") ||
            complaintLower.contains("difficulty breathing")) {
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.IMAGING,
                    name = "Chest X-Ray PA/Lateral",
                    reason = "Evaluate for pneumonia/effusion/edema",
                    priority = OrderPriority.STAT,
                    confidence = 0.90f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "BNP/NT-proBNP",
                    reason = "Evaluate for heart failure",
                    priority = OrderPriority.URGENT,
                    confidence = 0.85f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "ABG",
                    reason = "Assess oxygenation and ventilation",
                    priority = OrderPriority.STAT,
                    confidence = 0.75f
                )
            )
        }
        
        // Fever
        if (complaintLower.contains("fever") ||
            (vitals?.get("temperature") ?: 0.0) > 38.0) {
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "Blood Cultures x2",
                    reason = "Rule out bacteremia",
                    priority = OrderPriority.STAT,
                    confidence = 0.85f
                )
            )
            suggestions.add(
                OrderSuggestion(
                    type = OrderType.LAB,
                    name = "Urinalysis with Culture",
                    reason = "Rule out UTI",
                    priority = OrderPriority.URGENT,
                    confidence = 0.80f
                )
            )
        }
        
        return suggestions.sortedByDescending { it.confidence }
    }
    
    /**
     * Check for drug interactions
     */
    fun checkDrugInteractions(
        newMedication: String,
        currentMedications: List<String>
    ): List<DrugInteraction> {
        val interactions = mutableListOf<DrugInteraction>()
        val newMedLower = newMedication.lowercase()
        
        // Common interactions
        val interactionRules = mapOf(
            // Warfarin interactions
            "warfarin" to listOf(
                InteractionRule("aspirin", Severity.MODERATE, "Increased bleeding risk"),
                InteractionRule("ibuprofen", Severity.SEVERE, "Significantly increased bleeding risk"),
                InteractionRule("naproxen", Severity.SEVERE, "Significantly increased bleeding risk"),
                InteractionRule("ciprofloxacin", Severity.MODERATE, "May increase INR"),
                InteractionRule("amiodarone", Severity.SEVERE, "Increased warfarin effect")
            ),
            // ACE inhibitor interactions
            "lisinopril" to listOf(
                InteractionRule("potassium", Severity.MODERATE, "Risk of hyperkalemia"),
                InteractionRule("spironolactone", Severity.MODERATE, "Risk of hyperkalemia"),
                InteractionRule("ibuprofen", Severity.MODERATE, "May reduce antihypertensive effect")
            ),
            // Metformin interactions
            "metformin" to listOf(
                InteractionRule("contrast", Severity.SEVERE, "Risk of lactic acidosis with IV contrast")
            ),
            // Digoxin interactions
            "digoxin" to listOf(
                InteractionRule("amiodarone", Severity.SEVERE, "Increased digoxin toxicity risk"),
                InteractionRule("verapamil", Severity.MODERATE, "Increased digoxin levels")
            )
        )
        
        // Check new medication against current medications
        interactionRules[newMedLower]?.forEach { rule ->
            if (currentMedications.any { it.lowercase().contains(rule.drug) }) {
                interactions.add(
                    DrugInteraction(
                        drug1 = newMedication,
                        drug2 = rule.drug,
                        severity = rule.severity,
                        description = rule.description,
                        recommendation = when (rule.severity) {
                            Severity.SEVERE -> "Consider alternative medication"
                            Severity.MODERATE -> "Monitor closely"
                            Severity.MILD -> "No action needed"
                        }
                    )
                )
            }
        }
        
        // Check reverse (current meds might have rules too)
        currentMedications.forEach { currentMed ->
            interactionRules[currentMed.lowercase()]?.forEach { rule ->
                if (newMedLower.contains(rule.drug)) {
                    interactions.add(
                        DrugInteraction(
                            drug1 = currentMed,
                            drug2 = newMedication,
                            severity = rule.severity,
                            description = rule.description,
                            recommendation = when (rule.severity) {
                                Severity.SEVERE -> "Consider alternative medication"
                                Severity.MODERATE -> "Monitor closely"
                                Severity.MILD -> "No action needed"
                            }
                        )
                    )
                }
            }
        }
        
        return interactions.distinctBy { "${it.drug1}-${it.drug2}" }
    }
    
    /**
     * Suggest ICD-10 codes based on documentation text
     */
    fun suggestIcdCodes(documentationText: String): List<IcdSuggestion> {
        val suggestions = mutableListOf<IcdSuggestion>()
        val textLower = documentationText.lowercase()
        
        val codeRules = listOf(
            // Chest pain
            IcdRule("chest pain", "R07.9", "Chest pain, unspecified", 0.70f),
            IcdRule("angina", "I20.9", "Angina pectoris, unspecified", 0.80f),
            IcdRule("unstable angina", "I20.0", "Unstable angina", 0.85f),
            IcdRule("myocardial infarction", "I21.9", "Acute myocardial infarction, unspecified", 0.90f),
            IcdRule("mi", "I21.9", "Acute myocardial infarction, unspecified", 0.75f),
            IcdRule("stemi", "I21.3", "ST elevation MI of unspecified site", 0.88f),
            
            // Respiratory
            IcdRule("pneumonia", "J18.9", "Pneumonia, unspecified organism", 0.85f),
            IcdRule("copd", "J44.9", "COPD, unspecified", 0.90f),
            IcdRule("asthma", "J45.909", "Unspecified asthma, uncomplicated", 0.85f),
            IcdRule("shortness of breath", "R06.02", "Shortness of breath", 0.75f),
            
            // Abdominal
            IcdRule("appendicitis", "K35.80", "Unspecified acute appendicitis", 0.88f),
            IcdRule("abdominal pain", "R10.9", "Unspecified abdominal pain", 0.70f),
            
            // Diabetes
            IcdRule("type 2 diabetes", "E11.9", "Type 2 DM without complications", 0.90f),
            IcdRule("diabetes mellitus", "E11.9", "Type 2 DM without complications", 0.80f),
            
            // Hypertension
            IcdRule("hypertension", "I10", "Essential hypertension", 0.88f),
            IcdRule("htn", "I10", "Essential hypertension", 0.85f)
        )
        
        codeRules.forEach { rule ->
            if (textLower.contains(rule.keyword)) {
                suggestions.add(
                    IcdSuggestion(
                        code = rule.code,
                        description = rule.description,
                        confidence = rule.confidence
                    )
                )
            }
        }
        
        return suggestions.sortedByDescending { it.confidence }.take(5)
    }
    
    // Helper classes
    private data class InteractionRule(
        val drug: String,
        val severity: Severity,
        val description: String
    )
    
    private data class IcdRule(
        val keyword: String,
        val code: String,
        val description: String,
        val confidence: Float
    )
}

// Data classes for suggestions
data class OrderSuggestion(
    val type: OrderType,
    val name: String,
    val reason: String,
    val priority: OrderPriority,
    val confidence: Float
)

enum class OrderType {
    LAB, IMAGING, DIAGNOSTIC, MEDICATION, DIET, PROCEDURE
}

enum class OrderPriority {
    ROUTINE, URGENT, STAT
}

data class DrugInteraction(
    val drug1: String,
    val drug2: String,
    val severity: Severity,
    val description: String,
    val recommendation: String
)

enum class Severity {
    MILD, MODERATE, SEVERE
}

data class IcdSuggestion(
    val code: String,
    val description: String,
    val confidence: Float
)
