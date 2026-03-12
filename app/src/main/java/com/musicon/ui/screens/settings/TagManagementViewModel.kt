package com.musicon.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.TagRepository
import com.musicon.domain.model.Tag
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TagManagementViewModel @Inject constructor(
    private val tagRepository: TagRepository
) : ViewModel() {

    val tags: StateFlow<List<Tag>> = tagRepository.getAllTags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _editingTag = MutableStateFlow<Tag?>(null)
    val editingTag: StateFlow<Tag?> = _editingTag

    fun createTag(name: String, colorHex: String) {
        viewModelScope.launch {
            val tag = Tag(name = name, colorHex = colorHex)
            tagRepository.saveTag(tag)
        }
    }

    fun updateTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.saveTag(tag)
            _editingTag.value = null
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.deleteTag(tag)
        }
    }

    fun startEditing(tag: Tag) {
        _editingTag.value = tag
    }

    fun cancelEditing() {
        _editingTag.value = null
    }
}
