package com.example.hearingsupport.data.local.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.hearingsupport.domain.repository.SafeListeningLevel
import com.example.hearingsupport.domain.repository.SafeListeningStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.safeListeningDs by preferencesDataStore(name = "safe_listening")

class SafeListeningStore(private val context: Context) {
    private val keyWeekStartMillis = longPreferencesKey("weekStartMillis")
    private val keyListeningSeconds80 = longPreferencesKey("listeningSeconds80")
    private val keyListeningSeconds90 = longPreferencesKey("listeningSeconds90")
    private val keyListeningSeconds100 = longPreferencesKey("listeningSeconds100")
    private val keyLastEstimatedDbA = floatPreferencesKey("lastEstimatedDbA")

    val stats: Flow<SafeListeningStats> = context.safeListeningDs.data.map { prefs ->
        val now = System.currentTimeMillis()
        val weekStart = prefs[keyWeekStartMillis] ?: startOfCurrentWeekMillis(now)

        val state = if (now - weekStart >= WEEK_MILLIS) {
            SafeListeningStats(
                weekStartMillis = startOfCurrentWeekMillis(now),
                listeningSeconds80 = 0L,
                listeningSeconds90 = 0L,
                listeningSeconds100 = 0L,
                lastEstimatedDbA = null
            )
        } else {
            SafeListeningStats(
                weekStartMillis = weekStart,
                listeningSeconds80 = prefs[keyListeningSeconds80] ?: 0L,
                listeningSeconds90 = prefs[keyListeningSeconds90] ?: 0L,
                listeningSeconds100 = prefs[keyListeningSeconds100] ?: 0L,
                lastEstimatedDbA = prefs[keyLastEstimatedDbA]
            )
        }
        Log.d("SafeListeningStore", "observed state=$state")
        state
    }

    suspend fun recordListening(level: SafeListeningLevel?, seconds: Long, estimatedDbA: Float) {
        if (seconds <= 0L) return

        var savedState: SafeListeningStats? = null
        context.safeListeningDs.edit { prefs ->
            val now = System.currentTimeMillis()
            val storedWeekStart = prefs[keyWeekStartMillis] ?: startOfCurrentWeekMillis(now)
            val weekStart = if (now - storedWeekStart >= WEEK_MILLIS) {
                prefs.clear()
                startOfCurrentWeekMillis(now)
            } else {
                storedWeekStart
            }

            prefs[keyWeekStartMillis] = weekStart
            prefs[keyLastEstimatedDbA] = estimatedDbA

            when (level) {
                SafeListeningLevel.Db80 -> {
                    prefs[keyListeningSeconds80] = (prefs[keyListeningSeconds80] ?: 0L) + seconds
                }

                SafeListeningLevel.Db90 -> {
                    prefs[keyListeningSeconds90] = (prefs[keyListeningSeconds90] ?: 0L) + seconds
                }

                SafeListeningLevel.Db100 -> {
                    prefs[keyListeningSeconds100] = (prefs[keyListeningSeconds100] ?: 0L) + seconds
                }

                null -> Unit
            }

            savedState = SafeListeningStats(
                weekStartMillis = weekStart,
                listeningSeconds80 = prefs[keyListeningSeconds80] ?: 0L,
                listeningSeconds90 = prefs[keyListeningSeconds90] ?: 0L,
                listeningSeconds100 = prefs[keyListeningSeconds100] ?: 0L,
                lastEstimatedDbA = prefs[keyLastEstimatedDbA]
            )
        }
        Log.d("SafeListeningStore", "stored state=$savedState")
    }

    private fun startOfCurrentWeekMillis(now: Long): Long {
        return now - (now % WEEK_MILLIS)
    }

    private companion object {
        const val WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L
    }
}
