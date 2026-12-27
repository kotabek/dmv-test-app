package com.camototest.ui.navigation

import com.camototest.domain.model.StyleFilter

object Routes {
    const val HOME = "home"
    const val PRACTICE = "practice"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    // Milestones 4-6; reachable so navigation is complete, but not yet implemented.
    const val EXAM = "exam"
    const val BROWSE = "browse"
    const val STATS = "stats"

    const val ARG_MODE = "mode"
    const val ARG_CATEGORY = "category"
    const val ARG_STYLE = "style"
    const val ARG_SIZE = "size"

    const val SESSION = "session/{$ARG_MODE}?$ARG_CATEGORY={$ARG_CATEGORY}&$ARG_STYLE={$ARG_STYLE}&$ARG_SIZE={$ARG_SIZE}"

    const val MODE_PRACTICE = "practice"
    const val MODE_REVIEW = "review"

    /** @param categoryId null means "all topics"; [WEAK_TOPICS] means the three weakest. */
    fun practiceSession(categoryId: String?, style: StyleFilter, size: Int): String =
        "session/$MODE_PRACTICE" +
            "?$ARG_CATEGORY=${categoryId ?: ALL_TOPICS}" +
            "&$ARG_STYLE=${style.name}" +
            "&$ARG_SIZE=$size"

    fun reviewSession(size: Int): String =
        "session/$MODE_REVIEW?$ARG_CATEGORY=$ALL_TOPICS&$ARG_STYLE=${StyleFilter.ALL.name}&$ARG_SIZE=$size"

    const val ALL_TOPICS = "__all__"
    const val WEAK_TOPICS = "__weak__"
}
