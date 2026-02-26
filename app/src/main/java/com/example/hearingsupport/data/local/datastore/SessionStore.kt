package com.example.hearingsupport.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow

private val Context.ds by preferencesDataStore(name = "session")

class SessionStore(private val context: Context) {
    private val KEY_USER_ID = longPreferencesKey("current_user_id")

    val currentUserId: Flow<Long?> = context.ds.data.map { prefs ->
        prefs[KEY_USER_ID]
    }

    suspend fun setCurrentUserId(id: Long?) {
        context.ds.edit { prefs ->
            if (id == null) prefs.remove(KEY_USER_ID) else prefs[KEY_USER_ID] = id
        }
    }
}
