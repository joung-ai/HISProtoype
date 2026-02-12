package com.neurohis.philhealth.pndf

import androidx.sqlite.db.SimpleSQLiteQuery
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
     * Search for drugs with PNDF prioritization using FTS for fast offline search.
     *
     * @param query User input (brand or generic name)
     * @return Sorted list with PNDF drugs first, non-PNDF warning always at end
     */
    suspend fun search(query: String): List<DrugSearchResult> = withContext(Dispatchers.IO) {
        if (query.length < 2) return@withContext emptyList()

        val results = mutableListOf<DrugSearchResult>()
        val searchQuery = "%${query.lowercase()}%"

        // 1. FTS search first (fastest for large datasets)
        try {
            val ftsQuery = "${query}*"  // Prefix match for FTS
            val ftsRawQuery = SimpleSQLiteQuery(
                """
                SELECT pndf_drugs.*
                FROM pndf_drugs
                JOIN pndf_drugs_fts ON pndf_drugs.rowid = pndf_drugs_fts.rowid
                WHERE pndf_drugs_fts MATCH ?
                ORDER BY isEssentialDrug DESC, length(genericName) ASC
                LIMIT 50
                """.trimIndent(),
                arrayOf(ftsQuery)
            )
            val ftsMatches = pndfDao.searchFtsRaw(ftsRawQuery)
            ftsMatches.forEach { drug ->
                results.add(DrugSearchResult(
                    drug = drug,
                    matchType = MatchType.GENERIC_DIRECT,
                    isPNDF = true,
                    displayName = formatDisplayName(drug),
                    subtitle = drug.therapeuticCategory
                ))
            }
        } catch (e: Exception) {
            // FTS table may not exist yet, fall through to LIKE search
            android.util.Log.w("PNDFSearchAdapter", "FTS search failed, using LIKE: ${e.message}")
        }

        // 2. Direct generic name matches (fallback if FTS empty)
        if (results.isEmpty()) {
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
        }

        // 3. Brand-to-generic reverse lookup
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

        // 4. Full-text search for partial matches (if still need more results)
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

        // 5. ALWAYS append Non-PNDF option at end
        // This ensures users can still prescribe non-formulary drugs with warning
        results.add(DrugSearchResult(
            drug = null,
            matchType = MatchType.NON_PNDF,
            isPNDF = false,
            displayName = "\"$query\" (Not in PNDF)",
            warning = "⚠ NOT COVERED - Patient pays 100% out-of-pocket",
            subtitle = "Use exact drug name if prescribing"
        ))

        // Sort: Essential drugs first, then by match type, NON_PNDF always last
        results.sortedWith(
            compareBy<DrugSearchResult> { it.matchType == MatchType.NON_PNDF }
                .thenByDescending { it.drug?.isEssentialDrug == true }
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
