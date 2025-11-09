package com.musicon.data.local.dao

import androidx.room.*
import com.musicon.data.local.entity.CustomSectionTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomSectionTypeDao {
    @Query("SELECT * FROM custom_section_types ORDER BY `order`")
    fun getAllCustomTypes(): Flow<List<CustomSectionTypeEntity>>

    @Query("SELECT * FROM custom_section_types WHERE id = :id")
    suspend fun getCustomTypeById(id: String): CustomSectionTypeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomType(customType: CustomSectionTypeEntity)

    @Update
    suspend fun updateCustomType(customType: CustomSectionTypeEntity)

    @Delete
    suspend fun deleteCustomType(customType: CustomSectionTypeEntity)
}
