package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sleep_entries")
data class SleepEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val localDate: String,
    val sleepMinutes: Int,
    val deepMinutes: Int,
    val remMinutes: Int,
    val lightMinutes: Int,
    val awakeMinutes: Int,
    val bedTime: String? = null,
    val wakeTime: String? = null,
    val source: String,
    val updatedAt: Long
)
