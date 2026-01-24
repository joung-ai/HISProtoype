package com.neurohis.data.local.converter

import androidx.room.TypeConverter

/**
 * Room TypeConverter for List<String> fields.
 * Uses simple delimiter-based serialization to avoid KSP/Gson compatibility issues.
 */
class StringListConverter {
    
    private val delimiter = "|||"
    
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return value?.joinToString(delimiter) ?: ""
    }
    
    @TypeConverter
    fun toStringList(value: String): List<String> {
        return if (value.isEmpty()) {
            emptyList()
        } else {
            value.split(delimiter)
        }
    }
}
