package com.example.desktalkie.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.desktalkie.ui.CallStatus
import com.example.desktalkie.ui.components.DialPad

@Composable
fun InCallScreen(
    remoteIdentity: String,
    status: CallStatus,
    durationSeconds: Long,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onSendDtmf: (Char) -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDtmf by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = remoteIdentity.ifBlank { "Unknown" },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(text = status.label(), style = MaterialTheme.typography.bodyLarge)
        if (status == CallStatus.Connected) {
            Text(text = formatDuration(durationSeconds), style = MaterialTheme.typography.headlineMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggleMute) { Text(if (isMuted) "Unmute" else "Mute") }
            Button(onClick = onToggleSpeaker) { Text(if (isSpeakerOn) "Earpiece" else "Speaker") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggleHold) { Text(if (isOnHold) "Resume" else "Hold") }
            Button(onClick = { showDtmf = !showDtmf }) { Text("Keypad") }
        }
        if (showDtmf) {
            DialPad(onDigit = onSendDtmf, modifier = Modifier.fillMaxWidth())
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = onHangUp,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) { Text("Hang up") }
    }
}

private fun CallStatus.label(): String = when (this) {
    CallStatus.Outgoing -> "Calling..."
    CallStatus.Incoming -> "Incoming call"
    CallStatus.Connected -> "Connected"
    CallStatus.Paused -> "On hold"
    CallStatus.Ended -> "Call ended"
    CallStatus.Idle -> ""
}

private fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return "%02d:%02d".format(minutes, remaining)
}
