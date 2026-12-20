package com.example.desktalkie.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.desktalkie.data.Contact
import com.example.desktalkie.data.ContactsRepository
import com.example.desktalkie.data.SipPreferences
import com.example.desktalkie.service.SipForegroundService
import com.example.desktalkie.sip.SipAccount
import com.example.desktalkie.sip.SipEvent
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.linphone.core.Call
import org.linphone.core.RegistrationState

class SipViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SipPreferences(application)
    private val contactsRepository = ContactsRepository(application)

    private val _uiState = MutableStateFlow(
        SipUiState(
            account = preferences.loadAccount(),
        ),
    )
    val uiState: StateFlow<SipUiState> = _uiState.asStateFlow()

    private var durationJob: Job? = null
    private var routeSynced = false

    init {
        viewModelScope.launch {
            SipForegroundService.manager.collectLatest { manager ->
                if (manager == null) return@collectLatest
                coroutineScope {
                    launch {
                        manager.events.collect { event -> handleEvent(event) }
                    }
                    launch {
                        manager.registrationState.collect { state ->
                            _uiState.update { it.copy(registrationState = state) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            contactsRepository.contacts.collect { list ->
                _uiState.update { it.copy(contacts = list) }
            }
        }
    }

    fun saveAccount(account: SipAccount) {
        preferences.saveAccount(account)
        _uiState.update { it.copy(account = account) }
    }

    fun register() {
        val account = _uiState.value.account
        preferences.saveAccount(account)
        SipForegroundService.start(getApplication())
        viewModelScope.launch {
            val manager = SipForegroundService.manager.filterNotNull().first()
            manager.stop()
            manager.start(account)
        }
    }

    fun unregister() {
        SipForegroundService.manager.value?.stop()
        SipForegroundService.stop(getApplication())
        _uiState.update {
            it.copy(registrationState = RegistrationState.None, registrationMessage = "")
        }
    }

    fun placeCall(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val raw = if (trimmed.startsWith("sip:", ignoreCase = true)) trimmed.substring(4) else trimmed
        val uri = if (raw.contains('@')) "sip:$raw" else "sip:$raw@${_uiState.value.account.host}"
        SipForegroundService.start(getApplication())
        viewModelScope.launch {
            val manager = SipForegroundService.manager.filterNotNull().first()
            manager.ensureStarted(_uiState.value.account)
            manager.call(uri)
        }
    }

    fun acceptCall() {
        SipForegroundService.manager.value?.acceptCall()
    }

    fun hangUp() {
        SipForegroundService.manager.value?.hangUp()
    }

    fun setMuted(muted: Boolean) {
        SipForegroundService.manager.value?.setMuted(muted)
        _uiState.update { it.copy(isMuted = muted) }
    }

    fun toggleMute() {
        setMuted(!_uiState.value.isMuted)
    }

    fun toggleSpeaker() {
        val manager = SipForegroundService.manager.value ?: return
        val on = !_uiState.value.isSpeakerOn
        manager.setSpeaker(on)
        _uiState.update { it.copy(isSpeakerOn = on) }
    }

    fun toggleHold() {
        val onHold = SipForegroundService.manager.value?.toggleHold() ?: return
        _uiState.update { it.copy(isOnHold = onHold) }
    }

    fun sendDtmf(digit: Char) {
        SipForegroundService.manager.value?.sendDtmf(digit)
    }

    fun addContact(name: String, sipUri: String) {
        if (name.isBlank() || sipUri.isBlank()) return
        contactsRepository.add(
            Contact(id = UUID.randomUUID().toString(), name = name.trim(), sipUri = sipUri.trim()),
        )
    }

    fun deleteContact(contact: Contact) {
        contactsRepository.remove(contact)
    }

    private fun handleEvent(event: SipEvent) {
        when (event) {
            is SipEvent.RegistrationChanged -> _uiState.update {
                it.copy(
                    registrationState = event.state,
                    registrationMessage = event.message,
                )
            }
            is SipEvent.CallStateChanged -> handleCallState(event.call)
        }
    }

    private fun handleCallState(call: Call) {
        val status = call.state.toStatus()
        val address = call.remoteAddress
        val remote = address?.displayName?.takeIf { it.isNotBlank() }
            ?: address?.username?.takeIf { it.isNotBlank() }
            ?: address?.domain.orEmpty()
        _uiState.update {
            it.copy(
                callStatus = status,
                remoteIdentity = remote.ifBlank { it.remoteIdentity },
                isMuted = call.microphoneMuted,
                isOnHold = status == CallStatus.Paused,
            )
        }
        when (status) {
            CallStatus.Connected -> {
                startTimer()
                if (!routeSynced) {
                    routeSynced = true
                    val on = SipForegroundService.manager.value?.outputIsSpeaker == true
                    _uiState.update { it.copy(isSpeakerOn = on) }
                }
            }
            CallStatus.Ended -> {
                stopTimer()
                routeSynced = false
                _uiState.update {
                    it.copy(
                        callStatus = CallStatus.Idle,
                        callDurationSeconds = 0L,
                        isMuted = false,
                        isOnHold = false,
                    )
                }
            }
            else -> Unit
        }
    }

    private fun startTimer() {
        if (durationJob?.isActive == true) return
        durationJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(callDurationSeconds = it.callDurationSeconds + 1) }
            }
        }
    }

    private fun stopTimer() {
        durationJob?.cancel()
        durationJob = null
    }

    private fun Call.State.toStatus(): CallStatus = when (this) {
        Call.State.IncomingReceived,
        Call.State.IncomingEarlyMedia,
        Call.State.PushIncomingReceived -> CallStatus.Incoming
        Call.State.OutgoingInit,
        Call.State.OutgoingProgress,
        Call.State.OutgoingRinging,
        Call.State.OutgoingEarlyMedia -> CallStatus.Outgoing
        Call.State.Connected,
        Call.State.StreamsRunning -> CallStatus.Connected
        Call.State.Pausing,
        Call.State.Paused,
        Call.State.PausedByRemote -> CallStatus.Paused
        Call.State.End,
        Call.State.Error,
        Call.State.Released -> CallStatus.Ended
        else -> CallStatus.Idle
    }
}
