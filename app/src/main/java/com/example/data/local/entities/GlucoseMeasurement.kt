package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Blood glucose reading stored locally.
 *
 * [value] holds the canonical glucose value in mg/dL so records remain consistent
 * across unit preference switches and future analytics.
 * [originalValue] and [unit] preserve the exact number and unit entered by the user.
 */
@Entity(
    tableName = "glucose_measurements",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["measurementType"])
    ]
)
data class GlucoseMeasurement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val value: Double,
    val originalValue: Double,
    val unit: String,
    val measurementType: String,
    val timestamp: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
