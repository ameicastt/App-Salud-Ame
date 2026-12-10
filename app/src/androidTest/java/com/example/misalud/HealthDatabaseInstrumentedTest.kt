package com.example.misalud

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.misalud.data.HealthDatabase
import com.example.misalud.data.HealthRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

/** Pruebas de integración: ejecutan SQL de Room en Android, sin un DAO simulado. */
@RunWith(AndroidJUnit4::class)
class HealthDatabaseInstrumentedTest {
    private lateinit var database: HealthDatabase
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val morning = LocalDateTime.of(2026, 12, 2, 8, 0)
        .toInstant(ZoneOffset.UTC).toEpochMilli()

    @Before
    fun prepareDatabase() {
        database = Room.inMemoryDatabaseBuilder(context, HealthDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun variasLecturasDelMismoDiaSeConservanYOrdenanPorFecha() = runBlocking {
        val dao = database.healthRecordDao()
        val firstId = dao.insert(reading(morning, "Mañana"))
        val secondId = dao.insert(reading(morning + 8 * 60 * 60 * 1000L, "Tarde"))

        assertNotEquals(firstId, secondId)
        val all = withTimeout(5_000) { dao.observeAll().first() }
        assertEquals(2, all.size)
        assertEquals(listOf(secondId, firstId), all.map { it.id })
        assertEquals("Mañana", dao.getById(firstId)?.notes)
        assertEquals("Tarde", dao.getById(secondId)?.notes)
    }

    @Test
    fun editarConservaLaIdentidadYEliminarAfectaSoloLaLecturaElegida() = runBlocking {
        val dao = database.healthRecordDao()
        val firstId = dao.insert(reading(morning, "Lectura a corregir"))
        val otherId = dao.insert(reading(morning + 60_000, "Lectura que se conserva"))
        val stored = requireNotNull(dao.getById(firstId))
        val edited = stored.copy(glucose = 111.5, systolic = 123, notes = "Dato corregido")

        assertEquals(1, dao.update(edited))
        assertEquals(edited, dao.getById(firstId))
        val afterEdit = withTimeout(5_000) { dao.observeAll().first() }
        assertEquals(2, afterEdit.size)
        assertEquals(111.5, afterEdit.single { it.id == firstId }.glucose, 0.001)

        assertEquals(1, dao.delete(edited))
        assertNull(dao.getById(firstId))
        assertNotNull(dao.getById(otherId))
        val remaining = withTimeout(5_000) { dao.observeAll().first() }
        assertEquals(listOf(otherId), remaining.map { it.id })
    }

    @Test
    fun unaLecturaPersisteAlCerrarYAbrirLaBaseDeDatos() = runBlocking {
        // Archivo exclusivo de la prueba: no toca mi_salud.db ni lecturas de la app.
        val databaseName = "prueba-persistencia-${UUID.randomUUID()}.db"
        var diskDatabase: HealthDatabase? = null
        try {
            val original = reading(morning, "Registro sintético persistente")
            val firstDatabase = Room.databaseBuilder(context, HealthDatabase::class.java, databaseName).build()
            diskDatabase = firstDatabase
            val id = firstDatabase.healthRecordDao().insert(original)
            firstDatabase.close()

            val reopenedDatabase = Room.databaseBuilder(context, HealthDatabase::class.java, databaseName).build()
            diskDatabase = reopenedDatabase
            assertEquals(original.copy(id = id), reopenedDatabase.healthRecordDao().getById(id))
            assertEquals(1, withTimeout(5_000) { reopenedDatabase.healthRecordDao().observeAll().first() }.size)
        } finally {
            diskDatabase?.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun reading(time: Long, note: String) = HealthRecord(
        recordedAt = time,
        systolic = 120,
        diastolic = 80,
        glucose = 99.5,
        oxygen = 97,
        notes = note
    )
}
