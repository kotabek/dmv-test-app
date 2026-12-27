package com.camototest.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camototest.R
import com.camototest.domain.model.StudyScope
import com.camototest.ui.common.TagChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartExam: () -> Unit,
    onPractice: () -> Unit,
    onReview: () -> Unit,
    onBrowse: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onStats) {
                        Icon(Icons.Filled.Insights, stringResource(R.string.action_stats))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.action_settings))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReadinessCard(state)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagChip(
                    text = when (state.scope) {
                        StudyScope.MOTORCYCLE_ONLY -> stringResource(R.string.scope_chip_motorcycle)
                        StudyScope.MOTORCYCLE_AND_CAR -> stringResource(R.string.scope_chip_both)
                    },
                    modifier = Modifier,
                )
                TagChip(
                    text = if (state.streak > 0) {
                        stringResource(R.string.streak_chip, state.streak)
                    } else {
                        stringResource(R.string.streak_chip_none)
                    },
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }

            Button(
                onClick = onStartExam,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_start_exam))
            }

            OutlinedButton(
                onClick = onPractice,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_practice))
            }

            // AC 3.1.3: disabled, not hidden, when there is nothing to review.
            OutlinedButton(
                onClick = onReview,
                enabled = state.reviewCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_review))
                if (state.reviewCount > 0) {
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    TagChip(
                        text = state.reviewCount.toString(),
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            OutlinedButton(
                onClick = onBrowse,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.action_browse))
            }

            CoverageRow(state)
        }
    }
}

@Composable
private fun ReadinessCard(state: HomeViewModel.State) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.readiness_title),
                style = MaterialTheme.typography.labelLarge,
            )
            val readiness = state.readinessPercent
            if (readiness == null) {
                Text(
                    text = stringResource(R.string.readiness_zero),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = "$readiness%",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = when (state.verdict) {
                        HomeViewModel.Verdict.KEEP_STUDYING ->
                            stringResource(R.string.verdict_keep_studying)
                        HomeViewModel.Verdict.ALMOST -> stringResource(R.string.verdict_almost)
                        HomeViewModel.Verdict.PASSING -> stringResource(R.string.verdict_passing)
                        null -> ""
                    },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (state.examsCounted >= 5) {
                        stringResource(R.string.readiness_based_on_last5)
                    } else {
                        pluralStringResource(
                            R.plurals.readiness_based_on,
                            state.examsCounted,
                            state.examsCounted,
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun CoverageRow(state: HomeViewModel.State) {
    val coverage = state.coverage
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(
                R.string.coverage_row,
                coverage.seen,
                coverage.total,
                coverage.mastered,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        LinearProgressIndicator(
            progress = {
                if (coverage.total == 0) 0f else coverage.seen.toFloat() / coverage.total
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
