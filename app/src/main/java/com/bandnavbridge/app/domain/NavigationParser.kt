package com.bandnavbridge.app.domain

import com.bandnavbridge.app.data.DirectionType
import com.bandnavbridge.app.data.NavigationData
import kotlin.math.roundToInt

/**
 * Parser murni (tanpa dependensi Android framework) untuk mengekstrak data navigasi
 * dari extras notifikasi Google Maps (android.title, android.text, android.bigText, android.subText).
 */
object NavigationParser {

    private val DISTANCE_REGEX = Regex(
        pattern = """(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val SEPARATOR_REGEX = Regex("""\s*[·•|\-–]\s*""")

    private val LEADING_SYMBOL_REGEX = Regex("""^[←→↑↓↖↗↙↘↰↱↲↳↶↷↺↻⇄➤►▸●◉]+\s*""")

    private val STREET_SPLIT_REGEX = Regex(
        pattern = """\b(?:ke arah|menuju ke|menuju|ke|onto|toward|towards|via)\b\s+(.+)""",
        option = RegexOption.IGNORE_CASE
    )

    /**
     * Mengekstrak informasi navigasi terstruktur dari isi notifikasi Google Maps.
     * Mengembalikan null jika notifikasi kosong atau tidak memuat teks navigasi yang valid.
     */
    fun parse(
        title: String?,
        text: String?,
        bigText: String? = null,
        subText: String? = null,
        isNavigationNotification: Boolean = true,
        timestampMillis: Long = System.currentTimeMillis()
    ): NavigationData? {
        val rawTitle = title?.trim().orEmpty()
        val rawText = text?.trim().orEmpty()
            .ifEmpty { bigText?.trim().orEmpty() }
        val cleanSubText = subText?.trim()?.takeIf { it.isNotEmpty() }

        if (rawTitle.isEmpty() && rawText.isEmpty()) return null

        val combined = listOf(rawTitle, rawText)
            .filter { it.isNotEmpty() }
            .joinToString(" ")

        val distanceMatch = DISTANCE_REGEX.find(rawTitle) ?: DISTANCE_REGEX.find(rawText)
        val distanceText = distanceMatch?.value?.replace(Regex("\\s+"), " ")?.trim()
        val distanceMeters = distanceMatch?.let { parseDistanceMeters(it.groupValues[1], it.groupValues[2]) }

        val direction = detectDirection(combined)

        // Saring notifikasi non-navigasi (mis. ulasan tempat / promosi) bila flag bukan notifikasi navigasi
        if (!isNavigationNotification && distanceText == null && direction == DirectionType.UNKNOWN) {
            return null
        }

        val (instruction, street) = extractInstructionAndStreet(
            rawTitle = stripLeadingSymbol(rawTitle),
            rawText = stripLeadingSymbol(rawText),
            distanceText = distanceText,
            direction = direction
        )

        return NavigationData(
            distanceText = distanceText,
            distanceMeters = distanceMeters,
            instructionText = instruction,
            streetText = street,
            subText = cleanSubText,
            direction = direction,
            rawTitle = rawTitle,
            rawText = rawText,
            timestampMillis = timestampMillis
        )
    }

    internal fun parseDistanceMeters(rawNumber: String, rawUnit: String): Int? {
        val normalizedNumber = rawNumber.replace(",", ".").toDoubleOrNull() ?: return null
        val multiplier = when (rawUnit.lowercase()) {
            "km" -> 1000.0
            "m" -> 1.0
            "mi" -> 1609.34
            "ft" -> 0.3048
            else -> return null
        }
        return (normalizedNumber * multiplier).roundToInt()
    }

    internal fun detectDirection(text: String): DirectionType {
        // Prioritaskan simbol arah Unicode jika Google Maps menyertakannya langsung di teks
        when {
            text.contains('↖') -> return DirectionType.SLIGHT_LEFT
            text.contains('↗') -> return DirectionType.SLIGHT_RIGHT
            text.contains('↙') -> return DirectionType.SHARP_LEFT
            text.contains('↘') -> return DirectionType.SHARP_RIGHT
            text.contains('↰') || text.contains('←') -> return DirectionType.TURN_LEFT
            text.contains('↱') || text.contains('→') -> return DirectionType.TURN_RIGHT
            text.contains('↶') || text.contains('↺') -> return DirectionType.U_TURN
            text.contains('↻') -> return DirectionType.ROUNDABOUT
            text.contains('⇄') -> return DirectionType.MERGE
            text.contains('↑') -> return DirectionType.STRAIGHT
            text.contains('◉') -> return DirectionType.ARRIVE
        }

        val lower = text.lowercase()

        return when {
            containsAny(lower, "tiba", "sampai di tujuan", "tujuan di sebelah", "arrive", "arrived", "destination") ->
                DirectionType.ARRIVE

            containsAny(lower, "putar balik", "balik arah", "u-turn", "uturn", "make a u") ->
                DirectionType.U_TURN

            containsAny(lower, "bundaran", "roundabout", "traffic circle") ->
                DirectionType.ROUNDABOUT

            containsAny(lower, "belok kiri tajam", "kiri tajam", "sharp left") ->
                DirectionType.SHARP_LEFT

            containsAny(lower, "belok kanan tajam", "kanan tajam", "sharp right") ->
                DirectionType.SHARP_RIGHT

            containsAny(lower, "serong kiri", "agak ke kiri", "ambil jalur kiri", "tetap di kiri", "slight left", "keep left") ->
                DirectionType.SLIGHT_LEFT

            containsAny(lower, "serong kanan", "agak ke kanan", "ambil jalur kanan", "tetap di kanan", "slight right", "keep right") ->
                DirectionType.SLIGHT_RIGHT

            containsAny(lower, "gabung", "merge") ->
                DirectionType.MERGE

            containsAny(lower, "belok kiri", "ke kiri", "ambil kiri", "turn left") ->
                DirectionType.TURN_LEFT

            containsAny(lower, "belok kanan", "ke kanan", "ambil kanan", "turn right") ->
                DirectionType.TURN_RIGHT

            containsAny(lower, "lurus", "terus", "lanjutkan", "straight", "continue", "head ") ->
                DirectionType.STRAIGHT

            else -> DirectionType.UNKNOWN
        }
    }

    private fun extractInstructionAndStreet(
        rawTitle: String,
        rawText: String,
        distanceText: String?,
        direction: DirectionType
    ): Pair<String, String> {
        val cleanedTitle = removeDistanceToken(rawTitle, distanceText)
        val cleanedText = removeDistanceToken(rawText, distanceText)

        // Pola umum: title = "200 m", text = "Belok kiri ke Jl. Sudirman"
        if (cleanedTitle.isEmpty() && cleanedText.isNotEmpty()) {
            val splitMatch = STREET_SPLIT_REGEX.find(cleanedText)
            if (splitMatch != null) {
                val instruction = cleanedText.substring(0, splitMatch.range.first)
                    .trim(' ', ',', '.', '·', '-')
                    .ifEmpty { direction.label }
                val street = splitMatch.groupValues[1].trim()
                return instruction to street
            }
            return if (direction != DirectionType.UNKNOWN && cleanedText.length > 28) {
                direction.label to cleanedText
            } else {
                cleanedText to ""
            }
        }

        // Pola umum: title = "200 m · Jl. Sudirman", text = "Belok kiri"
        if (cleanedTitle.isNotEmpty() && cleanedText.isNotEmpty()) {
            val titleHasDirection = detectDirection(cleanedTitle) != DirectionType.UNKNOWN
            val textHasDirection = detectDirection(cleanedText) != DirectionType.UNKNOWN

            if (!titleHasDirection && textHasDirection) {
                val splitMatch = STREET_SPLIT_REGEX.find(cleanedText)
                return if (splitMatch != null) {
                    val instr = cleanedText.substring(0, splitMatch.range.first).trim(' ', ',', '.')
                        .ifEmpty { direction.label }
                    val street = splitMatch.groupValues[1].trim().ifEmpty { cleanedTitle }
                    instr to street
                } else {
                    cleanedText to cleanedTitle
                }
            }

            return cleanedTitle to cleanedText
        }

        // Pola hanya title yang memiliki isi: title = "Belok kiri ke Jl. Braga"
        if (cleanedTitle.isNotEmpty()) {
            val splitMatch = STREET_SPLIT_REGEX.find(cleanedTitle)
            if (splitMatch != null) {
                val instruction = cleanedTitle.substring(0, splitMatch.range.first)
                    .trim(' ', ',', '.')
                    .ifEmpty { direction.label }
                return instruction to splitMatch.groupValues[1].trim()
            }
            return cleanedTitle to ""
        }

        return direction.label to ""
    }

    private fun removeDistanceToken(source: String, distanceText: String?): String {
        if (source.isBlank()) return ""
        val withoutDistance = if (!distanceText.isNullOrBlank()) {
            source.replace(distanceText, "", ignoreCase = true)
        } else {
            source
        }
        return withoutDistance
            .replace(SEPARATOR_REGEX, " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '·', '•', '|', '-', '–', ',')
    }

    private fun stripLeadingSymbol(text: String): String {
        return text.replace(LEADING_SYMBOL_REGEX, "").trim()
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
