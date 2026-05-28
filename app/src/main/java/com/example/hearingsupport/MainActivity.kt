package com.example.hearingsupport

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import android.widget.Toast
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.feature.call.CallNotificationIntent
import com.example.hearingsupport.feature.call.IncomingCallLaunchRequest
import com.example.hearingsupport.navigation.AppRoot
import com.example.hearingsupport.ui.theme.HearingSupportTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var incomingCallNotifier: IncomingCallNotifier

    private val openActiveCallRequests = MutableStateFlow<IncomingCallLaunchRequest?>(null)
    private var openActiveCallRequestId = 0L
    private var showedNotificationSettingsWarning = false
    private var notificationPermissionRequestInFlight = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationPermissionRequestInFlight = false
        showNotificationAvailabilityWarningIfNeeded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()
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

    override fun onStart() {
        super.onStart()
        showNotificationAvailabilityWarningIfNeeded()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(CallNotificationIntent.EXTRA_OPEN_ACTIVE_CALL, false) != true) {
            return
        }

        openActiveCallRequestId += 1
        openActiveCallRequests.value = IncomingCallLaunchRequest(
            requestId = openActiveCallRequestId,
            callId = intent.getStringExtra(CallNotificationIntent.EXTRA_CALL_ID).orEmpty(),
            channelName = intent.getStringExtra(CallNotificationIntent.EXTRA_CHANNEL_NAME).orEmpty(),
            callerId = intent.getStringExtra(CallNotificationIntent.EXTRA_CALLER_ID).orEmpty(),
            callerName = intent.getStringExtra(CallNotificationIntent.EXTRA_CALLER_NAME).orEmpty()
        )
        intent.removeExtra(CallNotificationIntent.EXTRA_OPEN_ACTIVE_CALL)
        intent.removeExtra(CallNotificationIntent.EXTRA_CALL_ID)
        intent.removeExtra(CallNotificationIntent.EXTRA_CHANNEL_NAME)
        intent.removeExtra(CallNotificationIntent.EXTRA_CALLER_ID)
        intent.removeExtra(CallNotificationIntent.EXTRA_CALLER_NAME)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val permissionState = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        )
        if (permissionState != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionRequestInFlight = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showNotificationAvailabilityWarningIfNeeded() {
        if (notificationPermissionRequestInFlight) return
        if (showedNotificationSettingsWarning) return

        val availability = incomingCallNotifier.getNotificationAvailability()
        val message = availability.message ?: return
        showedNotificationSettingsWarning = true
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
