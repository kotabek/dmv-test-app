package com.camototest.data.repository

import com.camototest.data.local.CategoryDao
import com.camototest.data.local.QuestionDao
import com.camototest.data.local.QuestionEntity
import com.camototest.domain.model.Category
import com.camototest.domain.model.CategoryMastery
import com.camototest.domain.model.Coverage
import com.camototest.domain.model.Difficulty
import com.camototest.domain.model.ExamType
import com.camototest.domain.model.Handbook
import com.camototest.domain.model.Question
import com.camototest.domain.model.QuestionStyle
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.StyleFilter
import com.camototest.domain.usecase.QuestionSelector
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Every public method takes a [StudyScope] (or an explicit handbook list) and turns it into a
 * SQL `WHERE handbook IN (...)` before anything else happens. ANDROID_APP_SPEC.md §1.4: scope
 * is enforced here, in the query layer, so no screen can bypass it.
 */
@Singleton
class QuestionRepository @Inject constructor(
    private val questionDao: QuestionDao,
    private val categoryDao: CategoryDao,
    private val json: Json,
) {
    fun observeCoverage(scope: StudyScope): Flow<Coverage> =
        questionDao.observeCoverage(scope.wireIds()).map {
            Coverage(total = it.total, seen = it.seen, mastered = it.mastered)
        }

    fun observeCategoryMastery(scope: StudyScope): Flow<List<CategoryMastery>> =
        questionDao.observeCategoryMastery(scope.wireIds()).map { rows ->
            rows.map { row ->
                CategoryMastery(
                    category = Category(
                        id = row.id,
                        name = row.name,
                        handbook = Handbook.fromWire(row.handbook),
                        description = row.description,
                        sortOrder = row.sortOrder,
                    ),
                    total = row.total,
                    mastered = row.mastered,
                    seen = row.seen,
                )
            }
        }

    fun observeReviewCount(scope: StudyScope): Flow<Int> =
        questionDao.observeReviewCount(scope.wireIds())

    /** Weak topics: lowest mastery %, counting only categories with at least one seen question. */
    fun observeWeakCategories(scope: StudyScope, count: Int = 3): Flow<List<CategoryMastery>> =
        observeCategoryMastery(scope).map { list ->
            list.filter { it.seen > 0 }
                .sortedWith(compareBy({ it.masteryPercent }, { -it.total }))
                .take(count)
        }

    fun observeCategoryCount(scope: StudyScope): Flow<Int> =
        observeCategoryMastery(scope).map { it.size }

    /** Convenience for screens that need both at once without two collectors. */
    fun observeCoverageAndReview(scope: StudyScope): Flow<Pair<Coverage, Int>> =
        combine(observeCoverage(scope), observeReviewCount(scope)) { a, b -> a to b }

    /**
     * DATA_MODEL.md §5, used for both practice sets and (from milestone 4) exams.
     *
     * @param handbooks already-resolved scope. Callers pass `scope.wireIds()` or
     *   `examType.wireIds()`; there is no overload that defaults to "everything".
     * @param categoryIds null or empty means every category in scope.
     */
    suspend fun buildSet(
        handbooks: List<String>,
        categoryIds: List<String>?,
        styleFilter: StyleFilter,
        size: Int,
        random: Random = Random.Default,
    ): List<Question> = withContext(Dispatchers.IO) {
        // Room rejects an empty IN list, so the "every category" case is flagged separately.
        val all = categoryIds.isNullOrEmpty()
        val pool = questionDao.pickPool(
            handbooks = handbooks,
            allCategories = if (all) 1 else 0,
            categoryIds = if (all) listOf("") else categoryIds,
            styleMode = styleFilter.sqlMode,
        )
            .map {
                QuestionSelector.Candidate(
                    id = it.id,
                    categoryId = it.categoryId,
                    timesSeen = it.timesSeen,
                    timesWrong = it.timesWrong,
                    mastered = it.mastered,
                )
            }
        // Clamp rather than crash when the requested size exceeds the scoped pool.
        val ids = QuestionSelector.select(pool, minOf(size, pool.size), random)
        hydrate(ids)
    }

    /** Review queue, ordered worst-first by the DAO. DATA_MODEL.md §6. */
    suspend fun reviewSet(scope: StudyScope, limit: Int): List<Question> =
        withContext(Dispatchers.IO) {
            hydrate(questionDao.reviewQueueIds(scope.wireIds(), limit))
        }

    suspend fun questionsInScope(scope: StudyScope): Int =
        withContext(Dispatchers.IO) { questionDao.countInScope(scope.wireIds()) }

    suspend fun totalQuestions(): Int = withContext(Dispatchers.IO) { questionDao.count() }

    /** Fetches full rows and restores the order of [ids], which `IN (...)` does not preserve. */
    private suspend fun hydrate(ids: List<String>): List<Question> {
        if (ids.isEmpty()) return emptyList()
        val names = categoryDao.getAll().associate { it.id to it.name }
        val rows = questionDao.byIds(ids).associateBy { it.id }
        return ids.mapNotNull { id -> rows[id]?.toDomain(names[rows[id]!!.categoryId].orEmpty()) }
    }

    private fun QuestionEntity.toDomain(categoryName: String) = Question(
        id = id,
        categoryId = categoryId,
        categoryName = categoryName,
        handbook = Handbook.fromWire(handbook),
        difficulty = Difficulty.fromWire(difficulty),
        style = QuestionStyle.fromWire(style),
        text = question,
        options = json.decodeFromString<List<String>>(optionsJson),
        correctIndex = correctIndex,
        explanation = explanation,
        handbookSection = handbookSection,
        handbookPage = handbookPage,
        tags = json.decodeFromString<List<String>>(tagsJson),
        isOfficialDmvSample = sourceType == "dmv_sample_test",
    )
}

internal fun StudyScope.wireIds(): List<String> = handbooks.map { it.wireId }

internal fun ExamType.wireIds(): List<String> = handbooks.map { it.wireId }
