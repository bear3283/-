package com.musicon.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.data.repository.SectionTemplateRepository
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionTemplate
import com.musicon.domain.model.SectionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * 섹션 템플릿 목록 UI 상태
 */
data class SectionTemplateListUiState(
    val templates: List<SectionTemplate> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * 섹션 템플릿 생성/편집 UI 상태
 */
data class SectionTemplateDetailUiState(
    val template: SectionTemplate? = null,
    val customizations: List<SectionCustomization> = emptyList(),
    val isEditMode: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SectionTemplateViewModel @Inject constructor(
    private val repository: SectionTemplateRepository,
    private val customizationRepository: SectionCustomizationRepository
) : ViewModel() {

    private val _listUiState = MutableStateFlow(SectionTemplateListUiState())
    val listUiState: StateFlow<SectionTemplateListUiState> = _listUiState.asStateFlow()

    private val _detailUiState = MutableStateFlow(SectionTemplateDetailUiState())
    val detailUiState: StateFlow<SectionTemplateDetailUiState> = _detailUiState.asStateFlow()

    init {
        loadTemplates()
        loadCustomizations()
    }

    /**
     * 섹션 커스터마이징 로드
     */
    private fun loadCustomizations() {
        viewModelScope.launch {
            customizationRepository.customizations.collect { customizations ->
                _detailUiState.update {
                    it.copy(customizations = customizations)
                }
            }
        }
    }

    /**
     * 모든 섹션 템플릿 로드
     */
    private fun loadTemplates() {
        viewModelScope.launch {
            _listUiState.update { it.copy(isLoading = true) }
            repository.allTemplates
                .catch { e ->
                    _listUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { templates ->
                    _listUiState.update {
                        it.copy(
                            templates = templates,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    /**
     * 특정 템플릿 로드 (편집 모드)
     */
    fun loadTemplate(templateId: UUID) {
        viewModelScope.launch {
            try {
                val template = repository.getTemplate(templateId)
                _detailUiState.update {
                    it.copy(
                        template = template,
                        isEditMode = true,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = e.message ?: "템플릿 로드 실패")
                }
            }
        }
    }

    /**
     * 새 템플릿 생성
     */
    fun createTemplate(
        name: String,
        items: List<Pair<SectionType, String?>>
    ) {
        viewModelScope.launch {
            _detailUiState.update { it.copy(isSaving = true) }
            try {
                repository.createTemplate(name, items)
                _detailUiState.update {
                    it.copy(
                        isSaving = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(
                        isSaving = false,
                        error = e.message ?: "템플릿 생성 실패"
                    )
                }
            }
        }
    }

    /**
     * 템플릿 업데이트
     */
    fun updateTemplate(
        templateId: UUID,
        name: String,
        items: List<Pair<SectionType, String?>>
    ) {
        viewModelScope.launch {
            _detailUiState.update { it.copy(isSaving = true) }
            try {
                repository.updateTemplate(templateId, name, items)
                _detailUiState.update {
                    it.copy(
                        isSaving = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(
                        isSaving = false,
                        error = e.message ?: "템플릿 업데이트 실패"
                    )
                }
            }
        }
    }

    /**
     * 템플릿 삭제
     */
    fun deleteTemplate(template: SectionTemplate) {
        viewModelScope.launch {
            try {
                repository.deleteTemplate(template)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "템플릿 삭제 실패")
                }
            }
        }
    }

    /**
     * 템플릿 순서 변경
     */
    fun reorderTemplates(templates: List<SectionTemplate>) {
        viewModelScope.launch {
            try {
                repository.reorderTemplates(templates)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "순서 변경 실패")
                }
            }
        }
    }

    /**
     * 새 템플릿 생성 모드로 전환
     */
    fun startCreateMode() {
        _detailUiState.update {
            it.copy(
                template = null,
                isEditMode = false,
                error = null
            )
        }
    }

    /**
     * 에러 메시지 클리어
     */
    fun clearError() {
        _listUiState.update { it.copy(error = null) }
        _detailUiState.update { it.copy(error = null) }
    }

    /**
     * 상세 화면 상태 리셋
     */
    fun resetDetailState() {
        _detailUiState.update {
            SectionTemplateDetailUiState()
        }
    }
}
