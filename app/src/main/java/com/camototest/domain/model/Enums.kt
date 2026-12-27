package com.camototest.domain.model

/** Which source handbook a question comes from. DATA_MODEL.md §1. */
enum class Handbook(val wireId: String) {
    DL665("DL665"),
    DL600("DL600"),
    ;

    companion object {
        fun fromWire(id: String): Handbook =
            entries.firstOrNull { it.wireId == id }
                ?: error("Unknown handbook id: $id")
    }
}

enum class Difficulty(val wireId: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard"),
    ;

    companion object {
        fun fromWire(id: String): Difficulty =
            entries.firstOrNull { it.wireId == id } ?: MEDIUM
    }
}

/**
 * `direct` is plain recall; the other three are the ones that separate a 78% from an 84%
 * (DATA_MODEL.md §1).
 */
enum class QuestionStyle(val wireId: String) {
    DIRECT("direct"),
    NEGATIVE("negative"),
    SCENARIO("scenario"),
    TRICKY("tricky"),
    ;

    companion object {
        fun fromWire(id: String): QuestionStyle =
            entries.firstOrNull { it.wireId == id } ?: DIRECT
    }
}

/**
 * ANDROID_APP_SPEC.md §1.4. Applied in the repository query layer, never in the UI, so no
 * screen can accidentally bypass it.
 */
enum class StudyScope {
    MOTORCYCLE_ONLY,
    MOTORCYCLE_AND_CAR,
    ;

    val handbooks: List<Handbook>
        get() = when (this) {
            MOTORCYCLE_ONLY -> listOf(Handbook.DL665)
            MOTORCYCLE_AND_CAR -> listOf(Handbook.DL665, Handbook.DL600)
        }

    /** Exam types this scope permits. In MOTORCYCLE_ONLY the only legal value is MOTORCYCLE. */
    val allowedExamTypes: List<ExamType>
        get() = when (this) {
            MOTORCYCLE_ONLY -> listOf(ExamType.MOTORCYCLE)
            MOTORCYCLE_AND_CAR -> listOf(ExamType.MOTORCYCLE, ExamType.CAR, ExamType.COMBINED)
        }
}

enum class ExamType {
    MOTORCYCLE,
    CAR,
    COMBINED,
    ;

    /** DATA_MODEL.md §5 step 0 — scope first, always. */
    val handbooks: List<Handbook>
        get() = when (this) {
            MOTORCYCLE -> listOf(Handbook.DL665)
            CAR -> listOf(Handbook.DL600)
            COMBINED -> listOf(Handbook.DL665, Handbook.DL600)
        }
}

/** Practice style filter, ANDROID_APP_SPEC.md §3.4. */
enum class StyleFilter {
    /** Everything. */
    ALL,

    /** `style = direct` only. */
    BASICS,

    /** `style` in tricky, negative, scenario. */
    TRICKY,
    ;

    /** Encoded for the SQL query; see QuestionDao. */
    val sqlMode: Int get() = ordinal
}

enum class ThemePreference { SYSTEM, LIGHT, DARK }
