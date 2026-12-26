package com.bandnavbridge.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bandnavbridge.app.data.DirectionType
import com.bandnavbridge.app.data.FilterReason
import com.bandnavbridge.app.data.NavigationData
import com.bandnavbridge.app.service.NotificationForwarder
import com.bandnavbridge.app.state.BridgeStateHolder
import com.bandnavbridge.app.ui.MainScreen
import com.bandnavbridge.app.ui.theme.BandNavBridgeTheme

class MainActivity : ComponentActivity() {

    private var testStepIndex = 0

    private val postNotificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissionStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BridgeStateHolder.init(applicationContext)
        NotificationForwarder.ensureChannel(applicationContext)

        setContent {
            BandNavBridgeTheme {
                val uiState by BridgeStateHolder.uiState.collectAsStateWithLifecycle()

                MainScreen(
                    uiState = uiState,
                    onOpenListenerSettings = ::openNotificationListenerSettings,
                    onRequestPostNotification = ::requestPostNotificationPermission,
                    onToggleForwarding = { enabled ->
                        BridgeStateHolder.setForwardingEnabled(enabled)
                    },
                    onSelectInterval = { intervalMs ->
                        BridgeStateHolder.setMinIntervalMs(intervalMs)
                    },
                    onSendTestNotification = ::sendTestNavigationNotification,
                    onClearLogs = {
                        BridgeStateHolder.clearLogs()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        val listenerPackages = NotificationManagerCompat.getEnabledListenerPackages(this)
        val hasListenerAccess = listenerPackages.contains(packageName)
        val hasPostPermission = NotificationForwarder.hasPostNotificationPermission(this)

        BridgeStateHolder.updatePermissions(
            notificationAccessGranted = hasListenerAccess,
            postNotificationGranted = hasPostPermission
        )
    }

    private fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun requestPostNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        }
    }

    private fun sendTestNavigationNotification() {
        val samples = listOf(
            NavigationData(
                distanceText = "200 m",
                distanceMeters = 200,
                instructionText = "Belok kiri",
                streetText = "Jl. Jend. Sudirman",
                subText = "Tes • 12 mnt",
                direction = DirectionType.TURN_LEFT,
                rawTitle = "200 m",
                rawText = "Belok kiri ke Jl. Jend. Sudirman"
            ),
            NavigationData(
                distanceText = "500 m",
                distanceMeters = 500,
                instructionText = "Belok kanan",
                streetText = "Jl. M.H. Thamrin",
                subText = "Tes • 10 mnt",
                direction = DirectionType.TURN_RIGHT,
                rawTitle = "500 m",
                rawText = "Belok kanan ke Jl. M.H. Thamrin"
            ),
            NavigationData(
                distanceText = "100 m",
                distanceMeters = 100,
                instructionText = "Putar balik",
                streetText = "Bundaran HI",
                subText = "Tes • 5 mnt",
                direction = DirectionType.U_TURN,
                rawTitle = "100 m",
                rawText = "Putar balik di Bundaran HI"
            )
        )

        val sample = samples[testStepIndex % samples.size]
        testStepIndex++

        val result = NotificationForwarder.post(applicationContext, sample)
        if (result.isSuccess) {
            BridgeStateHolder.recordForwarded(
                navData = sample,
                reason = FilterReason.MANUAL_TEST,
                delivered = true
            )
        } else {
            BridgeStateHolder.recordForwarded(
                navData = sample,
                reason = FilterReason.MANUAL_TEST,
                delivered = false,
                errorMessage = result.exceptionOrNull()?.message
            )
        }
    }
}
