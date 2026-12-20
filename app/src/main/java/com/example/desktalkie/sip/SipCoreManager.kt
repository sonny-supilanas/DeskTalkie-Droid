package com.example.desktalkie.sip

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.linphone.core.Account
import org.linphone.core.AudioDevice
import org.linphone.core.Call
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.LogLevel
import org.linphone.core.LoggingService
import org.linphone.core.LoggingServiceListenerStub
import org.linphone.core.MediaEncryption
import org.linphone.core.RegistrationState
import org.linphone.core.TransportType

class SipCoreManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private var core: Core? = null
    private var account: Account? = null

    private val _registrationState = MutableStateFlow(RegistrationState.None)
    val registrationState: StateFlow<RegistrationState> = _registrationState

    private val _events = MutableSharedFlow<SipEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<SipEvent> = _events

    private val logListener = object : LoggingServiceListenerStub() {
        override fun onLogMessageWritten(
            loggingService: LoggingService,
            domain: String,
            level: LogLevel,
            message: String,
        ) {
            Log.d(TAG, "SIPLOG[$domain][$level] $message")
        }
    }

    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core,
            account: Account,
            state: RegistrationState,
            message: String,
        ) {
            Log.d(TAG, "Registration state=$state message=$message")
            _registrationState.value = state
            _events.tryEmit(SipEvent.RegistrationChanged(state, message))
        }

        override fun onCallStateChanged(
            core: Core,
            call: Call,
            state: Call.State,
            message: String,
        ) {
            Log.d(TAG, "Call state=$state message=$message remote=${call.remoteAddress?.asStringUriOnly()}")
            if (state == Call.State.StreamsRunning) {
                core.setMicEnabled(true)
                val mic = core.audioDevices.firstOrNull { it.type == AudioDevice.Type.Microphone }
                if (mic != null) core.inputAudioDevice = mic
                Log.d(
                    TAG,
                    "StreamsRunning audio: rtpPort=${core.audioPort} input=${core.inputAudioDevice?.deviceName} output=${core.outputAudioDevice?.deviceName} micMuted=${call.microphoneMuted}",
                )
            }
            if (state == Call.State.End || state == Call.State.Error || state == Call.State.Released) {
                val info = call.errorInfo
                Log.d(
                    TAG,
                    "Call ended reason=${info?.reason} phrase=${info?.phrase} protocol=${info?.protocol} code=${info?.protocolCode}",
                )
            }
            _events.tryEmit(SipEvent.CallStateChanged(call, state, message))
        }
    }

    fun start(cfg: SipAccount?) {
        if (core != null) return
        configureLogging()
        val c = Factory.instance().createCore(null, null, appContext)
        c.mediaEncryption = MediaEncryption.None
        c.isEchoCancellationEnabled = true
        val transports = c.transports
        val localPort = cfg?.localPort ?: DEFAULT_SIP_PORT
        transports.udpPort = localPort
        transports.tcpPort = localPort
        c.transports = transports
        c.audioPort = AUDIO_RTP_PORT
        configureAudioCodecs(c)
        c.setMicEnabled(true)
        c.addListener(listener)
        core = c
        if (cfg != null) {
            registerAccount(c, cfg)
        }
        Log.d(
            TAG,
            "Core starting account=${account != null} defaultAccount=${c.defaultAccount != null} authInfos=${c.authInfoList.size}",
        )
        c.start()
    }

    fun ensureStarted(cfg: SipAccount? = null) {
        if (core == null) start(cfg)
    }

    fun stop() {
        val c = core ?: return
        Log.d(TAG, "Stopping core account=${account != null}")
        c.removeListener(listener)
        c.stop()
        core = null
        account = null
        _registrationState.value = RegistrationState.None
    }

    fun refreshRegistration() {
        core?.refreshRegisters()
    }

    fun call(uri: String): Call? {
        val c = core ?: run {
            Log.d(TAG, "Call aborted: core is null")
            return null
        }
        val address = Factory.instance().createAddress(uri) ?: run {
            Log.d(TAG, "Call aborted: cannot parse address '$uri'")
            return null
        }
        val params = c.createCallParams(null) ?: return null
        params.mediaEncryption = MediaEncryption.None
        Log.d(
            TAG,
            "Dialing target=${address.asStringUriOnly()} account=${account != null} defaultAccount=${c.defaultAccount != null}",
        )
        return c.inviteAddressWithParams(address, params)
    }

    private fun configureAudioCodecs(c: Core) {
        val keep = setOf("pcmu", "pcma", "telephone-event")
        for (pt in c.audioPayloadTypes) {
            val mime = pt.mimeType?.lowercase() ?: ""
            pt.enable(mime in keep)
        }
        Log.d(TAG, "Audio codecs configured: ${c.audioPayloadTypes.map { "${it.mimeType}=${it.enabled()}" }}")
    }

    private fun registerAccount(c: Core, cfg: SipAccount) {
        val factory = Factory.instance()
        val server = factory.createAddress("sip:${cfg.host}:${cfg.port}")
        server?.transport = cfg.transport.toCore()
        val params = c.createAccountParams()
        params.identityAddress = factory.createAddress("sip:${cfg.username}@${cfg.host}")
        params.serverAddress = server
        params.isRegisterEnabled = true
        val acc = c.createAccount(params)
        c.addAccount(acc)
        c.defaultAccount = acc
        Log.d(
            TAG,
            "Account set identity=${params.identityAddress?.asStringUriOnly()} server=${server?.asStringUriOnly()} transport=${cfg.transport} registerEnabled=${params.isRegisterEnabled} secretProvided=${cfg.secret.isNotEmpty()}",
        )
        if (cfg.secret.isNotEmpty()) {
            c.addAuthInfo(factory.createAuthInfo(cfg.username, null, cfg.secret, null, null, null))
            Log.d(TAG, "AuthInfo added username=${cfg.username} realm=<any> domain=<any>")
        } else {
            Log.d(TAG, "No AuthInfo added: secret is empty")
        }
        account = acc
    }

    private fun configureLogging() {
        val logging = Factory.instance().loggingService ?: return
        logging.addListener(logListener)
        val debuggable =
            (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (debuggable) {
            logging.setLogLevel(LogLevel.Debug)
            Log.d(TAG, "liblinphone logging enabled at Debug")
        } else {
            logging.setLogLevel(LogLevel.Error)
            logging.setStackTraceDumpsEnabled(false)
        }
    }

    val currentCall: Call?
        get() = core?.currentCall

    fun acceptCall() {
        core?.currentCall?.accept()
    }

    fun hangUp() {
        core?.currentCall?.terminate()
    }

    fun setMuted(muted: Boolean) {
        core?.currentCall?.microphoneMuted = muted
    }

    val isMuted: Boolean
        get() = core?.currentCall?.microphoneMuted ?: false

    fun toggleHold(): Boolean {
        val call = core?.currentCall ?: return false
        return when (call.state) {
            Call.State.Paused, Call.State.Pausing -> {
                call.resume()
                false
            }
            else -> {
                call.pause()
                true
            }
        }
    }

    fun sendDtmf(digit: Char) {
        core?.currentCall?.sendDtmf(digit)
    }

    val outputIsSpeaker: Boolean
        get() = core?.outputAudioDevice?.type == AudioDevice.Type.Speaker

    fun setSpeaker(on: Boolean) {
        val c = core ?: return
        val target = c.audioDevices.firstOrNull { device ->
            if (on) device.type == AudioDevice.Type.Speaker
            else device.type == AudioDevice.Type.Earpiece
        } ?: return
        c.outputAudioDevice = target
    }

    private fun SipTransport.toCore(): TransportType = when (this) {
        SipTransport.UDP -> TransportType.Udp
        SipTransport.TCP -> TransportType.Tcp
    }

    companion object {
        const val DEFAULT_SIP_PORT = 5060
        const val AUDIO_RTP_PORT = 7078
        private const val TAG = "DeskTalkieSip"
    }
}
