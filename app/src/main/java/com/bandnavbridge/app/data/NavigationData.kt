package com.bandnavbridge.app.data

/**
 * Klasifikasi arah manuver untuk memilih simbol Unicode yang ringkas dan jelas di layar Huawei Band 10.
 */
enum class DirectionType(val symbol: String, val label: String) {
    TURN_LEFT("←", "Belok kiri"),
    TURN_RIGHT("→", "Belok kanan"),
    SLIGHT_LEFT("↖", "Serong kiri"),
    SLIGHT_RIGHT("↗", "Serong kanan"),
    SHARP_LEFT("↙", "Kiri tajam"),
    SHARP_RIGHT("↘", "Kanan tajam"),
    U_TURN("↶", "Putar balik"),
    ROUNDABOUT("↻", "Bundaran"),
    STRAIGHT("↑", "Lurus"),
    MERGE("⇄", "Gabung jalur"),
    ARRIVE("◉", "Tiba di tujuan"),
    UNKNOWN("➤", "Navigasi")
}

/**
 * Alasan pembaruan lolos atau ditahan oleh filter anti-spam.
 */
enum class FilterReason(val displayName: String) {
    FIRST_INSTRUCTION("Instruksi awal"),
    DIRECTION_CHANGED("Arah berubah"),
    INSTRUCTION_CHANGED("Instruksi berubah"),
    DISTANCE_SIGNIFICANT("Jarak signifikan"),
    MANUAL_TEST("Tes manual"),
    DUPLICATE("Duplikat"),
    TOO_SOON("Interval < batas"),
    DISTANCE_MINOR("Perubahan jarak kecil")
}

/**
 * Hasil ekstraksi terstruktur dari notifikasi Google Maps.
 */
data class NavigationData(
    val distanceText: String?,
    val distanceMeters: Int?,
    val instructionText: String,
    val streetText: String,
    val subText: String?,
    val direction: DirectionType,
    val rawTitle: String,
    val rawText: String,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    /**
     * Judul pendek untuk notifikasi lokal yang mudah dibaca di layar Huawei Band 10.
     */
    fun toCompactTitle(): String {
        val parts = mutableListOf<String>()
        parts += direction.symbol
        if (!distanceText.isNullOrBlank()) {
            parts += distanceText
        }
        val mainLabel = instructionText.ifBlank { direction.label }
        if (mainLabel.isNotBlank() && !mainLabel.equals(distanceText, ignoreCase = true)) {
            parts += mainLabel
        }
        return parts.joinToString(" ").trim()
    }

    /**
     * Teks sekunder berisi nama jalan atau tujuan, ditambah ETA bila tersedia.
     */
    fun toCompactBody(): String {
        return when {
            streetText.isNotBlank() && !subText.isNullOrBlank() &&
                !streetText.contains(subText, ignoreCase = true) -> "$streetText • $subText"
            streetText.isNotBlank() -> streetText
            !subText.isNullOrBlank() -> subText
            else -> direction.label
        }
    }

    /**
     * Kunci normalisasi instruksi tanpa angka jarak agar perubahan instruksi belokan mudah dideteksi.
     */
    fun normalizedInstructionKey(): String {
        return "${direction.name}|$instructionText|$streetText"
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

/**
 * Satu entri riwayat instruksi yang berhasil dikirim (atau gagal karena izin) untuk kebutuhan debugging.
 */
data class ForwardLogEntry(
    val id: Long,
    val timestampMillis: Long,
    val compactTitle: String,
    val compactBody: String,
    val direction: DirectionType,
    val reason: FilterReason,
    val delivered: Boolean,
    val errorMessage: String? = null
)

/**
 * State reaktif utama untuk UI Jetpack Compose.
 */
data class BridgeUiState(
    val forwardingEnabled: Boolean = true,
    val minIntervalMs: Long = 5_000L,
    val notificationAccessGranted: Boolean = false,
    val postNotificationGranted: Boolean = false,
    val listenerConnected: Boolean = false,
    val latestNavigation: NavigationData? = null,
    val forwardedCount: Int = 0,
    val suppressedCount: Int = 0,
    val logHistory: List<ForwardLogEntry> = emptyList()
)
