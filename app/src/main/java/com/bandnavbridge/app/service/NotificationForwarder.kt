package com.bandnavbridge.app.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bandnavbridge.app.MainActivity
import com.bandnavbridge.app.R
import com.bandnavbridge.app.data.NavigationData

/**
 * Membangun ulang notifikasi lokal prioritas tinggi (IMPORTANCE_HIGH) agar Huawei Health
 * otomatis meneruskannya beserta getaran ke Huawei Band 10.
 */
object NotificationForwarder {

    const val CHANNEL_ID = "band_nav_bridge_alerts"
    private const val FORWARDED_NOTIFICATION_ID = 1001

    /**
     * Membuat notification channel IMPORTANCE_HIGH (idempoten).
     */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing != null) return

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 180, 80, 180)
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Mengecek apakah izin runtime POST_NOTIFICATIONS tersedia (Android 13+).
     */
    fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Mengirim notifikasi ringkasan arah ke NotificationManager.
     * Catatan penting untuk Huawei Health:
     * - Jangan gunakan setOngoing(true) karena sebagian besar wearable Huawei mengabaikan notifikasi ongoing.
     * - Gunakan setOnlyAlertOnce(false) dan VISIBILITY_PUBLIC agar teks dan getaran selalu diteruskan ke gelang.
     */
    fun post(
        context: Context,
        navData: NavigationData,
        largeIconBitmap: Bitmap? = null
    ): Result<Unit> {
        ensureChannel(context)

        if (!hasPostNotificationPermission(context)) {
            return Result.failure(SecurityException("Izin POST_NOTIFICATIONS belum diberikan"))
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val compactTitle = navData.toCompactTitle()
        val compactBody = navData.toCompactBody()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_bridge)
            .setContentTitle(compactTitle)
            .setContentText(compactBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(compactBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setOnlyAlertOnce(false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setContentIntent(contentPendingIntent)

        if (largeIconBitmap != null) {
            builder.setLargeIcon(largeIconBitmap)
        }

        return try {
            NotificationManagerCompat.from(context).notify(FORWARDED_NOTIFICATION_ID, builder.build())
            Result.success(Unit)
        } catch (e: SecurityException) {
            Result.failure(e)
        }
    }

    /**
     * Menghapus notifikasi aktif saat sesi navigasi Google Maps berakhir.
     */
    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(FORWARDED_NOTIFICATION_ID)
    }
}
