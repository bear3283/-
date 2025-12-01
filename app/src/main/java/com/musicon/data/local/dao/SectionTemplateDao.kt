package com.musicon.data.local.dao

import androidx.room.*
import com.musicon.data.local.entity.SectionTemplateEntity
import com.musicon.data.local.entity.TemplateSectionItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SectionTemplateDao {

    @Transaction
    @Query("SELECT * FROM section_templates ORDER BY `order` ASC")
    fun getAllTemplatesWithItems(): Flow<List<SectionTemplateWithItems>>

    @Transaction
    @Query("SELECT * FROM section_templates WHERE id = :templateId")
    suspend fun getTemplateWithItems(templateId: String): SectionTemplateWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: SectionTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TemplateSectionItemEntity>)

    @Delete
    suspend fun deleteTemplate(template: SectionTemplateEntity)

    @Query("DELETE FROM template_section_items WHERE templateId = :templateId")
    suspend fun deleteItemsByTemplate(templateId: String)

    @Query("UPDATE section_templates SET `order` = :order WHERE id = :id")
    suspend fun updateOrder(id: String, order: Int)

    @Transaction
    suspend fun insertTemplateWithItems(
        template: SectionTemplateEntity,
        items: List<TemplateSectionItemEntity>
    ) {
        insertTemplate(template)
        insertItems(items)
    }

    @Transaction
    suspend fun updateTemplateWithItems(
        template: SectionTemplateEntity,
        items: List<TemplateSectionItemEntity>
    ) {
        deleteItemsByTemplate(template.id)
        insertTemplate(template)
        insertItems(items)
    }
}

/**
 * SectionTemplate with its items relation
 */
data class SectionTemplateWithItems(
    @Embedded
    val template: SectionTemplateEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val items: List<TemplateSectionItemEntity>
)
