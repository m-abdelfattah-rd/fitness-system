package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "check_in_measurements")
data class MeasurementEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val localDate: String,
    val weightKg: Double? = null,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Int? = null,
    val source: String,
    val measuredAt: Long
)
