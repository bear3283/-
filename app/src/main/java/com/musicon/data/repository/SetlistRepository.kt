package com.musicon.data.repository

import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.entity.SetlistEntity
import com.musicon.data.local.entity.SetlistItemEntity
import com.musicon.data.local.entity.SetlistItemSectionEntity
import com.musicon.domain.model.Setlist
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class SetlistRepository @Inject constructor(
    private val setlistDao: SetlistDao
) {
    fun getAllSetlists(): Flow<List<Setlist>> {
        return setlistDao.getAllSetlists().flatMapLatest { setlists ->
            flow {
                val setlistsWithData = setlists.map { setlistEntity ->
                    val items = setlistDao.getItemsBySetlistId(setlistEntity.id)
                    val itemsWithSections = items.map { item ->
                        val sections = setlistDao.getSectionsByItemId(item.id)
                        item.toDomain(sections)
                    }
                    setlistEntity.toDomain(itemsWithSections)
                }
                emit(setlistsWithData)
            }
        }
    }

    suspend fun getSetlistById(id: UUID): Setlist? {
        val setlistEntity = setlistDao.getSetlistById(id.toString()) ?: return null
        val items = setlistDao.getItemsBySetlistId(setlistEntity.id)
        val itemsWithSections = items.map { item ->
            val sections = setlistDao.getSectionsByItemId(item.id)
            item.toDomain(sections)
        }
        return setlistEntity.toDomain(itemsWithSections)
    }

    fun observeSetlistById(id: UUID): Flow<Setlist?> {
        return setlistDao.observeSetlistById(id.toString()).flatMapLatest { setlistEntity ->
            flow {
                if (setlistEntity == null) {
                    emit(null)
                } else {
                    val items = setlistDao.getItemsBySetlistId(setlistEntity.id)
                    val itemsWithSections = items.map { item ->
                        val sections = setlistDao.getSectionsByItemId(item.id)
                        item.toDomain(sections)
                    }
                    emit(setlistEntity.toDomain(itemsWithSections))
                }
            }
        }
    }

    suspend fun insertSetlist(setlist: Setlist) {
        val setlistEntity = SetlistEntity.fromDomain(setlist)
        val itemEntities = setlist.items.map { SetlistItemEntity.fromDomain(it) }
        val allSections = setlist.items.associate { item ->
            item.id.toString() to item.sections.map { SetlistItemSectionEntity.fromDomain(it) }
        }
        setlistDao.insertSetlistWithRelations(setlistEntity, itemEntities, allSections)
    }

    suspend fun updateSetlist(setlist: Setlist) {
        val setlistEntity = SetlistEntity.fromDomain(setlist)
        val itemEntities = setlist.items.map { SetlistItemEntity.fromDomain(it) }
        val allSections = setlist.items.associate { item ->
            item.id.toString() to item.sections.map { SetlistItemSectionEntity.fromDomain(it) }
        }
        setlistDao.updateSetlistWithRelations(setlistEntity, itemEntities, allSections)
    }

    suspend fun deleteSetlist(setlist: Setlist) {
        val setlistEntity = SetlistEntity.fromDomain(setlist)
        setlistDao.deleteSetlistWithRelations(setlistEntity)
    }

    suspend fun toggleFavorite(setlistId: UUID) {
        setlistDao.toggleFavorite(setlistId.toString())
    }

    suspend fun setFavorite(setlistId: UUID, isFavorite: Boolean) {
        setlistDao.setFavorite(setlistId.toString(), isFavorite)
    }

    suspend fun duplicateSetlist(setlist: Setlist): Setlist {
        val newId = UUID.randomUUID()
        val newSetlist = setlist.copy(
            id = newId,
            title = "${setlist.title} (복사본)",
            createdAt = java.util.Date(),
            updatedAt = java.util.Date(),
            items = setlist.items.map { item ->
                item.copy(
                    id = UUID.randomUUID(),
                    setlistId = newId,
                    sections = item.sections.map { section ->
                        section.copy(id = UUID.randomUUID())
                    }
                )
            }
        )
        insertSetlist(newSetlist)
        return newSetlist
    }
}
