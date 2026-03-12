package com.musicon.data.local.dao

import androidx.room.*
import com.musicon.data.local.entity.SetlistEntity
import com.musicon.data.local.entity.SetlistItemEntity
import com.musicon.data.local.entity.SetlistItemSectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SetlistDao {
    @Query("SELECT * FROM setlists ORDER BY updatedAt DESC")
    fun getAllSetlists(): Flow<List<SetlistEntity>>

    @Query("SELECT * FROM setlists WHERE id = :id")
    suspend fun getSetlistById(id: String): SetlistEntity?

    @Query("SELECT * FROM setlists WHERE id = :id")
    fun observeSetlistById(id: String): Flow<SetlistEntity?>

    @Query("SELECT * FROM setlist_items WHERE setlistId = :setlistId ORDER BY `order`")
    suspend fun getItemsBySetlistId(setlistId: String): List<SetlistItemEntity>

    @Query("SELECT * FROM setlist_items WHERE setlistId = :setlistId ORDER BY `order`")
    fun observeItemsBySetlistId(setlistId: String): Flow<List<SetlistItemEntity>>

    @Query("SELECT * FROM setlist_item_sections WHERE setlistItemId = :itemId ORDER BY `order`")
    suspend fun getSectionsByItemId(itemId: String): List<SetlistItemSectionEntity>

    @Query("SELECT * FROM setlist_item_sections WHERE setlistItemId = :itemId ORDER BY `order`")
    fun observeSectionsByItemId(itemId: String): Flow<List<SetlistItemSectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetlist(setlist: SetlistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SetlistItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<SetlistItemSectionEntity>)

    @Update
    suspend fun updateSetlist(setlist: SetlistEntity)

    @Delete
    suspend fun deleteSetlist(setlist: SetlistEntity)

    @Query("DELETE FROM setlist_items WHERE setlistId = :setlistId")
    suspend fun deleteItemsBySetlistId(setlistId: String)

    @Query("UPDATE setlists SET isFavorite = NOT isFavorite WHERE id = :setlistId")
    suspend fun toggleFavorite(setlistId: String)

    @Query("UPDATE setlists SET isFavorite = :isFavorite WHERE id = :setlistId")
    suspend fun setFavorite(setlistId: String, isFavorite: Boolean)

    @Transaction
    suspend fun insertSetlistWithRelations(
        setlist: SetlistEntity,
        items: List<SetlistItemEntity>,
        allSections: Map<String, List<SetlistItemSectionEntity>>
    ) {
        insertSetlist(setlist)
        if (items.isNotEmpty()) {
            insertItems(items)
            allSections.values.flatten().let { sections ->
                if (sections.isNotEmpty()) insertSections(sections)
            }
        }
    }

    @Transaction
    suspend fun updateSetlistWithRelations(
        setlist: SetlistEntity,
        items: List<SetlistItemEntity>,
        allSections: Map<String, List<SetlistItemSectionEntity>>
    ) {
        updateSetlist(setlist)
        deleteItemsBySetlistId(setlist.id)
        if (items.isNotEmpty()) {
            insertItems(items)
            allSections.values.flatten().let { sections ->
                if (sections.isNotEmpty()) insertSections(sections)
            }
        }
    }

    @Transaction
    suspend fun deleteSetlistWithRelations(setlist: SetlistEntity) {
        deleteItemsBySetlistId(setlist.id)
        deleteSetlist(setlist)
    }

    @Transaction
    suspend fun insertSetlistWithItems(
        setlist: SetlistEntity,
        items: List<SetlistItemEntity>,
        allSections: List<SetlistItemSectionEntity>
    ) {
        insertSetlist(setlist)
        if (items.isNotEmpty()) {
            insertItems(items)
            if (allSections.isNotEmpty()) {
                insertSections(allSections)
            }
        }
    }

    // Statistics queries
    @Query("SELECT COUNT(*) FROM setlists")
    fun getSetlistCount(): Flow<Int>
}
