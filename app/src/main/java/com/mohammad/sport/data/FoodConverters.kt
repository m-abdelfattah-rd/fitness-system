package com.mohammad.sport.data

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FoodConverters {
    @TypeConverter
    fun encodeStringList(input: List<String>): String = Json.encodeToString(input)

    @TypeConverter
    fun decodeStringList(input: String): List<String> = Json.decodeFromString(input)
}
