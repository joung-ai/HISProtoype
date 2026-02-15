package com.neurohis.ai

import javax.inject.Inject
import javax.inject.Singleton

/**
 * CF4 Field Mapper
 *
 * Maps recognized ink text to PhilHealth CF4 clinical fields.
 * Uses keyword detection and pattern matching to extract:
 * - SOAP sections (Subjective, Objective, Assessment, Plan)
 * - Clinical abbreviations (CC, HPI, PMH, PE)
 * - Vital signs from text
 * - ICD-10 code mentions
 *
 * This enables automatic structured data extraction from
 * free-form handwritten clinical notes.
 */
@Singleton
class CF4FieldMapper @Inject constructor() {

    // ========== SECTION DETECTION PATTERNS ==========

    /**
     * Patterns to detect clinical note sections
     * Maps section identifier to list of trigger phrases
     */
    private val sectionPatterns: Map<CF4Section, List<String>> = mapOf(
        CF4Section.CHIEF_COMPLAINT to listOf(
            "chief complaint", "cc:", "c/c:", "c.c.", "presenting complaint",
            "main concern", "reason for visit", "rfv:", "presented with"
        ),
        CF4Section.HISTORY_PRESENT_ILLNESS to listOf(
            "history of present illness", "hpi:", "h.p.i.", "present illness",
            "history:", "onset", "duration", "started"
        ),
        CF4Section.PAST_MEDICAL_HISTORY to listOf(
            "past medical history", "pmh:", "p.m.h.", "medical history",
            "previous illness", "known case of", "diagnosed with"
        ),
        CF4Section.FAMILY_HISTORY to listOf(
            "family history", "fhx:", "f.h.", "familial"
        ),
        CF4Section.SOCIAL_HISTORY to listOf(
            "social history", "shx:", "s.h.", "smoker", "drinker",
            "occupation", "lifestyle"
        ),
        CF4Section.REVIEW_OF_SYSTEMS to listOf(
            "review of systems", "ros:", "r.o.s.", "systems review"
        ),
        CF4Section.PHYSICAL_EXAM to listOf(
            "physical exam", "pe:", "p.e.", "examination", "on exam",
            "findings", "general survey", "heent", "chest", "abdomen",
            "extremities", "neurologic"
        ),
        CF4Section.ASSESSMENT to listOf(
            "assessment", "dx:", "diagnosis", "impression", "working dx",
            "final diagnosis", "primary diagnosis", "icd"
        ),
        CF4Section.PLAN to listOf(
            "plan", "tx:", "treatment", "management", "rx:", "prescription",
            "medications", "advised", "for discharge", "admit to"
        ),
        CF4Section.COURSE_IN_WARD to listOf(
            "course in ward", "hospital course", "ciw:", "clinical course",
            "during admission", "throughout stay"
        )
    )

    // ========== VITAL SIGN PATTERNS ==========

    /**
     * Regex patterns to extract vital signs from text
     */
    private val vitalPatterns: Map<VitalType, Regex> = mapOf(
        VitalType.BLOOD_PRESSURE to Regex(
            """(?i)(?:bp|blood\s*pressure)[:\s]*(\d{2,3})\s*[/\\]\s*(\d{2,3})"""
        ),
        VitalType.HEART_RATE to Regex(
            """(?i)(?:hr|heart\s*rate|pulse|pr)[:\s]*(\d{2,3})\s*(?:bpm|/min)?"""
        ),
        VitalType.RESPIRATORY_RATE to Regex(
            """(?i)(?:rr|respiratory\s*rate|resp)[:\s]*(\d{1,2})\s*(?:/min)?"""
        ),
        VitalType.TEMPERATURE to Regex(
            """(?i)(?:temp|temperature|t)[:\s]*(\d{2}\.?\d?)\s*(?:c|f|celsius|fahrenheit)?"""
        ),
        VitalType.OXYGEN_SATURATION to Regex(
            """(?i)(?:spo2|o2\s*sat|oxygen\s*sat|saturation)[:\s]*(\d{2,3})\s*%?"""
        ),
        VitalType.WEIGHT to Regex(
            """(?i)(?:wt|weight)[:\s]*(\d{1,3}\.?\d?)\s*(?:kg|lbs?)?"""
        ),
        VitalType.HEIGHT to Regex(
            """(?i)(?:ht|height)[:\s]*(\d{2,3}\.?\d?)\s*(?:cm|m|ft|in)?"""
        )
    )

    // ========== ICD-10 PATTERNS ==========

    /**
     * Pattern to detect ICD-10 code mentions
     */
    private val icd10Pattern = Regex(
        """(?i)(?:icd[- ]?10[:\s]*)?([A-Z]\d{2}(?:\.\d{1,2})?)"""
    )

    // ========== COMMON DIAGNOSIS KEYWORDS ==========

    /**
     * Common diagnosis keywords that suggest assessment section
     */
    private val diagnosisKeywords = listOf(
        "hypertension", "htn", "diabetes", "dm", "pneumonia", "pna",
        "urinary tract infection", "uti", "acute gastroenteritis", "age",
        "upper respiratory tract infection", "urti", "asthma", "copd",
        "community acquired pneumonia", "cap", "sepsis", "stroke", "cva",
        "myocardial infarction", "ami", "heart failure", "chf"
    )

    // ========== PUBLIC API ==========

    /**
     * Map recognized text to CF4 fields
     *
     * @param recognizedText Text from ML Kit ink recognition
     * @return MappedContent with detected section, content, and extracted data
     */
    fun mapTextToFields(recognizedText: String): MappedContent {
        val lowerText = recognizedText.lowercase().trim()

        // Detect section
        val (detectedSection, sectionConfidence) = detectSection(lowerText)

        // Extract vitals
        val extractedVitals = extractVitals(lowerText)

        // Extract ICD-10 codes
        val extractedCodes = extractIcd10Codes(recognizedText)

        // Check for diagnosis keywords
        val hasDiagnosisKeyword = diagnosisKeywords.any { lowerText.contains(it) }

        // Calculate overall confidence
        val overallConfidence = calculateConfidence(
            sectionConfidence,
            extractedVitals.isNotEmpty(),
            extractedCodes.isNotEmpty(),
            hasDiagnosisKeyword
        )

        return MappedContent(
            section = detectedSection,
            content = recognizedText,
            extractedVitals = extractedVitals,
            extractedIcdCodes = extractedCodes,
            confidence = overallConfidence,
            suggestedSection = if (detectedSection == null && hasDiagnosisKeyword) {
                CF4Section.ASSESSMENT
            } else null
        )
    }

    /**
     * Extract structured data from a complete note
     *
     * @param fullNoteText Complete clinical note text
     * @return Map of sections to their content
     */
    fun extractStructuredNote(fullNoteText: String): Map<CF4Section, String> {
        val result = mutableMapOf<CF4Section, String>()
        val lines = fullNoteText.lines()

        var currentSection: CF4Section? = null
        val currentContent = StringBuilder()

        for (line in lines) {
            val lowerLine = line.lowercase().trim()

            // Check if this line starts a new section
            val newSection = detectSectionFromLine(lowerLine)

            if (newSection != null && newSection != currentSection) {
                // Save previous section if exists
                if (currentSection != null && currentContent.isNotEmpty()) {
                    result[currentSection] = currentContent.toString().trim()
                }

                // Start new section
                currentSection = newSection
                currentContent.clear()

                // Remove section header from content
                val cleanedLine = removeSectionHeader(line, newSection)
                if (cleanedLine.isNotBlank()) {
                    currentContent.appendLine(cleanedLine)
                }
            } else if (currentSection != null) {
                currentContent.appendLine(line)
            }
        }

        // Save last section
        if (currentSection != null && currentContent.isNotEmpty()) {
            result[currentSection] = currentContent.toString().trim()
        }

        return result
    }

    // ========== PRIVATE HELPERS ==========

    private fun detectSection(text: String): Pair<CF4Section?, Float> {
        var bestMatch: CF4Section? = null
        var highestConfidence = 0f

        for ((section, patterns) in sectionPatterns) {
            for (pattern in patterns) {
                if (text.contains(pattern)) {
                    // Exact header match = high confidence
                    if (text.startsWith(pattern)) {
                        return section to 0.95f
                    }
                    // Contains pattern = moderate confidence
                    if (highestConfidence < 0.85f) {
                        bestMatch = section
                        highestConfidence = 0.85f
                    }
                }
            }
        }

        return bestMatch to highestConfidence
    }

    private fun detectSectionFromLine(line: String): CF4Section? {
        for ((section, patterns) in sectionPatterns) {
            for (pattern in patterns) {
                if (line.startsWith(pattern) || line == pattern) {
                    return section
                }
            }
        }
        return null
    }

    private fun removeSectionHeader(line: String, section: CF4Section): String {
        val patterns = sectionPatterns[section] ?: return line
        var result = line

        for (pattern in patterns) {
            result = result.replace(Regex("(?i)^$pattern[:\\s]*"), "")
        }

        return result.trim()
    }

    private fun extractVitals(text: String): Map<VitalType, ExtractedVital> {
        val result = mutableMapOf<VitalType, ExtractedVital>()

        for ((vitalType, regex) in vitalPatterns) {
            regex.find(text)?.let { match ->
                when (vitalType) {
                    VitalType.BLOOD_PRESSURE -> {
                        if (match.groupValues.size >= 3) {
                            result[vitalType] = ExtractedVital(
                                type = vitalType,
                                value = "${match.groupValues[1]}/${match.groupValues[2]}",
                                systolic = match.groupValues[1].toIntOrNull(),
                                diastolic = match.groupValues[2].toIntOrNull()
                            )
                        }
                    }
                    else -> {
                        result[vitalType] = ExtractedVital(
                            type = vitalType,
                            value = match.groupValues[1],
                            numericValue = match.groupValues[1].toDoubleOrNull()
                        )
                    }
                }
            }
        }

        return result
    }

    private fun extractIcd10Codes(text: String): List<String> {
        return icd10Pattern.findAll(text)
            .map { it.groupValues[1].uppercase() }
            .filter { isValidIcd10Format(it) }
            .distinct()
            .toList()
    }

    private fun isValidIcd10Format(code: String): Boolean {
        // Basic ICD-10 format validation
        return code.matches(Regex("^[A-Z]\\d{2}(\\.\\d{1,2})?$"))
    }

    private fun calculateConfidence(
        sectionConfidence: Float,
        hasVitals: Boolean,
        hasCodes: Boolean,
        hasDiagnosisKeyword: Boolean
    ): Float {
        var confidence = sectionConfidence

        // Boost confidence if we extracted structured data
        if (hasVitals) confidence = maxOf(confidence, 0.7f)
        if (hasCodes) confidence = maxOf(confidence, 0.8f)
        if (hasDiagnosisKeyword) confidence = maxOf(confidence, 0.6f)

        return confidence
    }
}

// ========== DATA CLASSES ==========

/**
 * CF4 Clinical Note Sections
 */
enum class CF4Section(val displayName: String, val cf4Field: String) {
    CHIEF_COMPLAINT("Chief Complaint", "pChiefComplaint"),
    HISTORY_PRESENT_ILLNESS("History of Present Illness", "pBriefHistory"),
    PAST_MEDICAL_HISTORY("Past Medical History", "pBriefHistory"),
    FAMILY_HISTORY("Family History", "pBriefHistory"),
    SOCIAL_HISTORY("Social History", "pBriefHistory"),
    REVIEW_OF_SYSTEMS("Review of Systems", "pBriefHistory"),
    PHYSICAL_EXAM("Physical Examination", "pPertinentFindings"),
    ASSESSMENT("Assessment/Diagnosis", "pDiagnosis"),
    PLAN("Plan/Treatment", "pCourseInWard"),
    COURSE_IN_WARD("Course in Ward", "pCourseInWard")
}

/**
 * Vital sign types with LOINC codes
 */
enum class VitalType(val displayName: String, val loincCode: String, val unit: String) {
    BLOOD_PRESSURE("Blood Pressure", "85354-9", "mmHg"),
    HEART_RATE("Heart Rate", "8867-4", "bpm"),
    RESPIRATORY_RATE("Respiratory Rate", "9279-1", "/min"),
    TEMPERATURE("Temperature", "8310-5", "C"),
    OXYGEN_SATURATION("Oxygen Saturation", "59408-5", "%"),
    WEIGHT("Weight", "29463-7", "kg"),
    HEIGHT("Height", "8302-2", "cm")
}

/**
 * Extracted vital sign data
 */
data class ExtractedVital(
    val type: VitalType,
    val value: String,
    val numericValue: Double? = null,
    val systolic: Int? = null,    // For blood pressure
    val diastolic: Int? = null    // For blood pressure
)

/**
 * Result of text-to-field mapping
 */
data class MappedContent(
    val section: CF4Section?,
    val content: String,
    val extractedVitals: Map<VitalType, ExtractedVital> = emptyMap(),
    val extractedIcdCodes: List<String> = emptyList(),
    val confidence: Float,
    val suggestedSection: CF4Section? = null
) {
    /**
     * Check if any structured data was extracted
     */
    fun hasStructuredData(): Boolean =
        extractedVitals.isNotEmpty() || extractedIcdCodes.isNotEmpty()

    /**
     * Get the best section (detected or suggested)
     */
    fun getBestSection(): CF4Section? = section ?: suggestedSection
}
