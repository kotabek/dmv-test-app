package com.camototest.domain.model

/** ANDROID_APP_SPEC.md §6. Sourced from DataStore; never hard-coded at a call site. */
data class ExamConfig(
    val scope: StudyScope = StudyScope.MOTORCYCLE_ONLY,
    val questionCount: Int = 25,
    val passMarkPercent: Int = 80,
    val shuffleOptions: Boolean = true,
    val showTimer: Boolean = false,
)

data class AppSettings(
    val exam: ExamConfig = ExamConfig(),
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    val haptics: Boolean = true,
)

object ConfigRanges {
    val EXAM_LENGTHS = listOf(10, 20, 25, 50)
    const val PASS_MARK_MIN = 70
    const val PASS_MARK_MAX = 100
    const val PASS_MARK_STEP = 5
    val PRACTICE_LENGTHS = listOf(10, 20)

    /** Mastery threshold. DATA_MODEL.md §6. */
    const val MASTERY_STREAK = 3
}
