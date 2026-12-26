package com.bandnavbridge.app.service

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.bandnavbridge.app.domain.NavigationParser
import com.bandnavbridge.app.domain.NavigationSpamFilter
import com.bandnavbridge.app.state.BridgeStateHolder

/**
 * Service utama yang mendengarkan notifikasi masuk khusus dari Google Maps
 * (com.google.android.apps.maps), mengekstrak instruksi arah, memfilter spam,
 * lalu meneruskan notifikasi ringkas ke NotificationForwarder.
 */
class MapsNotificationListener : NotificationListenerService() {

    private val spamFilter = NavigationSpamFilter(
        minIntervalMsProvider = { BridgeStateHolder.minIntervalMs() }
    )

    override fun onCreate() {
        super.onCreate()
        BridgeStateHolder.init(applicationContext)
        NotificationForwarder.ensureChannel(applicationContext)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        BridgeStateHolder.setListenerConnected(true)
        Log.i(TAG, "MapsNotificationListener terhubung ke sistem")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        BridgeStateHolder.setListenerConnected(false)
        Log.i(TAG, "MapsNotificationListener terputus")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        // Hanya proses paket Google Maps dan abaikan notifikasi milik aplikasi sendiri
        if (sbn.packageName != GOOGLE_MAPS_PACKAGE) return
        if (!BridgeStateHolder.isForwardingEnabled()) return

        val notification = sbn.notification ?: return

        // Abaikan header grup kosong yang sering dikirim Android saat ada beberapa notifikasi Maps
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

        val isNavCategory = notification.category == Notification.CATEGORY_NAVIGATION || sbn.isOngoing

        val parsed = NavigationParser.parse(
            title = title,
            text = text,
            bigText = bigText,
            subText = subText,
            isNavigationNotification = isNavCategory,
            timestampMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        ) ?: return

        val decision = spamFilter.evaluate(parsed)
        if (!decision.shouldForward) {
            BridgeStateHolder.recordSuppressed()
            Log.d(TAG, "Ditahan (${decision.reason.displayName}): ${parsed.toCompactTitle()}")
            return
        }

        val directionIconBitmap = extractLargeIconBitmap(notification)
        val result = NotificationForwarder.post(
            context = applicationContext,
            navData = parsed,
            largeIconBitmap = directionIconBitmap
        )

        if (result.isSuccess) {
            BridgeStateHolder.recordForwarded(
                navData = parsed,
                reason = decision.reason,
                delivered = true
            )
            Log.i(TAG, "Terkirim (${decision.reason.displayName}): ${parsed.toCompactTitle()} | ${parsed.toCompactBody()}")
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Gagal menampilkan notifikasi"
            BridgeStateHolder.recordForwarded(
                navData = parsed,
                reason = decision.reason,
                delivered = false,
                errorMessage = errorMsg
            )
            Log.w(TAG, "Gagal kirim notifikasi: $errorMsg")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName != GOOGLE_MAPS_PACKAGE) return

        // Jika tidak ada lagi notifikasi navigasi aktif dari Google Maps, reset filter
        val stillHasActiveMapsNav = try {
            activeNotifications?.any {
                it.packageName == GOOGLE_MAPS_PACKAGE &&
                    it.isOngoing &&
                    (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
            } == true
        } catch (_: Exception) {
            false
        }

        if (!stillHasActiveMapsNav) {
            spamFilter.reset()
            BridgeStateHolder.clearActiveNavigation()
            NotificationForwarder.cancel(applicationContext)
        }
    }

    /**
     * Mengekstrak ikon besar (biasanya ikon panah belokan dari Google Maps) menjadi Bitmap aman.
     */
    private fun extractLargeIconBitmap(notification: Notification): Bitmap? {
        return try {
            val icon: Icon = notification.getLargeIcon() ?: return null
            val drawable = icon.loadDrawable(applicationContext) ?: return null
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val width = drawable.intrinsicWidth.coerceIn(1, MAX_ICON_SIZE_PX)
                val height = drawable.intrinsicHeight.coerceIn(1, MAX_ICON_SIZE_PX)
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "MapsNavListener"
        private const val MAX_ICON_SIZE_PX = 128
        const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
    }
}
