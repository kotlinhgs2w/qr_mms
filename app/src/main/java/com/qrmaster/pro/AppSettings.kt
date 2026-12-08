package com.qrmaster.pro

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qrSettingsStore by preferencesDataStore(name = "qr_master_settings")

class AppSettings(context: Context) {
    private val store = context.applicationContext.qrSettingsStore

    val saveHistory: Flow<Boolean> = store.data.map { preferences ->
        preferences[SAVE_HISTORY] ?: true
    }

    suspend fun setSaveHistory(enabled: Boolean) {
        store.edit { preferences -> preferences[SAVE_HISTORY] = enabled }
    }

    private companion object {
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
    }
}
