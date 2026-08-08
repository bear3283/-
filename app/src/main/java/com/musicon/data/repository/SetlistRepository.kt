package com.musicon.data.repository

import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.entity.SetlistEntity
import com.musicon.data.local.entity.SetlistItemEntity
import com.musicon.data.local.entity.SetlistItemSectionEntity
import com.musicon.domain.model.Setlist
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
    /**
     * 목록용 콘티 조회.
     *
     * 콘티·항목·구조를 각각 한 번씩만 읽고(쿼리 3번) ID로 묶는다.
     * 항목/구조 테이블도 함께 관찰하므로 콘티 행이 바뀌지 않아도 화면이 갱신된다.
     */
    fun getAllSetlists(): Flow<List<Setlist>> {
        return combine(
            setlistDao.getAllSetlists(),
            setlistDao.observeAllItems(),
            setlistDao.observeAllItemSections()
        ) { setlists, allItems, allSections ->
            val itemsBySetlistId = allItems.groupBy { it.setlistId }
            val sectionsByItemId = allSections.groupBy { it.setlistItemId }
            setlists.map { setlistEntity ->
                val items = itemsBySetlistId[setlistEntity.id].orEmpty().map { item ->
                    item.toDomain(sectionsByItemId[item.id].orEmpty())
                }
                setlistEntity.toDomain(items)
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
                // 섹션의 setlistItemId도 새 아이템 ID로 바꿔야 한다.
                // 그대로 두면 복제본 구조가 비고, 원본 콘티에 섹션이 중복으로 붙는다.
                val newItemId = UUID.randomUUID()
                item.copy(
                    id = newItemId,
                    setlistId = newId,
                    sections = item.sections.map { section ->
                        section.copy(id = UUID.randomUUID(), setlistItemId = newItemId)
                    }
                )
            }
        )
        insertSetlist(newSetlist)
        return newSetlist
    }
}
