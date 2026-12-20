package com.example.desktalkie

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.desktalkie.data.AppPreferences
import com.example.desktalkie.ui.SipViewModel
import com.example.desktalkie.ui.screens.EulaScreen
import com.example.desktalkie.ui.navigation.AppNavHost
import com.example.desktalkie.ui.theme.DeskTalkieTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeskTalkieTheme {
                val context = LocalContext.current
                val appPrefs = remember { AppPreferences(context) }
                var eulaAccepted by remember { mutableStateOf(appPrefs.isEulaAccepted()) }

                if (!eulaAccepted) {
                    EulaScreen(
                        onAccept = {
                            appPrefs.setEulaAccepted(true)
                            eulaAccepted = true
                        },
                        onDecline = { finish() },
                    )
                } else {
                    RequestPermissions()
                    val viewModel: SipViewModel = viewModel()
                    AppNavHost(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun RequestPermissions() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = {},
    )
    LaunchedEffect(Unit) {
        val missing = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isNotEmpty()) {
            launcher.launch(missing.toTypedArray())
        }
    }
}
