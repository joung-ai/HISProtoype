package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Generic API response wrapper for all HISSystem endpoints
 */
data class ApiResponse<T>(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("data")
    val data: T? = null,

    @SerializedName("error")
    val error: ApiError? = null,

    @SerializedName("meta")
    val meta: ApiMeta? = null
)

data class ApiError(
    @SerializedName("code")
    val code: String,

    @SerializedName("message")
    val message: String,

    @SerializedName("details")
    val details: Map<String, Any>? = null,

    @SerializedName("timestamp")
    val timestamp: String
)

data class ApiMeta(
    @SerializedName("timestamp")
    val timestamp: String,

    @SerializedName("version")
    val version: String = "1.0"
)
