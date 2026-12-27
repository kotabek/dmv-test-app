package com.camototest.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camototest.R
import com.camototest.domain.model.ConfigRanges
import com.camototest.domain.model.StyleFilter
import com.camototest.ui.navigation.Routes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(
    onBack: () -> Unit,
    onStart: (categoryId: String?, style: StyleFilter, size: Int) -> Unit,
    viewModel: PracticeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val style by viewModel.selectedStyle.collectAsStateWithLifecycle()
    val length by viewModel.selectedLength.collectAsStateWithLifecycle()

    val sizeOrAll = length ?: ALL_QUESTIONS

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.practice_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(R.string.common_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.practice_style),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StyleFilter.entries.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { viewModel.setStyle(option) },
                            label = {
                                Text(
                                    when (option) {
                                        StyleFilter.ALL -> stringResource(R.string.style_all)
                                        StyleFilter.BASICS -> stringResource(R.string.style_basics)
                                        StyleFilter.TRICKY -> stringResource(R.string.style_tricky)
                                    },
                                )
                            },
                        )
                    }
                }
            }
            if (style == StyleFilter.TRICKY) {
                item {
                    Text(
                        stringResource(R.string.style_tricky_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Text(
                    stringResource(R.string.practice_length),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConfigRanges.PRACTICE_LENGTHS.forEach { value ->
                        FilterChip(
                            selected = length == value,
                            onClick = { viewModel.setLength(value) },
                            label = { Text(value.toString()) },
                        )
                    }
                    FilterChip(
                        selected = length == null,
                        onClick = { viewModel.setLength(null) },
                        label = { Text(stringResource(R.string.practice_length_all)) },
                    )
                }
            }

            item {
                TopicCard(
                    title = stringResource(R.string.practice_all_topics),
                    subtitle = stringResource(R.string.practice_all_topics_desc),
                    progress = null,
                    onClick = { onStart(null, style, sizeOrAll) },
                )
            }
            if (state.weakCategoryIds.isNotEmpty()) {
                item {
                    TopicCard(
                        title = stringResource(R.string.practice_weak_topics),
                        subtitle = stringResource(R.string.practice_weak_topics_desc),
                        progress = null,
                        onClick = { onStart(Routes.WEAK_TOPICS, style, sizeOrAll) },
                    )
                }
            }

            items(state.categories, key = { it.category.id }) { entry ->
                TopicCard(
                    title = entry.category.name,
                    subtitle = entry.category.description.orEmpty(),
                    progress = entry,
                    onClick = { onStart(entry.category.id, style, sizeOrAll) },
                )
            }
        }
    }
}

@Composable
private fun TopicCard(
    title: String,
    subtitle: String,
    progress: com.camototest.domain.model.CategoryMastery?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            if (progress != null) {
                Text(
                    stringResource(R.string.practice_mastery, progress.mastered, progress.total),
                    style = MaterialTheme.typography.labelSmall,
                )
                LinearProgressIndicator(
                    progress = { progress.masteryPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Sentinel meaning "every question in the chosen topic"; the repository clamps to pool size. */
const val ALL_QUESTIONS = Int.MAX_VALUE
