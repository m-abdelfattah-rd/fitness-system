package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fasting_logs")
data class FastingEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val protocolId: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val plannedMinutes: Int,
    val status: String,
    val notes: String? = null
)
