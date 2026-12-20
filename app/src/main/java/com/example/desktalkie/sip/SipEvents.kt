package com.example.desktalkie.sip

import org.linphone.core.Call
import org.linphone.core.RegistrationState

sealed interface SipEvent {
    data class RegistrationChanged(
        val state: RegistrationState,
        val message: String,
    ) : SipEvent

    data class CallStateChanged(
        val call: Call,
        val state: Call.State,
        val message: String,
    ) : SipEvent
}
