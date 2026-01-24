package com.neurohis.philhealth.konsulta

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * FPERecord: First Patient Encounter record for Konsulta package.
 * 
 * Captures mandatory PhilHealth Konsulta fields per Circular 2023-0012.
 */
@Entity(tableName = "fpe_records")
data class FPERecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    val patientId: String = "",
    val philHealthPin: String = "",
    val encounterDate: LocalDate = LocalDate.now(),
    
    // Lifestyle Factors
    val smokingHistory: SmokingHistory = SmokingHistory.NEVER,
    val packsPerDay: Int? = null,
    val yearsOfSmoking: Int? = null,
    val alcoholIntake: AlcoholIntake = AlcoholIntake.NEVER,
    val drinksPerWeek: Int? = null,
    
    // Family History
    val familyHistoryDiabetes: Boolean = false,
    val familyHistoryHypertension: Boolean = false,
    val familyHistoryCancer: Boolean = false,
    val familyHistoryCancerType: String? = null,
    val familyHistoryHeartDisease: Boolean = false,
    val familyHistoryStroke: Boolean = false,
    val familyHistoryKidneyDisease: Boolean = false,
    val familyHistoryAsthma: Boolean = false,
    
    // Anthropometrics
    val weight: Float? = null,
    val height: Float? = null,
    val waistCircumference: Float? = null,
    
    // Vitals at FPE
    val systolicBP: Int? = null,
    val diastolicBP: Int? = null,
    val heartRate: Int? = null,
    val bloodGlucose: Float? = null,
    
    // Sync Status
    val status: FPEStatus = FPEStatus.DRAFT,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val syncedAt: LocalDateTime? = null,
    val batchId: String? = null
) {
    // Computed properties (not stored in database)
    @get:Ignore
    val bmi: Float?
        get() = if (weight != null && height != null && height > 0) {
            weight / (height / 100f) / (height / 100f)
        } else null
    
    @get:Ignore
    val bmiCategory: BMICategory?
        get() = bmi?.let {
            when {
                it < 18.5f -> BMICategory.UNDERWEIGHT
                it < 23f -> BMICategory.NORMAL
                it < 25f -> BMICategory.OVERWEIGHT
                it < 30f -> BMICategory.OBESE_I
                else -> BMICategory.OBESE_II
            }
        }
    
    @get:Ignore
    val isComplete: Boolean
        get() = patientId.isNotEmpty() &&
                philHealthPin.isNotEmpty() &&
                weight != null &&
                height != null &&
                systolicBP != null &&
                diastolicBP != null
}

enum class SmokingHistory(val displayName: String) {
    NEVER("Never smoked"),
    FORMER("Former smoker"),
    CURRENT_SMOKER("Current smoker")
}

enum class AlcoholIntake(val displayName: String) {
    NEVER("Never"),
    OCCASIONAL("Occasional (social)"),
    REGULAR("Regular")
}

enum class FPEStatus {
    DRAFT,
    COMPLETE,
    PENDING_SYNC,
    SYNCED,
    FAILED
}

enum class BMICategory(val displayName: String, val riskLevel: String) {
    UNDERWEIGHT("Underweight", "Nutritional risk"),
    NORMAL("Normal", "Healthy weight"),
    OVERWEIGHT("Overweight", "Increased risk"),
    OBESE_I("Obese Class I", "High risk"),
    OBESE_II("Obese Class II+", "Very high risk")
}
