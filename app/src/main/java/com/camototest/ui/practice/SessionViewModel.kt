package com.camototest.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camototest.data.prefs.SettingsStore
import com.camototest.data.repository.ProgressRepository
import com.camototest.data.repository.QuestionRepository
import com.camototest.data.repository.wireIds
import com.camototest.domain.model.PresentedQuestion
import com.camototest.domain.model.Question
import com.camototest.domain.model.StyleFilter
import com.camototest.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives both the practice loop (ANDROID_APP_SPEC.md §3.4) and the review queue (§3.5): same
 * interaction, different source of questions.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val questionRepository: QuestionRepository,
    private val progressRepository: ProgressRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    data class State(
        val loading: Boolean = true,
        val isReview: Boolean = false,
        val items: List<PresentedQuestion> = emptyList(),
        val index: Int = 0,
        /** True once the current item has been answered and feedback is on screen. */
        val revealed: Boolean = false,
        val finished: Boolean = false,
        val hapticsEnabled: Boolean = true,
    ) {
        val current: PresentedQuestion? get() = items.getOrNull(index)
        val total: Int get() = items.size
        val correctCount: Int get() = items.count { it.isAnswered && it.isCorrect }
        val answeredCount: Int get() = items.count { it.isAnswered }
        val isLast: Boolean get() = index >= items.lastIndex
        val isEmpty: Boolean get() = !loading && items.isEmpty()
    }

    private val mode: String = savedStateHandle[Routes.ARG_MODE] ?: Routes.MODE_PRACTICE
    private val categoryArg: String =
        savedStateHandle[Routes.ARG_CATEGORY] ?: Routes.ALL_TOPICS
    private val styleArg: StyleFilter = runCatching {
        StyleFilter.valueOf(savedStateHandle[Routes.ARG_STYLE] ?: StyleFilter.ALL.name)
    }.getOrDefault(StyleFilter.ALL)
    private val sizeArg: Int = savedStateHandle[Routes.ARG_SIZE] ?: 10

    /**
     * Stable per-session seed. Kept in [SavedStateHandle] so the option order survives both
     * rotation and process death — a selection that appears to jump to a different answer is
     * the classic bug here (DATA_MODEL.md §8).
     */
    private val sessionSeed: Long = savedStateHandle.get<Long>(KEY_SEED)
        ?: Random.nextLong().also { savedStateHandle[KEY_SEED] = it }

    private val _state = MutableStateFlow(State(isReview = mode == Routes.MODE_REVIEW))
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val settings = settingsStore.currentSettings()
        val scope = settings.exam.scope

        val questions: List<Question> = if (mode == Routes.MODE_REVIEW) {
            questionRepository.reviewSet(scope, limit = effectiveSize())
        } else {
            val categoryIds = when (categoryArg) {
                Routes.ALL_TOPICS -> null
                Routes.WEAK_TOPICS ->
                    questionRepository.observeWeakCategories(scope).first()
                        .map { it.category.id }
                        .ifEmpty { null }
                else -> listOf(categoryArg)
            }
            questionRepository.buildSet(
                handbooks = scope.wireIds(),
                categoryIds = categoryIds,
                styleFilter = styleArg,
                size = effectiveSize(),
                random = Random(sessionSeed),
            )
        }

        _state.update {
            it.copy(
                loading = false,
                items = questions.map { question ->
                    PresentedQuestion(
                        question = question,
                        shownOptions = if (settings.exam.shuffleOptions) {
                            question.options.shuffled(Random(sessionSeed xor question.id.hashCode().toLong()))
                        } else {
                            question.options
                        },
                    )
                },
                hapticsEnabled = settings.haptics,
            )
        }
    }

    private fun effectiveSize(): Int = if (sizeArg <= 0) DEFAULT_SIZE else sizeArg

    /** AC 3.4.1: feedback appears on the first tap and the selection cannot then be changed. */
    fun answer(optionText: String) {
        val snapshot = _state.value
        if (snapshot.revealed) return
        val current = snapshot.current ?: return
        if (current.isAnswered) return

        val answered = current.copy(selected = optionText)
        _state.update { s ->
            s.copy(
                items = s.items.toMutableList().also { it[s.index] = answered },
                revealed = true,
            )
        }
        viewModelScope.launch {
            progressRepository.recordAnswer(answered.question.id, answered.isCorrect)
        }
    }

    fun next() {
        _state.update { s ->
            if (s.isLast) s.copy(finished = true) else s.copy(index = s.index + 1, revealed = false)
        }
    }

    private companion object {
        const val KEY_SEED = "session_seed"
        const val DEFAULT_SIZE = 10
    }
}
