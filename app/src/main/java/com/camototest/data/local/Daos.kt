package com.camototest.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Projection used by the selector; carries just enough to weight a question. */
data class QuestionPickRow(
    val id: String,
    val categoryId: String,
    val timesSeen: Int,
    val timesWrong: Int,
    val mastered: Boolean,
)

data class CoverageRow(
    val total: Int,
    val seen: Int,
    val mastered: Int,
)

data class CategoryMasteryRow(
    val id: String,
    val name: String,
    val handbook: String,
    val description: String?,
    val sortOrder: Int,
    val total: Int,
    val mastered: Int,
    val seen: Int,
)

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun clear()

    @Query("SELECT * FROM categories ORDER BY sort_order")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sort_order")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: String): CategoryEntity?
}

@Dao
interface QuestionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<QuestionEntity>)

    @Query("DELETE FROM questions")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE handbook IN (:handbooks)")
    suspend fun countInScope(handbooks: List<String>): Int

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun byIds(ids: List<String>): List<QuestionEntity>

    @Query("SELECT id FROM questions")
    suspend fun allIds(): List<String>

    /**
     * DATA_MODEL.md §5 step 0: scope is applied here, in the query, so no caller can bypass
     * it. `styleMode` matches [com.camototest.domain.model.StyleFilter.sqlMode]:
     * 0 = all, 1 = direct only, 2 = everything but direct.
     */
    @Query(
        """
        SELECT q.id AS id,
               q.category_id AS categoryId,
               COALESCE(s.times_seen, 0) AS timesSeen,
               COALESCE(s.times_wrong, 0) AS timesWrong,
               COALESCE(s.mastered, 0) AS mastered
        FROM questions q
        LEFT JOIN question_stats s ON s.question_id = q.id
        WHERE q.handbook IN (:handbooks)
          AND (:allCategories = 1 OR q.category_id IN (:categoryIds))
          AND (
                :styleMode = 0
                OR (:styleMode = 1 AND q.style = 'direct')
                OR (:styleMode = 2 AND q.style <> 'direct')
              )
        """,
    )
    suspend fun pickPool(
        handbooks: List<String>,
        allCategories: Int,
        categoryIds: List<String>,
        styleMode: Int,
    ): List<QuestionPickRow>

    @Query(
        """
        SELECT
          (SELECT COUNT(*) FROM questions WHERE handbook IN (:handbooks)) AS total,
          (SELECT COUNT(*) FROM question_stats s
             JOIN questions q ON q.id = s.question_id
            WHERE q.handbook IN (:handbooks) AND s.times_seen > 0) AS seen,
          (SELECT COUNT(*) FROM question_stats s
             JOIN questions q ON q.id = s.question_id
            WHERE q.handbook IN (:handbooks) AND s.mastered = 1) AS mastered
        """,
    )
    fun observeCoverage(handbooks: List<String>): Flow<CoverageRow>

    @Query(
        """
        SELECT c.id AS id,
               c.name AS name,
               c.handbook AS handbook,
               c.description AS description,
               c.sort_order AS sortOrder,
               COUNT(q.id) AS total,
               SUM(CASE WHEN s.mastered = 1 THEN 1 ELSE 0 END) AS mastered,
               SUM(CASE WHEN COALESCE(s.times_seen, 0) > 0 THEN 1 ELSE 0 END) AS seen
        FROM categories c
        JOIN questions q ON q.category_id = c.id
        LEFT JOIN question_stats s ON s.question_id = q.id
        WHERE c.handbook IN (:handbooks)
        GROUP BY c.id
        ORDER BY c.sort_order
        """,
    )
    fun observeCategoryMastery(handbooks: List<String>): Flow<List<CategoryMasteryRow>>

    /** Review queue: wrong at least once and not since mastered. DATA_MODEL.md §6. */
    @Query(
        """
        SELECT q.id FROM questions q
        JOIN question_stats s ON s.question_id = q.id
        WHERE q.handbook IN (:handbooks)
          AND s.times_wrong > 0
          AND s.mastered = 0
        ORDER BY s.times_wrong DESC, s.last_seen_at ASC
        LIMIT :limit
        """,
    )
    suspend fun reviewQueueIds(handbooks: List<String>, limit: Int): List<String>

    @Query(
        """
        SELECT COUNT(*) FROM questions q
        JOIN question_stats s ON s.question_id = q.id
        WHERE q.handbook IN (:handbooks)
          AND s.times_wrong > 0
          AND s.mastered = 0
        """,
    )
    fun observeReviewCount(handbooks: List<String>): Flow<Int>
}

@Dao
abstract class StatsDao {
    @Query("SELECT * FROM question_stats WHERE question_id = :id")
    abstract suspend fun byId(id: String): QuestionStatsEntity?

    @Upsert
    abstract suspend fun upsert(row: QuestionStatsEntity)

    @Upsert
    abstract suspend fun upsertDay(row: StudyDayEntity)

    @Query("SELECT local_date FROM study_days ORDER BY local_date DESC LIMIT :limit")
    abstract fun observeRecentDays(limit: Int): Flow<List<String>>

    @Query("DELETE FROM question_stats")
    abstract suspend fun clearStats()

    @Query("DELETE FROM study_days")
    abstract suspend fun clearDays()

    @Query("DELETE FROM question_stats WHERE question_id NOT IN (SELECT id FROM questions)")
    abstract suspend fun pruneOrphans()

    /**
     * DATA_MODEL.md §6: `mastered` is recomputed in the same transaction that writes the
     * answer, so the denormalized column can never disagree with `consecutive_correct`.
     */
    @Transaction
    open suspend fun recordAnswer(
        questionId: String,
        correct: Boolean,
        now: Long,
        localDate: String,
        masteryStreak: Int,
    ) {
        val current = byId(questionId) ?: QuestionStatsEntity(questionId = questionId)
        val consecutive = if (correct) current.consecutiveCorrect + 1 else 0
        upsert(
            current.copy(
                timesSeen = current.timesSeen + 1,
                timesCorrect = current.timesCorrect + if (correct) 1 else 0,
                timesWrong = current.timesWrong + if (correct) 0 else 1,
                consecutiveCorrect = consecutive,
                lastSeenAt = now,
                lastCorrectAt = if (correct) now else current.lastCorrectAt,
                mastered = consecutive >= masteryStreak,
            ),
        )
        upsertDay(StudyDayEntity(localDate))
    }
}

@Dao
interface ExamDao {
    @Upsert
    suspend fun upsertAttempt(row: ExamAttemptEntity)

    @Upsert
    suspend fun upsertAnswers(rows: List<ExamAnswerEntity>)

    @Query("SELECT * FROM exam_attempts WHERE submitted_at IS NOT NULL ORDER BY submitted_at DESC LIMIT :limit")
    fun observeRecentSubmitted(limit: Int): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE submitted_at IS NULL LIMIT 1")
    suspend fun inProgress(): ExamAttemptEntity?

    @Query("DELETE FROM exam_answers")
    suspend fun clearAnswers()

    @Query("DELETE FROM exam_attempts")
    suspend fun clearAttempts()
}
