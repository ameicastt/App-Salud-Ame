package com.example.misalud

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.misalud.data.OnboardingPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OnboardingPreferencesInstrumentedTest {
    @Test
    fun bienvenidaPendienteLaPrimeraVezYCompletadaTrasReabrirPreferencias() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "bienvenida-${UUID.randomUUID()}.preferences_pb")
        var currentJob: Job = SupervisorJob()
        try {
            val firstStore = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + currentJob),
                produceFile = { file }
            )
            val firstPreferences = OnboardingPreferences(firstStore)
            assertFalse(withTimeout(5_000) { firstPreferences.completed.first() })

            firstPreferences.complete()
            assertTrue(withTimeout(5_000) { firstPreferences.completed.first() })
            // Un solo DataStore activo por archivo: cerrar antes de simular otro arranque.
            currentJob.cancelAndJoin()

            currentJob = SupervisorJob()
            val reopenedStore = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + currentJob),
                produceFile = { file }
            )
            val reopenedPreferences = OnboardingPreferences(reopenedStore)
            assertTrue(withTimeout(5_000) { reopenedPreferences.completed.first() })
        } finally {
            currentJob.cancelAndJoin()
            file.delete()
        }
    }
}
