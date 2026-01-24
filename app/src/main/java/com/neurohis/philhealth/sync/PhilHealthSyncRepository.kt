package com.neurohis.philhealth.sync

import com.neurohis.philhealth.cf4.PendingClaimDao
import com.neurohis.philhealth.cf4.ClaimStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PhilHealthSyncRepository: Manages claim sync with eClaims cloud.
 */
@Singleton
class PhilHealthSyncRepository @Inject constructor(
    private val api: EClaimsCloudAPI,
    private val encryptor: PhilHealthEncryptor,
    private val claimDao: PendingClaimDao
) {
    private var accessToken: String? = null
    
    suspend fun syncPendingClaims(hciCode: String): SyncResult = withContext(Dispatchers.IO) {
        val pending = claimDao.getPendingSyncClaims()
        var success = 0
        var failed = 0
        
        pending.forEach { claim ->
            try {
                val encrypted = encryptor.encryptPayload(claim.xmlContent)
                
                val xmlPart = MultipartBody.Part.createFormData(
                    "claim_xml",
                    "CF4_${claim.id}.xml.enc",
                    encrypted.encryptedData.toRequestBody("application/octet-stream".toMediaType())
                )
                
                val response = api.uploadClaim(
                    token = "Bearer ${getToken(hciCode)}",
                    hciCode = hciCode,
                    metadata = buildMetadata(claim.id, encrypted),
                    encryptedXml = xmlPart
                )
                
                if (response.isSuccessful && response.body()?.success == true) {
                    claimDao.markSynced(
                        claim.id,
                        LocalDateTime.now().toString(),
                        response.body()?.trackingNumber ?: ""
                    )
                    success++
                } else {
                    claimDao.markFailed(claim.id, response.body()?.message)
                    failed++
                }
            } catch (e: Exception) {
                claimDao.markFailed(claim.id, e.message)
                failed++
            }
        }
        
        SyncResult(synced = success, failed = failed, total = pending.size)
    }
    
    private suspend fun getToken(hciCode: String): String {
        if (accessToken == null) {
            val response = api.authenticate(AuthCredentials(hciCode, "API_KEY"))
            accessToken = response.body()?.accessToken
        }
        return accessToken ?: throw Exception("Auth failed")
    }
    
    private fun buildMetadata(claimId: Long, payload: EncryptedPayload) =
        """{"claim_id":"$claimId","iv":"${payload.iv}"}"""
            .toRequestBody("application/json".toMediaType())
}

data class SyncResult(val synced: Int, val failed: Int, val total: Int)
