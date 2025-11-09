package com.musicon.data.repository

import com.musicon.data.local.dao.CustomSectionTypeDao
import com.musicon.data.local.entity.CustomSectionTypeEntity
import com.musicon.domain.model.CustomSectionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomSectionTypeRepository @Inject constructor(
    private val customSectionTypeDao: CustomSectionTypeDao
) {
    fun getAllCustomTypes(): Flow<List<CustomSectionType>> {
        return customSectionTypeDao.getAllCustomTypes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getCustomTypeById(id: UUID): CustomSectionType? {
        return customSectionTypeDao.getCustomTypeById(id.toString())?.toDomain()
    }

    suspend fun insertCustomType(customType: CustomSectionType) {
        val entity = CustomSectionTypeEntity.fromDomain(customType)
        customSectionTypeDao.insertCustomType(entity)
    }

    suspend fun updateCustomType(customType: CustomSectionType) {
        val entity = CustomSectionTypeEntity.fromDomain(customType)
        customSectionTypeDao.updateCustomType(entity)
    }

    suspend fun deleteCustomType(customType: CustomSectionType) {
        val entity = CustomSectionTypeEntity.fromDomain(customType)
        customSectionTypeDao.deleteCustomType(entity)
    }
}
