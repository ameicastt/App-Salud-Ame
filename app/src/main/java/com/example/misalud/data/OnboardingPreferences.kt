package com.example.misalud.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnboardingPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val completedKey = booleanPreferencesKey("onboarding_completed")
    val completed: Flow<Boolean> = dataStore.data.map { it[completedKey] ?: false }

    suspend fun complete() {
        // edit termina únicamente cuando DataStore ha persistido el cambio.
        dataStore.edit { it[completedKey] = true }
    }
}
