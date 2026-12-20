package com.example.desktalkie.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.linphone.core.RegistrationState

@Composable
fun StatusChip(state: RegistrationState, modifier: Modifier = Modifier) {
    val (label, color) = when (state) {
        RegistrationState.Ok -> "Registered" to Color(0xFF2E7D32)
        RegistrationState.Progress,
        RegistrationState.Refreshing -> "Registering" to Color(0xFFF9A825)
        RegistrationState.Failed -> "Registration failed" to Color(0xFFC62828)
        RegistrationState.Cleared -> "Cleared" to Color(0xFF616161)
        else -> "Not registered" to Color(0xFF616161)
    }
    Surface(
        color = color,
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
