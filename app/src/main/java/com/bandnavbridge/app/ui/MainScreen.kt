package com.bandnavbridge.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bandnavbridge.app.data.BridgeUiState
import com.bandnavbridge.app.ui.components.ForwardingControlCard
import com.bandnavbridge.app.ui.components.LogEntryCard
import com.bandnavbridge.app.ui.components.StatusCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: BridgeUiState,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onToggleForwarding: (Boolean) -> Unit,
    onSelectInterval: (Long) -> Unit,
    onSendTestNotification: () -> Unit,
    onClearLogs: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BandNavBridge",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Jembatan Navigasi Huawei Band 10",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StatusCard(
                    notificationAccessGranted = uiState.notificationAccessGranted,
                    postNotificationGranted = uiState.postNotificationGranted,
                    listenerConnected = uiState.listenerConnected,
                    onOpenListenerSettings = onOpenListenerSettings,
                    onRequestPostNotification = onRequestPostNotification
                )
            }

            item {
                ForwardingControlCard(
                    forwardingEnabled = uiState.forwardingEnabled,
                    minIntervalMs = uiState.minIntervalMs,
                    forwardedCount = uiState.forwardedCount,
                    suppressedCount = uiState.suppressedCount,
                    latestNavigation = uiState.latestNavigation,
                    onToggleForwarding = onToggleForwarding,
                    onSelectInterval = onSelectInterval,
                    onSendTestNotification = onSendTestNotification
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Riwayat Instruksi (${uiState.logHistory.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (uiState.logHistory.isNotEmpty()) {
                        TextButton(onClick = onClearLogs) {
                            Text("Hapus Log")
                        }
                    }
                }
            }

            if (uiState.logHistory.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum ada instruksi dikirim",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Mulai navigasi di Google Maps atau tekan tombol tes di atas. Pastikan notifikasi BandNavBridge juga diaktifkan di aplikasi Huawei Health.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    items = uiState.logHistory,
                    key = { it.id }
                ) { entry ->
                    LogEntryCard(entry = entry)
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
