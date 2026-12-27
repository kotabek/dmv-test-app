package com.camototest.domain.usecase

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure selection maths for exams and practice sets (DATA_MODEL.md §5). No Android, no Room —
 * so the quota and weighting rules can be unit-tested directly.
 *
 * Scoping by handbook is *not* done here: it happens in the SQL that produces [Candidate]s,
 * which is the whole point of DATA_MODEL.md §5 step 0.
 */
object QuestionSelector {

    data class Candidate(
        val id: String,
        val categoryId: String,
        val timesSeen: Int,
        val timesWrong: Int,
        val mastered: Boolean,
    )

    const val MIN_WEIGHT = 0.25

    /**
     * ```
     * weight = 1.0
     *       + 2.0 * (timesWrong > 0)   // ever missed
     *       + 1.0 * (timesSeen == 0)   // never seen
     *       - 0.5 * (mastered)         // floor at 0.25
     * ```
     * A mastered question must still be reachable: this is a mock exam, not a drill.
     */
    fun weight(candidate: Candidate): Double {
        var w = 1.0
        if (candidate.timesWrong > 0) w += 2.0
        if (candidate.timesSeen == 0) w += 1.0
        if (candidate.mastered) w -= 0.5
        return max(w, MIN_WEIGHT)
    }

    /**
     * Category-proportional quota with the rounding drift fixed against the largest
     * categories, so the totals land exactly on [target] (clamped to the pool size).
     */
    fun categoryQuotas(categorySizes: Map<String, Int>, target: Int): Map<String, Int> {
        val total = categorySizes.values.sum()
        if (total == 0 || target <= 0) return categorySizes.mapValues { 0 }

        val goal = min(target, total)
        val quotas = categorySizes.mapValues { (_, size) ->
            min(size, (goal.toDouble() * size / total).roundToInt())
        }.toMutableMap()

        val largestFirst = categorySizes.entries.sortedByDescending { it.value }.map { it.key }
        var assigned = quotas.values.sum()
        while (assigned < goal) {
            val key = largestFirst.firstOrNull { quotas.getValue(it) < categorySizes.getValue(it) }
                ?: break
            quotas[key] = quotas.getValue(key) + 1
            assigned++
        }
        while (assigned > goal) {
            val key = largestFirst.firstOrNull { quotas.getValue(it) > 0 } ?: break
            quotas[key] = quotas.getValue(key) - 1
            assigned--
        }
        return quotas
    }

    /**
     * Weighted sampling without replacement (Efraimidis–Spirakis): draw a key of
     * `u^(1/weight)` per candidate and keep the highest [count]. Heavier questions surface
     * more often without ever being guaranteed, and nothing can be drawn twice.
     */
    fun weightedSample(
        candidates: List<Candidate>,
        count: Int,
        random: Random,
    ): List<Candidate> {
        if (count <= 0) return emptyList()
        if (count >= candidates.size) return candidates
        return candidates
            .map { it to random.nextDouble().pow(1.0 / weight(it)) }
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
    }

    /**
     * The full pipeline: proportional quotas, weighted pick inside each category, no repeats,
     * then shuffle the final order. Returns question ids.
     */
    fun select(pool: List<Candidate>, target: Int, random: Random): List<String> {
        if (pool.isEmpty() || target <= 0) return emptyList()
        val byCategory = pool.groupBy { it.categoryId }
        val quotas = categoryQuotas(byCategory.mapValues { it.value.size }, target)
        return byCategory
            .flatMap { (categoryId, candidates) ->
                weightedSample(candidates, quotas[categoryId] ?: 0, random)
            }
            .map { it.id }
            .shuffled(random)
    }
}
