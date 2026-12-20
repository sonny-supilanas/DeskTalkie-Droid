package com.example.desktalkie.sip

enum class SipTransport {
    UDP,
    TCP,
}

data class SipAccount(
    val host: String = "192.168.1.100",
    val port: Int = 5060,
    val localPort: Int = 5060,
    val transport: SipTransport = SipTransport.UDP,
    val username: String = "1001",
    val secret: String = "",
    val displayName: String = "DeskTalkie",
)
