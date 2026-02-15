package com.neurohis.data.repository

import com.neurohis.philhealth.pndf.DrugSearchResult
import com.neurohis.philhealth.pndf.MatchType
import com.neurohis.philhealth.pndf.PNDFDrug
import com.neurohis.philhealth.pndf.PNDFDrugDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrescriptionRepository @Inject constructor(
    private val pndfDao: PNDFDrugDao
) {

    suspend fun onPrescriptionSearch(query: String): List<DrugResult> = withContext(Dispatchers.IO) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return@withContext emptyList()

        // Use LIKE search (append % for prefix matching)
        val likeQuery = "$normalizedQuery%"
        val searchResults = pndfDao.searchAll(likeQuery)

        return@withContext searchResults.map { drug ->
            // Determine match type
            var isBrandMatch = false
            var matchedBrand: String? = null
            
            // Check if generic name matches
            if (!drug.genericName.contains(normalizedQuery, ignoreCase = true)) {
                // Must be a brand match or search term match
                matchedBrand = drug.brandEquivalents.firstOrNull { 
                    it.contains(normalizedQuery, ignoreCase = true) 
                }
                if (matchedBrand != null) {
                    isBrandMatch = true
                }
            }

            // Determine warning (Non-reimbursable if not essential or 0 price)
            val warning = if (!drug.isEssentialDrug) "Non-Essential (Check PHIC Coverage)" 
                         else if (drug.maxReimbursablePrice <= 0.0) "Non-Reimbursable"
                         else null

            DrugResult(
                pndfCode = drug.pndfCode,
                genericName = drug.genericName,
                displayName = if (isBrandMatch) "${drug.genericName} ($matchedBrand)" else drug.genericName,
                preparation = drug.strengthForms.joinToString(", "),
                isBrandMap = isBrandMatch,
                matchedBrand = matchedBrand,
                warning = warning,
                price = drug.maxReimbursablePrice
            )
        }
    }
}

/**
 * Simplified result for UI
 */
data class DrugResult(
    val pndfCode: String,
    val genericName: String,
    val displayName: String,
    val preparation: String,
    val isBrandMap: Boolean,
    val matchedBrand: String? = null,
    val warning: String? = null,
    val price: Double = 0.0
)
