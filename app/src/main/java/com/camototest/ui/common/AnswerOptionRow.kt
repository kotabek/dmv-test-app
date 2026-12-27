package com.camototest.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.camototest.R
import com.camototest.ui.theme.LocalAnswerColors

enum class AnswerState {
    /** No answer given yet. */
    IDLE,

    /** Picked, but correctness is not revealed (exam mode). */
    PICKED,

    /** Revealed and correct — either the user's pick or the answer they missed. */
    CORRECT,

    /** Revealed and wrong — the user picked this. */
    INCORRECT,
}

/**
 * ANDROID_APP_SPEC.md §4.3: `Modifier.selectable` with `Role.RadioButton` inside a
 * `selectableGroup` parent, a minimum 48 dp target, and correctness carried by an icon plus a
 * content description as well as color.
 */
@Composable
fun AnswerOptionRow(
    text: String,
    state: AnswerState,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val answerColors = LocalAnswerColors.current
    val container: Color
    val content: Color
    val icon: ImageVector
    val iconDescription: String?

    when (state) {
        AnswerState.IDLE -> {
            container = answerColors.neutralContainer
            content = answerColors.onNeutralContainer
            icon = Icons.Outlined.RadioButtonUnchecked
            iconDescription = null
        }

        AnswerState.PICKED -> {
            container = MaterialTheme.colorScheme.secondaryContainer
            content = MaterialTheme.colorScheme.onSecondaryContainer
            icon = Icons.Filled.RadioButtonChecked
            iconDescription = null
        }

        AnswerState.CORRECT -> {
            container = answerColors.correctContainer
            content = answerColors.onCorrectContainer
            icon = Icons.Filled.Check
            iconDescription = stringResource(R.string.cd_correct)
        }

        AnswerState.INCORRECT -> {
            container = answerColors.incorrectContainer
            content = answerColors.onIncorrectContainer
            icon = Icons.Filled.Close
            iconDescription = stringResource(R.string.cd_your_wrong_answer)
        }
    }

    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconDescription,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
