package com.camototest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camototest.data.seed.BankSeeder
import com.camototest.data.prefs.SettingsStore
import com.camototest.domain.model.AppSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AppViewModel @Inject constructor(
    private val seeder: BankSeeder,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val _seeded = MutableStateFlow(false)

    /** False only while first-run seeding is in flight; the UI shows a loading state. */
    val seeded: StateFlow<Boolean> = _seeded.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    init {
        viewModelScope.launch {
            runCatching { seeder.seedIfNeeded() }
            _seeded.value = true
        }
    }
}
