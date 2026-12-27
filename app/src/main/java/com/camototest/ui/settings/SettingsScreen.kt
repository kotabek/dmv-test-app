package com.camototest.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camototest.R
import com.camototest.domain.model.ConfigRanges
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.ThemePreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    var resetKeyword by remember { mutableStateOf("") }
    val requiredKeyword = stringResource(R.string.settings_reset_keyword)

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false; resetKeyword = "" },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_reset_body))
                    OutlinedTextField(
                        value = resetKeyword,
                        onValueChange = { resetKeyword = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        label = { Text(requiredKeyword) },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = resetKeyword.trim().equals(requiredKeyword, ignoreCase = false),
                    onClick = {
                        viewModel.resetProgress()
                        confirmReset = false
                        resetKeyword = ""
                    },
                ) {
                    Text(stringResource(R.string.settings_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false; resetKeyword = "" }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(stringResource(R.string.settings_study))
            Text(
                stringResource(R.string.settings_scope),
                style = MaterialTheme.typography.titleMedium,
            )
            StudyScope.entries.forEach { option ->
                ChoiceRow(
                    selected = settings.exam.scope == option,
                    title = when (option) {
                        StudyScope.MOTORCYCLE_ONLY -> stringResource(R.string.scope_chip_motorcycle)
                        StudyScope.MOTORCYCLE_AND_CAR -> stringResource(R.string.scope_chip_both)
                    },
                    subtitle = when (option) {
                        StudyScope.MOTORCYCLE_ONLY ->
                            stringResource(R.string.settings_scope_motorcycle_desc)
                        StudyScope.MOTORCYCLE_AND_CAR ->
                            stringResource(R.string.settings_scope_both_desc)
                    },
                    onClick = { viewModel.setScope(option) },
                )
            }

            HorizontalDivider()
            SectionHeader(stringResource(R.string.settings_exam))
            Text(
                stringResource(R.string.settings_exam_length),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConfigRanges.EXAM_LENGTHS.forEach { value ->
                    FilterChip(
                        selected = settings.exam.questionCount == value,
                        onClick = { viewModel.setQuestionCount(value) },
                        label = { Text(value.toString()) },
                    )
                }
            }
            Text(
                stringResource(R.string.settings_pass_mark),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (ConfigRanges.PASS_MARK_MIN..ConfigRanges.PASS_MARK_MAX step ConfigRanges.PASS_MARK_STEP)
                    .forEach { value ->
                        FilterChip(
                            selected = settings.exam.passMarkPercent == value,
                            onClick = { viewModel.setPassMark(value) },
                            label = { Text(stringResource(R.string.settings_pass_mark_value, value)) },
                        )
                    }
            }
            SwitchRow(
                title = stringResource(R.string.settings_shuffle),
                subtitle = stringResource(R.string.settings_shuffle_desc),
                checked = settings.exam.shuffleOptions,
                onCheckedChange = viewModel::setShuffle,
            )
            SwitchRow(
                title = stringResource(R.string.settings_timer),
                subtitle = stringResource(R.string.settings_timer_desc),
                checked = settings.exam.showTimer,
                onCheckedChange = viewModel::setShowTimer,
            )

            HorizontalDivider()
            SectionHeader(stringResource(R.string.settings_appearance))
            Text(
                stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreference.entries.forEach { option ->
                    FilterChip(
                        selected = settings.theme == option,
                        onClick = { viewModel.setTheme(option) },
                        label = {
                            Text(
                                when (option) {
                                    ThemePreference.SYSTEM -> stringResource(R.string.settings_theme_system)
                                    ThemePreference.LIGHT -> stringResource(R.string.settings_theme_light)
                                    ThemePreference.DARK -> stringResource(R.string.settings_theme_dark)
                                },
                            )
                        },
                    )
                }
            }
            SwitchRow(
                title = stringResource(R.string.settings_dynamic_color),
                subtitle = stringResource(R.string.settings_dynamic_color_desc),
                checked = settings.dynamicColor,
                onCheckedChange = viewModel::setDynamicColor,
            )
            SwitchRow(
                title = stringResource(R.string.settings_haptics),
                subtitle = null,
                checked = settings.haptics,
                onCheckedChange = viewModel::setHaptics,
            )

            HorizontalDivider()
            SectionHeader(stringResource(R.string.settings_data))
            ChoiceRow(
                selected = false,
                title = stringResource(R.string.settings_reset),
                subtitle = stringResource(R.string.settings_reset_desc),
                onClick = { confirmReset = true },
            )
            ChoiceRow(
                selected = false,
                title = stringResource(R.string.settings_about),
                subtitle = null,
                onClick = onAbout,
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun ChoiceRow(
    selected: Boolean,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) {
            Spacer(Modifier.padding(horizontal = 4.dp))
            Text("\u2713", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
