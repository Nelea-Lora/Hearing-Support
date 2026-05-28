package com.example.hearingsupport.data.remote

import android.util.Log
import com.example.hearingsupport.BuildConfig
import com.example.hearingsupport.domain.call.AgoraCallManager
import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.repository.CallSignalingRepository
import com.example.hearingsupport.domain.repository.ContactsRepository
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Singleton
class ReliableCallCoordinator @Inject constructor(
    private val signalingRepository: CallSignalingRepository,
    private val agoraCallManager: AgoraCallManager,
    private val authSessionProvider: AuthSessionProvider,
    private val contactsRepository: ContactsRepository
) : CallCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(CallUiState())
    override val uiState: StateFlow<CallUiState> = _uiState.asStateFlow()

    private var observeCallJob: Job? = null
    private var observeIncomingJob: Job? = null
    private var observeAgoraJob: Job? = null
    private var joinedCallId: String? = null
    private val suppressedCallIds = ConcurrentHashMap.newKeySet<String>()

    init {
        observeAgoraJob = scope.launch {
            agoraCallManager.connectionState.collectLatest { state ->
                val current = _uiState.value
                _uiState.value = current.copy(status = state)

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
            agoraCallManager.transcriptionText.collectLatest { text ->
                _uiState.value = _uiState.value.copy(transcriptionText = text)
            }
        }

        scope.launch {
            agoraCallManager.isTranscriptionActive.collectLatest { active ->
                _uiState.value = _uiState.value.copy(isTranscriptionActive = active)
            }
        }

        scope.launch {
            agoraCallManager.transcriptionError.collectLatest { error ->
                _uiState.value = _uiState.value.copy(transcriptionError = error)
            }
        }

        scope.launch {
            agoraCallManager.isAudioProcessingEnabled.collectLatest { enabled ->
                _uiState.value = _uiState.value.copy(isAudioProcessingEnabled = enabled)
            }
        }
    }

    override suspend fun startOutgoingCall(calleeUserId: String, calleeName: String) {
        val callerUserId = authSessionProvider.currentUserId()
        val callerName = authSessionProvider.currentDisplayName().orEmpty()

        if (callerUserId.isNullOrBlank()) {
            _uiState.value = CallUiState(
                status = CallStatus.ERROR,
                error = "Пользователь не авторизован"
            )
            return
        }

        if (calleeUserId.isBlank()) {
            _uiState.value = CallUiState(
                status = CallStatus.ERROR,
                error = "У контакта нет userId"
            )
            return
        }

        val channelName = resolveChannelName(callerUserId, calleeUserId)

        val callId = signalingRepository.createOutgoingCall(
            callerUserId = callerUserId,
            calleeUserId = calleeUserId,
            callerName = callerName,
            channelName = channelName,
            agoraToken = BuildConfig.AGORA_TEMP_TOKEN
        )

        joinedCallId = null

        _uiState.value = CallUiState(
            callId = callId,
            channelName = channelName,
            peerUserId = calleeUserId,
            peerName = calleeName,
            direction = CallDirection.OUTGOING,
            status = CallStatus.RINGING,
            isMicEnabled = true,
            error = null
        )

        observeCall(callId)
    }

    override suspend fun acceptIncomingCall(
        callId: String,
        peerUserId: String,
        peerName: String,
        offerSdp: String
    ) {
        if (suppressedCallIds.contains(callId)) {
            markCallAsEnded(callId)
            return
        }

        val currentUserId = authSessionProvider.currentUserId()
        if (currentUserId.isNullOrBlank()) {
            _uiState.value = CallUiState(
                status = CallStatus.ERROR,
                error = "Пользователь не авторизован"
            )
            return
        }

        val session = signalingRepository.observeSession(callId).first()
        if (session == null) {
            _uiState.value = CallUiState(
                status = CallStatus.ERROR,
                error = "Сессия звонка не найдена"
            )
            return
        }

        if (!session.status.equals("ringing", ignoreCase = true)) {
            suppressedCallIds.add(callId)
            markCallAsEnded(callId)
            return
        }

        _uiState.value = CallUiState(
            callId = callId,
            channelName = session.channelName,
            peerUserId = peerUserId,
            peerName = peerName,
            direction = CallDirection.INCOMING,
            status = CallStatus.CONNECTING,
            isMicEnabled = true,
            error = null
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

        _uiState.value = CallUiState(
            callId = callId,
            channelName = channelName,
            peerUserId = callerId,
            peerName = callerName.ifBlank { "Incoming call" },
            direction = CallDirection.INCOMING,
            status = CallStatus.RINGING,
            isMicEnabled = true,
            error = null
        )
        observeCall(callId)
    }

    override fun toggleMic() {
        val newMicState = !_uiState.value.isMicEnabled
        agoraCallManager.setMicEnabled(newMicState)
        _uiState.value = _uiState.value.copy(isMicEnabled = newMicState)
    }

    override fun toggleAudioProcessing() {
        val enabled = !_uiState.value.isAudioProcessingEnabled
        agoraCallManager.setAudioProcessingEnabled(enabled)
        _uiState.value = _uiState.value.copy(isAudioProcessingEnabled = enabled)
    }

    override fun hangUp() {
        val callId = _uiState.value.callId

        if (!callId.isNullOrBlank()) {
            suppressedCallIds.add(callId)
        }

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
        if (_uiState.value.callId == callId) {
            markCallAsEnded(callId)
        }

        scope.launch {
            runCatching {
                signalingRepository.updateStatus(callId, "rejected")
            }.onFailure { error ->
                Log.w("ReliableCallCoordinator", "Failed to reject incoming call $callId", error)
            }
        }
    }

    override fun startIncomingObserver() {
        val currentUserId = authSessionProvider.currentUserId() ?: return

        observeIncomingJob?.cancel()
        observeIncomingJob = scope.launch {
            signalingRepository.observeIncomingCalls(currentUserId)
                .catch { error ->
                    Log.w("ReliableCallCoordinator", "Incoming calls observer stopped", error)
                    _uiState.value = CallUiState()
                }
                .collectLatest { calls ->
                val incoming = calls.firstOrNull { !suppressedCallIds.contains(it.callId) }

                if (incoming == null) {
                    if (
                        _uiState.value.direction == CallDirection.INCOMING &&
                        _uiState.value.status == CallStatus.RINGING
                    ) {
                        markCallAsEnded(_uiState.value.callId)
                    }
                    return@collectLatest
                }

                val displayName = resolveIncomingCallerName(
                    ownerUserId = currentUserId,
                    session = incoming
                )

                if (_uiState.value.callId == incoming.callId && _uiState.value.status != CallStatus.ENDED) {
                    if (_uiState.value.peerName != displayName) {
                        _uiState.value = _uiState.value.copy(peerName = displayName)
                    }
                    return@collectLatest
                }

                _uiState.value = CallUiState(
                    callId = incoming.callId,
                    channelName = incoming.channelName,
                    peerUserId = incoming.callerUserId,
                    peerName = displayName,
                    direction = CallDirection.INCOMING,
                    status = CallStatus.RINGING,
                    isMicEnabled = true,
                    error = null
                )
                }
        }
    }

    private fun observeCall(callId: String) {
        observeCallJob?.cancel()
        observeCallJob = scope.launch {
            signalingRepository.observeSession(callId)
                .catch { error ->
                    Log.w("ReliableCallCoordinator", "Call session observer stopped for callId=$callId", error)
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
            _uiState.value = _uiState.value.copy(
                status = CallStatus.ERROR,
                error = "Сессия звонка не найдена"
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

        _uiState.value = _uiState.value.copy(
            callId = session.callId,
            channelName = session.channelName,
            status = mappedStatus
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

        if (suppressedCallIds.contains(session.callId)) {
            return
        }

        if (session.channelName.isBlank()) {
            _uiState.value = _uiState.value.copy(
                status = CallStatus.ERROR,
                error = "Пустой channelName"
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
            _uiState.value = _uiState.value.copy(
                status = CallStatus.ERROR,
                error = e.message ?: "Не удалось подключиться к каналу"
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
        return if (remoteCallerName.isNotEmpty()) remoteCallerName else "Входящий вызов"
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
        _uiState.value = current.copy(
            callId = callId ?: current.callId,
            status = CallStatus.ENDED,
            error = null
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
        agoraCallManager.stopTranscription()
        agoraCallManager.hangUp()
        joinedCallId = null
        suppressedCallIds.clear()
        _uiState.value = CallUiState()
    }
}
