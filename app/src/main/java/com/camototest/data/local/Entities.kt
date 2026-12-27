package com.camototest.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * DATA_MODEL.md §2.
 *
 * Deliberate deviation from the spec's table sketch: no SQLite FOREIGN KEY constraints are
 * declared between these tables. Re-seeding replaces content rows with
 * `@Insert(onConflict = REPLACE)`, which SQLite implements as DELETE + INSERT; a declared
 * `questions -> question_stats` foreign key would therefore cascade-delete the user's
 * progress on every bank update, which is exactly what DATA_MODEL.md §4.2 forbids.
 * Referential integrity is maintained by the seeder instead (it prunes orphan stats rows),
 * and the indices the spec asks for are all present.
 */
@Entity(
    tableName = "questions",
    indices = [
        Index("handbook"),
        Index("category_id"),
        Index("difficulty"),
        Index("style"),
        Index("source_type"),
        Index(value = ["handbook", "category_id"]),
    ],
)
data class QuestionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "handbook") val handbook: String,
    @ColumnInfo(name = "difficulty") val difficulty: String,
    @ColumnInfo(name = "style") val style: String,
    @ColumnInfo(name = "question") val question: String,
    @ColumnInfo(name = "options_json") val optionsJson: String,
    @ColumnInfo(name = "correct_index") val correctIndex: Int,
    @ColumnInfo(name = "explanation") val explanation: String,
    @ColumnInfo(name = "handbook_section") val handbookSection: String?,
    @ColumnInfo(name = "handbook_page") val handbookPage: Int?,
    @ColumnInfo(name = "tags_json") val tagsJson: String,
    @ColumnInfo(name = "source_type") val sourceType: String,
    @ColumnInfo(name = "source_ref") val sourceRef: String?,
)

@Entity(tableName = "categories", indices = [Index("handbook")])
data class CategoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "handbook") val handbook: String,
    @ColumnInfo(name = "description") val description: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

/** Progress. Never cleared by a re-seed. */
@Entity(tableName = "question_stats")
data class QuestionStatsEntity(
    @PrimaryKey
    @ColumnInfo(name = "question_id") val questionId: String,
    @ColumnInfo(name = "times_seen") val timesSeen: Int = 0,
    @ColumnInfo(name = "times_correct") val timesCorrect: Int = 0,
    @ColumnInfo(name = "times_wrong") val timesWrong: Int = 0,
    @ColumnInfo(name = "consecutive_correct") val consecutiveCorrect: Int = 0,
    @ColumnInfo(name = "last_seen_at") val lastSeenAt: Long = 0L,
    @ColumnInfo(name = "last_correct_at") val lastCorrectAt: Long? = null,
    @ColumnInfo(name = "mastered") val mastered: Boolean = false,
)

/**
 * One row per local calendar day on which at least one question was answered.
 *
 * Deliberate deviation from DATA_MODEL.md §6, which suggests deriving the streak from
 * `question_stats.last_seen_at`. That column holds only the *latest* answer per question, so
 * a user who drills the same questions every day would lose every earlier day and the streak
 * would read 1 forever. This table is still derived rather than a stored counter — the spec's
 * actual requirement — and is written inside the same transaction as the answer.
 */
@Entity(tableName = "study_days")
data class StudyDayEntity(
    @PrimaryKey
    @ColumnInfo(name = "local_date") val localDate: String,
)

/** Created in schema v1 so that milestone 4 needs no migration. */
@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "submitted_at") val submittedAt: Long?,
    @ColumnInfo(name = "exam_type") val examType: String,
    @ColumnInfo(name = "question_count") val questionCount: Int,
    @ColumnInfo(name = "pass_mark_percent") val passMarkPercent: Int,
    @ColumnInfo(name = "correct_count") val correctCount: Int = 0,
    @ColumnInfo(name = "passed") val passed: Boolean? = null,
    @ColumnInfo(name = "elapsed_ms") val elapsedMs: Long? = null,
)

@Entity(
    tableName = "exam_answers",
    primaryKeys = ["exam_id", "question_id"],
    indices = [Index("exam_id")],
)
data class ExamAnswerEntity(
    @ColumnInfo(name = "exam_id") val examId: String,
    @ColumnInfo(name = "question_id") val questionId: String,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "shuffled_options_json") val shuffledOptionsJson: String,
    @ColumnInfo(name = "selected_option_text") val selectedOptionText: String? = null,
    @ColumnInfo(name = "is_correct") val isCorrect: Boolean? = null,
    @ColumnInfo(name = "flagged") val flagged: Boolean = false,
    @ColumnInfo(name = "answered_at") val answeredAt: Long? = null,
)
