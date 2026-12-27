package com.camototest.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camototest.data.prefs.SettingsStore
import com.camototest.data.repository.QuestionRepository
import com.camototest.domain.model.CategoryMastery
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.StyleFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PracticeViewModel @Inject constructor(
    settingsStore: SettingsStore,
    questionRepository: QuestionRepository,
) : ViewModel() {

    data class State(
        val scope: StudyScope = StudyScope.MOTORCYCLE_ONLY,
        val categories: List<CategoryMastery> = emptyList(),
        val weakCategoryIds: List<String> = emptyList(),
    )

    private val scope = settingsStore.examConfig.map { it.scope }.distinctUntilChanged()

    val state: StateFlow<State> = combine(
        scope,
        scope.flatMapLatest { questionRepository.observeCategoryMastery(it) },
        scope.flatMapLatest { questionRepository.observeWeakCategories(it) },
    ) { studyScope, categories, weak ->
        State(
            scope = studyScope,
            categories = categories,
            weakCategoryIds = weak.map { it.category.id },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), State())

    private val _selectedStyle = MutableStateFlow(StyleFilter.ALL)
    val selectedStyle: StateFlow<StyleFilter> = _selectedStyle.asStateFlow()

    private val _selectedLength = MutableStateFlow<Int?>(10)

    /** Null means "all questions in the chosen topic". */
    val selectedLength: StateFlow<Int?> = _selectedLength.asStateFlow()

    fun setStyle(style: StyleFilter) {
        _selectedStyle.value = style
    }

    fun setLength(length: Int?) {
        _selectedLength.value = length
    }
}
