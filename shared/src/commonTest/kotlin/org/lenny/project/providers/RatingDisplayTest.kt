package org.lenny.project.providers

import org.lenny.project.providers.components.RatingStarState
import org.lenny.project.providers.components.formatRatingScore
import org.lenny.project.providers.components.resolveRatingStarStates
import kotlin.test.Test
import kotlin.test.assertEquals

class RatingDisplayTest {

    @Test
    fun formatRatingScoreRoundsToOneDecimalPlace() {
        assertEquals("4.8", formatRatingScore(4.8333335f))
        assertEquals("4.8", formatRatingScore(4.8f))
        assertEquals("4.9", formatRatingScore(4.86f))
        assertEquals("5.0", formatRatingScore(5.0f))
        assertEquals("0.0", formatRatingScore(0f))
        assertEquals("0.0", formatRatingScore(Float.NaN))
    }

    @Test
    fun resolveRatingStarStatesShowsHalfStarForFourPointEightAndFourPointEightThree() {
        val expectedFourAndHalf = listOf(
            RatingStarState.FULL,
            RatingStarState.FULL,
            RatingStarState.FULL,
            RatingStarState.FULL,
            RatingStarState.HALF
        )

        assertEquals(expectedFourAndHalf, resolveRatingStarStates(4.8f))
        assertEquals(expectedFourAndHalf, resolveRatingStarStates(4.8333335f))
        assertEquals(expectedFourAndHalf, resolveRatingStarStates(4.5f))
        assertEquals(expectedFourAndHalf, resolveRatingStarStates(4.9f))
    }

    @Test
    fun resolveRatingStarStatesShowsFiveFullStarsOnlyAtFive() {
        assertEquals(
            List(5) { RatingStarState.FULL },
            resolveRatingStarStates(5.0f)
        )
        assertEquals(
            listOf(
                RatingStarState.FULL,
                RatingStarState.FULL,
                RatingStarState.FULL,
                RatingStarState.FULL,
                RatingStarState.EMPTY
            ),
            resolveRatingStarStates(4.0f)
        )
        assertEquals(
            List(5) { RatingStarState.EMPTY },
            resolveRatingStarStates(0f)
        )
    }
}
