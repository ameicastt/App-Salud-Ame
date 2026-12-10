package com.example.misalud.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [HealthRecord::class], version = 1, exportSchema = true)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun healthRecordDao(): HealthRecordDao
}
