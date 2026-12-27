package com.camototest.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.camototest.R
import com.camototest.domain.model.Handbook
import com.camototest.domain.model.Question
import com.camototest.domain.model.QuestionStyle

@Composable
fun TagChip(
    text: String,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** ANDROID_APP_SPEC.md §3.6: official questions, handbook, and non-direct styles are badged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionBadges(question: Question, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (question.isOfficialDmvSample) {
            TagChip(
                text = stringResource(R.string.badge_official),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        TagChip(
            text = when (question.handbook) {
                Handbook.DL665 -> stringResource(R.string.badge_dl665)
                Handbook.DL600 -> stringResource(R.string.badge_dl600)
            },
        )
        when (question.style) {
            QuestionStyle.DIRECT -> Unit
            QuestionStyle.NEGATIVE -> TagChip(stringResource(R.string.badge_style_negative))
            QuestionStyle.SCENARIO -> TagChip(stringResource(R.string.badge_style_scenario))
            QuestionStyle.TRICKY -> TagChip(stringResource(R.string.badge_style_tricky))
        }
    }
}
