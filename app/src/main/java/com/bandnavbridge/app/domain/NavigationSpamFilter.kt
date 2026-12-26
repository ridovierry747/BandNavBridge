package com.bandnavbridge.app.domain

import com.bandnavbridge.app.data.FilterReason
import com.bandnavbridge.app.data.NavigationData
import kotlin.math.abs

/**
 * Keputusan hasil evaluasi filter anti-spam untuk satu pembaruan navigasi.
 */
data class FilterDecision(
    val shouldForward: Boolean,
    val reason: FilterReason
)

/**
 * Mekanisme anti-spam agar Huawei Band 10 tidak bergetar terus-menerus setiap detik.
 *
 * Aturan evaluasi:
 * 1. Instruksi pertama selalu diteruskan.
 * 2. Duplikat persis (arah, instruksi, nama jalan, dan jarak sama) selalu ditahan.
 * 3. Perubahan arah belokan (DirectionType) langsung diteruskan.
 * 4. Perubahan teks instruksi/jalan diteruskan setelah jeda minimal singkat untuk mencegah flicker.
 * 5. Perubahan jarak saja hanya diteruskan bila interval >= minIntervalMs (default 5 detik)
 *    DAN jarak berubah signifikan (adaptif terhadap kedekatan ke belokan).
 */
class NavigationSpamFilter(
    private val minIntervalMsProvider: () -> Long = { DEFAULT_MIN_INTERVAL_MS },
    private val minInstructionChangeGapMs: Long = DEFAULT_INSTRUCTION_CHANGE_GAP_MS
) {

    @Volatile
    private var lastForwarded: NavigationData? = null

    @Synchronized
    fun evaluate(candidate: NavigationData, nowMillis: Long = candidate.timestampMillis): FilterDecision {
        val previous = lastForwarded
        if (previous == null) {
            lastForwarded = candidate.copy(timestampMillis = nowMillis)
            return FilterDecision(shouldForward = true, reason = FilterReason.FIRST_INSTRUCTION)
        }

        val elapsedMs = (nowMillis - previous.timestampMillis).coerceAtLeast(0L)
        val sameInstruction = candidate.normalizedInstructionKey() == previous.normalizedInstructionKey()
        val sameDistance = candidate.distanceMeters == previous.distanceMeters &&
            candidate.distanceText.equals(previous.distanceText, ignoreCase = true)

        if (sameInstruction && sameDistance) {
            return FilterDecision(shouldForward = false, reason = FilterReason.DUPLICATE)
        }

        // Perubahan jenis arah belokan selalu diprioritaskan agar pengendara tidak terlewat
        if (candidate.direction != previous.direction) {
            lastForwarded = candidate.copy(timestampMillis = nowMillis)
            return FilterDecision(shouldForward = true, reason = FilterReason.DIRECTION_CHANGED)
        }

        // Perubahan instruksi atau nama jalan (bukan sekadar hitung mundur jarak)
        if (!sameInstruction) {
            if (elapsedMs < minInstructionChangeGapMs) {
                return FilterDecision(shouldForward = false, reason = FilterReason.TOO_SOON)
            }
            lastForwarded = candidate.copy(timestampMillis = nowMillis)
            return FilterDecision(shouldForward = true, reason = FilterReason.INSTRUCTION_CHANGED)
        }

        // Hanya jarak yang berubah: terapkan interval minimal (default 5 detik) & ambang perubahan signifikan
        val minIntervalMs = minIntervalMsProvider().coerceAtLeast(1_000L)
        if (elapsedMs < minIntervalMs) {
            return FilterDecision(shouldForward = false, reason = FilterReason.TOO_SOON)
        }

        if (isSignificantDistanceChange(previous.distanceMeters, candidate.distanceMeters)) {
            lastForwarded = candidate.copy(timestampMillis = nowMillis)
            return FilterDecision(shouldForward = true, reason = FilterReason.DISTANCE_SIGNIFICANT)
        }

        return FilterDecision(shouldForward = false, reason = FilterReason.DISTANCE_MINOR)
    }

    @Synchronized
    fun reset() {
        lastForwarded = null
    }

    private fun isSignificantDistanceChange(previousMeters: Int?, currentMeters: Int?): Boolean {
        if (previousMeters == null || currentMeters == null) {
            return previousMeters != currentMeters
        }
        val delta = abs(previousMeters - currentMeters)
        val threshold = when {
            currentMeters <= 100 -> 10
            currentMeters <= 300 -> 20
            currentMeters <= 1000 -> 50
            else -> 100
        }
        return delta >= threshold
    }

    companion object {
        const val DEFAULT_MIN_INTERVAL_MS = 5_000L
        const val DEFAULT_INSTRUCTION_CHANGE_GAP_MS = 1_200L
    }
}
