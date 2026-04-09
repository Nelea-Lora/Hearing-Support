package com.example.hearingsupport

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.hearingsupport.feature.call.CallNotificationIntent
import com.example.hearingsupport.navigation.AppRoot
import com.example.hearingsupport.ui.theme.HearingSupportTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val openActiveCallRequests = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            HearingSupportTheme {
                AppRoot(
                    openActiveCallRequests = openActiveCallRequests.asStateFlow()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(CallNotificationIntent.EXTRA_OPEN_ACTIVE_CALL, false) != true) {
            return
        }

        openActiveCallRequests.value = openActiveCallRequests.value + 1
        intent.removeExtra(CallNotificationIntent.EXTRA_OPEN_ACTIVE_CALL)
        intent.removeExtra(CallNotificationIntent.EXTRA_CALL_ID)
    }
}
