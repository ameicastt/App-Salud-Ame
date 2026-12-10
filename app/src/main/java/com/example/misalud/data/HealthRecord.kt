package com.example.misalud.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Una fila representa una captura manual completa; pueden existir varias en un día. */
@Entity(tableName = "health_records", indices = [Index("recordedAt")])
data class HealthRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordedAt: Long,
    val systolic: Int,
    val diastolic: Int,
    val glucose: Double,
    val oxygen: Int,
    val notes: String = ""
)
