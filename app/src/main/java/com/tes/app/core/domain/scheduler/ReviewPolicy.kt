package com.tes.app.core.domain.scheduler

import java.util.concurrent.TimeUnit
import kotlin.random.Random

enum class ReviewOutcome {
    MASTERED,
    REPEAT_SOON
}

data class NextReviewState(
    val masteryWeight: Double,
    val nextDueAt: Long
)

data class WeightedCandidate<T>(
    val value: T,
    val weight: Double
)

object ReviewPolicy {

    const val MIN_WEIGHT = 0.20
    const val MAX_WEIGHT = 4.00

    fun computeNextState(
        currentWeight: Double,
        difficulty: Int,
        outcome: ReviewOutcome,
        nowMillis: Long = System.currentTimeMillis()
    ): NextReviewState {
        val safeDifficulty = difficulty.coerceIn(1, 3)
        val safeWeight = currentWeight.coerceIn(MIN_WEIGHT, MAX_WEIGHT)

        return when (outcome) {
            ReviewOutcome.MASTERED -> {
                val reducedWeight = (safeWeight * 0.55).coerceAtLeast(MIN_WEIGHT)
                val baseHours = when (safeDifficulty) {
                    1 -> 96L
                    3 -> 36L
                    else -> 60L
                }
                val bonusHours = ((1.0 / reducedWeight) * 12.0).toLong().coerceAtMost(240L)
                NextReviewState(
                    masteryWeight = reducedWeight,
                    nextDueAt = nowMillis + TimeUnit.HOURS.toMillis(baseHours + bonusHours)
                )
            }

            ReviewOutcome.REPEAT_SOON -> {
                val boostedWeight = (safeWeight * 1.45).coerceAtMost(MAX_WEIGHT)
                val cooldownMinutes = when (safeDifficulty) {
                    3 -> 45L
                    2 -> 90L
                    else -> 120L
                }
                NextReviewState(
                    masteryWeight = boostedWeight,
                    nextDueAt = nowMillis + TimeUnit.MINUTES.toMillis(cooldownMinutes)
                )
            }
        }
    }

    /**
     * Seleccion aleatoria proporcional al peso (mastery_weight * difficulty).
     * Evita tanto el determinismo estricto como la aleatoriedad plana.
     */
    fun <T> selectWeighted(
        candidates: List<WeightedCandidate<T>>,
        random: Random = Random.Default
    ): T? {
        if (candidates.isEmpty()) return null
        val sanitized = candidates.map { it.copy(weight = it.weight.coerceAtLeast(0.01)) }
        val totalWeight = sanitized.sumOf { it.weight }
        var threshold = random.nextDouble(totalWeight)
        for (candidate in sanitized) {
            threshold -= candidate.weight
            if (threshold <= 0.0) return candidate.value
        }
        return sanitized.last().value
    }
}
