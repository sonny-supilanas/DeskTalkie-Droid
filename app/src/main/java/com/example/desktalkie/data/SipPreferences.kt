package com.example.desktalkie.data

import android.content.Context
import com.example.desktalkie.sip.SipAccount
import com.example.desktalkie.sip.SipTransport

class SipPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cipher = CredentialCipher()

    fun loadAccount(): SipAccount {
        val defaults = SipAccount()
        val transport = prefs.getString(KEY_TRANSPORT, null)
            ?.let { stored -> SipTransport.entries.firstOrNull { it.name == stored } }
            ?: defaults.transport
        val rawSecret = prefs.getString(KEY_SECRET, null).orEmpty()
        val secret = cipher.decrypt(rawSecret)
        if (rawSecret.isNotEmpty() && !cipher.isEncrypted(rawSecret)) {
            prefs.edit().putString(KEY_SECRET, cipher.encrypt(secret)).apply()
        }
        return SipAccount(
            host = prefs.getString(KEY_HOST, null) ?: defaults.host,
            port = prefs.getInt(KEY_PORT, defaults.port),
            localPort = prefs.getInt(KEY_LOCAL_PORT, defaults.localPort),
            transport = transport,
            username = prefs.getString(KEY_USERNAME, null) ?: defaults.username,
            secret = secret,
            displayName = prefs.getString(KEY_DISPLAY_NAME, null) ?: defaults.displayName,
        )
    }

    fun saveAccount(account: SipAccount) {
        prefs.edit()
            .putString(KEY_HOST, account.host)
            .putInt(KEY_PORT, account.port)
            .putInt(KEY_LOCAL_PORT, account.localPort)
            .putString(KEY_TRANSPORT, account.transport.name)
            .putString(KEY_USERNAME, account.username)
            .putString(KEY_SECRET, cipher.encrypt(account.secret))
            .putString(KEY_DISPLAY_NAME, account.displayName)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "sip_settings"
        const val KEY_HOST = "host"
        const val KEY_PORT = "port"
        const val KEY_LOCAL_PORT = "local_port"
        const val KEY_TRANSPORT = "transport"
        const val KEY_USERNAME = "username"
        const val KEY_SECRET = "secret"
        const val KEY_DISPLAY_NAME = "display_name"
    }
}
