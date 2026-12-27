package com.camototest.domain

import com.camototest.domain.usecase.QuestionSelector
import com.camototest.domain.usecase.QuestionSelector.Candidate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionSelectorTest {

    private fun pool(perCategory: Map<String, Int>): List<Candidate> =
        perCategory.flatMap { (category, size) ->
            (0 until size).map { i ->
                Candidate(
                    id = "$category-$i",
                    categoryId = category,
                    timesSeen = 0,
                    timesWrong = 0,
                    mastered = false,
                )
            }
        }

    @Test
    fun `quotas sum exactly to the target`() {
        val sizes = mapOf("a" to 40, "b" to 17, "c" to 3, "d" to 120, "e" to 9)
        for (target in 1..60) {
            val quotas = QuestionSelector.categoryQuotas(sizes, target)
            assertEquals("target=$target", target, quotas.values.sum())
        }
    }

    @Test
    fun `quota never exceeds the category size`() {
        val sizes = mapOf("tiny" to 1, "small" to 2, "big" to 200)
        val quotas = QuestionSelector.categoryQuotas(sizes, 25)
        sizes.forEach { (id, size) ->
            assertTrue("$id over-allocated", quotas.getValue(id) <= size)
        }
    }

    @Test
    fun `target larger than the pool clamps to the pool size`() {
        val sizes = mapOf("a" to 3, "b" to 4)
        val quotas = QuestionSelector.categoryQuotas(sizes, 100)
        assertEquals(7, quotas.values.sum())
    }

    @Test
    fun `select returns the requested count with no repeats`() {
        val candidates = pool(mapOf("gear" to 30, "turns" to 25, "signs" to 60))
        repeat(50) { seed ->
            val picked = QuestionSelector.select(candidates, 25, Random(seed))
            assertEquals(25, picked.size)
            assertEquals("duplicate in seed=$seed", 25, picked.toSet().size)
        }
    }

    @Test
    fun `select is proportional to category size`() {
        val candidates = pool(mapOf("big" to 300, "small" to 100))
        val picked = QuestionSelector.select(candidates, 20, Random(7))
        val big = picked.count { it.startsWith("big-") }
        assertEquals(15, big)
        assertEquals(5, picked.size - big)
    }

    @Test
    fun `weights follow the documented formula`() {
        val base = Candidate("q", "c", timesSeen = 4, timesWrong = 0, mastered = false)
        assertEquals(1.0, QuestionSelector.weight(base), 1e-9)
        assertEquals(
            3.0,
            QuestionSelector.weight(base.copy(timesWrong = 2)),
            1e-9,
        )
        assertEquals(
            2.0,
            QuestionSelector.weight(base.copy(timesSeen = 0)),
            1e-9,
        )
        assertEquals(
            0.5,
            QuestionSelector.weight(base.copy(mastered = true)),
            1e-9,
        )
    }

    @Test
    fun `a mastered question is still reachable`() {
        val candidates = pool(mapOf("c" to 10)).map { it.copy(mastered = true) }
        val everPicked = (0 until 200)
            .flatMap { QuestionSelector.select(candidates, 3, Random(it)) }
            .toSet()
        assertEquals(10, everPicked.size)
    }

    @Test
    fun `missed questions surface more often than fresh ones`() {
        val candidates = (0 until 50).map {
            Candidate(
                id = "q$it",
                categoryId = "c",
                timesSeen = 5,
                timesWrong = if (it < 10) 1 else 0,
                mastered = false,
            )
        }
        val missedPicks = (0 until 400)
            .flatMap { QuestionSelector.select(candidates, 10, Random(it)) }
            .count { it.removePrefix("q").toInt() < 10 }
        // 10 of 50 questions carry 3x weight; a fair draw would give about 80 of 4000.
        assertTrue("missed questions were picked $missedPicks times", missedPicks > 1200)
    }

    @Test
    fun `empty pool yields an empty set rather than throwing`() {
        assertEquals(emptyList<String>(), QuestionSelector.select(emptyList(), 25, Random(1)))
    }
}
