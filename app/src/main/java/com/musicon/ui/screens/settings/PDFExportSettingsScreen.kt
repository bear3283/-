package com.musicon.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PDFExportSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: PDFExportSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pdf_export_settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // 글자 크기 (전체 배율) — PDF의 모든 텍스트 크기 조절
            item {
                Text(
                    text = stringResource(R.string.pdf_text_size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = Spacing.xs)
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.pdf_text_size_all),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "${(uiState.textScale * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = uiState.textScale,
                            onValueChange = { viewModel.setTextScale(it) },
                            valueRange = 0.7f..1.5f,
                            steps = 7
                        )
                    }
                }
            }

            // Setlist Info Section
            item {
                Text(
                    text = stringResource(R.string.pdf_setlist_info),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = Spacing.xs)
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
                        PDFSettingToggleItem(
                            label = stringResource(R.string.pdf_setlist_title),
                            checked = uiState.includeSetlistTitle,
                            onCheckedChange = { viewModel.setIncludeSetlistTitle(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.performance_date),
                            checked = uiState.includePerformanceDate,
                            onCheckedChange = { viewModel.setIncludePerformanceDate(it) }
                        )
                    }
                }
            }

            // Song Info Section
            item {
                Text(
                    text = stringResource(R.string.pdf_song_info),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.xs)
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
                        PDFSettingToggleItem(
                            label = stringResource(R.string.pdf_song_number),
                            checked = uiState.includeSongNumber,
                            onCheckedChange = { viewModel.setIncludeSongNumber(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.pdf_song_title),
                            checked = uiState.includeSongTitle,
                            onCheckedChange = { viewModel.setIncludeSongTitle(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.label_key),
                            checked = uiState.includeKey,
                            onCheckedChange = { viewModel.setIncludeKey(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.label_tempo),
                            checked = uiState.includeTempo,
                            onCheckedChange = { viewModel.setIncludeTempo(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.label_time_signature),
                            checked = uiState.includeTimeSignature,
                            onCheckedChange = { viewModel.setIncludeTimeSignature(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.pdf_song_structure),
                            checked = uiState.includeSongStructure,
                            onCheckedChange = { viewModel.setIncludeSongStructure(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = stringResource(R.string.memo),
                            checked = uiState.includeSongNotes,
                            onCheckedChange = { viewModel.setIncludeSongNotes(it) }
                        )
                    }
                }
            }

            // Reset Button
            item {
                Spacer(modifier = Modifier.height(Spacing.md))
                Button(
                    onClick = { viewModel.resetToDefaults() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text(stringResource(R.string.reset_to_defaults))
                }
            }
        }
    }
}

@Composable
private fun PDFSettingToggleItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
