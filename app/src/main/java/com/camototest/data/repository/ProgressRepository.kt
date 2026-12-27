package com.camototest.data.repository

import androidx.room.withTransaction
import com.camototest.data.local.AppDatabase
import com.camototest.domain.model.ConfigRanges
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class ProgressRepository @Inject constructor(
    private val db: AppDatabase,
    private val clock: Clock,
) {
    private val statsDao get() = db.statsDao()

    suspend fun recordAnswer(questionId: String, correct: Boolean) = withContext(Dispatchers.IO) {
        val now = clock.millis()
        statsDao.recordAnswer(
            questionId = questionId,
            correct = correct,
            now = now,
            localDate = LocalDate.now(clock).format(DAY),
            masteryStreak = ConfigRanges.MASTERY_STREAK,
        )
    }

    /**
     * Consecutive local calendar days with at least one answer. Derived from the recorded
     * days every time it is read, so a time-zone change or clock adjustment cannot corrupt a
     * counter. Today not being present does not break the streak until the day ends.
     */
    fun observeStreak(): Flow<Int> =
        statsDao.observeRecentDays(limit = STREAK_WINDOW_DAYS).map { recorded ->
            val days = recorded.toHashSet()
            val today = LocalDate.now(clock)
            var cursor = if (days.contains(today.format(DAY))) today else today.minusDays(1)
            var streak = 0
            while (days.contains(cursor.format(DAY)) && streak < STREAK_WINDOW_DAYS) {
                streak++
                cursor = cursor.minusDays(1)
            }
            streak
        }

    /** ANDROID_APP_SPEC.md §3.7. Clears progress; the bundled bank is untouched. */
    suspend fun resetProgress() = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.examDao().clearAnswers()
            db.examDao().clearAttempts()
            statsDao.clearStats()
            statsDao.clearDays()
        }
    }

    private companion object {
        val DAY: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        const val STREAK_WINDOW_DAYS = 730
    }
}
