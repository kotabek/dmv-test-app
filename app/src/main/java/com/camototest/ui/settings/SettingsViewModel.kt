package com.camototest.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camototest.data.prefs.SettingsStore
import com.camototest.data.repository.ProgressRepository
import com.camototest.data.seed.BankSeeder
import com.camototest.domain.model.AppSettings
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val progressRepository: ProgressRepository,
    private val seeder: BankSeeder,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings(),
    )

    private val _bankInfo = MutableStateFlow<BankSeeder.BankInfo?>(null)
    val bankInfo: StateFlow<BankSeeder.BankInfo?> = _bankInfo.asStateFlow()

    init {
        viewModelScope.launch { _bankInfo.value = runCatching { seeder.bankInfo() }.getOrNull() }
    }

    fun setScope(scope: StudyScope) = launch { settingsStore.setScope(scope) }
    fun setQuestionCount(value: Int) = launch { settingsStore.setQuestionCount(value) }
    fun setPassMark(value: Int) = launch { settingsStore.setPassMark(value) }
    fun setShuffle(value: Boolean) = launch { settingsStore.setShuffleOptions(value) }
    fun setShowTimer(value: Boolean) = launch { settingsStore.setShowTimer(value) }
    fun setTheme(value: ThemePreference) = launch { settingsStore.setTheme(value) }
    fun setDynamicColor(value: Boolean) = launch { settingsStore.setDynamicColor(value) }
    fun setHaptics(value: Boolean) = launch { settingsStore.setHaptics(value) }
    fun resetProgress() = launch { progressRepository.resetProgress() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
