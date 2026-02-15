package com.neurohis.ui.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.gson.*
import java.lang.reflect.Type
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CanvasSerializer @Inject constructor() {

    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(Color::class.java, ColorTypeAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
        .setPrettyPrinting()
        .create()

    fun toJson(document: CanvasDocument): String {
        return gson.toJson(document)
    }

    fun fromJson(json: String): CanvasDocument {
        return try {
            gson.fromJson(json, CanvasDocument::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            CanvasDocument() // Return empty on failure
        }
    }

    private class ColorTypeAdapter : JsonSerializer<Color>, JsonDeserializer<Color> {
        override fun serialize(src: Color?, typeOfSrc: Type?, context: JsonSerializationContext?): JsonElement {
            val argb = src?.toArgb() ?: 0
            return JsonPrimitive(argb)
        }

        override fun deserialize(json: JsonElement?, typeOfT: Type?, context: JsonDeserializationContext?): Color {
             val argb = json?.asInt ?: 0
             return Color(argb)
        }
    }

    private class LocalDateTimeAdapter : JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

        override fun serialize(src: LocalDateTime?, typeOfSrc: Type?, context: JsonSerializationContext?): JsonElement {
            val str = src?.format(formatter) ?: ""
            return JsonPrimitive(str)
        }

        override fun deserialize(json: JsonElement?, typeOfT: Type?, context: JsonDeserializationContext?): LocalDateTime {
            return try {
                LocalDateTime.parse(json?.asString, formatter)
            } catch (e: Exception) {
                LocalDateTime.now()
            }
        }
    }
}
