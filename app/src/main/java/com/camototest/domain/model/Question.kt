package com.camototest.domain.model

data class Category(
    val id: String,
    val name: String,
    val handbook: Handbook,
    val description: String?,
    val sortOrder: Int,
)

data class Question(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val handbook: Handbook,
    val difficulty: Difficulty,
    val style: QuestionStyle,
    val text: String,
    /** Bank order. Never render this directly when a shuffled order has been persisted. */
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val handbookSection: String?,
    val handbookPage: Int?,
    val tags: List<String>,
    val isOfficialDmvSample: Boolean,
) {
    val correctOption: String get() = options[correctIndex]
    val isTricky: Boolean get() = style != QuestionStyle.DIRECT
}

/**
 * What the practice/exam UI renders. Grading compares option *text*, never indices across a
 * shuffle (DATA_MODEL.md §3 and §8).
 */
data class PresentedQuestion(
    val question: Question,
    val shownOptions: List<String>,
    val selected: String? = null,
) {
    val isAnswered: Boolean get() = selected != null
    val isCorrect: Boolean get() = selected == question.correctOption
}

/** Per-question progress. DATA_MODEL.md §2.3. */
data class QuestionProgress(
    val questionId: String,
    val timesSeen: Int = 0,
    val timesCorrect: Int = 0,
    val timesWrong: Int = 0,
    val consecutiveCorrect: Int = 0,
    val lastSeenAt: Long = 0L,
    val lastCorrectAt: Long? = null,
    val mastered: Boolean = false,
)

/** Coverage within the active scope. Denominator is 480, 541 or 1021. */
data class Coverage(
    val total: Int = 0,
    val seen: Int = 0,
    val mastered: Int = 0,
)

data class CategoryMastery(
    val category: Category,
    val total: Int,
    val mastered: Int,
    val seen: Int,
) {
    val masteryPercent: Int get() = if (total == 0) 0 else mastered * 100 / total
}
