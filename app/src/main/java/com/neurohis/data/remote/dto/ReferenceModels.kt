package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Reference Data DTOs ====================

data class Icd10SearchResponse(
    @SerializedName("results")
    val results: List<Icd10SearchResult>,

    @SerializedName("total")
    val total: Int
)

data class Icd10SearchResult(
    @SerializedName("code")
    val code: String,

    @SerializedName("description")
    val description: String,

    @SerializedName("category")
    val category: String,

    @SerializedName("isCommon")
    val isCommon: Boolean = false
)

data class PndfSearchResponse(
    @SerializedName("results")
    val results: List<PndfSearchResult>,

    @SerializedName("total")
    val total: Int
)

data class PndfSearchResult(
    @SerializedName("pndfCode")
    val pndfCode: String,

    @SerializedName("genericName")
    val genericName: String,

    @SerializedName("brandNames")
    val brandNames: List<String>,

    @SerializedName("dosageForms")
    val dosageForms: List<String>,

    @SerializedName("isEssential")
    val isEssential: Boolean,

    @SerializedName("standardDosage")
    val standardDosage: String,

    @SerializedName("averageCost")
    val averageCost: Double
)

data class RvsSearchResponse(
    @SerializedName("results")
    val results: List<RvsSearchResult>,

    @SerializedName("total")
    val total: Int
)

data class RvsSearchResult(
    @SerializedName("rvsCode")
    val rvsCode: String,

    @SerializedName("description")
    val description: String,

    @SerializedName("category")
    val category: String,

    @SerializedName("relativeValueUnit")
    val relativeValueUnit: Double,

    @SerializedName("philHealthAmount")
    val philHealthAmount: Double
)
