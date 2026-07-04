package com.musicon.ui.screens.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// internal: 콘티 PDF 생성 시 SetlistViewModel에서도 동일 DataStore를 읽기 위함(단일 인스턴스 유지)
internal val Context.pdfExportDataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_export_settings")

data class PDFExportSettingsUiState(
    val includeSetlistTitle: Boolean = true,
    val includePerformanceDate: Boolean = true,
    val includeSongNumber: Boolean = true,
    val includeSongTitle: Boolean = true,
    val includeKey: Boolean = true,
    val includeTempo: Boolean = true,
    val includeTimeSignature: Boolean = true,
    val includeSongStructure: Boolean = true,
    val includeSongNotes: Boolean = true,
    val textScale: Float = 1.0f   // 전체 글자 크기 배율(0.8~1.5)
)

@HiltViewModel
class PDFExportSettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        val KEY_INCLUDE_SETLIST_TITLE = booleanPreferencesKey("include_setlist_title")
        val KEY_INCLUDE_PERFORMANCE_DATE = booleanPreferencesKey("include_performance_date")
        val KEY_INCLUDE_SONG_NUMBER = booleanPreferencesKey("include_song_number")
        val KEY_INCLUDE_SONG_TITLE = booleanPreferencesKey("include_song_title")
        val KEY_INCLUDE_KEY = booleanPreferencesKey("include_key")
        val KEY_INCLUDE_TEMPO = booleanPreferencesKey("include_tempo")
        val KEY_INCLUDE_TIME_SIGNATURE = booleanPreferencesKey("include_time_signature")
        val KEY_INCLUDE_SONG_STRUCTURE = booleanPreferencesKey("include_song_structure")
        val KEY_INCLUDE_SONG_NOTES = booleanPreferencesKey("include_song_notes")
        val KEY_TEXT_SCALE = floatPreferencesKey("text_scale")
    }

    val uiState: StateFlow<PDFExportSettingsUiState> = context.pdfExportDataStore.data
        .map { prefs ->
            PDFExportSettingsUiState(
                includeSetlistTitle = prefs[KEY_INCLUDE_SETLIST_TITLE] ?: true,
                includePerformanceDate = prefs[KEY_INCLUDE_PERFORMANCE_DATE] ?: true,
                includeSongNumber = prefs[KEY_INCLUDE_SONG_NUMBER] ?: true,
                includeSongTitle = prefs[KEY_INCLUDE_SONG_TITLE] ?: true,
                includeKey = prefs[KEY_INCLUDE_KEY] ?: true,
                includeTempo = prefs[KEY_INCLUDE_TEMPO] ?: true,
                includeTimeSignature = prefs[KEY_INCLUDE_TIME_SIGNATURE] ?: true,
                includeSongStructure = prefs[KEY_INCLUDE_SONG_STRUCTURE] ?: true,
                includeSongNotes = prefs[KEY_INCLUDE_SONG_NOTES] ?: true,
                textScale = prefs[KEY_TEXT_SCALE] ?: 1.0f
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PDFExportSettingsUiState()
        )

    fun setIncludeSetlistTitle(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_SETLIST_TITLE] = value }
        }
    }

    fun setIncludePerformanceDate(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_PERFORMANCE_DATE] = value }
        }
    }

    fun setIncludeSongNumber(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_SONG_NUMBER] = value }
        }
    }

    fun setIncludeSongTitle(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_SONG_TITLE] = value }
        }
    }

    fun setIncludeKey(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_KEY] = value }
        }
    }

    fun setIncludeTempo(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_TEMPO] = value }
        }
    }

    fun setIncludeTimeSignature(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_TIME_SIGNATURE] = value }
        }
    }

    fun setIncludeSongStructure(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_SONG_STRUCTURE] = value }
        }
    }

    fun setIncludeSongNotes(value: Boolean) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_INCLUDE_SONG_NOTES] = value }
        }
    }

    fun setTextScale(value: Float) {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { it[KEY_TEXT_SCALE] = value }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            context.pdfExportDataStore.edit { prefs ->
                prefs[KEY_TEXT_SCALE] = 1.0f
                prefs[KEY_INCLUDE_SETLIST_TITLE] = true
                prefs[KEY_INCLUDE_PERFORMANCE_DATE] = true
                prefs[KEY_INCLUDE_SONG_NUMBER] = true
                prefs[KEY_INCLUDE_SONG_TITLE] = true
                prefs[KEY_INCLUDE_KEY] = true
                prefs[KEY_INCLUDE_TEMPO] = true
                prefs[KEY_INCLUDE_TIME_SIGNATURE] = true
                prefs[KEY_INCLUDE_SONG_STRUCTURE] = true
                prefs[KEY_INCLUDE_SONG_NOTES] = true
            }
        }
    }
}
