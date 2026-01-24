package com.neurohis.philhealth.pndf

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.neurohis.data.local.converter.StringListConverter

/**
 * PNDFDrug: Philippine National Drug Formulary database entity.
 * 
 * Contains PNDF-listed drugs with generic names, brand equivalents,
 * and PhilHealth reimbursement information.
 */
@Entity(tableName = "pndf_drugs")
@TypeConverters(StringListConverter::class)
data class PNDFDrug(
    @PrimaryKey
    val pndfCode: String,                  // e.g., "DR-12345"
    
    val genericName: String,               // e.g., "Co-amoxiclav"
    val brandEquivalents: List<String>,    // ["Augmentin", "Clavamox", "Clavam"]
    
    val strengthForms: List<String>,       // ["625mg tablet", "1g IV", "457mg/5ml susp"]
    val therapeuticCategory: String,       // "Antibiotics - Penicillins"
    val therapeuticSubcategory: String?,   // "Beta-lactamase inhibitor combo"
    
    val maxReimbursablePrice: Double,      // PhilHealth price ceiling (PHP)
    val unitOfMeasure: String,             // "tablet", "vial", "bottle"
    
    val isEssentialDrug: Boolean,          // Essential Drug List flag
    val isControlled: Boolean,             // S2/S3 controlled substance
    val requiresSpecialAuth: Boolean,      // Needs prior authorization
    
    val route: String,                     // "oral", "IV", "IM", "topical"
    val atcCode: String?,                  // ATC classification
    
    // Search optimization
    val searchTerms: String                // Lowercase concat of all searchable fields
)

/**
 * DrugSearchResult: Wrapper for search results with match metadata.
 */
data class DrugSearchResult(
    val drug: PNDFDrug?,
    val matchType: MatchType,
    val isPNDF: Boolean,
    val displayName: String,
    val subtitle: String? = null,
    val warning: String? = null,
    val matchedBrand: String? = null
)

enum class MatchType {
    GENERIC_DIRECT,      // User typed generic name
    BRAND_TO_GENERIC,    // User typed brand, showing generic
    PARTIAL_MATCH,       // Fuzzy/partial match
    NON_PNDF             // Not in formulary
}
