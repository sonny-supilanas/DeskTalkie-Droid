package com.example.desktalkie.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.desktalkie.ui.CallStatus
import com.example.desktalkie.ui.SipViewModel
import com.example.desktalkie.ui.screens.AddContactScreen
import com.example.desktalkie.ui.screens.ContactsScreen
import com.example.desktalkie.ui.screens.DialerScreen
import com.example.desktalkie.ui.screens.InCallScreen
import com.example.desktalkie.ui.screens.IncomingScreen
import com.example.desktalkie.ui.screens.SettingsScreen

private object Routes {
    const val DIALER = "dialer"
    const val SETTINGS = "settings"
    const val CONTACTS = "contacts"
    const val ADD_CONTACT = "add_contact"
    const val IN_CALL = "in_call"
    const val INCOMING = "incoming"
}

@Composable
fun AppNavHost(viewModel: SipViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.callStatus) {
        val route = navController.currentBackStackEntry?.destination?.route
        when (state.callStatus) {
            CallStatus.Incoming -> {
                if (route != Routes.INCOMING) {
                    navController.navigate(Routes.INCOMING) { launchSingleTop = true }
                }
            }
            CallStatus.Outgoing, CallStatus.Connected, CallStatus.Paused -> {
                if (route != Routes.IN_CALL) {
                    navController.navigate(Routes.IN_CALL) { launchSingleTop = true }
                }
            }
            CallStatus.Idle, CallStatus.Ended -> {
                if (route == Routes.IN_CALL || route == Routes.INCOMING) {
                    navController.popBackStack(Routes.DIALER, inclusive = false)
                }
            }
        }
    }

    NavHost(navController = navController, startDestination = Routes.DIALER) {
        composable(Routes.DIALER) {
            DialerScreen(
                registrationState = state.registrationState,
                onCall = viewModel::placeCall,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenContacts = { navController.navigate(Routes.CONTACTS) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                account = state.account,
                registrationState = state.registrationState,
                onSave = viewModel::saveAccount,
                onRegister = viewModel::register,
                onUnregister = viewModel::unregister,
            )
        }
        composable(Routes.CONTACTS) {
            ContactsScreen(
                contacts = state.contacts,
                onDial = { uri ->
                    viewModel.placeCall(uri)
                    navController.popBackStack(Routes.DIALER, inclusive = false)
                },
                onDelete = viewModel::deleteContact,
                onAdd = { navController.navigate(Routes.ADD_CONTACT) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.ADD_CONTACT) {
            AddContactScreen(
                onSave = { name, uri ->
                    viewModel.addContact(name, uri)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.IN_CALL) {
            InCallScreen(
                remoteIdentity = state.remoteIdentity,
                status = state.callStatus,
                durationSeconds = state.callDurationSeconds,
                isMuted = state.isMuted,
                isSpeakerOn = state.isSpeakerOn,
                isOnHold = state.isOnHold,
                onToggleMute = viewModel::toggleMute,
                onToggleSpeaker = viewModel::toggleSpeaker,
                onToggleHold = viewModel::toggleHold,
                onSendDtmf = viewModel::sendDtmf,
                onHangUp = viewModel::hangUp,
            )
        }
        composable(Routes.INCOMING) {
            IncomingScreen(
                remoteIdentity = state.remoteIdentity,
                onAccept = viewModel::acceptCall,
                onDecline = viewModel::hangUp,
            )
        }
    }
}
