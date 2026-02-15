package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Authentication DTOs ====================

data class LoginRequest(
    @SerializedName("username")
    val username: String,

    @SerializedName("password")
    val password: String,

    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("facilityId")
    val facilityId: String,

    @SerializedName("biometricToken")
    val biometricToken: String? = null
)

data class LoginResponse(
    @SerializedName("accessToken")
    val accessToken: String,

    @SerializedName("refreshToken")
    val refreshToken: String,

    @SerializedName("expiresIn")
    val expiresIn: Int,

    @SerializedName("refreshExpiresIn")
    val refreshExpiresIn: Int,

    @SerializedName("user")
    val user: UserInfo
)

data class UserInfo(
    @SerializedName("userId")
    val userId: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("role")
    val role: String,

    @SerializedName("facilityId")
    val facilityId: String,

    @SerializedName("permissions")
    val permissions: List<String>
)

data class RefreshTokenRequest(
    @SerializedName("refreshToken")
    val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("accessToken")
    val accessToken: String,

    @SerializedName("expiresIn")
    val expiresIn: Int
)

data class LogoutRequest(
    @SerializedName("deviceId")
    val deviceId: String
)

data class ValidateTokenResponse(
    @SerializedName("valid")
    val valid: Boolean,

    @SerializedName("expiresAt")
    val expiresAt: String
)
