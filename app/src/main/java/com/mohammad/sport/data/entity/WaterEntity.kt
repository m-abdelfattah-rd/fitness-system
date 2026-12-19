package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intake")
data class WaterEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val localDate: String,
    val amountMl: Int,
    val loggedAt: Long
)
