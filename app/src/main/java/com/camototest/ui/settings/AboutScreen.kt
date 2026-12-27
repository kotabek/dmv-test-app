package com.camototest.ui.settings

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camototest.BuildConfig
import com.camototest.R

private const val DL665_URL = "https://www.dmv.ca.gov/portal/file/motorcycle-driver-handbook-pdf/"
private const val DL600_URL = "https://www.dmv.ca.gov/portal/file/california-driver-handbook-pdf/"

/**
 * ANDROID_APP_SPEC.md §9.4. The disclaimer and the CC BY-NC attribution are reproduced
 * verbatim and must not be reworded.
 *
 * Source links open in the browser via ACTION_VIEW, which needs no INTERNET permission in
 * this process (§4.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val bank by viewModel.bankInfo.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            bank?.let { info ->
                Text(
                    stringResource(R.string.about_bank, info.bankVersion, info.questionCount),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.about_bank_split, info.dl665Count, info.dl600Count),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.about_official, info.officialCount),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                stringResource(R.string.about_exam_note),
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider()
            Text(
                stringResource(R.string.about_offline),
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider()
            Text(
                stringResource(R.string.about_sources),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            LinkRow(stringResource(R.string.about_dl665)) {
                context.startActivity(Intent(Intent.ACTION_VIEW, DL665_URL.toUri()))
            }
            LinkRow(stringResource(R.string.about_dl600)) {
                context.startActivity(Intent(Intent.ACTION_VIEW, DL600_URL.toUri()))
            }
            Text(
                stringResource(R.string.about_attribution),
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider()
            Text(
                stringResource(R.string.about_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}
