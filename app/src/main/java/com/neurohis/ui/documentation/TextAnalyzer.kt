package com.neurohis.ui.documentation

import androidx.compose.ui.graphics.Color
import com.neurohis.ui.theme.ClinicalColors
import java.util.regex.Pattern

/**
 * Text Analyzer for Clinical Documentation
 * 
 * Runs locally on-device to detect structured data from free text interactions.
 * Uses heuristic regex patterns for immediate feedback without network latency.
 */
object TextAnalyzer {

    /**
     * Analyze text and return a list of structured tags found.
     */
    fun analyze(text: String): List<StructureTag> {
        val tags = mutableListOf<StructureTag>()
        val lowercaseText = text.lowercase()

        // 1. ROS Negatives / Denials
        // Matches: "no chest pain", "denies fever", "no sob"
        val rosNegativePattern = Pattern.compile("(no|denies)\\s+([a-z\\s]+)")
        val rosMatcher = rosNegativePattern.matcher(lowercaseText)
        while (rosMatcher.find()) {
            val symptom = rosMatcher.group(2)?.trim() ?: continue
            // Filter out common false positives if needed
            if (symptom.length > 2 && !symptom.contains("doubt")) {
                tags.add(
                    StructureTag(
                        category = TagCategory.ROS_NEGATIVE,
                        label = "No $symptom",
                        confidence = 0.9f
                    )
                )
            }
        }

        // 2. Vitals - Blood Pressure
        // Matches: "120/80", "140 / 90"
        val bpPattern = Pattern.compile("(\\d{2,3})\\s*/\\s*(\\d{2,3})")
        val bpMatcher = bpPattern.matcher(text)
        while (bpMatcher.find()) {
            val sys = bpMatcher.group(1)
            val dia = bpMatcher.group(2)
            tags.add(
                StructureTag(
                    category = TagCategory.VITAL,
                    label = "BP: $sys/$dia",
                    confidence = 0.95f
                )
            )
        }

        // 3. Vitals - Heart Rate / Pulse
        // Matches: "HR 80", "pulse 100", "hr: 60"
        val hrPattern = Pattern.compile("(hr|pulse|heart rate)[:\\s]+(\\d{2,3})")
        val hrMatcher = hrPattern.matcher(lowercaseText)
        while (hrMatcher.find()) {
            val rate = hrMatcher.group(2)
            tags.add(
                StructureTag(
                    category = TagCategory.VITAL,
                    label = "HR: $rate",
                    confidence = 0.9f
                )
            )
        }
        
        // 4. Medications
        // Matches: "start [med] [dose]"
        val medPattern = Pattern.compile("(start|order|rx)\\s+([a-z]+)\\s+(\\d+[a-z]+)")
        val medMatcher = medPattern.matcher(lowercaseText)
        while (medMatcher.find()) {
            val med = medMatcher.group(2)
            val dose = medMatcher.group(3)
            tags.add(
                StructureTag(
                    category = TagCategory.PLAN_MEDICATION,
                    label = "Rx: $med $dose",
                    confidence = 0.85f
                )
            )
        }

        return tags.distinctBy { it.label } // Avoid duplicates
    }
}

data class StructureTag(
    val category: TagCategory,
    val label: String,
    val confidence: Float
)

enum class TagCategory(val displayName: String, val color: Color) {
    ROS_NEGATIVE("ROS (-)", ClinicalColors.Success),
    VITAL("Vital", ClinicalColors.Primary),
    PLAN_MEDICATION("Medication", ClinicalColors.Warning),
    DIAGNOSIS("Diagnosis", ClinicalColors.Critical)
}
