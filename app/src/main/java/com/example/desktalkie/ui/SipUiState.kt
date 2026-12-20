package com.example.desktalkie.ui

import com.example.desktalkie.data.Contact
import com.example.desktalkie.sip.SipAccount
import org.linphone.core.RegistrationState

enum class CallStatus {
    Idle,
    Outgoing,
    Incoming,
    Connected,
    Paused,
    Ended,
}

data class SipUiState(
    val account: SipAccount = SipAccount(),
    val registrationState: RegistrationState = RegistrationState.None,
    val registrationMessage: String = "",
    val callStatus: CallStatus = CallStatus.Idle,
    val remoteIdentity: String = "",
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val callDurationSeconds: Long = 0L,
    val contacts: List<Contact> = emptyList(),
)
