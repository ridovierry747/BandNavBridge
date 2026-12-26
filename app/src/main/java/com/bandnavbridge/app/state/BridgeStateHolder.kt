package com.bandnavbridge.app.state

import android.content.Context
import com.bandnavbridge.app.data.BridgePreferences
import com.bandnavbridge.app.data.BridgeUiState
import com.bandnavbridge.app.data.FilterReason
import com.bandnavbridge.app.data.ForwardLogEntry
import com.bandnavbridge.app.data.NavigationData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Singleton state holder berbasis StateFlow agar service dan Compose UI berbagi data real-time.
 */
object BridgeStateHolder {

    private const val MAX_LOG_ENTRIES = 50
    private val nextLogId = AtomicLong(1L)

    @Volatile
    private var preferences: BridgePreferences? = null

    private val _uiState = MutableStateFlow(BridgeUiState())
    val uiState: StateFlow<BridgeUiState> = _uiState.asStateFlow()

    fun init(context: Context) {
        if (preferences == null) {
            synchronized(this) {
                if (preferences == null) {
                    val prefs = BridgePreferences(context)
                    preferences = prefs
                    _uiState.update {
                        it.copy(
                            forwardingEnabled = prefs.isForwardingEnabled,
                            minIntervalMs = prefs.minIntervalMs
                        )
                    }
                }
            }
        }
    }

    fun isForwardingEnabled(): Boolean = _uiState.value.forwardingEnabled

    fun minIntervalMs(): Long = _uiState.value.minIntervalMs

    fun setForwardingEnabled(enabled: Boolean) {
        preferences?.isForwardingEnabled = enabled
        _uiState.update { it.copy(forwardingEnabled = enabled) }
    }

    fun setMinIntervalMs(intervalMs: Long) {
        val safeValue = intervalMs.coerceAtLeast(1_000L)
        preferences?.minIntervalMs = safeValue
        _uiState.update { it.copy(minIntervalMs = safeValue) }
    }

    fun updatePermissions(
        notificationAccessGranted: Boolean,
        postNotificationGranted: Boolean
    ) {
        _uiState.update {
            it.copy(
                notificationAccessGranted = notificationAccessGranted,
                postNotificationGranted = postNotificationGranted
            )
        }
    }

    fun setListenerConnected(connected: Boolean) {
        _uiState.update { it.copy(listenerConnected = connected) }
    }

    fun recordForwarded(
        navData: NavigationData,
        reason: FilterReason,
        delivered: Boolean,
        errorMessage: String? = null
    ) {
        val entry = ForwardLogEntry(
            id = nextLogId.getAndIncrement(),
            timestampMillis = navData.timestampMillis,
            compactTitle = navData.toCompactTitle(),
            compactBody = navData.toCompactBody(),
            direction = navData.direction,
            reason = reason,
            delivered = delivered,
            errorMessage = errorMessage
        )
        _uiState.update { state ->
            state.copy(
                latestNavigation = navData,
                forwardedCount = if (delivered) state.forwardedCount + 1 else state.forwardedCount,
                logHistory = (listOf(entry) + state.logHistory).take(MAX_LOG_ENTRIES)
            )
        }
    }

    fun recordSuppressed() {
        _uiState.update { it.copy(suppressedCount = it.suppressedCount + 1) }
    }

    fun clearActiveNavigation() {
        _uiState.update { it.copy(latestNavigation = null) }
    }

    fun clearLogs() {
        _uiState.update {
            it.copy(
                logHistory = emptyList(),
                forwardedCount = 0,
                suppressedCount = 0
            )
        }
    }
}
