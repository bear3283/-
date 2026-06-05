package com.musicon.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToSectionCustomization: () -> Unit = {},
    onNavigateToTagManagement: () -> Unit = {},
    onNavigateToFolderManagement: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToPDFExportSettings: () -> Unit = {},
    exportImportViewModel: ExportImportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by exportImportViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // File picker for import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            exportImportViewModel.importFromUri(context, it)
        }
    }

    // Handle exported file sharing
    LaunchedEffect(uiState.exportedFile) {
        uiState.exportedFile?.let { file ->
            try {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/x-musicon"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(Intent.createChooser(shareIntent, "Musicon 파일 공유"))
                exportImportViewModel.clearExportedFile()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Handle import result
    LaunchedEffect(uiState.importResult) {
        uiState.importResult?.let { result ->
            val message = when (result) {
                is ImportResultState.Success ->
                    "가져오기 완료: 곡 ${result.songCount}개, 콘티 ${result.setlistCount}개"
                is ImportResultState.Error ->
                    "가져오기 실패: ${result.message}"
            }
            snackbarHostState.showSnackbar(message)
            exportImportViewModel.clearImportResult()
        }
    }

    // Handle error
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            exportImportViewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                top = Spacing.md,
                bottom = Spacing.md + Spacing.bottomNavHeight
            )
        ) {
            // Section Management
            item {
                SettingsSection(title = "곡 관리")
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Category,
                    title = "섹션 관리",
                    subtitle = "섹션 이름과 색상을 커스터마이징",
                    onClick = onNavigateToSectionCustomization
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Label,
                    title = "태그 관리",
                    subtitle = "곡과 콘티를 분류할 태그 관리",
                    onClick = onNavigateToTagManagement
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Folder,
                    title = "폴더 관리",
                    subtitle = "곡을 정리할 폴더 관리",
                    onClick = onNavigateToFolderManagement
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.PictureAsPdf,
                    title = "PDF 내보내기 설정",
                    subtitle = "PDF 생성 시 포함할 정보 설정",
                    onClick = onNavigateToPDFExportSettings
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // Statistics Section
            item {
                SettingsSection(title = "통계")
            }

            item {
                SettingsItem(
                    icon = Icons.Default.BarChart,
                    title = "통계",
                    subtitle = "곡, 콘티, 태그 통계 보기",
                    onClick = onNavigateToStatistics
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // Data Management Section
            item {
                SettingsSection(title = "데이터 관리")
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Upload,
                    title = "데이터 내보내기",
                    subtitle = if (uiState.isExporting) "내보내는 중..." else "모든 곡과 콘티를 백업 파일로 내보내기",
                    onClick = if (uiState.isExporting) null else {
                        { exportImportViewModel.exportLibrary(context) }
                    },
                    showProgress = uiState.isExporting
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Download,
                    title = "데이터 가져오기",
                    subtitle = if (uiState.isImporting) "가져오는 중..." else "백업 파일에서 곡과 콘티 가져오기",
                    onClick = if (uiState.isImporting) null else {
                        { importLauncher.launch(arrayOf("*/*")) }
                    },
                    showProgress = uiState.isImporting
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // App Info Section
            item {
                SettingsSection(title = "앱 정보")
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = "버전",
                    subtitle = "1.5.0",
                    onClick = null
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // About Section
            item {
                SettingsSection(title = "정보")
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Text(
                            text = "콘티곰",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "뮤지션을 위한 곡 및 세트리스트 관리 앱입니다. 공연을 준비하고 곡을 체계적으로 관리하세요.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Spacer at bottom
            item {
                Spacer(modifier = Modifier.height(Spacing.xl))
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(
            horizontal = Spacing.lg,
            vertical = Spacing.sm
        )
    )
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    showProgress: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else if (onClick != null) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
