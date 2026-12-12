package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appikdiaDataStore: DataStore<Preferences> by preferencesDataStore(name = "appikdia_prefs")

class AppPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_FOCUS_SESSION_ID = longPreferencesKey("active_focus_session_id")
        val ACTIVE_FOCUS_END_MILLIS = longPreferencesKey("active_focus_end_millis")
        val ACTIVE_COMMITMENT_END_MILLIS = longPreferencesKey("active_commitment_end_millis")
        val LAST_ANALYSIS_MILLIS = longPreferencesKey("last_analysis_millis")
        val LAST_MISSION_DATE_KEY = stringPreferencesKey("last_mission_date_key")
    }

    val onboardingCompletedFlow: Flow<Boolean> =
        context.appikdiaDataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.appikdiaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveActiveFocusState(sessionId: Long, endMillis: Long) {
        context.appikdiaDataStore.edit {
            it[Keys.ACTIVE_FOCUS_SESSION_ID] = sessionId
            it[Keys.ACTIVE_FOCUS_END_MILLIS] = endMillis
        }
    }

    suspend fun clearActiveFocusState() {
        context.appikdiaDataStore.edit {
            it.remove(Keys.ACTIVE_FOCUS_SESSION_ID)
            it.remove(Keys.ACTIVE_FOCUS_END_MILLIS)
        }
    }

    suspend fun getActiveFocusEndMillis(): Long =
        context.appikdiaDataStore.data.map { it[Keys.ACTIVE_FOCUS_END_MILLIS] ?: 0L }.first()

    suspend fun saveCommitmentEndMillis(endMillis: Long) {
        context.appikdiaDataStore.edit { it[Keys.ACTIVE_COMMITMENT_END_MILLIS] = endMillis }
    }

    suspend fun getLastAnalysisMillis(): Long =
        context.appikdiaDataStore.data.map { it[Keys.LAST_ANALYSIS_MILLIS] ?: 0L }.first()

    suspend fun setLastAnalysisMillis(millis: Long) {
        context.appikdiaDataStore.edit { it[Keys.LAST_ANALYSIS_MILLIS] = millis }
    }

    suspend fun clearAll() {
        context.appikdiaDataStore.edit { it.clear() }
    }
}
