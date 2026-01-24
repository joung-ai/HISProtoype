package com.neurohis.data.local.converter

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.neurohis.philhealth.cf4.ClaimStatus
import com.neurohis.philhealth.cf4.ClaimType
import com.neurohis.philhealth.konsulta.FPEStatus
import com.neurohis.philhealth.konsulta.SmokingHistory
import com.neurohis.philhealth.konsulta.AlcoholIntake

/**
 * Room TypeConverters for all entity fields.
 */
class Converters {
    
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val dateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    
    // LocalDate
    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.format(dateFormatter)
    
    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, dateFormatter) }
    
    // LocalDateTime
    @TypeConverter
    fun fromLocalDateTime(dateTime: LocalDateTime?): String? = dateTime?.format(dateTimeFormatter)
    
    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it, dateTimeFormatter) }
    
    // ClaimStatus
    @TypeConverter
    fun fromClaimStatus(status: ClaimStatus): String = status.name
    
    @TypeConverter
    fun toClaimStatus(value: String): ClaimStatus = ClaimStatus.valueOf(value)
    
    // ClaimType
    @TypeConverter
    fun fromClaimType(type: ClaimType): String = type.name
    
    @TypeConverter
    fun toClaimType(value: String): ClaimType = ClaimType.valueOf(value)
    
    // FPEStatus
    @TypeConverter
    fun fromFPEStatus(status: FPEStatus): String = status.name
    
    @TypeConverter
    fun toFPEStatus(value: String): FPEStatus = FPEStatus.valueOf(value)
    
    // SmokingHistory
    @TypeConverter
    fun fromSmokingHistory(history: SmokingHistory): String = history.name
    
    @TypeConverter
    fun toSmokingHistory(value: String): SmokingHistory = SmokingHistory.valueOf(value)
    
    // AlcoholIntake
    @TypeConverter
    fun fromAlcoholIntake(intake: AlcoholIntake): String = intake.name
    
    @TypeConverter
    fun toAlcoholIntake(value: String): AlcoholIntake = AlcoholIntake.valueOf(value)
}
