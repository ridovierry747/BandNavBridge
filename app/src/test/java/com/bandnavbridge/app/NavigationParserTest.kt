package com.bandnavbridge.app

import com.bandnavbridge.app.data.DirectionType
import com.bandnavbridge.app.domain.NavigationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationParserTest {

    @Test
    fun parseIndonesianTurnLeftWithDistanceInTitle() {
        val result = NavigationParser.parse(
            title = "200 m",
            text = "Belok kiri ke Jl. Jend. Sudirman",
            subText = "12 mnt"
        )

        assertNotNull(result)
        assertEquals("200 m", result?.distanceText)
        assertEquals(200, result?.distanceMeters)
        assertEquals(DirectionType.TURN_LEFT, result?.direction)
        assertEquals("Belok kiri", result?.instructionText)
        assertEquals("Jl. Jend. Sudirman", result?.streetText)
        assertEquals("← 200 m Belok kiri", result?.toCompactTitle())
        assertEquals("Jl. Jend. Sudirman • 12 mnt", result?.toCompactBody())
    }

    @Test
    fun parseKilometerCommaDecimal() {
        val result = NavigationParser.parse(
            title = "1,5 km",
            text = "Tetap lurus menuju Jl. M.H. Thamrin"
        )

        assertNotNull(result)
        assertEquals(1500, result?.distanceMeters)
        assertEquals(DirectionType.STRAIGHT, result?.direction)
        assertEquals("Jl. M.H. Thamrin", result?.streetText)
    }

    @Test
    fun parseEnglishTurnRight() {
        val result = NavigationParser.parse(
            title = "0.5 km · Exit 4",
            text = "Turn right onto Jl. Asia Afrika"
        )

        assertNotNull(result)
        assertEquals(500, result?.distanceMeters)
        assertEquals(DirectionType.TURN_RIGHT, result?.direction)
        assertEquals("Jl. Asia Afrika", result?.streetText)
    }

    @Test
    fun parseUnicodeArrowSymbolInTitle() {
        val result = NavigationParser.parse(
            title = "↖ 300 m",
            text = "Jl. Tol Dalam Kota"
        )

        assertNotNull(result)
        assertEquals(DirectionType.SLIGHT_LEFT, result?.direction)
        assertEquals(300, result?.distanceMeters)
    }

    @Test
    fun ignoreNonNavigationNotificationWhenNotOngoing() {
        val result = NavigationParser.parse(
            title = "Beri ulasan tempat ini",
            text = "Bagaimana kunjungan Anda kemarin?",
            isNavigationNotification = false
        )

        assertNull(result)
    }
}
