package com.camototest.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.camototest.domain.model.AppSettings
import com.camototest.domain.model.ExamConfig
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.ThemePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private object Keys {
        val SCOPE = stringPreferencesKey("study_scope")
        val QUESTION_COUNT = intPreferencesKey("exam_question_count")
        val PASS_MARK = intPreferencesKey("exam_pass_mark")
        val SHUFFLE = booleanPreferencesKey("shuffle_options")
        val SHOW_TIMER = booleanPreferencesKey("show_timer")
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SEEDED_BANK_VERSION = stringPreferencesKey("seeded_bank_version")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            exam = ExamConfig(
                scope = prefs[Keys.SCOPE]?.let { runCatching { StudyScope.valueOf(it) }.getOrNull() }
                    ?: StudyScope.MOTORCYCLE_ONLY,
                questionCount = prefs[Keys.QUESTION_COUNT] ?: 25,
                passMarkPercent = prefs[Keys.PASS_MARK] ?: 80,
                shuffleOptions = prefs[Keys.SHUFFLE] ?: true,
                showTimer = prefs[Keys.SHOW_TIMER] ?: false,
            ),
            theme = prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            haptics = prefs[Keys.HAPTICS] ?: true,
        )
    }

    val examConfig: Flow<ExamConfig> = settings.map { it.exam }

    suspend fun currentSettings(): AppSettings = settings.first()

    suspend fun setScope(scope: StudyScope) = edit { it[Keys.SCOPE] = scope.name }
    suspend fun setQuestionCount(value: Int) = edit { it[Keys.QUESTION_COUNT] = value }
    suspend fun setPassMark(value: Int) = edit { it[Keys.PASS_MARK] = value }
    suspend fun setShuffleOptions(value: Boolean) = edit { it[Keys.SHUFFLE] = value }
    suspend fun setShowTimer(value: Boolean) = edit { it[Keys.SHOW_TIMER] = value }
    suspend fun setTheme(value: ThemePreference) = edit { it[Keys.THEME] = value.name }
    suspend fun setDynamicColor(value: Boolean) = edit { it[Keys.DYNAMIC_COLOR] = value }
    suspend fun setHaptics(value: Boolean) = edit { it[Keys.HAPTICS] = value }

    suspend fun seededBankVersion(): String? = context.dataStore.data.first()[Keys.SEEDED_BANK_VERSION]

    suspend fun setSeededBankVersion(value: String) = edit { it[Keys.SEEDED_BANK_VERSION] = value }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
