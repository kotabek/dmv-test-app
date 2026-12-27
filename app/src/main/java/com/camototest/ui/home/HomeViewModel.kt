package com.camototest.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camototest.data.local.ExamDao
import com.camototest.data.prefs.SettingsStore
import com.camototest.data.repository.ProgressRepository
import com.camototest.data.repository.QuestionRepository
import com.camototest.domain.model.Coverage
import com.camototest.domain.model.StudyScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    settingsStore: SettingsStore,
    questionRepository: QuestionRepository,
    progressRepository: ProgressRepository,
    examDao: ExamDao,
) : ViewModel() {

    data class State(
        val scope: StudyScope = StudyScope.MOTORCYCLE_ONLY,
        val coverage: Coverage = Coverage(),
        val reviewCount: Int = 0,
        val streak: Int = 0,
        /** Null until at least one exam has been submitted — render the zero state, not 0%. */
        val readinessPercent: Int? = null,
        val examsCounted: Int = 0,
    ) {
        val verdict: Verdict?
            get() = readinessPercent?.let {
                when {
                    it < 70 -> Verdict.KEEP_STUDYING
                    it < 80 -> Verdict.ALMOST
                    else -> Verdict.PASSING
                }
            }
    }

    enum class Verdict { KEEP_STUDYING, ALMOST, PASSING }

    private val scope = settingsStore.examConfig.map { it.scope }.distinctUntilChanged()

    val state: StateFlow<State> = combine(
        scope,
        scope.flatMapLatest { questionRepository.observeCoverage(it) },
        scope.flatMapLatest { questionRepository.observeReviewCount(it) },
        progressRepository.observeStreak(),
        examDao.observeRecentSubmitted(READINESS_WINDOW),
    ) { studyScope, coverage, reviewCount, streak, exams ->
        // DATA_MODEL.md §7: average score% of the last 5 submitted attempts.
        val scored = exams.filter { it.questionCount > 0 }
        State(
            scope = studyScope,
            coverage = coverage,
            reviewCount = reviewCount,
            streak = streak,
            readinessPercent = scored
                .takeIf { it.isNotEmpty() }
                ?.map { it.correctCount * 100 / it.questionCount }
                ?.average()
                ?.toInt(),
            examsCounted = scored.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = State(),
    )

    private companion object {
        const val READINESS_WINDOW = 5
    }
}
