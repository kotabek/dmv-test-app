package com.camototest.ui.theme

import androidx.compose.ui.graphics.Color

// Brand fallback palette for API < 31, where dynamic color is unavailable.
// Contrast of every on/container pair below is >= 4.5:1 (ANDROID_APP_SPEC.md §4.3).

internal val BrandGreen40 = Color(0xFF1B5E3F)
internal val BrandGreen80 = Color(0xFF7FD7A8)
internal val BrandGreen90 = Color(0xFFA8F0C6)
internal val BrandGreen10 = Color(0xFF00210F)
internal val BrandGreen20 = Color(0xFF00391D)
internal val BrandGreen30 = Color(0xFF00522C)

internal val Slate40 = Color(0xFF4A635A)
internal val Slate80 = Color(0xFFB1CCBF)
internal val Slate10 = Color(0xFF072019)
internal val Slate20 = Color(0xFF1D352C)
internal val Slate30 = Color(0xFF334B42)
internal val Slate90 = Color(0xFFCDE9DB)

internal val Amber40 = Color(0xFF7A5900)
internal val Amber80 = Color(0xFFF2C14E)
internal val Amber10 = Color(0xFF261A00)
internal val Amber20 = Color(0xFF402D00)
internal val Amber30 = Color(0xFF5C4200)
internal val Amber90 = Color(0xFFFFDF9B)

internal val Red40 = Color(0xFFB3261E)
internal val Red80 = Color(0xFFFFB4AB)
internal val Red10 = Color(0xFF410002)
internal val Red20 = Color(0xFF690005)
internal val Red30 = Color(0xFF93000A)
internal val Red90 = Color(0xFFFFDAD6)

internal val NeutralLightBg = Color(0xFFFBFDF8)
internal val NeutralLightSurface = Color(0xFFFBFDF8)
internal val NeutralLightOn = Color(0xFF191C1A)
internal val NeutralDarkBg = Color(0xFF101418)
internal val NeutralDarkSurface = Color(0xFF101418)
internal val NeutralDarkOn = Color(0xFFE1E3DF)

/**
 * Semantic answer-state colors, defined once (ANDROID_APP_SPEC.md §4.4) and never
 * hard-coded at a call site. Correctness is additionally signalled with an icon and a
 * content description, never by color alone (§4.3).
 */
data class AnswerColors(
    val correct: Color,
    val onCorrect: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val incorrect: Color,
    val onIncorrect: Color,
    val incorrectContainer: Color,
    val onIncorrectContainer: Color,
    val neutralContainer: Color,
    val onNeutralContainer: Color,
)

internal val LightAnswerColors = AnswerColors(
    correct = Color(0xFF156B3F),
    onCorrect = Color(0xFFFFFFFF),
    correctContainer = Color(0xFFCFF4DE),
    onCorrectContainer = Color(0xFF00210F),
    incorrect = Color(0xFFB3261E),
    onIncorrect = Color(0xFFFFFFFF),
    incorrectContainer = Color(0xFFFFDAD6),
    onIncorrectContainer = Color(0xFF410002),
    neutralContainer = Color(0xFFEDF1EC),
    onNeutralContainer = Color(0xFF191C1A),
)

internal val DarkAnswerColors = AnswerColors(
    correct = Color(0xFF6FD79B),
    onCorrect = Color(0xFF00391D),
    correctContainer = Color(0xFF1B4D33),
    onCorrectContainer = Color(0xFFBDEFD2),
    incorrect = Color(0xFFFFB4AB),
    onIncorrect = Color(0xFF690005),
    incorrectContainer = Color(0xFF7A1C19),
    onIncorrectContainer = Color(0xFFFFDAD6),
    neutralContainer = Color(0xFF23282B),
    onNeutralContainer = Color(0xFFE1E3DF),
)
