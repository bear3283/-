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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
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
                title = { Text("PDF 내보내기 설정") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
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
            // Setlist Info Section
            item {
                Text(
                    text = "콘티 정보",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = Spacing.xs)
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
                        PDFSettingToggleItem(
                            label = "콘티 제목",
                            checked = uiState.includeSetlistTitle,
                            onCheckedChange = { viewModel.setIncludeSetlistTitle(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "공연 날짜",
                            checked = uiState.includePerformanceDate,
                            onCheckedChange = { viewModel.setIncludePerformanceDate(it) }
                        )
                    }
                }
            }

            // Song Info Section
            item {
                Text(
                    text = "곡 정보",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.xs)
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
                        PDFSettingToggleItem(
                            label = "곡 번호",
                            checked = uiState.includeSongNumber,
                            onCheckedChange = { viewModel.setIncludeSongNumber(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "곡 제목",
                            checked = uiState.includeSongTitle,
                            onCheckedChange = { viewModel.setIncludeSongTitle(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "키",
                            checked = uiState.includeKey,
                            onCheckedChange = { viewModel.setIncludeKey(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "템포",
                            checked = uiState.includeTempo,
                            onCheckedChange = { viewModel.setIncludeTempo(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "박자",
                            checked = uiState.includeTimeSignature,
                            onCheckedChange = { viewModel.setIncludeTimeSignature(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "곡 구조",
                            checked = uiState.includeSongStructure,
                            onCheckedChange = { viewModel.setIncludeSongStructure(it) }
                        )
                        Divider()
                        PDFSettingToggleItem(
                            label = "메모",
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
                    Text("기본값으로 초기화")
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
