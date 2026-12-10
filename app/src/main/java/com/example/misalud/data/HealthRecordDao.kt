package com.example.misalud.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthRecordDao {
    @Query("SELECT * FROM health_records ORDER BY recordedAt DESC, id DESC")
    fun observeAll(): Flow<List<HealthRecord>>

    @Query("SELECT * FROM health_records WHERE id = :id")
    suspend fun getById(id: Long): HealthRecord?

    @Insert
    suspend fun insert(record: HealthRecord): Long

    @Update
    suspend fun update(record: HealthRecord): Int

    @Delete
    suspend fun delete(record: HealthRecord): Int
}
