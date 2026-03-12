package com.musicon.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.FolderRepository
import com.musicon.domain.model.Folder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FolderManagementViewModel @Inject constructor(
    private val folderRepository: FolderRepository
) : ViewModel() {

    val folders: StateFlow<List<Folder>> = folderRepository.getAllFolders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _editingFolder = MutableStateFlow<Folder?>(null)
    val editingFolder: StateFlow<Folder?> = _editingFolder

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    fun addFolder(name: String, colorHex: String) {
        viewModelScope.launch {
            val folder = Folder(name = name, colorHex = colorHex)
            folderRepository.saveFolder(folder)
        }
    }

    fun updateFolder(folder: Folder) {
        viewModelScope.launch {
            folderRepository.updateFolder(folder)
            _editingFolder.value = null
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            val children = folders.value.filter { it.parentId == folder.id }
            if (children.isNotEmpty()) {
                _errorMessage.value = "'${folder.name}' 폴더에 하위 폴더가 있어 삭제할 수 없습니다."
            } else {
                folderRepository.deleteFolder(folder)
            }
        }
    }

    fun startEditing(folder: Folder) {
        _editingFolder.value = folder
    }

    fun cancelEditing() {
        _editingFolder.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
