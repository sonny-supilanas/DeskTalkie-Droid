package com.example.desktalkie.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.desktalkie.sip.SipAccount
import com.example.desktalkie.sip.SipTransport
import com.example.desktalkie.ui.components.StatusChip
import org.linphone.core.RegistrationState

@Composable
fun SettingsScreen(
    account: SipAccount,
    registrationState: RegistrationState,
    onSave: (SipAccount) -> Unit,
    onRegister: () -> Unit,
    onUnregister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var host by remember(account.host) { mutableStateOf(account.host) }
    var port by remember(account.port) { mutableStateOf(account.port.toString()) }
    var localPort by remember(account.localPort) { mutableStateOf(account.localPort.toString()) }
    var username by remember(account.username) { mutableStateOf(account.username) }
    var secret by remember(account.secret) { mutableStateOf(account.secret) }
    var displayName by remember(account.displayName) { mutableStateOf(account.displayName) }
    var transport by remember(account.transport) { mutableStateOf(account.transport) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "SIP account", style = MaterialTheme.typography.titleLarge)
        StatusChip(state = registrationState)

        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Server") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = port,
            onValueChange = { port = it.filter(Char::isDigit) },
            label = { Text("Port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = localPort,
            onValueChange = { localPort = it.filter(Char::isDigit) },
            label = { Text("Local port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SipTransport.entries.forEach { option ->
                if (transport == option) {
                    Button(onClick = { transport = option }) { Text(option.name) }
                } else {
                    OutlinedButton(onClick = { transport = option }) { Text(option.name) }
                }
            }
        }
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = secret,
            onValueChange = { secret = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Display name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        val edited = SipAccount(
            host = host.trim(),
            port = port.toIntOrNull() ?: SipAccount().port,
            localPort = localPort.toIntOrNull() ?: SipAccount().localPort,
            transport = transport,
            username = username.trim(),
            secret = secret,
            displayName = displayName.trim(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onSave(edited) }) { Text("Save") }
            Button(
                onClick = {
                    onSave(edited)
                    onRegister()
                },
            ) { Text("Register") }
            OutlinedButton(onClick = onUnregister) { Text("Unregister") }
        }
    }
}
