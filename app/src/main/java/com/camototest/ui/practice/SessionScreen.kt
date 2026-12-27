package com.camototest.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camototest.R
import com.camototest.domain.model.PresentedQuestion
import com.camototest.ui.common.AnswerOptionRow
import com.camototest.ui.common.AnswerState
import com.camototest.ui.common.QuestionBadges
import com.camototest.ui.theme.LocalAnswerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    onDone: () -> Unit,
    onRestart: () -> Unit,
    viewModel: SessionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmQuit by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = !state.finished && state.answeredCount > 0) { confirmQuit = true }

    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text(stringResource(R.string.session_quit_title)) },
            text = { Text(stringResource(R.string.session_quit_body)) },
            confirmButton = {
                TextButton(onClick = onDone) {
                    Text(stringResource(R.string.session_quit_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmQuit = false }) {
                    Text(stringResource(R.string.session_quit_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.total == 0) {
                            stringResource(
                                if (state.isReview) R.string.review_title else R.string.practice_title,
                            )
                        } else {
                            stringResource(R.string.session_progress, state.index + 1, state.total)
                        },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.answeredCount > 0 && !state.finished) {
                                confirmQuit = true
                            } else {
                                onDone()
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Close, stringResource(R.string.session_quit))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                state.isEmpty -> EmptyState(isReview = state.isReview, onDone = onDone)

                state.finished -> SummaryState(
                    correct = state.correctCount,
                    total = state.total,
                    onRestart = onRestart,
                    onDone = onDone,
                )

                else -> {
                    val current = state.current
                    if (current != null) {
                        QuestionBody(
                            item = current,
                            revealed = state.revealed,
                            progress = (state.index + 1).toFloat() / state.total,
                            isLast = state.isLast,
                            onAnswer = { option ->
                                if (state.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.answer(option)
                            },
                            onNext = viewModel::next,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionBody(
    item: PresentedQuestion,
    revealed: Boolean,
    progress: Float,
    isLast: Boolean,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuestionBadges(item.question)

            Text(
                text = item.question.text,
                style = MaterialTheme.typography.titleLarge,
            )

            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item.shownOptions.forEach { option ->
                    val isCorrectOption = option == item.question.correctOption
                    val answerState = when {
                        !revealed -> AnswerState.IDLE
                        isCorrectOption -> AnswerState.CORRECT
                        option == item.selected -> AnswerState.INCORRECT
                        else -> AnswerState.IDLE
                    }
                    AnswerOptionRow(
                        text = option,
                        state = answerState,
                        enabled = !revealed,
                        selected = option == item.selected,
                        onClick = { onAnswer(option) },
                    )
                }
            }

            if (revealed) {
                Feedback(item)
            }
        }

        if (revealed) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    stringResource(
                        if (isLast) R.string.session_finish else R.string.session_next,
                    ),
                )
            }
        }
    }
}

@Composable
private fun Feedback(item: PresentedQuestion) {
    val answerColors = LocalAnswerColors.current
    val correct = item.isCorrect
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (correct) {
                answerColors.correctContainer
            } else {
                answerColors.incorrectContainer
            },
            contentColor = if (correct) {
                answerColors.onCorrectContainer
            } else {
                answerColors.onIncorrectContainer
            },
        ),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    if (correct) R.string.session_correct else R.string.session_incorrect,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            if (!correct) {
                Text(
                    text = stringResource(
                        R.string.session_correct_answer,
                        item.question.correctOption,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            // AC 3.4.2: explanation and handbook reference on every answered item.
            Text(
                text = item.question.explanation,
                style = MaterialTheme.typography.bodyMedium,
            )
            val section = item.question.handbookSection
            if (!section.isNullOrBlank()) {
                val page = item.question.handbookPage
                Text(
                    text = if (page != null) {
                        stringResource(
                            R.string.session_reference,
                            item.question.categoryName,
                            section,
                            page,
                        )
                    } else {
                        stringResource(
                            R.string.session_reference_nopage,
                            item.question.categoryName,
                            section,
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(isReview: Boolean, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (isReview) R.string.review_empty_title else R.string.practice_empty,
            ),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (isReview) {
            Text(
                text = stringResource(R.string.review_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        Button(onClick = onDone) { Text(stringResource(R.string.session_summary_done)) }
    }
}

@Composable
private fun SummaryState(
    correct: Int,
    total: Int,
    onRestart: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.session_summary_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            stringResource(R.string.session_summary_score, correct, total),
            style = MaterialTheme.typography.titleLarge,
        )
        Button(
            onClick = onRestart,
            modifier = Modifier.heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.session_summary_again))
        }
        OutlinedButton(
            onClick = onDone,
            modifier = Modifier.heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.session_summary_done))
        }
    }
}
