package com.neurohis.philhealth.pndf

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PNDFSearchAdapter: Smart drug search with PNDF-first prioritization.
 * 
 * Features:
 * - Brand → Generic reverse lookup (Augmentin → Co-amoxiclav)
 * - Essential Drug List prioritization
 * - Non-PNDF warnings for out-of-formulary drugs
 */
@Singleton
class PNDFSearchAdapter @Inject constructor(
    private val pndfDao: PNDFDrugDao
) {
    
    /**
     * Search for drugs with PNDF prioritization.
     * 
     * @param query User input (brand or generic name)
     * @return Sorted list with PNDF drugs first, non-PNDF warning last
     */
    suspend fun search(query: String): List<DrugSearchResult> = withContext(Dispatchers.IO) {
        if (query.length < 2) return@withContext emptyList()
        
        val results = mutableListOf<DrugSearchResult>()
        val searchQuery = "%${query.lowercase()}%"
        
        // 1. Direct generic name matches (highest priority)
        val genericMatches = pndfDao.searchByGeneric(searchQuery)
        genericMatches.forEach { drug ->
            results.add(DrugSearchResult(
                drug = drug,
                matchType = MatchType.GENERIC_DIRECT,
                isPNDF = true,
                displayName = formatDisplayName(drug),
                subtitle = drug.therapeuticCategory
            ))
        }
        
        // 2. Brand-to-generic reverse lookup
        val brandMatches = pndfDao.searchByBrandEquivalent(searchQuery)
        brandMatches.forEach { drug ->
            // Find which brand matched
            val matchedBrand = drug.brandEquivalents.find { 
                it.lowercase().contains(query.lowercase()) 
            }
            
            // Avoid duplicates if already in generic matches
            if (results.none { it.drug?.pndfCode == drug.pndfCode }) {
                results.add(DrugSearchResult(
                    drug = drug,
                    matchType = MatchType.BRAND_TO_GENERIC,
                    isPNDF = true,
                    displayName = drug.genericName,
                    subtitle = "↳ Generic for \"$matchedBrand\" (PNDF reimbursable)",
                    matchedBrand = matchedBrand
                ))
            }
        }
        
        // 3. Full-text search for partial matches
        if (results.size < 5) {
            val allMatches = pndfDao.searchAll(searchQuery)
            allMatches.forEach { drug ->
                if (results.none { it.drug?.pndfCode == drug.pndfCode }) {
                    results.add(DrugSearchResult(
                        drug = drug,
                        matchType = MatchType.PARTIAL_MATCH,
                        isPNDF = true,
                        displayName = formatDisplayName(drug),
                        subtitle = drug.therapeuticCategory
                    ))
                }
            }
        }
        
        // 4. Non-PNDF fallback (always show if no results)
        if (results.isEmpty() || results.size < 3) {
            results.add(DrugSearchResult(
                drug = null,
                matchType = MatchType.NON_PNDF,
                isPNDF = false,
                displayName = query,
                warning = "⚠ Not in PNDF - Patient pays out-of-pocket"
            ))
        }
        
        // Sort: Essential drugs first, then by match type
        results.sortedWith(
            compareByDescending<DrugSearchResult> { it.drug?.isEssentialDrug == true }
                .thenBy { it.matchType.ordinal }
                .thenBy { it.displayName }
        )
    }
    
    /**
     * Get generic equivalent for a brand name.
     * Used for auto-substitution suggestions.
     */
    suspend fun getGenericEquivalent(brandName: String): PNDFDrug? {
        val matches = pndfDao.searchByBrandEquivalent("%${brandName.lowercase()}%")
        return matches.firstOrNull()
    }
    
    /**
     * Check if a drug is in PNDF by generic name.
     */
    suspend fun isInPNDF(genericName: String): Boolean {
        val matches = pndfDao.searchByGeneric("%${genericName.lowercase()}%")
        return matches.any { 
            it.genericName.equals(genericName, ignoreCase = true) 
        }
    }
    
    /**
     * Get PNDF code for a drug.
     */
    suspend fun getPNDFCode(genericName: String): String? {
        val matches = pndfDao.searchByGeneric("%${genericName.lowercase()}%")
        return matches.find { 
            it.genericName.equals(genericName, ignoreCase = true) 
        }?.pndfCode
    }
    
    private fun formatDisplayName(drug: PNDFDrug): String {
        return buildString {
            append(drug.genericName)
            if (drug.isEssentialDrug) append(" ★")
            append(" (${drug.pndfCode})")
        }
    }
}
