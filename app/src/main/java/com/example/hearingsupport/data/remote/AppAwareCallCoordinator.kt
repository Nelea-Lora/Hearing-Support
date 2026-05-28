package com.example.hearingsupport.data.remote

import android.util.Log
import com.example.hearingsupport.BuildConfig
import com.example.hearingsupport.data.app.AppVisibilityTracker
import com.example.hearingsupport.domain.call.AgoraCallManager
import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.domain.repository.CallSignalingRepository
import com.example.hearingsupport.domain.repository.ContactsRepository
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.feature.call.CallDirection
import com.example.hearingsupport.feature.call.CallStatus
import com.example.hearingsupport.feature.call.CallUiState
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class AppAwareCallCoordinator @Inject constructor(
    private val signalingRepository: CallSignalingRepository,
    private val agoraCallManager: AgoraCallManager,
    private val authSessionProvider: AuthSessionProvider,
    private val contactsRepository: ContactsRepository,
    private val incomingCallNotifier: IncomingCallNotifier,
    private val appVisibilityTracker: AppVisibilityTracker,
    private val hearingProfileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository
) : CallCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(CallUiState())
    override val uiState: StateFlow<CallUiState> = _uiState.asStateFlow()

    private var observeCallJob: Job? = null
    private var observeIncomingJob: Job? = null
    private var observeAgoraJob: Job? = null
    private var joinedCallId: String? = null
    private val suppressedCallIds = ConcurrentHashMap.newKeySet<String>()

    private var activeIncomingAlertCallId: String? = null
    private var activeIncomingAlertShowsNotification = false

    init {
        observeAgoraJob = scope.launch {
            agoraCallManager.connectionState.collectLatest { state ->
                val current = _uiState.value
                applyUiState(
                    current.copy(
                        status = state,
                        error = if (state == CallStatus.ERROR) current.error else null
                    )
                )

                val callId = current.callId
                if (!callId.isNullOrBlank()) {
                    when (state) {
                        CallStatus.CONNECTING -> signalingRepository.updateStatus(callId, "connecting")
                        CallStatus.CONNECTED -> signalingRepository.updateStatus(callId, "connected")
                        CallStatus.ERROR -> signalingRepository.updateStatus(callId, "error")
                        CallStatus.ENDED -> signalingRepository.updateStatus(callId, "ended")
                        else -> Unit
                    }
                }

                when (state) {
                    CallStatus.CONNECTED -> agoraCallManager.startTranscription()
                    CallStatus.IDLE,
                    CallStatus.ENDED,
                    CallStatus.ERROR -> agoraCallManager.stopTranscription()
                    else -> Unit
                }
            }
        }

        scope.launch {
            agoraCallManager.lastErrorMessage.collectLatest { message ->
                if (!message.isNullOrBlank()) {
                    applyUiState(_uiState.value.copy(error = message))
                }
            }
        }

        scope.launch {
            agoraCallManager.transcriptionText.collectLatest { text ->
                applyUiState(_uiState.value.copy(transcriptionText = text))
            }
        }

        scope.launch {
            agoraCallManager.isTranscriptionActive.collectLatest { active ->
                applyUiState(_uiState.value.copy(isTranscriptionActive = active))
            }
        }

        scope.launch {
            agoraCallManager.transcriptionError.collectLatest { error ->
                applyUiState(_uiState.value.copy(transcriptionError = error))
            }
        }

        scope.launch {
            agoraCallManager.isAudioProcessingEnabled.collectLatest { enabled ->
                val canUseProcessing = _uiState.value.hasHearingProfile
                applyUiState(
                    _uiState.value.copy(
                        isAudioProcessingEnabled = enabled && canUseProcessing
                    )
                )
            }
        }

        scope.launch {
            appVisibilityTracker.isAppInForeground.collectLatest {
                syncIncomingCallAlert()
            }
        }

        scope.launch {
            sessionRepository.currentUserId.collectLatest { userId ->
                if (userId == null) {
                    clearForLogout()
                    return@collectLatest
                }

                val hasHearingProfile = loadHasHearingProfile(userId)
                if (!hasHearingProfile && agoraCallManager.isAudioProcessingEnabled.value) {
                    agoraCallManager.setAudioProcessingEnabled(false)
                }

                applyUiState(
                    _uiState.value.copy(
                        hasHearingProfile = hasHearingProfile,
                        isAudioProcessingEnabled = if (hasHearingProfile) {
                            _uiState.value.isAudioProcessingEnabled
                        } else {
                            false
                        }
                    )
                )
            }
        }
    }

    override suspend fun startOutgoingCall(calleeUserId: String, calleeName: String) {
        refreshHearingProfileAvailability()

        val callerUserId = authSessionProvider.currentUserId()
        val callerName = authSessionProvider.currentDisplayName().orEmpty()

        if (callerUserId.isNullOrBlank()) {
            applyUiState(
                CallUiState(
                    status = CallStatus.ERROR,
                    error = "\u041f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u0435\u043b\u044c \u043d\u0435 \u0430\u0432\u0442\u043e\u0440\u0438\u0437\u043e\u0432\u0430\u043d",
                    hasHearingProfile = _uiState.value.hasHearingProfile
                )
            )
            return
        }

        if (calleeUserId.isBlank()) {
            applyUiState(
                CallUiState(
                    status = CallStatus.ERROR,
                    error = "\u0423 \u043a\u043e\u043d\u0442\u0430\u043a\u0442\u0430 \u043d\u0435\u0442 userId",
                    hasHearingProfile = _uiState.value.hasHearingProfile
                )
            )
            return
        }

        val channelName = resolveChannelName(callerUserId, calleeUserId)
        val processingEnabled = resetAudioProcessingForCurrentUser()

        val callId = signalingRepository.createOutgoingCall(
            callerUserId = callerUserId,
            calleeUserId = calleeUserId,
            callerName = callerName,
            channelName = channelName,
            agoraToken = BuildConfig.AGORA_TEMP_TOKEN
        )

        joinedCallId = null

        applyUiState(
            CallUiState(
                callId = callId,
                channelName = channelName,
                peerUserId = calleeUserId,
                peerName = calleeName,
                direction = CallDirection.OUTGOING,
                status = CallStatus.RINGING,
                isMicEnabled = true,
                isAudioProcessingEnabled = processingEnabled,
                hasHearingProfile = _uiState.value.hasHearingProfile,
                error = null
            )
        )

        observeCall(callId)
    }

    override suspend fun acceptIncomingCall(
        callId: String,
        peerUserId: String,
        peerName: String,
        offerSdp: String
    ) {
        refreshHearingProfileAvailability()

        if (suppressedCallIds.contains(callId)) {
            markCallAsEnded(callId)
            return
        }

        val currentUserId = authSessionProvider.currentUserId()
        if (currentUserId.isNullOrBlank()) {
            applyUiState(
                CallUiState(
                    status = CallStatus.ERROR,
                    error = "\u041f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u0435\u043b\u044c \u043d\u0435 \u0430\u0432\u0442\u043e\u0440\u0438\u0437\u043e\u0432\u0430\u043d",
                    hasHearingProfile = _uiState.value.hasHearingProfile
                )
            )
            return
        }

        val session = awaitSession(callId)
        if (session == null) {
            applyUiState(
                CallUiState(
                    status = CallStatus.ERROR,
                    error = "\u0421\u0435\u0441\u0441\u0438\u044f \u0437\u0432\u043e\u043d\u043a\u0430 \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d\u0430",
                    hasHearingProfile = _uiState.value.hasHearingProfile
                )
            )
            return
        }

        if (!session.status.equals("ringing", ignoreCase = true)) {
            suppressedCallIds.add(callId)
            markCallAsEnded(callId)
            return
        }

        val processingEnabled = resetAudioProcessingForCurrentUser()

        applyUiState(
            CallUiState(
                callId = callId,
                channelName = session.channelName,
                peerUserId = peerUserId,
                peerName = peerName,
                direction = CallDirection.INCOMING,
                status = CallStatus.CONNECTING,
                isMicEnabled = true,
                isAudioProcessingEnabled = processingEnabled,
                hasHearingProfile = _uiState.value.hasHearingProfile,
                error = null
            )
        )

        signalingRepository.updateStatus(callId, "accepted")
        observeCall(callId)
        joinAgoraIfNeeded(session, currentUserId)
    }

    override fun prepareIncomingCall(
        callId: String,
        callerId: String,
        callerName: String,
        channelName: String
    ) {
        if (callId.isBlank() || suppressedCallIds.contains(callId)) return

        applyUiState(
            CallUiState(
                callId = callId,
                channelName = channelName,
                peerUserId = callerId,
                peerName = callerName.ifBlank { "\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0439 \u0432\u044b\u0437\u043e\u0432" },
                direction = CallDirection.INCOMING,
                status = CallStatus.RINGING,
                isMicEnabled = true,
                isAudioProcessingEnabled = _uiState.value.isAudioProcessingEnabled,
                hasHearingProfile = _uiState.value.hasHearingProfile,
                error = null
            )
        )
        observeCall(callId)
    }

    override fun toggleMic() {
        val newMicState = !_uiState.value.isMicEnabled
        agoraCallManager.setMicEnabled(newMicState)
        applyUiState(_uiState.value.copy(isMicEnabled = newMicState))
    }

    override fun toggleAudioProcessing() {
        if (!_uiState.value.hasHearingProfile) {
            agoraCallManager.setAudioProcessingEnabled(false)
            applyUiState(_uiState.value.copy(isAudioProcessingEnabled = false))
            return
        }

        val enabled = !_uiState.value.isAudioProcessingEnabled
        agoraCallManager.setAudioProcessingEnabled(enabled)
        applyUiState(_uiState.value.copy(isAudioProcessingEnabled = enabled))
    }

    override fun hangUp() {
        val callId = _uiState.value.callId

        if (!callId.isNullOrBlank()) {
            suppressedCallIds.add(callId)
        }

        clearIncomingCallAlert()
        agoraCallManager.stopTranscription()
        agoraCallManager.hangUp()
        joinedCallId = null
        observeCallJob?.cancel()
        observeCallJob = null

        if (!callId.isNullOrBlank()) {
            scope.launch {
                signalingRepository.endCall(callId)
            }
        }

        markCallAsEnded(callId)
    }

    override fun rejectIncomingCall(callId: String) {
        if (callId.isBlank()) return

        suppressedCallIds.add(callId)
        clearIncomingCallAlert()

        if (_uiState.value.callId == callId) {
            markCallAsEnded(callId)
        }

        scope.launch {
            runCatching {
                signalingRepository.updateStatus(callId, "rejected")
            }.onFailure { error ->
                Log.w(TAG, "Failed to reject incoming call $callId", error)
            }
        }
    }

    override fun startIncomingObserver() {
        val currentUserId = authSessionProvider.currentUserId() ?: return

        observeIncomingJob?.cancel()
        observeIncomingJob = scope.launch {
            signalingRepository.observeIncomingCalls(currentUserId)
                .catch { error ->
                    Log.w(TAG, "Incoming calls observer stopped", error)
                    clearIncomingCallAlert()
                    applyUiState(CallUiState(hasHearingProfile = _uiState.value.hasHearingProfile))
                }
                .collectLatest { calls ->
                refreshHearingProfileAvailability()
                val incoming = calls.firstOrNull { !suppressedCallIds.contains(it.callId) }

                if (incoming == null) {
                    if (
                        _uiState.value.direction == CallDirection.INCOMING &&
                        _uiState.value.status == CallStatus.RINGING
                    ) {
                        markCallAsEnded(_uiState.value.callId)
                    } else {
                        clearIncomingCallAlert()
                    }
                    return@collectLatest
                }

                val displayName = resolveIncomingCallerName(
                    ownerUserId = currentUserId,
                    session = incoming
                )

                if (_uiState.value.callId == incoming.callId && _uiState.value.status != CallStatus.ENDED) {
                    if (_uiState.value.peerName != displayName) {
                        applyUiState(_uiState.value.copy(peerName = displayName))
                    } else {
                        syncIncomingCallAlert()
                    }
                    return@collectLatest
                }

                val processingEnabled = resetAudioProcessingForCurrentUser()

                applyUiState(
                    CallUiState(
                        callId = incoming.callId,
                        channelName = incoming.channelName,
                        peerUserId = incoming.callerUserId,
                        peerName = displayName,
                        direction = CallDirection.INCOMING,
                        status = CallStatus.RINGING,
                        isMicEnabled = true,
                        isAudioProcessingEnabled = processingEnabled,
                        hasHearingProfile = _uiState.value.hasHearingProfile,
                        error = null
                    )
                )
                }
        }
    }

    private fun observeCall(callId: String) {
        observeCallJob?.cancel()
        observeCallJob = scope.launch {
            signalingRepository.observeSession(callId)
                .catch { error ->
                    Log.w(TAG, "Call session observer stopped for callId=$callId", error)
                    if (_uiState.value.callId == callId) {
                        markCallAsEnded(callId)
                    }
                }
                .collectLatest { session ->
                    handleSessionUpdate(session)
                }
        }
    }

    private suspend fun handleSessionUpdate(session: SignalingSession?) {
        if (session == null) {
            applyUiState(
                _uiState.value.copy(
                    status = CallStatus.ERROR,
                    error = "\u0421\u0435\u0441\u0441\u0438\u044f \u0437\u0432\u043e\u043d\u043a\u0430 \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d\u0430"
                )
            )
            return
        }

        if (suppressedCallIds.contains(session.callId)) {
            if (
                session.status.equals("ended", ignoreCase = true) ||
                session.status.equals("rejected", ignoreCase = true) ||
                session.status.equals("error", ignoreCase = true)
            ) {
                markCallAsEnded(session.callId)
            }
            return
        }

        val mappedStatus = when (session.status.lowercase()) {
            "ringing" -> CallStatus.RINGING
            "accepted" -> CallStatus.CONNECTING
            "connecting" -> CallStatus.CONNECTING
            "connected" -> CallStatus.CONNECTED
            "ended" -> CallStatus.ENDED
            "rejected" -> CallStatus.ENDED
            "error" -> CallStatus.ERROR
            else -> _uiState.value.status
        }

        applyUiState(
            _uiState.value.copy(
                callId = session.callId,
                channelName = session.channelName,
                status = mappedStatus
            )
        )

        val currentUserId = authSessionProvider.currentUserId()
        if (!currentUserId.isNullOrBlank()) {
            if (
                session.status.equals("accepted", ignoreCase = true) ||
                session.status.equals("connecting", ignoreCase = true) ||
                session.status.equals("connected", ignoreCase = true)
            ) {
                joinAgoraIfNeeded(session, currentUserId)
            }
        }

        if (
            session.status.equals("ended", ignoreCase = true) ||
            session.status.equals("rejected", ignoreCase = true)
        ) {
            clearIncomingCallAlert()
            agoraCallManager.stopTranscription()
            agoraCallManager.hangUp()
            joinedCallId = null
            observeCallJob?.cancel()
            observeCallJob = null
            if (_uiState.value.callId == session.callId) {
                markCallAsEnded(session.callId)
            }
        }
    }

    private suspend fun joinAgoraIfNeeded(session: SignalingSession, currentUserId: String) {
        if (joinedCallId == session.callId) return
        if (suppressedCallIds.contains(session.callId)) return

        if (session.channelName.isBlank()) {
            applyUiState(
                _uiState.value.copy(
                    status = CallStatus.ERROR,
                    error = "\u041f\u0443\u0441\u0442\u043e\u0439 channelName"
                )
            )
            return
        }

        val resolvedUid = resolveAgoraUid(currentUserId)

        try {
            Log.d(
                "AGORA_DEBUG",
                "joinAgoraIfNeeded callId=${session.callId} channel=${session.channelName} uid=$resolvedUid tokenEmpty=${session.agoraToken.isNullOrBlank()}"
            )
            agoraCallManager.joinCall(
                channelName = session.channelName,
                token = session.agoraToken,
                uid = resolvedUid
            )
            joinedCallId = session.callId
        } catch (e: Exception) {
            applyUiState(
                _uiState.value.copy(
                    status = CallStatus.ERROR,
                    error = e.message ?: "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u043f\u043e\u0434\u043a\u043b\u044e\u0447\u0438\u0442\u044c\u0441\u044f \u043a \u043a\u0430\u043d\u0430\u043b\u0443"
                )
            )
        }
    }

    private suspend fun resolveIncomingCallerName(
        ownerUserId: String,
        session: SignalingSession
    ): String {
        val localContactName = contactsRepository
            .getByUserId(ownerUserId, session.callerUserId)
            ?.name
            .orEmpty()
            .trim()

        if (localContactName.isNotEmpty()) {
            return localContactName
        }

        val remoteCallerName = session.callerName.trim()
        return if (remoteCallerName.isNotEmpty()) remoteCallerName else "\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0439 \u0432\u044b\u0437\u043e\u0432"
    }

    private suspend fun loadHasHearingProfile(userId: Long?): Boolean {
        if (userId == null) {
            return false
        }

        return runCatching {
            hearingProfileRepository.getProfile(userId).isNotEmpty()
        }.getOrDefault(false)
    }

    private suspend fun refreshHearingProfileAvailability(): Boolean {
        val userId = sessionRepository.currentUserId.first()
        val hasHearingProfile = loadHasHearingProfile(userId)

        if (!hasHearingProfile && agoraCallManager.isAudioProcessingEnabled.value) {
            agoraCallManager.setAudioProcessingEnabled(false)
        }

        applyUiState(
            _uiState.value.copy(
                hasHearingProfile = hasHearingProfile,
                isAudioProcessingEnabled = if (hasHearingProfile) {
                    _uiState.value.isAudioProcessingEnabled
                } else {
                    false
                }
            )
        )

        return hasHearingProfile
    }

    private fun applyUiState(newState: CallUiState) {
        _uiState.value = newState
        syncIncomingCallAlert(newState)
    }

    private fun syncIncomingCallAlert(state: CallUiState = _uiState.value) {
        val incomingCallId = state.callId
        val shouldAlert = !incomingCallId.isNullOrBlank() &&
            state.direction == CallDirection.INCOMING &&
            state.status == CallStatus.RINGING

        if (!shouldAlert) {
            clearIncomingCallAlert()
            return
        }

        val showNotification = !appVisibilityTracker.isAppInForeground.value
        if (
            activeIncomingAlertCallId == incomingCallId &&
            activeIncomingAlertShowsNotification == showNotification
        ) {
            return
        }

        incomingCallNotifier.showIncomingCall(
            callId = incomingCallId,
            callerName = state.peerName,
            channelName = state.channelName,
            callerId = state.peerUserId.orEmpty(),
            showNotification = showNotification
        )
        activeIncomingAlertCallId = incomingCallId
        activeIncomingAlertShowsNotification = showNotification
    }

    private fun clearIncomingCallAlert() {
        if (activeIncomingAlertCallId == null && !activeIncomingAlertShowsNotification) {
            incomingCallNotifier.clearIncomingCall()
            return
        }

        incomingCallNotifier.clearIncomingCall()
        activeIncomingAlertCallId = null
        activeIncomingAlertShowsNotification = false
    }

    private fun resetAudioProcessingForCurrentUser(): Boolean {
        val enabled = _uiState.value.hasHearingProfile
        agoraCallManager.setAudioProcessingEnabled(enabled)
        return enabled
    }

    private fun buildChannelName(a: String, b: String): String {
        val sorted = listOf(a, b).sorted()
        return "call_${sorted[0]}_${sorted[1]}"
    }

    private fun resolveChannelName(a: String, b: String): String {
        val tempChannel = BuildConfig.AGORA_TEMP_CHANNEL.trim()
        return if (tempChannel.isNotEmpty()) tempChannel else buildChannelName(a, b)
    }

    private fun resolveAgoraUid(userId: String): Int {
        val tempChannel = BuildConfig.AGORA_TEMP_CHANNEL.trim()
        return if (tempChannel.isNotEmpty()) 0 else toAgoraUid(userId)
    }

    private fun markCallAsEnded(callId: String?) {
        val current = _uiState.value
        clearIncomingCallAlert()
        applyUiState(
            current.copy(
                callId = callId ?: current.callId,
                status = CallStatus.ENDED,
                error = null
            )
        )
    }

    private fun toAgoraUid(userId: String): Int {
        val hash = userId.hashCode()
        return if (hash == Int.MIN_VALUE) 0 else abs(hash)
    }

    override fun clearForLogout() {
        observeIncomingJob?.cancel()
        observeIncomingJob = null
        observeCallJob?.cancel()
        observeCallJob = null
        clearIncomingCallAlert()
        agoraCallManager.stopTranscription()
        agoraCallManager.hangUp()
        agoraCallManager.setAudioProcessingEnabled(false)
        joinedCallId = null
        suppressedCallIds.clear()
        applyUiState(CallUiState())
    }

    private suspend fun awaitSession(callId: String): SignalingSession? {
        return withTimeoutOrNull(5_000L) {
            signalingRepository.observeSession(callId)
                .filterNotNull()
                .first()
        }
    }

    private companion object {
        const val TAG = "AppAwareCallCoordinator"
    }
}
