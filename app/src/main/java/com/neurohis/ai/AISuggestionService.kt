package com.neurohis.ai

import com.neurohis.data.repository.IcdRepository
import com.neurohis.philhealth.ref.Icd10Code
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class AISuggestionService @Inject constructor(
    private val icdRepository: IcdRepository
) {
    /**
     * Analyzes the clinical note content and returns relevant ICD-10 codes.
     * Currently implements a "Smart Autocomplete" strategy:
     * 1. If text is short (< 3 chars), return empty.
     * 2. Identify the active "context" (last meaningful word/phrase).
     * 3. Query the remote API via Repository.
     */
    suspend fun analyzeText(content: String): List<Icd10Code> = withContext(Dispatchers.IO) {
        if (content.isBlank()) return@withContext emptyList()

        // Strategy: Focus on the last word being typed to act as an autocomplete
        val words = content.trim().split(Regex("\\s+"))
        if (words.isEmpty()) return@withContext emptyList()

        val lastWord = words.last()
        
        // Only search if the last word has meaningful length to avoid noise
        if (lastWord.length < 3) return@withContext emptyList()

        // Search via API
        try {
             return@withContext icdRepository.search(lastWord)
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext emptyList()
        }
    }
}
