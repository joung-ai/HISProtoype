package com.neurohis.philhealth.ref

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * RVS (Relative Value Scale) Procedure Codes.
 * Used for billing procedures and services.
 */
@Entity(tableName = "rvs_codes")
data class RvsCode(
    @PrimaryKey
    val code: String,        // e.g., "10060"
    val description: String, // e.g., "Incision and drainage of abscess"
    val rvsPoints: Int       // e.g., 30
)
