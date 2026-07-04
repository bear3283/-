package com.musicon.ui.screens.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToSectionCustomization: () -> Unit = {},
    onNavigateToTagManagement: () -> Unit = {},
    onNavigateToFolderManagement: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToPDFExportSettings: () -> Unit = {},
    onNavigateToUserGuide: () -> Unit = {},
    onImportedSongs: () -> Unit = {},
    onImportedSetlists: () -> Unit = {},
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

                context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_musicon_file)))
                exportImportViewModel.clearExportedFile()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Handle import result — 가져오기 성공 시 해당 목록으로 이동(콘티→콘티목록, 곡→곡목록)
    LaunchedEffect(uiState.importResult) {
        uiState.importResult?.let { result ->
            when (result) {
                is ImportResultState.Success -> {
                    exportImportViewModel.clearImportResult()
                    when {
                        result.setlistCount > 0 -> onImportedSetlists()
                        result.songCount > 0 -> onImportedSongs()
                        else -> snackbarHostState.showSnackbar(
                            context.getString(R.string.import_success, result.songCount, result.setlistCount)
                        )
                    }
                }
                is ImportResultState.Error -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.import_failed, result.message)
                    )
                    exportImportViewModel.clearImportResult()
                }
            }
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
            // 상단 제목 바 제거 — 내용을 위로 붙임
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
                SettingsSection(title = stringResource(R.string.song_management))
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Category,
                    title = stringResource(R.string.section_management),
                    subtitle = stringResource(R.string.section_management_desc),
                    onClick = onNavigateToSectionCustomization
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Label,
                    title = stringResource(R.string.tag_management),
                    subtitle = stringResource(R.string.tag_management_desc),
                    onClick = onNavigateToTagManagement
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Folder,
                    title = stringResource(R.string.folder_management),
                    subtitle = stringResource(R.string.folder_management_desc),
                    onClick = onNavigateToFolderManagement
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.PictureAsPdf,
                    title = stringResource(R.string.pdf_export_settings),
                    subtitle = stringResource(R.string.pdf_export_settings_desc),
                    onClick = onNavigateToPDFExportSettings
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // Statistics Section
            item {
                SettingsSection(title = stringResource(R.string.statistics))
            }

            item {
                SettingsItem(
                    icon = Icons.Default.BarChart,
                    title = stringResource(R.string.statistics),
                    subtitle = stringResource(R.string.statistics_desc),
                    onClick = onNavigateToStatistics
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // Data Management Section
            item {
                SettingsSection(title = stringResource(R.string.data_management))
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Upload,
                    title = stringResource(R.string.data_export),
                    subtitle = if (uiState.isExporting) stringResource(R.string.data_exporting) else stringResource(R.string.data_export_desc),
                    onClick = if (uiState.isExporting) null else {
                        { exportImportViewModel.exportLibrary(context) }
                    },
                    showProgress = uiState.isExporting
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Download,
                    title = stringResource(R.string.data_import),
                    subtitle = if (uiState.isImporting) stringResource(R.string.data_importing) else stringResource(R.string.data_import_desc),
                    onClick = if (uiState.isImporting) null else {
                        { importLauncher.launch(arrayOf("*/*")) }
                    },
                    showProgress = uiState.isImporting
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // Support Section — 사용 설명서 + 문의(메일)
            item {
                SettingsSection(title = stringResource(R.string.support))
            }

            item {
                SettingsItem(
                    icon = Icons.Default.MenuBook,
                    title = stringResource(R.string.user_guide),
                    subtitle = stringResource(R.string.user_guide_desc),
                    onClick = onNavigateToUserGuide
                )
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Email,
                    title = stringResource(R.string.contact),
                    subtitle = stringResource(R.string.contact_desc),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:eunkwanbear@gmail.com")
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.contact_email_subject))
                        }
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                context.getString(R.string.no_email_app),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // App Info Section
            item {
                SettingsSection(title = stringResource(R.string.app_info))
            }

            item {
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = stringResource(R.string.version),
                    subtitle = "2.1.0",
                    onClick = null
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = Spacing.sm))
            }

            // About Section
            item {
                SettingsSection(title = stringResource(R.string.info))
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
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.app_description),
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
