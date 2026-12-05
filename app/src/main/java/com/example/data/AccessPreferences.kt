package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accessDataStore: DataStore<Preferences> by preferencesDataStore(name = "techsoporte_access_prefs")

class AccessPreferences(private val context: Context) {
    private val accessCodeKey = stringPreferencesKey("saved_access_code")
    private val acknowledgedReleaseTagKey = stringPreferencesKey("acknowledged_release_tag")

    val savedAccessCode: Flow<String?> = context.accessDataStore.data.map { prefs ->
        prefs[accessCodeKey]?.takeIf { it.isNotBlank() }
    }

    val acknowledgedReleaseTag: Flow<String?> = context.accessDataStore.data.map { prefs ->
        prefs[acknowledgedReleaseTagKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun saveAccessCode(code: String) {
        val trimmed = code.trim()
        val normalized = if (trimmed.equals(TECH_MASTER_CODE, ignoreCase = true)) {
            TECH_MASTER_CODE
        } else {
            trimmed.uppercase()
        }
        context.accessDataStore.edit { prefs ->
            prefs[accessCodeKey] = normalized
        }
    }

    suspend fun clearAccessCode() {
        context.accessDataStore.edit { prefs ->
            prefs.remove(accessCodeKey)
        }
    }

    suspend fun saveAcknowledgedReleaseTag(tagName: String) {
        val normalized = tagName.trim()
        if (normalized.isEmpty()) return
        context.accessDataStore.edit { prefs ->
            prefs[acknowledgedReleaseTagKey] = normalized
        }
    }
}
