package com.bandnavbridge.app

import com.bandnavbridge.app.data.DirectionType
import com.bandnavbridge.app.data.FilterReason
import com.bandnavbridge.app.data.NavigationData
import com.bandnavbridge.app.domain.NavigationSpamFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationSpamFilterTest {

    private fun nav(
        distanceMeters: Int,
        direction: DirectionType = DirectionType.TURN_LEFT,
        instruction: String = "Belok kiri",
        street: String = "Jl. Sudirman"
    ): NavigationData = NavigationData(
        distanceText = "$distanceMeters m",
        distanceMeters = distanceMeters,
        instructionText = instruction,
        streetText = street,
        subText = null,
        direction = direction,
        rawTitle = "$distanceMeters m",
        rawText = "$instruction ke $street"
    )

    @Test
    fun allowsFirstInstructionImmediately() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        val decision = filter.evaluate(nav(200), nowMillis = 1_000L)

        assertTrue(decision.shouldForward)
        assertEquals(FilterReason.FIRST_INSTRUCTION, decision.reason)
    }

    @Test
    fun dropsExactDuplicate() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200), nowMillis = 1_000L)

        val decision = filter.evaluate(nav(200), nowMillis = 9_000L)
        assertFalse(decision.shouldForward)
        assertEquals(FilterReason.DUPLICATE, decision.reason)
    }

    @Test
    fun dropsDistanceUpdateBeforeFiveSeconds() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200), nowMillis = 1_000L)

        val decision = filter.evaluate(nav(150), nowMillis = 4_000L)
        assertFalse(decision.shouldForward)
        assertEquals(FilterReason.TOO_SOON, decision.reason)
    }

    @Test
    fun dropsMinorDistanceChangeEvenAfterFiveSeconds() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200), nowMillis = 1_000L)

        val decision = filter.evaluate(nav(190), nowMillis = 7_000L)
        assertFalse(decision.shouldForward)
        assertEquals(FilterReason.DISTANCE_MINOR, decision.reason)
    }

    @Test
    fun allowsSignificantDistanceChangeAfterFiveSeconds() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200), nowMillis = 1_000L)

        val decision = filter.evaluate(nav(150), nowMillis = 6_500L)
        assertTrue(decision.shouldForward)
        assertEquals(FilterReason.DISTANCE_SIGNIFICANT, decision.reason)
    }

    @Test
    fun allowsDirectionChangeImmediately() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200, direction = DirectionType.STRAIGHT, instruction = "Lurus"), nowMillis = 1_000L)

        val decision = filter.evaluate(
            nav(180, direction = DirectionType.TURN_RIGHT, instruction = "Belok kanan"),
            nowMillis = 2_000L
        )
        assertTrue(decision.shouldForward)
        assertEquals(FilterReason.DIRECTION_CHANGED, decision.reason)
    }

    @Test
    fun resetAllowsNextInstructionImmediately() {
        val filter = NavigationSpamFilter(minIntervalMsProvider = { 5_000L })
        filter.evaluate(nav(200), nowMillis = 1_000L)
        filter.reset()

        val decision = filter.evaluate(nav(200), nowMillis = 1_500L)
        assertTrue(decision.shouldForward)
        assertEquals(FilterReason.FIRST_INSTRUCTION, decision.reason)
    }
}
