package com.example.hearingsupport.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maintenanceDataStore by preferencesDataStore(name = "maintenance")

class MaintenanceStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val lastLocalCleanupAtKey = longPreferencesKey("last_local_cleanup_at")

    val lastLocalCleanupAt: Flow<Long?> = context.maintenanceDataStore.data.map { prefs ->
        prefs[lastLocalCleanupAtKey]
    }

    suspend fun setLastLocalCleanupAt(value: Long) {
        context.maintenanceDataStore.edit { prefs ->
            prefs[lastLocalCleanupAtKey] = value
        }
    }
}
