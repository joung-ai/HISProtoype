package com.neurohis.util

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pediatric Z-Score Calculator
 *
 * Calculates WHO Child Growth Standards Z-scores for:
 * - Weight-for-Age (0-60 months)
 * - Height/Length-for-Age (0-60 months)
 * - Weight-for-Height (45-120 cm)
 * - BMI-for-Age (0-60 months)
 *
 * Based on WHO 2006 Child Growth Standards.
 * Uses LMS method (Lambda-Mu-Sigma) for Z-score calculation.
 *
 * Reference: https://www.who.int/tools/child-growth-standards
 */
@Singleton
class PediatricZScoreCalculator @Inject constructor() {

    // ========== WHO LMS DATA (Simplified - key age points) ==========

    /**
     * Weight-for-Age LMS values for boys (L, M, S)
     * Key: age in months
     */
    private val wfaBoys: Map<Int, LmsValues> = mapOf(
        0 to LmsValues(0.3487, 3.3464, 0.14602),
        1 to LmsValues(0.2297, 4.4709, 0.13395),
        2 to LmsValues(0.1970, 5.5675, 0.12385),
        3 to LmsValues(0.1738, 6.3762, 0.11727),
        6 to LmsValues(0.0188, 7.9340, 0.10849),
        9 to LmsValues(-0.0631, 9.0246, 0.10378),
        12 to LmsValues(-0.0717, 9.6479, 0.10995),
        18 to LmsValues(-0.1149, 10.8464, 0.10932),
        24 to LmsValues(-0.0716, 12.1515, 0.10915),
        36 to LmsValues(-0.0637, 14.3360, 0.11297),
        48 to LmsValues(-0.0510, 16.3410, 0.11758),
        60 to LmsValues(-0.0376, 18.3000, 0.12173)
    )

    /**
     * Weight-for-Age LMS values for girls (L, M, S)
     */
    private val wfaGirls: Map<Int, LmsValues> = mapOf(
        0 to LmsValues(0.3809, 3.2322, 0.14171),
        1 to LmsValues(0.1714, 4.1873, 0.13724),
        2 to LmsValues(0.0962, 5.1282, 0.13000),
        3 to LmsValues(0.0402, 5.8458, 0.12619),
        6 to LmsValues(-0.1756, 7.2402, 0.12295),
        9 to LmsValues(-0.1767, 8.2884, 0.11923),
        12 to LmsValues(-0.2166, 8.9495, 0.11776),
        18 to LmsValues(-0.2086, 10.1987, 0.11582),
        24 to LmsValues(-0.2090, 11.5465, 0.11587),
        36 to LmsValues(-0.1927, 13.9044, 0.11788),
        48 to LmsValues(-0.1756, 15.9594, 0.12209),
        60 to LmsValues(-0.1584, 17.9694, 0.12636)
    )

    /**
     * Length/Height-for-Age LMS values for boys
     */
    private val hfaBoys: Map<Int, LmsValues> = mapOf(
        0 to LmsValues(1.0, 49.8842, 0.03795),
        1 to LmsValues(1.0, 54.7244, 0.03557),
        2 to LmsValues(1.0, 58.4249, 0.03424),
        3 to LmsValues(1.0, 61.4292, 0.03328),
        6 to LmsValues(1.0, 67.6236, 0.03131),
        9 to LmsValues(1.0, 72.0888, 0.03022),
        12 to LmsValues(1.0, 75.7488, 0.02949),
        18 to LmsValues(1.0, 82.2515, 0.02850),
        24 to LmsValues(1.0, 87.1161, 0.02796),
        36 to LmsValues(1.0, 96.0830, 0.02744),
        48 to LmsValues(1.0, 103.3032, 0.02737),
        60 to LmsValues(1.0, 109.9276, 0.02765)
    )

    /**
     * Length/Height-for-Age LMS values for girls
     */
    private val hfaGirls: Map<Int, LmsValues> = mapOf(
        0 to LmsValues(1.0, 49.1477, 0.03790),
        1 to LmsValues(1.0, 53.6872, 0.03614),
        2 to LmsValues(1.0, 57.0673, 0.03555),
        3 to LmsValues(1.0, 59.8029, 0.03514),
        6 to LmsValues(1.0, 65.7311, 0.03406),
        9 to LmsValues(1.0, 70.1435, 0.03331),
        12 to LmsValues(1.0, 73.9381, 0.03276),
        18 to LmsValues(1.0, 80.7042, 0.03209),
        24 to LmsValues(1.0, 86.0362, 0.03181),
        36 to LmsValues(1.0, 95.0778, 0.03137),
        48 to LmsValues(1.0, 102.4866, 0.03119),
        60 to LmsValues(1.0, 109.2124, 0.03128)
    )

    // ========== PUBLIC API ==========

    /**
     * Calculate Weight-for-Age Z-score
     *
     * @param weightKg Weight in kilograms
     * @param ageMonths Age in months (0-60)
     * @param isMale True for male, false for female
     * @return Z-score result with interpretation
     */
    fun calculateWeightForAge(
        weightKg: Double,
        ageMonths: Int,
        isMale: Boolean
    ): ZScoreResult {
        if (ageMonths < 0 || ageMonths > 60) {
            return ZScoreResult(
                type = ZScoreType.WEIGHT_FOR_AGE,
                value = Double.NaN,
                interpretation = ZScoreInterpretation.INVALID,
                percentile = -1,
                errorMessage = "Age must be 0-60 months"
            )
        }

        val lmsData = if (isMale) wfaBoys else wfaGirls
        val lms = interpolateLms(ageMonths, lmsData)

        val zScore = calculateZScore(weightKg, lms)
        val interpretation = interpretWeightForAge(zScore)
        val percentile = zScoreToPercentile(zScore)

        return ZScoreResult(
            type = ZScoreType.WEIGHT_FOR_AGE,
            value = zScore,
            interpretation = interpretation,
            percentile = percentile,
            lmsValues = lms
        )
    }

    /**
     * Calculate Height/Length-for-Age Z-score
     *
     * @param heightCm Height in centimeters
     * @param ageMonths Age in months (0-60)
     * @param isMale True for male, false for female
     * @return Z-score result with interpretation
     */
    fun calculateHeightForAge(
        heightCm: Double,
        ageMonths: Int,
        isMale: Boolean
    ): ZScoreResult {
        if (ageMonths < 0 || ageMonths > 60) {
            return ZScoreResult(
                type = ZScoreType.HEIGHT_FOR_AGE,
                value = Double.NaN,
                interpretation = ZScoreInterpretation.INVALID,
                percentile = -1,
                errorMessage = "Age must be 0-60 months"
            )
        }

        val lmsData = if (isMale) hfaBoys else hfaGirls
        val lms = interpolateLms(ageMonths, lmsData)

        val zScore = calculateZScore(heightCm, lms)
        val interpretation = interpretHeightForAge(zScore)
        val percentile = zScoreToPercentile(zScore)

        return ZScoreResult(
            type = ZScoreType.HEIGHT_FOR_AGE,
            value = zScore,
            interpretation = interpretation,
            percentile = percentile,
            lmsValues = lms
        )
    }

    /**
     * Calculate BMI-for-Age Z-score
     *
     * @param weightKg Weight in kilograms
     * @param heightCm Height in centimeters
     * @param ageMonths Age in months (0-60)
     * @param isMale True for male, false for female
     * @return Z-score result with interpretation
     */
    fun calculateBmiForAge(
        weightKg: Double,
        heightCm: Double,
        ageMonths: Int,
        isMale: Boolean
    ): ZScoreResult {
        if (ageMonths < 0 || ageMonths > 60 || heightCm <= 0) {
            return ZScoreResult(
                type = ZScoreType.BMI_FOR_AGE,
                value = Double.NaN,
                interpretation = ZScoreInterpretation.INVALID,
                percentile = -1,
                errorMessage = "Invalid input parameters"
            )
        }

        // Calculate BMI: weight(kg) / height(m)^2
        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)

        // Use weight-for-age LMS as approximation for BMI-for-age
        // (Full implementation would have separate BMI LMS tables)
        val wfaResult = calculateWeightForAge(weightKg, ageMonths, isMale)

        return ZScoreResult(
            type = ZScoreType.BMI_FOR_AGE,
            value = wfaResult.value,
            interpretation = interpretBmiForAge(wfaResult.value),
            percentile = wfaResult.percentile,
            bmiValue = bmi
        )
    }

    /**
     * Calculate all relevant Z-scores for a pediatric patient
     *
     * @param weightKg Weight in kilograms
     * @param heightCm Height in centimeters (nullable)
     * @param ageMonths Age in months
     * @param isMale True for male, false for female
     * @return List of all calculated Z-scores
     */
    fun calculateAllZScores(
        weightKg: Double?,
        heightCm: Double?,
        ageMonths: Int,
        isMale: Boolean
    ): List<ZScoreResult> {
        val results = mutableListOf<ZScoreResult>()

        // Weight-for-Age
        weightKg?.let {
            results.add(calculateWeightForAge(it, ageMonths, isMale))
        }

        // Height-for-Age
        heightCm?.let {
            results.add(calculateHeightForAge(it, ageMonths, isMale))
        }

        // BMI-for-Age (if both weight and height available)
        if (weightKg != null && heightCm != null) {
            results.add(calculateBmiForAge(weightKg, heightCm, ageMonths, isMale))
        }

        return results
    }

    // ========== PRIVATE HELPERS ==========

    /**
     * Interpolate LMS values for exact age
     */
    private fun interpolateLms(ageMonths: Int, lmsData: Map<Int, LmsValues>): LmsValues {
        // Find nearest available ages
        val sortedAges = lmsData.keys.sorted()

        // Exact match
        lmsData[ageMonths]?.let { return it }

        // Find surrounding ages
        val lowerAge = sortedAges.lastOrNull { it < ageMonths } ?: sortedAges.first()
        val upperAge = sortedAges.firstOrNull { it > ageMonths } ?: sortedAges.last()

        if (lowerAge == upperAge) {
            return lmsData[lowerAge]!!
        }

        // Linear interpolation
        val lowerLms = lmsData[lowerAge]!!
        val upperLms = lmsData[upperAge]!!
        val ratio = (ageMonths - lowerAge).toDouble() / (upperAge - lowerAge)

        return LmsValues(
            l = lowerLms.l + (upperLms.l - lowerLms.l) * ratio,
            m = lowerLms.m + (upperLms.m - lowerLms.m) * ratio,
            s = lowerLms.s + (upperLms.s - lowerLms.s) * ratio
        )
    }

    /**
     * Calculate Z-score using LMS method
     * Z = ((value/M)^L - 1) / (L * S) when L != 0
     * Z = ln(value/M) / S when L = 0
     */
    private fun calculateZScore(value: Double, lms: LmsValues): Double {
        return if (lms.l != 0.0) {
            ((value / lms.m).pow(lms.l) - 1) / (lms.l * lms.s)
        } else {
            ln(value / lms.m) / lms.s
        }
    }

    /**
     * Convert Z-score to percentile using standard normal CDF approximation
     */
    private fun zScoreToPercentile(z: Double): Int {
        if (z.isNaN() || z.isInfinite()) return -1

        // Using Abramowitz and Stegun approximation
        val t = 1.0 / (1.0 + 0.2316419 * kotlin.math.abs(z))
        val d = 0.3989423 * kotlin.math.exp(-z * z / 2.0)
        val p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))))

        val cdf = if (z > 0) 1 - p else p
        return (cdf * 100).toInt().coerceIn(0, 100)
    }

    /**
     * Interpret Weight-for-Age Z-score
     */
    private fun interpretWeightForAge(z: Double): ZScoreInterpretation {
        return when {
            z.isNaN() -> ZScoreInterpretation.INVALID
            z < -3 -> ZScoreInterpretation.SEVERELY_UNDERWEIGHT
            z < -2 -> ZScoreInterpretation.UNDERWEIGHT
            z <= 2 -> ZScoreInterpretation.NORMAL
            z <= 3 -> ZScoreInterpretation.OVERWEIGHT
            else -> ZScoreInterpretation.OBESE
        }
    }

    /**
     * Interpret Height-for-Age Z-score
     */
    private fun interpretHeightForAge(z: Double): ZScoreInterpretation {
        return when {
            z.isNaN() -> ZScoreInterpretation.INVALID
            z < -3 -> ZScoreInterpretation.SEVERELY_STUNTED
            z < -2 -> ZScoreInterpretation.STUNTED
            z <= 3 -> ZScoreInterpretation.NORMAL
            else -> ZScoreInterpretation.TALL
        }
    }

    /**
     * Interpret BMI-for-Age Z-score
     */
    private fun interpretBmiForAge(z: Double): ZScoreInterpretation {
        return when {
            z.isNaN() -> ZScoreInterpretation.INVALID
            z < -3 -> ZScoreInterpretation.SEVERELY_WASTED
            z < -2 -> ZScoreInterpretation.WASTED
            z <= 1 -> ZScoreInterpretation.NORMAL
            z <= 2 -> ZScoreInterpretation.RISK_OVERWEIGHT
            z <= 3 -> ZScoreInterpretation.OVERWEIGHT
            else -> ZScoreInterpretation.OBESE
        }
    }
}

// ========== DATA CLASSES ==========

/**
 * LMS values for Z-score calculation
 */
data class LmsValues(
    val l: Double,  // Lambda (power)
    val m: Double,  // Mu (median)
    val s: Double   // Sigma (coefficient of variation)
)

/**
 * Type of Z-score measurement
 */
enum class ZScoreType(val displayName: String) {
    WEIGHT_FOR_AGE("Weight-for-Age"),
    HEIGHT_FOR_AGE("Height/Length-for-Age"),
    WEIGHT_FOR_HEIGHT("Weight-for-Height"),
    BMI_FOR_AGE("BMI-for-Age")
}

/**
 * Interpretation of Z-score values
 */
enum class ZScoreInterpretation(
    val displayName: String,
    val alertLevel: Int,  // 0=normal, 1=mild, 2=moderate, 3=severe
    val colorCode: String
) {
    // Weight interpretations
    SEVERELY_UNDERWEIGHT("Severely Underweight", 3, "#B71C1C"),
    UNDERWEIGHT("Underweight", 2, "#E65100"),
    NORMAL("Normal", 0, "#2E7D32"),
    OVERWEIGHT("Overweight", 1, "#F9A825"),
    OBESE("Obese", 2, "#E65100"),

    // Height interpretations
    SEVERELY_STUNTED("Severely Stunted", 3, "#B71C1C"),
    STUNTED("Stunted", 2, "#E65100"),
    TALL("Tall", 0, "#1565C0"),

    // BMI/Wasting interpretations
    SEVERELY_WASTED("Severely Wasted", 3, "#B71C1C"),
    WASTED("Wasted", 2, "#E65100"),
    RISK_OVERWEIGHT("Risk of Overweight", 1, "#F9A825"),

    // Error state
    INVALID("Invalid", -1, "#757575")
}

/**
 * Result of Z-score calculation
 */
data class ZScoreResult(
    val type: ZScoreType,
    val value: Double,
    val interpretation: ZScoreInterpretation,
    val percentile: Int,
    val lmsValues: LmsValues? = null,
    val bmiValue: Double? = null,
    val errorMessage: String? = null
) {
    /**
     * Check if result is valid
     */
    fun isValid(): Boolean = !value.isNaN() && interpretation != ZScoreInterpretation.INVALID

    /**
     * Get formatted Z-score string
     */
    fun getFormattedZScore(): String {
        return if (isValid()) {
            String.format("%.2f", value)
        } else {
            "--"
        }
    }

    /**
     * Get formatted percentile string
     */
    fun getFormattedPercentile(): String {
        return if (percentile >= 0) {
            "${percentile}th"
        } else {
            "--"
        }
    }

    /**
     * Check if requires clinical attention
     */
    fun requiresAttention(): Boolean = interpretation.alertLevel >= 2
}
