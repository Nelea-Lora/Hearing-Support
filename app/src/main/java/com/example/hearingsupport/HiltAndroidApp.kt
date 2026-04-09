package com.example.hearingsupport

import android.app.Application
import android.util.Log
import com.example.hearingsupport.data.maintenance.LocalDataCleanupManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class HearingSupportApp : Application() {

    @Inject lateinit var localDataCleanupManager: LocalDataCleanupManager

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            runCatching {
                localDataCleanupManager.runIfDue()
            }.onFailure { error ->
                Log.w("LOCAL_DATA_CLEANUP", "Startup cleanup failed", error)
            }
        }
    }
}
