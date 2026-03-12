package com.musicon.data.repository

import com.musicon.data.local.dao.TagDao
import com.musicon.data.local.entity.SetlistTagCrossRef
import com.musicon.data.local.entity.SongTagCrossRef
import com.musicon.data.local.entity.TagEntity
import com.musicon.domain.model.Tag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepository @Inject constructor(
    private val tagDao: TagDao
) {
    fun getAllTags(): Flow<List<Tag>> {
        return tagDao.getAllTags().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getTagById(id: UUID): Tag? {
        return tagDao.getTagById(id.toString())?.toDomain()
    }

    suspend fun saveTag(tag: Tag) {
        tagDao.insertTag(TagEntity.fromDomain(tag))
    }

    suspend fun deleteTag(tag: Tag) {
        tagDao.deleteTagById(tag.id.toString())
    }

    // Song-Tag relationships
    fun getTagsForSong(songId: UUID): Flow<List<Tag>> {
        return tagDao.getTagsForSong(songId.toString()).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun addTagToSong(songId: UUID, tagId: UUID) {
        tagDao.addTagToSong(SongTagCrossRef(songId.toString(), tagId.toString()))
    }

    suspend fun removeTagFromSong(songId: UUID, tagId: UUID) {
        tagDao.removeTagFromSong(SongTagCrossRef(songId.toString(), tagId.toString()))
    }

    suspend fun updateTagsForSong(songId: UUID, tagIds: List<UUID>) {
        tagDao.updateTagsForSong(songId.toString(), tagIds.map { it.toString() })
    }

    // Setlist-Tag relationships
    fun getTagsForSetlist(setlistId: UUID): Flow<List<Tag>> {
        return tagDao.getTagsForSetlist(setlistId.toString()).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun addTagToSetlist(setlistId: UUID, tagId: UUID) {
        tagDao.addTagToSetlist(SetlistTagCrossRef(setlistId.toString(), tagId.toString()))
    }

    suspend fun removeTagFromSetlist(setlistId: UUID, tagId: UUID) {
        tagDao.removeTagFromSetlist(SetlistTagCrossRef(setlistId.toString(), tagId.toString()))
    }

    suspend fun updateTagsForSetlist(setlistId: UUID, tagIds: List<UUID>) {
        tagDao.updateTagsForSetlist(setlistId.toString(), tagIds.map { it.toString() })
    }

    // Filter by tags
    fun getSongIdsWithAnyTag(tagIds: List<UUID>): Flow<List<UUID>> {
        return tagDao.getSongIdsWithAnyTag(tagIds.map { it.toString() }).map { ids ->
            ids.map { UUID.fromString(it) }
        }
    }

    fun getSongIdsWithAllTags(tagIds: List<UUID>): Flow<List<UUID>> {
        return tagDao.getSongIdsWithAllTags(
            tagIds.map { it.toString() },
            tagIds.size
        ).map { ids ->
            ids.map { UUID.fromString(it) }
        }
    }

    fun getSetlistIdsWithAnyTag(tagIds: List<UUID>): Flow<List<UUID>> {
        return tagDao.getSetlistIdsWithAnyTag(tagIds.map { it.toString() }).map { ids ->
            ids.map { UUID.fromString(it) }
        }
    }

    fun getSetlistIdsWithAllTags(tagIds: List<UUID>): Flow<List<UUID>> {
        return tagDao.getSetlistIdsWithAllTags(
            tagIds.map { it.toString() },
            tagIds.size
        ).map { ids ->
            ids.map { UUID.fromString(it) }
        }
    }
}
