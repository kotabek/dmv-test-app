package com.camototest.domain

import com.camototest.domain.model.ConfigRanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mirrors the transition rules in StatsDao.recordAnswer so the mastery definition in
 * DATA_MODEL.md §6 is pinned by a test that needs no device.
 */
private data class Stats(
    val timesSeen: Int = 0,
    val timesCorrect: Int = 0,
    val timesWrong: Int = 0,
    val consecutiveCorrect: Int = 0,
    val mastered: Boolean = false,
)

private fun Stats.answer(correct: Boolean): Stats {
    val consecutive = if (correct) consecutiveCorrect + 1 else 0
    return copy(
        timesSeen = timesSeen + 1,
        timesCorrect = timesCorrect + if (correct) 1 else 0,
        timesWrong = timesWrong + if (correct) 0 else 1,
        consecutiveCorrect = consecutive,
        mastered = consecutive >= ConfigRanges.MASTERY_STREAK,
    )
}

class MasteryTest {

    @Test
    fun `three consecutive correct answers master a question`() {
        var s = Stats()
        s = s.answer(true)
        assertFalse(s.mastered)
        s = s.answer(true)
        assertFalse(s.mastered)
        s = s.answer(true)
        assertTrue(s.mastered)
    }

    @Test
    fun `a wrong answer resets the streak and unmasters`() {
        var s = Stats()
        repeat(3) { s = s.answer(true) }
        assertTrue(s.mastered)

        s = s.answer(false)
        assertFalse(s.mastered)
        assertEquals(0, s.consecutiveCorrect)
        assertEquals(1, s.timesWrong)
    }

    @Test
    fun `needs review means wrong at least once and not since mastered`() {
        var s = Stats()
        s = s.answer(false)
        assertTrue(s.timesWrong > 0 && !s.mastered)

        repeat(3) { s = s.answer(true) }
        assertFalse(s.timesWrong > 0 && !s.mastered)
        // The historical wrong answer is kept; only the mastery flag clears the queue.
        assertEquals(1, s.timesWrong)
    }

    @Test
    fun `counters accumulate across a mixed run`() {
        var s = Stats()
        listOf(true, false, true, true, false, true, true, true).forEach { s = s.answer(it) }
        assertEquals(8, s.timesSeen)
        assertEquals(6, s.timesCorrect)
        assertEquals(2, s.timesWrong)
        assertEquals(3, s.consecutiveCorrect)
        assertTrue(s.mastered)
    }
}
