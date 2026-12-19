package com.mohammad.sport.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalsEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val kind: String,
    val target: Double,
    val unit: String,
    val effectiveFrom: String,
    val updatedAt: Long
)
