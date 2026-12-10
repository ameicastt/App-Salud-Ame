package com.example.misalud.data

import javax.inject.Inject
import javax.inject.Singleton

/** La UI no accede a Room: solicita los datos al ViewModel y éste al repositorio. */
@Singleton
class HealthRepository @Inject constructor(private val dao: HealthRecordDao) {
    fun observeAll() = dao.observeAll()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun insert(record: HealthRecord) = dao.insert(record)
    suspend fun update(record: HealthRecord) = dao.update(record)
    suspend fun delete(record: HealthRecord) = dao.delete(record)
}
