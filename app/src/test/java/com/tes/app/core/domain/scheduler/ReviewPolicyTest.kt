package com.tes.app.core.domain.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class ReviewPolicyTest {

    @Test
    fun masteredReducesWeightAndClampsAtMinimum() {
        val now = 1_700_000_000_000L
        val state = ReviewPolicy.computeNextState(
            currentWeight = 0.25,
            difficulty = 1,
            outcome = ReviewOutcome.MASTERED,
            nowMillis = now
        )
        assertEquals(ReviewPolicy.MIN_WEIGHT, state.masteryWeight, 0.0001)
        assertTrue(state.nextDueAt >= now + TimeUnit.HOURS.toMillis(96L))
    }

    @Test
    fun repeatSoonBoostsWeightAndClampsAtMaximum() {
        val now = 1_700_000_000_000L
        val state = ReviewPolicy.computeNextState(
            currentWeight = 3.5,
            difficulty = 3,
            outcome = ReviewOutcome.REPEAT_SOON,
            nowMillis = now
        )
        assertEquals(ReviewPolicy.MAX_WEIGHT, state.masteryWeight, 0.0001)
        assertEquals(now + TimeUnit.MINUTES.toMillis(45L), state.nextDueAt)
    }

    @Test
    fun higherDifficultyHasShorterIntervalOnMastered() {
        val now = 1_700_000_000_000L
        val easy = ReviewPolicy.computeNextState(1.0, difficulty = 1, ReviewOutcome.MASTERED, now)
        val hard = ReviewPolicy.computeNextState(1.0, difficulty = 3, ReviewOutcome.MASTERED, now)
        assertTrue(hard.nextDueAt < easy.nextDueAt)
    }

    @Test
    fun selectWeightedPrioritizesHigherWeightItems() {
        assertNull(ReviewPolicy.selectWeighted<String>(emptyList()))

        val candidates = listOf(
            WeightedCandidate("alta", 9.0),
            WeightedCandidate("baja", 1.0)
        )
        val rng = Random(42)
        var highCount = 0
        repeat(1000) {
            if (ReviewPolicy.selectWeighted(candidates, rng) == "alta") {
                highCount++
            }
        }
        assertTrue("Se esperaba >800 selecciones para 'alta', obtuvo $highCount", highCount > 800)
    }
}
