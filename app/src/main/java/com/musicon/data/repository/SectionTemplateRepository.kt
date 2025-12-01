package com.musicon.data.repository

import com.musicon.data.local.dao.SectionTemplateDao
import com.musicon.data.local.entity.SectionTemplateEntity
import com.musicon.data.local.entity.TemplateSectionItemEntity
import com.musicon.domain.model.SectionTemplate
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.TemplateSectionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SectionTemplateRepository @Inject constructor(
    private val dao: SectionTemplateDao
) {
    /**
     * 모든 섹션 세트 목록 (아이템 포함)
     */
    val allTemplates: Flow<List<SectionTemplate>> = dao.getAllTemplatesWithItems()
        .map { list ->
            list.map { it.toDomain() }
        }

    /**
     * 특정 세트 조회
     */
    suspend fun getTemplate(templateId: UUID): SectionTemplate? {
        return dao.getTemplateWithItems(templateId.toString())?.toDomain()
    }

    /**
     * 새 세트 생성
     */
    suspend fun createTemplate(
        name: String,
        items: List<Pair<SectionType, String?>>
    ): UUID {
        val templateId = UUID.randomUUID()

        val template = SectionTemplateEntity(
            id = templateId.toString(),
            name = name,
            order = 0,
            createdAt = System.currentTimeMillis()
        )

        val templateItems = items.mapIndexed { index, (type, customLabel) ->
            TemplateSectionItemEntity(
                id = UUID.randomUUID().toString(),
                templateId = templateId.toString(),
                order = index,
                type = type.name,
                customLabel = customLabel
            )
        }

        dao.insertTemplateWithItems(template, templateItems)
        return templateId
    }

    /**
     * 세트 업데이트
     */
    suspend fun updateTemplate(
        templateId: UUID,
        name: String,
        items: List<Pair<SectionType, String?>>
    ) {
        val existing = dao.getTemplateWithItems(templateId.toString()) ?: return

        val template = existing.template.copy(name = name)

        val templateItems = items.mapIndexed { index, (type, customLabel) ->
            TemplateSectionItemEntity(
                id = UUID.randomUUID().toString(),
                templateId = templateId.toString(),
                order = index,
                type = type.name,
                customLabel = customLabel
            )
        }

        dao.updateTemplateWithItems(template, templateItems)
    }

    /**
     * 세트 삭제
     */
    suspend fun deleteTemplate(template: SectionTemplate) {
        dao.deleteTemplate(
            SectionTemplateEntity(
                id = template.id.toString(),
                name = template.name,
                order = template.order,
                createdAt = template.createdAt
            )
        )
    }

    /**
     * 세트 순서 변경
     */
    suspend fun reorderTemplates(templates: List<SectionTemplate>) {
        templates.forEachIndexed { index, template ->
            dao.updateOrder(template.id.toString(), index)
        }
    }
}

/**
 * Entity to Domain 변환
 */
private fun com.musicon.data.local.dao.SectionTemplateWithItems.toDomain(): SectionTemplate {
    return SectionTemplate(
        id = UUID.fromString(template.id),
        name = template.name,
        order = template.order,
        createdAt = template.createdAt,
        items = items.map { it.toDomain() }
    )
}

private fun TemplateSectionItemEntity.toDomain(): TemplateSectionItem {
    return TemplateSectionItem(
        id = UUID.fromString(id),
        templateId = UUID.fromString(templateId),
        order = order,
        type = SectionType.valueOf(type),
        customLabel = customLabel
    )
}
